package com.minimal.launcher.ui

import androidx.compose.ui.res.stringResource
import com.minimal.launcher.R
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import androidx.compose.ui.zIndex
import com.minimal.launcher.Launcher
import com.minimal.launcher.apps.AppEntry
import com.minimal.launcher.apps.AppKey
import com.minimal.launcher.gestures.SystemActions
import com.minimal.launcher.settings.Settings
import com.minimal.launcher.settings.moveTo
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private const val COLUMNS = 8
private val CellShape = RoundedCornerShape(12.dp)

/** A lifted icon. Tiles never move during a drag, so the finger's offset from [start] is all we need. */
private class DragState(val key: AppKey, val from: Int, val start: Offset) {
    var delta by mutableStateOf(Offset.Zero)
    var moved by mutableStateOf(false)
}

@Composable
fun HomePage(app: Launcher, apps: List<AppEntry>, settings: Settings) {
    val home = settings.homeApps
    val launch by rememberUpdatedState(LocalLaunch.current)
    var askAccessibility by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val byKey = remember(apps) { apps.associateBy { it.key } }
    // Result of a drop, shown until DataStore echoes it back; avoids the icon snapping back for a frame.
    var optimistic by remember { mutableStateOf<Map<Int, AppKey>?>(null) }
    LaunchedEffect(home) { optimistic = null }
    val grid = optimistic ?: home
    val gridNow by rememberUpdatedState(grid)
    val tiles = grid.mapNotNull { (cell, key) -> byKey[key]?.let { cell to it } }

    var drag by remember { mutableStateOf<DragState?>(null) }
    var menuFor by remember { mutableStateOf<AppKey?>(null) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val slop = LocalViewConfiguration.current.touchSlop
    val iconRotation by rememberIconRotation()

    if (askAccessibility) AccessibilityDialog(onDismiss = { askAccessibility = false })

    val gestures = Modifier
        .pointerInput(Unit) {
            detectTapGestures(onDoubleTap = { if (!SystemActions.lockScreen()) askAccessibility = true })
        }
        .pointerInput(Unit) { detectSwipeDown { SystemActions.expandNotifications(context) } }

    if (home.isEmpty()) {
        Box(Modifier.fillMaxSize().then(gestures).padding(32.dp), contentAlignment = Alignment.Center) {
            Text(
                stringResource(R.string.home_empty_hint),
                color = Dim,
                textAlign = TextAlign.Center,
            )
        }
        return
    }

    BoxWithConstraints(Modifier.fillMaxSize().then(gestures).padding(horizontal = 8.dp, vertical = 16.dp)) {
        val cellW = maxWidth / COLUMNS
        val cellH = cellW + 16.dp
        val iconSize = cellW - 8.dp
        val cellWpx = with(LocalDensity.current) { cellW.toPx() }
        val cellHpx = with(LocalDensity.current) { cellH.toPx() }
        val iconPx = with(LocalDensity.current) { iconSize.toPx() }
        val fitRows = (maxHeight / cellH).toInt().coerceAtLeast(1)
        val rows = maxOf(fitRows, (grid.keys.maxOrNull() ?: 0) / COLUMNS + 1)

        fun origin(cell: Int) = Offset(cell % COLUMNS * cellWpx, cell / COLUMNS * cellHpx)
        fun cellAt(p: Offset): Int {
            val col = (p.x / cellWpx).toInt().coerceIn(0, COLUMNS - 1)
            val row = (p.y / cellHpx).toInt().coerceIn(0, rows - 1)
            return row * COLUMNS + col
        }
        // Target = the cell under the lifted icon's centre.
        fun targetOf(d: DragState) = cellAt(origin(d.from) + Offset(cellWpx / 2, iconPx / 2) + d.delta)

        val target = drag?.takeIf { it.moved }?.let(::targetOf)

        // Scrolls only when the layout is taller than the screen, so a downward swipe stays free for notifications.
        Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState(), enabled = drag == null && rows > fitRows)) {
            Box(Modifier.fillMaxWidth().height(cellH * rows)) {
                // Placeholders: while dragging, every free cell is outlined and the drop target stands out.
                if (drag != null) {
                    for (cell in 0 until rows * COLUMNS) {
                        val occupied = cell in grid && cell != drag?.from
                        if (occupied && cell != target) continue
                        Box(
                            Modifier
                                .offset { origin(cell).round() }
                                .padding(horizontal = 4.dp)
                                .size(iconSize)
                                .border(1.dp, if (cell == target) Color.White else Line, CellShape),
                        )
                    }
                }

                tiles.forEach { (cell, entry) ->
                    key(entry.key.stableId) {
                        val lifted = drag?.key == entry.key
                        Box(
                            Modifier
                                .offset { origin(cell).round() }
                                .size(cellW, cellH)
                                .zIndex(if (lifted) 1f else 0f)
                                .pointerInput(entry.key, cell, cellWpx, cellHpx, rows) {
                                    tileGestures(
                                        onTap = { launch(entry) },
                                        onLift = { start ->
                                            drag = DragState(entry.key, cell, start)
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        },
                                        onMove = { pos ->
                                            drag?.let { d ->
                                                d.delta = pos - d.start
                                                if (!d.moved && d.delta.getDistance() > slop) d.moved = true
                                            }
                                        },
                                        onRelease = {
                                            val d = drag
                                            drag = null
                                            when {
                                                d == null -> Unit
                                                !d.moved -> menuFor = d.key
                                                else -> {
                                                    val to = targetOf(d)
                                                    if (to != d.from) {
                                                        optimistic = gridNow.moveTo(d.key, to)
                                                        scope.launch { app.settings.moveOnHome(d.key, to) }
                                                    }
                                                }
                                            }
                                        },
                                        onCancel = { drag = null },
                                    )
                                },
                        ) {
                            AppIcon(
                                entry.key,
                                app.apps,
                                Modifier
                                    .align(Alignment.TopCenter)
                                    .size(iconSize)
                                    .graphicsLayer {
                                        rotationZ = iconRotation
                                        val d = drag?.takeIf { it.key == entry.key } ?: return@graphicsLayer
                                        translationX = d.delta.x
                                        translationY = d.delta.y
                                        scaleX = 1.25f
                                        scaleY = 1.25f
                                    },
                            )
                            TileMenu(
                                app,
                                entry,
                                brake = settings.brakes[entry.packageName],
                                expanded = menuFor == entry.key,
                                onDismiss = { menuFor = null },
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Tap → [onTap]. Moving past touch slop before the long-press timeout → nothing (scroll/pager take it).
 * Long press → [onLift], then every move is consumed here — tiles are the deepest node, so the
 * scroll and the pager never see it — and [onRelease] on finger up.
 */
private suspend fun PointerInputScope.tileGestures(
    onTap: () -> Unit,
    onLift: (Offset) -> Unit,
    onMove: (Offset) -> Unit,
    onRelease: () -> Unit,
    onCancel: () -> Unit,
) = awaitEachGesture {
    val down = awaitFirstDown()
    var tapped: Boolean? = null // true = tap, false = abandoned, null = long press
    withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
        while (tapped == null) {
            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
            tapped = when {
                change == null -> false
                !change.pressed -> true.also { change.consume() }
                change.isConsumed -> false
                (change.position - down.position).getDistance() > viewConfiguration.touchSlop -> false
                else -> null
            }
        }
    }
    when (tapped) {
        true -> onTap()
        false -> Unit
        null -> {
            onLift(down.position)
            try {
                while (true) {
                    val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                    change.consume()
                    if (!change.pressed) break
                    onMove(change.position)
                }
                onRelease()
            } catch (e: CancellationException) {
                onCancel()
                throw e
            }
        }
    }
}

@Composable
private fun TileMenu(app: Launcher, entry: AppEntry, brake: Int?, expanded: Boolean, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        Text(entry.label, color = Dim, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        DropdownMenuItem(text = { Text(stringResource(R.string.remove_from_home)) }, onClick = {
            scope.launch { app.settings.removeFromHome(entry.key) }; onDismiss()
        })
        BrakeMenuItems(app, entry, brake, onDismiss)
        DropdownMenuItem(text = { Text(stringResource(R.string.app_info)) }, onClick = {
            app.apps.openAppInfo(entry.key); onDismiss()
        })
    }
}

/** A mostly-vertical downward swipe; watches without consuming, so taps and long-presses still work. */
private suspend fun PointerInputScope.detectSwipeDown(onSwipe: () -> Unit) {
    val threshold = 72.dp.toPx()
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        var fired = false
        while (true) {
            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed || change.isConsumed) break
            val d = change.position - down.position
            if (!fired && d.y > threshold && d.y > 2 * kotlin.math.abs(d.x)) {
                fired = true
                onSwipe()
            }
        }
    }
}
