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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.minimal.launcher.Launcher
import com.minimal.launcher.apps.AppEntry
import kotlinx.coroutines.launch

@Composable
fun BrakeMenuItem(app: Launcher, entry: AppEntry, braked: Boolean, onDone: () -> Unit) {
    val scope = rememberCoroutineScope()
    DropdownMenuItem(
        text = { Text(if (braked) stringResource(R.string.brake_off) else stringResource(R.string.brake_on)) },
        onClick = {
            scope.launch { app.settings.setBrake(entry.packageName, !braked) }
            onDone()
        },
    )
}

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
