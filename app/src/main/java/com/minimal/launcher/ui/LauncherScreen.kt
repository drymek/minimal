package com.minimal.launcher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.minimal.launcher.apps.AppEntry
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.minimal.launcher.Launcher
import com.minimal.launcher.settings.brakeApplies
import com.minimal.launcher.usage.startOfDay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

private const val HOME = 0
private const val DRAWER = 1
private const val MUSIC = 2
private const val USAGE = 3

@Composable
fun LauncherScreen(app: Launcher, homePresses: Flow<Unit>) {
    val apps by app.apps.apps.collectAsStateWithLifecycle()
    val settings by app.settings.settings.collectAsStateWithLifecycle(initialValue = null)
    val pager = rememberPagerState { 4 }
    val scope = rememberCoroutineScope()

    var braking by remember { mutableStateOf<AppEntry?>(null) }
    LaunchedEffect(Unit) {
        homePresses.collect {
            braking = null
            pager.animateScrollToPage(HOME)
        }
    }
    BackHandler(enabled = pager.currentPage != HOME) { scope.launch { pager.animateScrollToPage(HOME) } }

    val s = settings ?: return
    val launch: (AppEntry) -> Unit = { entry ->
        val allowance = s.brakes[entry.packageName]
        when {
            allowance == null -> app.apps.launch(entry.key)
            allowance == 0 -> braking = entry
            else -> scope.launch {
                val today = if (app.usage.hasAccess()) {
                    app.usage.load(startOfDay(0), System.currentTimeMillis())[entry.packageName]?.foregroundMs ?: 0L
                } else null
                if (brakeApplies(allowance, today)) braking = entry else app.apps.launch(entry.key)
            }
        }
    }

    CompositionLocalProvider(LocalLaunch provides launch) {
        Box(Modifier.fillMaxSize().background(Color.Black).systemBarsPadding()) {
            HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
                when (page) {
                    HOME -> HomePage(app, apps, s)
                    DRAWER -> DrawerPage(app, apps, s, isCurrent = pager.settledPage == DRAWER)
                    MUSIC -> MusicPage(app, apps, s.musicApps)
                    USAGE -> UsagePage(app, apps)
                }
            }
            braking?.let { entry ->
                BrakeScreen(
                    app,
                    entry,
                    onOpen = { app.apps.launch(entry.key); braking = null },
                    onDismiss = { braking = null },
                )
            }
        }
    }
}
