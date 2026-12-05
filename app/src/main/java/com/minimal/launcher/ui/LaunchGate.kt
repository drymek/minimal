package com.minimal.launcher.ui

import androidx.compose.ui.res.stringResource
import com.minimal.launcher.R
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minimal.launcher.Launcher
import com.minimal.launcher.apps.AppEntry
import com.minimal.launcher.usage.formatDuration
import com.minimal.launcher.usage.startOfDay
import kotlinx.coroutines.delay

/** Every app launch from Minimal's UI goes through this, so braked apps can't be opened around the brake. */
val LocalLaunch = staticCompositionLocalOf<(AppEntry) -> Unit> { error("LocalLaunch not provided") }

private const val BRAKE_SECONDS = 5

@Composable
fun BrakeScreen(app: Launcher, entry: AppEntry, onOpen: () -> Unit, onDismiss: () -> Unit) {
    BackHandler(onBack = onDismiss)
    var left by remember(entry) { mutableIntStateOf(BRAKE_SECONDS) }
    LaunchedEffect(entry) {
        while (left > 0) {
            delay(1000)
            left--
        }
    }
    val today by produceState<Long?>(null, entry) {
        if (app.usage.hasAccess()) {
            value = app.usage.load(startOfDay(0), System.currentTimeMillis())[entry.packageName]?.foregroundMs ?: 0L
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) { detectTapGestures { } }, // swallow touches meant for the launcher underneath
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(32.dp),
        ) {
            AppIcon(entry.key, app.apps, Modifier.size(72.dp))
            Spacer(Modifier.height(16.dp))
            Text(entry.label, color = Color.White, fontSize = 24.sp)
            Spacer(Modifier.height(8.dp))
            today?.let { Text(stringResource(R.string.brake_today, formatDuration(it)), color = Dim, fontSize = 16.sp) }
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.brake_question), color = Dim, fontSize = 16.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(32.dp))
            OutlinedButton(
                onClick = onOpen,
                enabled = left == 0,
                border = BorderStroke(1.dp, if (left == 0) Color.White else Line),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White, disabledContentColor = Dim),
            ) { Text(if (left > 0) stringResource(R.string.open_countdown, left) else stringResource(R.string.open)) }
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.not_now), color = Color.White) }
        }
    }
}
