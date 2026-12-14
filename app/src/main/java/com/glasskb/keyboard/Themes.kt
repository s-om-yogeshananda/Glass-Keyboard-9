package com.glasskb.keyboard

import android.content.SharedPreferences
import android.graphics.Color

class KbTheme(
    val name: String,
    val bg: IntArray,
    val keyTop: Int,
    val keyBottom: Int,
    val keyStroke: Int,
    val specialTop: Int,
    val specialBottom: Int,
    val accentStart: Int,
    val accentEnd: Int,
    val text: Int,
    val hint: Int,
    val press: Int,
    /** চলমান ব্যাকগ্রাউন্ড ইফেক্ট (Themes.FX_...) */
    val fx: Int = 0,
    /** কী চাপলে সেই রঙ পুরো কীবোর্ডে ছড়িয়ে পড়বে কি না */
    val flood: Boolean = false,
    /** ইফেক্টের রঙের তালিকা (না থাকলে আরজিবি রংধনু বা অ্যাকসেন্ট রঙ) */
    val fxColors: IntArray? = null
)

object Themes {
    const val FX_NONE = 0
    /** আরজিবি রংধনু বয়ে চলে */
    const val FX_RGB = 1
    /** দুই দিকে উল্টো চলা রংধনু ঢেউ */
    const val FX_WAVE = 2
    /** বিদ্যুৎ চমকানো; কী চাপলে সেই কী-তে বাজ পড়ে */
    const val FX_LIGHTNING = 3
    /** ভেসে বেড়ানো অরোরা আলো */
    const val FX_AURORA = 4
    /** মিটমিট তারা + নরম আলো */
    const val FX_STARS = 5
    /** নিয়নের শ্বাস নেওয়ার মতো স্পন্দন */
    const val FX_PULSE = 6

    /** কাস্টম থিমের স্থির নম্বর (নতুন থিম যোগ হলেও বদলায় না) */
    const val CUSTOM_INDEX = 1000

    val fxNames = listOf("কোনোটি নয়", "আরজিবি ফ্লো", "রংধনু ঢেউ", "বিদ্যুৎ", "অরোরা", "তারা", "নিয়ন পালস")

    private fun p(s: String): Int = Color.parseColor(s)

    private fun withAlpha(c: Int, a: Int): Int = (c and 0x00FFFFFF) or ((a and 0xFF) shl 24)

    private fun glassDark(
        name: String, b1: String, b2: String, b3: String, a1: String, a2: String
    ): KbTheme {
        val ac1 = p(a1)
        val ac2 = p(a2)
        return KbTheme(
            name,
            intArrayOf(p(b1), p(b2), p(b3)),
            p("#4CFFFFFF"), p("#16FFFFFF"), p("#A6FFFFFF"),
            // বিশেষ কী (শিফট, ডিলিট, ?123) থিমের অ্যাকসেন্ট রঙে হালকা রাঙানো
            withAlpha(ac1, 0x78), withAlpha(ac2, 0x40),
            ac1, ac2,
            p("#FFFFFFFF"), p("#C7FFFFFF"), withAlpha(ac1, 0x70)
        )
    }

    /** আরজিবি/অ্যানিমেটেড থিমের জন্য গাঢ় কাচের কী */
    private fun fxTheme(
        name: String, b1: String, b2: String, b3: String, a1: String, a2: String,
        fx: Int, colors: IntArray?
    ): KbTheme {
        val ac1 = p(a1)
        val ac2 = p(a2)
        return KbTheme(
            name,
            intArrayOf(p(b1), p(b2), p(b3)),
            p("#3DFFFFFF"), p("#12FFFFFF"), p("#B3FFFFFF"),
            p("#66000000"), p("#3A000000"),
            ac1, ac2,
            p("#FFFFFFFF"), p("#D0FFFFFF"), withAlpha(ac1, 0x70),
            fx = fx, flood = true, fxColors = colors
        )
    }

    private fun glassLight(
        name: String, b1: String, b2: String, b3: String, a1: String, a2: String,
        sp1: String, sp2: String, txt: String, hint: String
    ) = KbTheme(
        name,
        intArrayOf(p(b1), p(b2), p(b3)),
        p("#E6FFFFFF"), p("#99FFFFFF"), p("#FFFFFFFF"),
        p(sp1), p(sp2),
        p(a1), p(a2),
        p(txt), p(hint), p("#33000000")
    )

