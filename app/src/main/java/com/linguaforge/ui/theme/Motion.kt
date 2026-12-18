package com.linguaforge.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing

/** Motion tokens: quiet, purposeful. Durations in milliseconds. */
object ForgeMotion {
    const val Micro = 100
    const val Fast = 160
    const val Standard = 240
    const val Emphasized = 360
    const val Screen = 320
    const val ProgressFill = 500
    const val Achievement = 450

    val FastOutSlowIn: Easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
    val EmphasizedEasing: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
}
