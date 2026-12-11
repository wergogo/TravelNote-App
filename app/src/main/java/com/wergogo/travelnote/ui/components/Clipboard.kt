package com.wergogo.travelnote.ui.components

import android.content.ClipData
import android.os.Build
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.toClipEntry
import kotlinx.coroutines.launch

/**
 * Returns a function that copies a trip's join code to the clipboard. Android 13 and later
 * confirm a copy themselves; on older versions a short toast says it worked.
 */
@Composable
fun rememberJoinCodeCopier(): (String) -> Unit {
    val clipboard = LocalClipboard.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    return remember<(String) -> Unit>(clipboard, context, scope) {
        { code ->
            scope.launch {
                clipboard.setClipEntry(ClipData.newPlainText("Join code", code).toClipEntry())
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                    Toast.makeText(context, "Join code copied", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}