    val all: List<KbTheme> by lazy {
        listOf(
            glassDark("অরোরা", "#FF171F4A", "#FF4A2C99", "#FF0F86A8", "#FF8B6BFF", "#FF2CD0D6"),
            glassDark("সানসেট", "#FF2E1065", "#FFD13B6E", "#FFFF8A3D", "#FFFF5A36", "#FFE02A7E"),
            glassDark("ওশান", "#FF0A2230", "#FF14506B", "#FF1B7E9C", "#FF00D2FF", "#FF2979FF"),
            glassDark("ফরেস্ট", "#FF04382A", "#FF0B8A68", "#FF34C97E", "#FF3DF08A", "#FF14B8A0"),
            glassDark("রোজ", "#FF45093F", "#FFAE2C78", "#FFE8609B", "#FFFF5E9C", "#FFC04DFF"),
            glassLight(
                "ফ্রস্ট", "#FFDCE7F7", "#FFEFE3F7", "#FFFBE8EF", "#FF6C8CFF", "#FFA06CFF",
                "#66B9C6E6", "#44A8B8DC", "#FF1E2340", "#99283050"
            ),
            glassDark("নাইট", "#FF000000", "#FF0B0B16", "#FF15152E", "#FF00E5FF", "#FF3D7BFF"),
            // ---- নতুন থিম ----
            glassLight(
                "চেরি ব্লসম", "#FFFCE4EC", "#FFF8BBD0", "#FFF48FB1", "#FFEC407A", "#FFAB47BC",
                "#66F06292", "#44F06292", "#FF4A1530", "#99602040"
            ),
            glassLight(
                "মিন্ট ফ্রেশ", "#FFE0F7F1", "#FFC8F0E3", "#FFA7E8D3", "#FF1DB98A", "#FF0F8F7A",
                "#6692D6C0", "#4476C8B0", "#FF0B3D33", "#99135E50"
            ),
            glassLight(
                "ল্যাভেন্ডার", "#FFEDE7F6", "#FFD1C4E9", "#FFB39DDB", "#FF7E57C2", "#FF5E35B1",
                "#66B39DDB", "#449575CD", "#FF2A1458", "#99402878"
            ),
            glassLight(
                "পিচ", "#FFFFF3E0", "#FFFFE0B2", "#FFFFCC80", "#FFFF9800", "#FFF4511E",
                "#66FFB74D", "#44FFA726", "#FF4E2A00", "#99694000"
            ),
            KbTheme(
                "গোল্ডেন নাইট",
                intArrayOf(p("#FF0B0B0B"), p("#FF1A1405"), p("#FF2A1F08")),
                p("#26FFD700"), p("#0FFFD700"), p("#66FFD54F"),
                p("#55000000"), p("#33000000"),
                p("#FFFFB300"), p("#FFFF6F00"),
                p("#FFFFF3C4"), p("#B3FFE082"), p("#44FFD54F")
            ),
            KbTheme(
                "নিয়ন সাইবার",
                intArrayOf(p("#FF0D0221"), p("#FF190535"), p("#FF2D0A4E")),
                p("#2600F0FF"), p("#12FF2BD6"), p("#99FF2BD6"),
                p("#55000000"), p("#33000000"),
                p("#FFFF2BD6"), p("#FF00B8D4"),
                p("#FFFFFFFF"), p("#CCB8F0FF"), p("#55FF2BD6")
            ),
            glassDark("লাভা", "#FF1F0000", "#FF5A0C0C", "#FFA3220F", "#FFFF5722", "#FFFFB300"),
            glassDark("রয়েল ব্লু", "#FF0A2150", "#FF14449A", "#FF2268CC", "#FF5CD0FF", "#FF2D7DF0"),
            glassDark("এমারেল্ড", "#FF00241D", "#FF005C4B", "#FF00927E", "#FF2CF5C2", "#FF00D1B2"),
            KbTheme(
                "কার্বন",
                intArrayOf(p("#FF1B1B1F"), p("#FF1F1F24"), p("#FF232328")),
                p("#FF3C3C42"), p("#FF36363C"), p("#FF4A4A52"),
                p("#FF2A2A2F"), p("#FF26262B"),
                p("#FF8AB4F8"), p("#FF669DF6"),
                p("#FFE8EAED"), p("#FF9AA0A6"), p("#44FFFFFF")
            ),
            KbTheme(
                "টিল ডার্ক",
                intArrayOf(p("#FF000000"), p("#FF050808"), p("#FF0A1110")),
                p("#FF1D1D20"), p("#FF18181B"), p("#FF2A2A2E"),
                p("#FF009688"), p("#FF00877A"),
                p("#FF009688"), p("#FF00A896"),
                p("#FF80E0EC"), p("#FF139C90"), p("#44FFFFFF")
            ),
            KbTheme(
                "রিদমিক লাইট",
                intArrayOf(p("#FFE8EAED"), p("#FFE3E6EA"), p("#FFDDE1E6")),
                p("#FFFFFFFF"), p("#FFF8F9FA"), p("#FFD0D4D9"),
                p("#FFD3D8DE"), p("#FFCBD0D7"),
                p("#FF8AB4F8"), p("#FF669DF6"),
                p("#FF202124"), p("#FF70757A"), p("#33000000")
            ),
            // ---- অ্যানিমেটেড থিম (সূচক ১৯ থেকে) ----
            fxTheme("আরজিবি ফ্লো", "#FF07070F", "#FF0D0D1C", "#FF07070F", "#FF00E5FF", "#FFFF2BD6", FX_RGB, null),
            fxTheme("রংধনু ঢেউ", "#FF0E0820", "#FF150B2E", "#FF0A1230", "#FFFF4FD8", "#FF4FA3FF", FX_WAVE, null),
            fxTheme(
                "বিদ্যুৎ ঝড়", "#FF04050D", "#FF0A0F2B", "#FF150F38", "#FF9FD8FF", "#FF7C4DFF", FX_LIGHTNING,
                intArrayOf(p("#FFBFE9FF"), p("#FFA58BFF"))
            ),
            fxTheme(
                "থান্ডার গোল্ড", "#FF0A0704", "#FF1A1106", "#FF2B1A06", "#FFFFC93C", "#FFFF8A00", FX_LIGHTNING,
                intArrayOf(p("#FFFFE9A8"), p("#FFFFB300"))
            ),
            fxTheme(
                "অরোরা লাইভ", "#FF050F1C", "#FF0A2535", "#FF0E1E3C", "#FF2CF5C2", "#FF7C4DFF", FX_AURORA,
                intArrayOf(p("#FF1DE9B6"), p("#FF7C4DFF"), p("#FF00B0FF"), p("#FFFF4081"))
            ),
            fxTheme(
                "গ্যালাক্সি", "#FF04040E", "#FF110929", "#FF1B0E3C", "#FFB388FF", "#FF448AFF", FX_STARS,
                intArrayOf(p("#FF7C4DFF"), p("#FF448AFF"), p("#FFFF4081"))
            ),
            fxTheme(
                "নিয়ন পালস", "#FF0D0221", "#FF1A0536", "#FF2D0A4E", "#FFFF2BD6", "#FF00E5FF", FX_PULSE,
                intArrayOf(p("#FFFF2BD6"), p("#FF00E5FF"))
            ),
            fxTheme(
                "ফায়ার গ্লো", "#FF0D0302", "#FF220806", "#FF3A0F08", "#FFFF6A2B", "#FFFFC107", FX_PULSE,
                intArrayOf(p("#FFFF4D1A"), p("#FFFFB300"))
            )
        )
    }

