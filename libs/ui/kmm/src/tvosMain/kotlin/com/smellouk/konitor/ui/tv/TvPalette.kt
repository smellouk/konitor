package com.smellouk.konitor.ui.tv

import platform.UIKit.UIColor

/** Same Catppuccin colours as the Compose overlay. */
@Suppress("MagicNumber")
internal class TvPalette private constructor(
    val base: UIColor,
    val surface: UIColor,
    val surfaceFocused: UIColor,
    private val tints: Map<Tint, UIColor>
) {
    fun color(tint: Tint): UIColor = tints.getValue(tint)

    companion object {
        private val DARK = TvPalette(
            base = rgb(0x1E1E2E),
            surface = rgb(0x313244),
            surfaceFocused = rgb(0x585B70),
            tints = mapOf(
                Tint.TEXT to rgb(0xCDD6F4),
                Tint.SUBTEXT to rgb(0xA6ADC8),
                Tint.BLUE to rgb(0x89B4FA),
                Tint.GREEN to rgb(0xA6E3A1),
                Tint.PEACH to rgb(0xFAB387),
                Tint.TEAL to rgb(0x94E2D5),
                Tint.RED to rgb(0xF38BA8),
                Tint.YELLOW to rgb(0xF9E2AF),
                Tint.MAUVE to rgb(0xCBA6F7)
            )
        )
        private val LIGHT = TvPalette(
            base = rgb(0xEFF1F5),
            surface = rgb(0xDCE0E8),
            surfaceFocused = rgb(0xFFFFFF),
            tints = mapOf(
                Tint.TEXT to rgb(0x4C4F69),
                Tint.SUBTEXT to rgb(0x5C5F77),
                Tint.BLUE to rgb(0x1E66F5),
                Tint.GREEN to rgb(0x40A02B),
                Tint.PEACH to rgb(0xFE640B),
                Tint.TEAL to rgb(0x179299),
                Tint.RED to rgb(0xD20F39),
                Tint.YELLOW to rgb(0xDF8E1D),
                Tint.MAUVE to rgb(0x8839EF)
            )
        )

        fun of(isDark: Boolean) = if (isDark) DARK else LIGHT

        private fun rgb(value: Int) = UIColor(
            red = ((value shr 16) and 0xFF) / 255.0,
            green = ((value shr 8) and 0xFF) / 255.0,
            blue = (value and 0xFF) / 255.0,
            alpha = 1.0
        )
    }
}
