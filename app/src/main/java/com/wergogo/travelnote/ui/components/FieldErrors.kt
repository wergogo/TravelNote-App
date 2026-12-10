package com.wergogo.travelnote.ui.components

import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember

/**
 * Scrolls a form to the first field, in [order], that has a message in [errors], each time the
 * messages change, so a problem a screen away isn't missed. Each field takes
 * `Modifier.bringIntoViewRequester(requesters.getValue(field))` from the map this returns.
 */
@Composable
fun <F> rememberErrorScroll(order: List<F>, errors: Map<F, String>): Map<F, BringIntoViewRequester> {
    val requesters = remember(order) { order.associateWith { BringIntoViewRequester() } }
    LaunchedEffect(errors) {
        order.firstOrNull { it in errors }?.let { requesters.getValue(it).bringIntoView() }
    }
    return requesters
}

/** A text field's message under it (red with `isError`), or none. */
fun supportingError(message: String?): (@Composable () -> Unit)? = message?.let { { Text(it) } }
