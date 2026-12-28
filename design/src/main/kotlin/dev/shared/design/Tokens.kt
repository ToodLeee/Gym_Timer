package dev.shared.design

import kotlin.math.pow

/** The colors of one design, as 0xFFRRGGBB. */
data class Tokens(
    val background: Long, val card: Long, val text: Long, val quietText: Long,
    val main: Long, val onMain: Long, val switchOn: Long, val danger: Long,
    val group1: Long, val group2: Long, val group3: Long,
    /** Lower, hold, lift, count. */
    val phases: List<Long>, val onPhases: List<Long>,
    /** The running set. */
    val activeBackground: Long, val activeText: Long, val activeQuiet: Long, val action: Long, val onAction: Long,
)

private val SIGNAL = Tokens(
    background = 0xFFF4F5F7, card = 0xFFFFFFFF, text = 0xFF14171C, quietText = 0xFF5B6470,
    main = 0xFF14171C, onMain = 0xFFFFFFFF, switchOn = 0xFF0B7A4B, danger = 0xFFB42318,
    group1 = 0xFF1746C9, group2 = 0xFF4A32C2, group3 = 0xFF9A2A0A,
    phases = listOf(0xFF1F5EFF, 0xFFD4380D, 0xFF6B4EE6, 0xFFE3E6EB), onPhases = listOf(0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF, 0xFF14171C),
    activeBackground = 0xFFFFFFFF, activeText = 0xFF14171C, activeQuiet = 0xFF5B6470, action = 0xFFD4380D, onAction = 0xFFFFFFFF)

private val NIGHT = Tokens(
    background = 0xFF0D0F12, card = 0xFF171A1F, text = 0xFFF2F4F7, quietText = 0xFFA3ABB8,
    main = 0xFFFFB020, onMain = 0xFF14110A, switchOn = 0xFFFFB020, danger = 0xFFFF8A80,
    group1 = 0xFF5CC8FF, group2 = 0xFFB8A6FF, group3 = 0xFFFFB020,
    phases = listOf(0xFF5CC8FF, 0xFFFFB020, 0xFFB8A6FF, 0xFF2A2F37), onPhases = listOf(0xFF0D0F12, 0xFF14110A, 0xFF0D0F12, 0xFFF2F4F7),
    activeBackground = 0xFFFFB020, activeText = 0xFF14110A, activeQuiet = 0xFF4A3606, action = 0xFF14110A, onAction = 0xFFFFB020)

private val DECO = Tokens(
    background = 0xFF0C2B27, card = 0xFF133A34, text = 0xFFF8F1DF, quietText = 0xFFB4C9C1,
    main = 0xFFE2B95B, onMain = 0xFF071D1A, switchOn = 0xFFE2B95B, danger = 0xFFFFA896,
    group1 = 0xFFE2B95B, group2 = 0xFFE2B95B, group3 = 0xFFE2B95B,
    phases = listOf(0xFFE2B95B, 0xFFF8F1DF, 0xFF8FB8AC, 0xFF24504A), onPhases = listOf(0xFF071D1A, 0xFF071D1A, 0xFF071D1A, 0xFFF8F1DF),
    activeBackground = 0xFFE2B95B, activeText = 0xFF071D1A, activeQuiet = 0xFF071D1A, action = 0xFFE2B95B, onAction = 0xFF071D1A)

fun tokensFor(design: Design): Tokens = when (design) {
    Design.SIGNAL -> SIGNAL
    Design.NIGHT -> NIGHT
    Design.DECO -> DECO
}

/** WCAG contrast ratio, 1 to 21. */
fun contrast(a: Long, b: Long): Double {
    val (light, dark) = listOf(luminance(a), luminance(b)).sortedDescending()
    return (light + 0.05) / (dark + 0.05)
}

/** Whether dark symbols in the system bars can be read on it. */
fun isLight(color: Long): Boolean = luminance(color) > 0.3

private fun luminance(color: Long): Double {
    fun channel(shift: Int): Double {
        val c = (color shr shift and 0xFF) / 255.0
        return if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }
    return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
}
