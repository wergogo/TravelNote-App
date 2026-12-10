package com.wergogo.travelnote.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp

/**
 * How wide the widest of [samples] is on one line in [style], at the phone's font size. Columns
 * of times and dates use it, so they grow with large text instead of wrapping or cutting it.
 */
@Composable
fun widestTextWidth(samples: List<String>, style: TextStyle): Dp {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    return remember(samples, style, density) {
        val widest = samples.maxOfOrNull { sample ->
            measurer.measure(sample, style, softWrap = false, maxLines = 1).size.width
        } ?: 0
        with(density) { widest.toDp() }
    }
}
