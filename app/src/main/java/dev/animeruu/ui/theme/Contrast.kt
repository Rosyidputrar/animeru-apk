package dev.animeruu.ui.theme

/**
 * Rumus kontras WCAG 2.1 untuk token sRGB opak. Dipakai unit test agar regresi
 * `TextFaint`/gradien aksen/overlay tertangkap tanpa emulator.
 */
object WcagContrast {
    fun luminance(argb: Int): Double {
        val r = ((argb ushr 16) and 0xFF) / 255.0
        val g = ((argb ushr 8) and 0xFF) / 255.0
        val b = (argb and 0xFF) / 255.0
        fun channel(c: Double): Double = if (c <= 0.04045) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
        return 0.2126 * channel(r) + 0.7152 * channel(g) + 0.0722 * channel(b)
    }

    fun ratio(foreground: Int, background: Int): Double {
        val a = luminance(foreground)
        val b = luminance(background)
        val lighter = maxOf(a, b)
        val darker = minOf(a, b)
        return (lighter + 0.05) / (darker + 0.05)
    }

    /** Interpolasi linear dua token, untuk menguji seluruh titik gradien. */
    fun mix(from: Int, to: Int, fraction: Float): Int {
        val t = fraction.coerceIn(0f, 1f)
        val r = (((from ushr 16) and 0xFF) + (((to ushr 16) and 0xFF) - ((from ushr 16) and 0xFF)) * t).toInt()
        val g = (((from ushr 8) and 0xFF) + (((to ushr 8) and 0xFF) - ((from ushr 8) and 0xFF)) * t).toInt()
        val b = ((from and 0xFF) + ((to and 0xFF) - (from and 0xFF)) * t).toInt()
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    /** Putih (#FFFFFF) sebagai ARGB. */
    const val WHITE = 0xFFFFFFFF.toInt()
    /** Hitam token latar (Palette.Bg). */
    const val BLACK = 0xFF07070B.toInt()
}
