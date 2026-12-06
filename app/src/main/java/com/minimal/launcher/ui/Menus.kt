package com.minimal.launcher.ui

import androidx.compose.ui.res.stringResource
import com.minimal.launcher.R
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.minimal.launcher.settings.BrakeAllowances
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.minimal.launcher.Launcher
import com.minimal.launcher.apps.AppEntry
import kotlinx.coroutines.launch

/** "Brake…" in an app's menu; tapping it unfolds the allowance choices in place. [brake] = current allowance, null = off. */
@Composable
fun BrakeMenuItems(app: Launcher, entry: AppEntry, brake: Int?, onDone: () -> Unit) {
    val scope = rememberCoroutineScope()
    var choosing by remember { mutableStateOf(false) }
    fun set(allowance: Int?) {
        scope.launch { app.settings.setBrake(entry.packageName, allowance) }
        onDone()
    }
    DropdownMenuItem(
        text = {
            Text(
                if (brake == null) stringResource(R.string.brake_on)
                else stringResource(R.string.brake_current, brakeLabel(brake)),
            )
        },
        onClick = { choosing = !choosing },
    )
    if (!choosing) return
    BrakeAllowances.forEach { minutes ->
        DropdownMenuItem(
            text = { Text(brakeLabel(minutes), color = if (minutes == brake) Color.White else Dim) },
            leadingIcon = { Text(if (minutes == brake) "•" else " ", color = Color.White) },
            onClick = { set(minutes) },
        )
    }
    if (brake != null) {
        DropdownMenuItem(text = { Text(stringResource(R.string.brake_off), color = Dim) }, onClick = { set(null) })
    }
}

@Composable
private fun brakeLabel(minutes: Int): String =
    if (minutes == 0) stringResource(R.string.brake_always) else stringResource(R.string.brake_after, minutes)

/** Shown when double-tap-to-lock is used but the accessibility service is off. */
@Composable
fun AccessibilityDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF111111),
        title = { Text(stringResource(R.string.lock_dialog_title), color = Color.White) },
        text = {
            Text(
                stringResource(R.string.lock_dialog_text),
                color = Dim,
            )
        },
        confirmButton = {
            TextButton(onClick = {
                context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                onDismiss()
            }) { Text(stringResource(R.string.open_settings), color = Color.White) }
        },
        dismissButton = {
            TextButton(onClick = {
                context.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
                )
                onDismiss()
            }) { Text(stringResource(R.string.app_info), color = Dim) }
        },
    )
}