    /** সেটিংসে থিম দেখানোর ক্রম: নতুন অ্যানিমেটেড থিম আগে, তারপর বাকিগুলো (সূচক ঠিক থাকে) */
    fun displayOrder(): List<Int> {
        val n = all.size
        return (OLD_COUNT until n).toList() + (0 until minOf(OLD_COUNT, n)).toList()
    }

    private const val OLD_COUNT = 19

    // ---------------------------------------------------------------- কাস্টম থিম

    /** কাস্টমাইজ পেজে যে অংশগুলোর রঙ বদলানো যায়: কী, নাম, ডিফল্ট রঙ */
    val customFields: List<Triple<String, String, String>> = listOf(
        Triple("bg1", "কীবোর্ডের ব্যাকগ্রাউন্ড (ওপর)", "#FF141E3C"),
        Triple("bg2", "কীবোর্ডের ব্যাকগ্রাউন্ড (নিচ)", "#FF0F6E8C"),
        Triple("key", "সাধারণ কী (অক্ষর কী)", "#44FFFFFF"),
        Triple("special", "বিশেষ কী (শিফট, ডিলিট, ?123)", "#55000000"),
        Triple("acc1", "অ্যাকসেন্ট কী — শুরুর রঙ (এন্টার, সিলেক্টেড)", "#FF7F5AF0"),
        Triple("acc2", "অ্যাকসেন্ট কী — শেষের রঙ", "#FF2CB1BC"),
        Triple("text", "কী-এর অক্ষরের রঙ", "#FFFFFFFF"),
        Triple("hint", "কী-এর ওপরের ছোট চিহ্ন / টুলবার আইকন", "#B3FFFFFF"),
        Triple("border", "কী-এর বর্ডার", "#80FFFFFF")
    )

