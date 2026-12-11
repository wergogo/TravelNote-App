package com.wergogo.travelnote.ui.components

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect

/**
 * True when plan times show in 24-hour style ("08:10"), false for "8:10 AM". The app provides
 * the phone's setting; previews without a provider show 12-hour times.
 */
val LocalUse24HourClock = compositionLocalOf { false }

/** Provides the phone's 12- or 24-hour setting, read again each time the app comes to the front. */
@Composable
fun ProvidePhoneClockStyle(content: @Composable () -> Unit) {
    val context = LocalContext.current
    var use24Hour by remember { mutableStateOf(DateFormat.is24HourFormat(context)) }
    LifecycleResumeEffect(context) {
        use24Hour = DateFormat.is24HourFormat(context)
        onPauseOrDispose { }
    }
    CompositionLocalProvider(LocalUse24HourClock provides use24Hour, content = content)
}
