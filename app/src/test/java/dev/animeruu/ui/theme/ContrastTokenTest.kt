package dev.animeruu.ui.theme

import org.junit.Assert.assertTrue
import org.junit.Test

class ContrastTokenTest {

    private val surfaces = listOf(
        "Bg" to PaletteHex.Bg,
        "Surface" to PaletteHex.Surface,
        "SurfaceHigh" to PaletteHex.SurfaceHigh,
        "SurfaceHigher" to PaletteHex.SurfaceHigher,
    )

    @Test fun secondaryTextTokensMeetWcagOnEverySurface() {
        for ((name, bg) in surfaces) {
            val faint = WcagContrast.ratio(PaletteHex.TextFaint, bg)
            val dim = WcagContrast.ratio(PaletteHex.TextDim, bg)
            val text = WcagContrast.ratio(PaletteHex.Text, bg)
            assertTrue("TextFaint/$name = $faint", faint >= 4.5)
            assertTrue("TextDim/$name = $dim", dim >= 4.5)
            assertTrue("Text/$name = $text", text >= 4.5)
        }
    }

    @Test fun whiteAndTextOnDeepAccentGradientMeet45() {
        for (step in 0..10) {
            val t = step / 10f
            val bg = WcagContrast.mix(PaletteHex.AccentDeep, PaletteHex.AccentDeep2, t)
            val white = WcagContrast.ratio(WcagContrast.WHITE, bg)
            val text = WcagContrast.ratio(PaletteHex.Text, bg)
            assertTrue("putih @$t = $white", white >= 4.5)
            assertTrue("Text @$t = $text", text >= 4.5)
        }
    }

    @Test fun iconsOnBackgroundMeet3To1() {
        for (token in listOf(PaletteHex.Accent, PaletteHex.Success, PaletteHex.Warning, PaletteHex.Danger, PaletteHex.Text)) {
            val ratio = WcagContrast.ratio(token, PaletteHex.Bg)
            assertTrue("icon $token vs Bg = $ratio", ratio >= 3.0)
        }
    }

    @Test fun selectedIndicatorBorderMeets3To1OnSurface() {
        val border = WcagContrast.ratio(PaletteHex.Accent, PaletteHex.Surface)
        assertTrue("border Accent/Surface = $border", border >= 3.0)
    }

    @Test fun metadataOnDarkScrimOverWhiteStillPasses() {
        // Scrim Bg 80% di atas poster putih ≈ #39393C; chip memakai teks TextDim.
        val scrimOverWhite = WcagContrast.mix(WcagContrast.WHITE, PaletteHex.Bg, 0.80f)
        assertTrue(WcagContrast.ratio(PaletteHex.TextDim, scrimOverWhite) >= 4.5)
        assertTrue(WcagContrast.ratio(WcagContrast.WHITE, scrimOverWhite) >= 3.0)
    }

    @Test fun playerTopBandKeepsWhiteTextAbove45OnBrightFrame() {
        // Band pemutar memakai hitam 82% solid di belakang judul/sub-judul.
        val solidBand = WcagContrast.mix(WcagContrast.WHITE, PaletteHex.Bg, 0.82f)
        val white = WcagContrast.ratio(WcagContrast.WHITE, solidBand)
        assertTrue("putih/sub-judul band = $white", white >= 4.5)
    }
}