    /** কাস্টম থিমের ইনডেক্স */
    val customIndex: Int get() = CUSTOM_INDEX

    private fun fade(c: Int, f: Float): Int {
        val a = (Color.alpha(c) * f).toInt().coerceIn(0, 255)
        return (c and 0x00FFFFFF) or (a shl 24)
    }

    private fun mix(a: Int, b: Int): Int = Color.argb(
        (Color.alpha(a) + Color.alpha(b)) / 2,
        (Color.red(a) + Color.red(b)) / 2,
        (Color.green(a) + Color.green(b)) / 2,
        (Color.blue(a) + Color.blue(b)) / 2
    )

    fun customColor(sp: SharedPreferences, key: String): Int {
        val def = customFields.firstOrNull { it.first == key }?.third ?: "#FFFFFFFF"
        return sp.getInt("c_$key", p(def))
    }

    fun custom(sp: SharedPreferences): KbTheme {
        fun g(k: String): Int = customColor(sp, k)
        val bg1 = g("bg1")
        val bg2 = g("bg2")
        val key = g("key")
        val sk = g("special")
        val a1 = g("acc1")
        val fx = sp.getInt("c_fx", FX_NONE).coerceIn(0, fxNames.size - 1)
        return KbTheme(
            "কাস্টম",
            intArrayOf(bg1, mix(bg1, bg2), bg2),
            key, fade(key, 0.55f), g("border"),
            sk, fade(sk, 0.6f),
            a1, g("acc2"),
            g("text"), g("hint"), fade(a1, 0.35f),
            fx = fx, flood = fx != FX_NONE,
            fxColors = if (fx == FX_AURORA || fx == FX_STARS || fx == FX_PULSE || fx == FX_LIGHTNING) intArrayOf(a1, g("acc2")) else null
        )
    }

    fun resolve(sp: SharedPreferences, index: Int): KbTheme =
        if (index == CUSTOM_INDEX || index >= all.size) custom(sp) else all[index.coerceIn(0, all.size - 1)]

    /** কোনো তৈরি থিম থেকে কাস্টমের রঙগুলো কপি করে নেয় (শুরু করার জন্য) */
    fun copyToCustom(sp: SharedPreferences, t: KbTheme) {
        sp.edit()
            .putInt("c_bg1", t.bg.first())
            .putInt("c_bg2", t.bg.last())
            .putInt("c_key", t.keyTop)
            .putInt("c_special", t.specialTop)
            .putInt("c_acc1", t.accentStart)
            .putInt("c_acc2", t.accentEnd)
            .putInt("c_text", t.text)
            .putInt("c_hint", t.hint)
            .putInt("c_border", t.keyStroke)
            .apply()
    }

    fun resetCustom(sp: SharedPreferences) {
        val e = sp.edit()
        for (f in customFields) e.remove("c_" + f.first)
        e.remove("c_fx")
        e.apply()
    }
}
