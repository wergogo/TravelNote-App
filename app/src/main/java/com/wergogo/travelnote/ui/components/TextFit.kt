package com.wergogo.travelnote.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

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

/** How wide all of [samples] are together, each on one line in [style], at the phone's font size. */
@Composable
fun totalTextWidth(samples: List<String>, style: TextStyle): Dp {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    return remember(samples, style, density) {
        val total = samples.sumOf { sample ->
            measurer.measure(sample, style, softWrap = false, maxLines = 1).size.width
        }
        with(density) { total.toDp() }
    }
}

/**
 * Two fields side by side when each gets at least [fieldWidth], else one above the other, so a
 * small phone or a large font never squeezes their text. Callers size [fieldWidth] from what the
 * fields show ([widestTextWidth] plus their padding and icons).
 */
@Composable
fun FieldPair(
    fieldWidth: Dp,
    first: @Composable (Modifier) -> Unit,
    second: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val spacing = 12.dp
        if ((maxWidth - spacing) / 2 >= fieldWidth) {
            Row(horizontalArrangement = Arrangement.spacedBy(spacing)) {
                first(Modifier.weight(1f))
                second(Modifier.weight(1f))
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
                first(Modifier.fillMaxWidth())
                second(Modifier.fillMaxWidth())
            }
        }
    }
}

/** The room an outlined field with a trailing icon needs around its text: padding and the icon. */
val FieldChrome: Dp = 16.dp + 48.dp + 8.dp
