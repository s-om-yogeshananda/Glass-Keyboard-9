package com.glasskb.keyboard

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import java.util.Random

/**
 * মেকানিকাল কীবোর্ডের শব্দ। SoundPool দিয়ে বাজে, তাই দেরি হয় না (কম লেটেন্সি)।
 * শব্দ দুই ধরনের: 0 = ক্লিকি (ব্লু সুইচ), 1 = থকি (নরম লুব্ড সুইচ)। 2 = ফোনের নিজের শব্দ।
 * প্রতিবার একটু আলাদা পিচে বাজে, যাতে বারবার একই শব্দ কানে না লাগে।
 */
class SoundEngine(private val ctx: Context) {

    companion object {
        const val KEY = 0
        const val SPACE = 1
        const val ENTER = 2
        const val DELETE = 3
        const val UP = 4
    }

    private var pool: SoundPool? = null
    private var style = -1
    /** [k1, k2, k3, space, enter, del, up] */
    private val ids = IntArray(7)
    private val ready = BooleanArray(7)
    private val rnd = Random()
    private var last = 0
    private val am: AudioManager? = ctx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private fun resIds(s: Int): IntArray =
        if (s == 0) intArrayOf(
            R.raw.kb_a_k1, R.raw.kb_a_k2, R.raw.kb_a_k3, R.raw.kb_a_space,
            R.raw.kb_a_enter, R.raw.kb_a_del, R.raw.kb_a_up
        ) else intArrayOf(
            R.raw.kb_b_k1, R.raw.kb_b_k2, R.raw.kb_b_k3, R.raw.kb_b_space,
            R.raw.kb_b_enter, R.raw.kb_b_del, R.raw.kb_b_up
        )

    /** শব্দের ধরন (0/1) লোড করে; ২ হলে কিছু লোড হয় না */
    fun load(newStyle: Int) {
        if (newStyle == style) return
        style = newStyle
        release()
        if (newStyle !in 0..1) return
        try {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val sp = SoundPool.Builder().setMaxStreams(8).setAudioAttributes(attrs).build()
            for (i in ready.indices) ready[i] = false
            sp.setOnLoadCompleteListener { _, sampleId, status ->
                if (status == 0) {
                    for (i in ids.indices) if (ids[i] == sampleId) ready[i] = true
                }
            }
            val r = resIds(newStyle)
            for (i in r.indices) ids[i] = sp.load(ctx, r[i], 1)
            pool = sp
        } catch (e: Exception) {
            pool = null
        }
    }

    /** ফোন সাইলেন্ট/ভাইব্রেট মোডে থাকলে শব্দ বাজে না */
    private fun audible(): Boolean = try {
        am == null || am.ringerMode == AudioManager.RINGER_MODE_NORMAL
    } catch (e: Exception) {
        true
    }

    fun play(kind: Int, volume: Float, force: Boolean = false) {
        val sp = pool
        if (sp == null) {
            systemFallback(kind)
            return
        }
        if (!force && !audible()) return
        val slot = when (kind) {
            SPACE -> 3
            ENTER -> 4
            DELETE -> 5
            UP -> 6
            else -> {
                var s = rnd.nextInt(3)
                if (s == last) s = (s + 1 + rnd.nextInt(2)) % 3
                last = s
                s
            }
        }
        if (!ready[slot]) return
        val v = (if (kind == UP) volume * 0.55f else volume).coerceIn(0f, 1f)
        val rate = 0.95f + rnd.nextFloat() * 0.10f
        try {
            sp.play(ids[slot], v, v, 1, 0, rate)
        } catch (e: Exception) {
        }
    }

    /** ধরন ২ (বা লোড ব্যর্থ হলে) ফোনের নিজের কীপ্রেস শব্দ */
    fun systemFallback(kind: Int) {
        if (kind == UP) return
        try {
            val fx = when (kind) {
                SPACE -> AudioManager.FX_KEYPRESS_SPACEBAR
                ENTER -> AudioManager.FX_KEYPRESS_RETURN
                DELETE -> AudioManager.FX_KEYPRESS_DELETE
                else -> AudioManager.FX_KEYPRESS_STANDARD
            }
            am?.playSoundEffect(fx, 0.6f)
        } catch (e: Exception) {
        }
    }

    fun release() {
        try {
            pool?.release()
        } catch (e: Exception) {
        }
        pool = null
        for (i in ready.indices) ready[i] = false
    }
}
