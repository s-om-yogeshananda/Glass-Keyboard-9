package com.glasskb.keyboard

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.os.SystemClock
import android.view.Choreographer
import java.util.Random
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

/**
 * কীবোর্ডের ব্যাকগ্রাউন্ড। গ্রেডিয়েন্টের ওপর থিমের চলমান ইফেক্ট আঁকে:
 *  - আরজিবি রংধনু বয়ে চলা, রংধনু ঢেউ, অরোরা আলো, মিটমিট তারা, নিয়ন স্পন্দন, বিদ্যুৎ চমক
 *  - কী চাপলে সেই কী থেকে রঙের ঢেউ বেরিয়ে পুরো কীবোর্ডে ছড়িয়ে পড়ে (pulse)
 * কোনো ছবি বা শেডার প্রতি ফ্রেমে নতুন বানানো হয় না, তাই ব্যাটারি ও মেমরিতে চাপ কম।
 * ইফেক্ট না থাকলে (বা অ্যানিমেশন বন্ধ থাকলে) ফ্রেম লুপ একদমই চলে না।
 */
class FxDrawable(
    private val th: KbTheme,
    private val density: Float,
    private val radii: FloatArray,
    animated: Boolean
) : Drawable() {

    private class Ripple(val x: Float, val y: Float, val start: Long, val shader: RadialGradient)

    private class Bolt(val path: Path, val start: Long, val permanent: Boolean)

    private var animated = animated
    private val rnd = Random(11)
    private val t0 = SystemClock.uptimeMillis()
    private val frozenT = 1700L

    private var running = false
    private var lastNanos = 0L
    private val clip = Path()
    private val base = Paint(Paint.ANTI_ALIAS_FLAG)
    private val fxP = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glowP = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ripP = Paint(Paint.ANTI_ALIAS_FLAG)
    private val sheenP = Paint(Paint.ANTI_ALIAS_FLAG)
    private val boltP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val screen = PorterDuffXfermode(PorterDuff.Mode.SCREEN)

    private var rainbow: LinearGradient? = null
    private var rainbowPeriod = 1f
    private var blobs: Array<RadialGradient> = emptyArray()
    private var blobR = 1f
    private var unitGlow: Array<RadialGradient> = emptyArray()
    private var starX = FloatArray(0)
    private var starY = FloatArray(0)
    private var starR = FloatArray(0)
    private var starPh = FloatArray(0)
    private var starSp = FloatArray(0)

    private val ripples = ArrayList<Ripple>()
    private val bolts = ArrayList<Bolt>()
    private var nextAuto = 0L
    private var flashStart = -10000L
    private var floodCount = 0

    private val frame = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!running) return
            if (!needsLoop()) {
                running = false
                return
            }
            val busy = ripples.isNotEmpty() || bolts.isNotEmpty()
            val gap = if (busy) 0L else 30_000_000L
            if (frameTimeNanos - lastNanos >= gap) {
                lastNanos = frameTimeNanos
                invalidateSelf()
            }
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    private fun needsLoop(): Boolean =
        animated && (th.fx != Themes.FX_NONE || ripples.isNotEmpty() || bolts.isNotEmpty())

    private fun now(): Long = if (animated) SystemClock.uptimeMillis() - t0 else frozenT

    // ------------------------------------------------------------ নিয়ন্ত্রণ

    fun start() {
        if (running || !animated) return
        running = true
        lastNanos = 0L
        Choreographer.getInstance().postFrameCallback(frame)
    }

    fun stop() {
        running = false
        try {
            Choreographer.getInstance().removeFrameCallback(frame)
        } catch (e: Exception) {
        }
    }

    fun setAnimated(on: Boolean) {
        if (animated == on) return
        animated = on
        if (!on) {
            stop()
            ripples.clear()
            bolts.clear()
        }
        buildStatic()
        invalidateSelf()
    }

    /** কী চাপলে (x, y = ব্যাকগ্রাউন্ডের ভেতরের বিন্দু) রঙের ঢেউ ছড়ায় */
    fun pulse(x: Float, y: Float) {
        if (!animated) return
        val b = bounds
        if (b.width() <= 0) return
        val color = floodColor()
        val shader = RadialGradient(
            0f, 0f, 1f,
            intArrayOf(
                withA(color, 0x55), withA(color, 0x70), withA(color, 0xD0), withA(color, 0x00)
            ),
            floatArrayOf(0f, 0.55f, 0.88f, 1f),
            Shader.TileMode.CLAMP
        )
        if (ripples.size >= 5) ripples.removeAt(0)
        ripples.add(Ripple(x, y, now(), shader))
        if (th.fx == Themes.FX_LIGHTNING) {
            if (bolts.size >= 5) bolts.removeAt(0)
            bolts.add(makeBolt(x, y, false))
            flashStart = now()
        }
        start()
        invalidateSelf()
    }

    private fun floodColor(): Int {
        floodCount++
        val cols = th.fxColors
        if (cols != null && cols.isNotEmpty()) return cols[floodCount % cols.size]
        return if (th.fx == Themes.FX_RGB || th.fx == Themes.FX_WAVE) {
            val hue = ((floodCount * 47 + now() / 11) % 360L).toFloat()
            Color.HSVToColor(floatArrayOf(hue, 0.85f, 1f))
        } else {
            if (floodCount % 2 == 0) th.accentStart else th.accentEnd
        }
    }

    private fun withA(c: Int, a: Int): Int = (c and 0x00FFFFFF) or ((a and 0xFF) shl 24)

    // ------------------------------------------------------------ তৈরি

    override fun onBoundsChange(bounds: Rect) {
        super.onBoundsChange(bounds)
        val w = bounds.width().toFloat()
        val h = bounds.height().toFloat()
        if (w <= 0f || h <= 0f) return
        clip.reset()
        clip.addRoundRect(0f, 0f, w, h, radii, Path.Direction.CW)
        base.shader = LinearGradient(0f, 0f, w, h, th.bg, null, Shader.TileMode.CLAMP)
        sheenP.shader = LinearGradient(
            0f, 0f, 0f, h * 0.5f, Color.argb(0x24, 255, 255, 255), Color.argb(0, 255, 255, 255), Shader.TileMode.CLAMP
        )
        buildStatic()
    }

    private fun buildStatic() {
        val w = bounds.width().toFloat()
        val h = bounds.height().toFloat()
        if (w <= 0f || h <= 0f) return
        val cols = th.fxColors ?: intArrayOf(th.accentStart, th.accentEnd)

        // রংধনু: এক পূর্ণ আবর্তন = rainbowPeriod দৈর্ঘ্য, বাঁ-ডান মেলানো (REPEAT)
        val n = 8
        val rc = IntArray(n + 1) { i ->
            Color.HSVToColor(floatArrayOf(360f * (i % n) / n, 0.9f, 1f))
        }
        rainbowPeriod = w * 1.25f
        rainbow = LinearGradient(0f, 0f, rainbowPeriod, 0f, rc, null, Shader.TileMode.REPEAT)

        // অরোরা/তারার নরম আলো
        blobR = max(w, h) * 0.42f
        blobs = Array(4) { i ->
            val c = cols[i % cols.size]
            RadialGradient(0f, 0f, blobR, withA(c, 0xB0), withA(c, 0x00), Shader.TileMode.CLAMP)
        }
        // নিয়ন পালসের জন্য ইউনিট গ্লো
        unitGlow = Array(2) { i ->
            val c = cols[i % cols.size]
            RadialGradient(
                0f, 0f, 1f,
                intArrayOf(withA(c, 0xC0), withA(c, 0x60), withA(c, 0x00)),
                floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
            )
        }
        // তারা
        val sn = 44
        val r2 = Random(5)
        starX = FloatArray(sn) { r2.nextFloat() * w }
        starY = FloatArray(sn) { r2.nextFloat() * h }
        starR = FloatArray(sn) { (0.5f + r2.nextFloat() * 1.3f) * density }
        starPh = FloatArray(sn) { r2.nextFloat() * 6.28f }
        starSp = FloatArray(sn) { 0.0007f + r2.nextFloat() * 0.0016f }

        bolts.clear()
        if (!animated && th.fx == Themes.FX_LIGHTNING) {
            bolts.add(makeBolt(w * 0.68f, h * 0.7f, true))
            bolts.add(makeBolt(w * 0.22f, h * 0.55f, true))
        }
    }

    private fun makeBolt(x1: Float, y1: Float, permanent: Boolean): Bolt {
        val w = bounds.width().toFloat()
        val h = bounds.height().toFloat()
        val path = Path()
        val x0 = (x1 + (rnd.nextFloat() - 0.5f) * w * 0.25f).coerceIn(0f, w)
        val segs = 9
        val jit = w * 0.05f
        var px = x0
        var py = 0f
        path.moveTo(px, py)
        val bx = FloatArray(segs + 1)
        val by = FloatArray(segs + 1)
        bx[0] = px
        by[0] = py
        for (i in 1..segs) {
            val f = i.toFloat() / segs
            val nx = if (i == segs) x1 else x0 + (x1 - x0) * f + (rnd.nextFloat() - 0.5f) * 2f * jit
            val ny = y1 * f
            path.lineTo(nx, ny)
            bx[i] = nx
            by[i] = ny
            px = nx
            py = ny
        }
        // একটি ডালপালা
        val bi = 2 + rnd.nextInt(4)
        var sx = bx[bi]
        var sy = by[bi]
        val dir = if (rnd.nextBoolean()) 1f else -1f
        path.moveTo(sx, sy)
        for (i in 1..4) {
            sx += dir * (w * 0.035f + rnd.nextFloat() * jit)
            sy += (h - sy) * 0.16f + rnd.nextFloat() * jit * 0.4f
            path.lineTo(sx, sy)
        }
        return Bolt(path, now(), permanent)
    }

    // ------------------------------------------------------------ আঁকা

    override fun draw(c: Canvas) {
        val w = bounds.width().toFloat()
        val h = bounds.height().toFloat()
        if (w <= 0f || h <= 0f) return
        val t = now()
        c.save()
        c.clipPath(clip)
        c.drawRect(0f, 0f, w, h, base)
        try {
            when (th.fx) {
                Themes.FX_RGB -> drawRainbow(c, w, h, t, 20f, 0.055f, 0x6E, false)
                Themes.FX_WAVE -> {
                    drawRainbow(c, w, h, t, 28f, 0.07f, 0x5A, false)
                    drawRainbow(c, w, h, t, -24f, -0.045f, 0x46, true)
                }
                Themes.FX_AURORA -> drawBlobs(c, w, h, t, 0xFF, 1f)
                Themes.FX_STARS -> {
                    drawBlobs(c, w, h, t, 0x90, 0.7f)
                    drawStars(c, t)
                }
                Themes.FX_PULSE -> drawPulse(c, w, h, t)
                Themes.FX_LIGHTNING -> drawLightning(c, w, h, t)
            }
            drawRipples(c, w, h, t)
        } catch (e: Exception) {
        }
        c.drawRect(0f, 0f, w, h * 0.5f, sheenP)
        c.restore()
    }

    private fun drawRainbow(c: Canvas, w: Float, h: Float, t: Long, angle: Float, speed: Float, alpha: Int, screenMode: Boolean) {
        val sh = rainbow ?: return
        val period = rainbowPeriod
        val off = ((t * speed * density) % period + period) % period
        fxP.shader = sh
        fxP.alpha = alpha
        fxP.xfermode = if (screenMode) screen else null
        c.save()
        c.rotate(angle, w / 2f, h / 2f)
        c.translate(off - period * 2f, 0f)
        c.drawRect(0f, -w, period * 5f + w, h + w, fxP)
        c.restore()
        fxP.xfermode = null
    }

    private fun drawBlobs(c: Canvas, w: Float, h: Float, t: Long, alpha: Int, scale: Float) {
        glowP.xfermode = screen
        glowP.alpha = alpha
        for (i in blobs.indices) {
            val k = i + 1
            val cx = w * (0.5f + 0.46f * sin(t * 0.00023f * k + i * 1.7f))
            val cy = h * (0.5f + 0.52f * cos(t * 0.00031f + i * 2.3f))
            glowP.shader = blobs[i]
            c.save()
            c.translate(cx, cy)
            c.scale(scale, scale)
            c.drawCircle(0f, 0f, blobR, glowP)
            c.restore()
        }
        glowP.xfermode = null
        glowP.shader = null
    }

    private fun drawStars(c: Canvas, t: Long) {
        fxP.shader = null
        fxP.xfermode = null
        for (i in starX.indices) {
            val a = 0.25f + 0.75f * (0.5f + 0.5f * sin(t * starSp[i] + starPh[i]))
            fxP.color = Color.argb((255 * a).toInt(), 255, 255, 255)
            c.drawCircle(starX[i], starY[i], starR[i], fxP)
        }
    }

    private fun drawPulse(c: Canvas, w: Float, h: Float, t: Long) {
        if (unitGlow.size < 2) return
        glowP.xfermode = screen
        for (i in 0..1) {
            val ph = sin(t * 0.0017f + i * 3.14159f) * 0.5f + 0.5f
            val r = max(w, h) * (0.42f + 0.22f * ph)
            glowP.shader = unitGlow[i]
            glowP.alpha = (120 + 135 * ph).toInt().coerceIn(0, 255)
            c.save()
            c.translate(if (i == 0) w * 0.12f else w * 0.88f, if (i == 0) h * 0.85f else h * 0.2f)
            c.scale(r, r)
            c.drawCircle(0f, 0f, 1f, glowP)
            c.restore()
        }
        glowP.xfermode = null
        glowP.shader = null
        glowP.alpha = 255
    }

    private fun boltAlpha(age: Long): Float = when {
        age < 0 -> 0f
        age < 70 -> 1f
        age < 130 -> 0.3f
        age < 210 -> 0.95f
        age < 520 -> (1f - (age - 210) / 310f).pow(1.6f)
        else -> 0f
    }

    private fun drawLightning(c: Canvas, w: Float, h: Float, t: Long) {
        val cols = th.fxColors
        val col = if (cols != null && cols.isNotEmpty()) cols[0] else Color.WHITE
        // নিজে নিজে মাঝে মাঝে বিদ্যুৎ চমকায়
        if (animated && t >= nextAuto) {
            if (nextAuto != 0L) {
                if (bolts.size >= 5) bolts.removeAt(0)
                bolts.add(makeBolt(w * (0.1f + 0.8f * rnd.nextFloat()), h * (0.55f + 0.4f * rnd.nextFloat()), false))
                flashStart = t
            }
            nextAuto = t + 1100L + rnd.nextInt(2600)
        }
        val fa = 1f - (t - flashStart) / 280f
        if (fa > 0f) {
            fxP.shader = null
            fxP.color = withA(col, (0x36 * fa * fa).toInt())
            c.drawRect(0f, 0f, w, h, fxP)
        }
        val it = bolts.iterator()
        while (it.hasNext()) {
            val b = it.next()
            val a = if (b.permanent) 0.9f else boltAlpha(t - b.start)
            if (!b.permanent && t - b.start > 520L) {
                it.remove()
                continue
            }
            if (a <= 0f) continue
            boltP.strokeWidth = 7f * density
            boltP.color = withA(col, (0x58 * a).toInt())
            c.drawPath(b.path, boltP)
            boltP.strokeWidth = 3.2f * density
            boltP.color = withA(col, (0xB0 * a).toInt())
            c.drawPath(b.path, boltP)
            boltP.strokeWidth = 1.3f * density
            boltP.color = Color.argb((255 * a).toInt(), 255, 255, 255)
            c.drawPath(b.path, boltP)
        }
    }

    private fun drawRipples(c: Canvas, w: Float, h: Float, t: Long) {
        var i = ripples.size - 1
        while (i >= 0) {
            val r = ripples[i]
            val p = (t - r.start) / 850f
            if (p >= 1f) {
                ripples.removeAt(i)
                i--
                continue
            }
            val maxR = hypot(max(r.x, w - r.x), max(r.y, h - r.y)) * 1.05f
            val ease = 1f - (1f - p).pow(2.2f)
            val radius = maxR * ease + 1f
            ripP.shader = r.shader
            ripP.alpha = (255 * (1f - p).pow(1.35f)).toInt().coerceIn(0, 255)
            c.save()
            c.translate(r.x, r.y)
            c.scale(radius, radius)
            c.drawCircle(0f, 0f, 1f, ripP)
            c.restore()
            i--
        }
    }

    override fun setAlpha(alpha: Int) {}

    override fun setColorFilter(colorFilter: ColorFilter?) {}

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
