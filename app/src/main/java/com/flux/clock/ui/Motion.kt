package com.flux.clock.ui

import kotlin.math.abs
import kotlin.math.sin

internal fun pillWidth(position: Float) = 64f + 16f * abs(sin(position * Math.PI)).toFloat()

internal fun coversTab(position: Float, index: Int, slot: Float): Boolean {
    val distance = abs(position - index)
    return distance < .5f && distance * slot <= pillWidth(position) / 2
}
