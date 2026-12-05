package com.minimal.launcher.ui

import androidx.compose.ui.res.stringResource
import com.minimal.launcher.R
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.zIndex
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.minimal.launcher.Launcher
import com.minimal.launcher.apps.AppEntry
import com.minimal.launcher.media.Action
import com.minimal.launcher.media.MediaAccess
import com.minimal.launcher.media.Playback
import com.minimal.launcher.media.PlayerState
import com.minimal.launcher.media.musicCards
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun MusicPage(app: Launcher, apps: List<AppEntry>, allowed: List<String>) {
    val access by app.media.access.collectAsStateWithLifecycle()
    val players by app.media.players.collectAsStateWithLifecycle()
    var editing by rememberSaveable { mutableStateOf(false) }
    // Media sessions belong to a package; use its personal-profile launcher entry for label/icon.
    val byPackage = remember(apps) { apps.filter { !it.isWorkProfile }.associateBy { it.packageName } }

    if (editing) {
        BackHandler { editing = false }
        MusicAppsPicker(app, byPackage, allowed, players.keys, onDone = { editing = false })
        return
    }

    val cards = musicCards(allowed, players)
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.music_title), fontSize = 28.sp, color = Color.White, modifier = Modifier.weight(1f))
                TextButton(onClick = { editing = true }) { Text(stringResource(R.string.edit), color = Dim) }
            }
        }
        if (access == MediaAccess.Missing) item { AccessCard(app) }
        if (cards.isEmpty()) item {
            Text(stringResource(R.string.music_empty), color = Dim, modifier = Modifier.padding(top = 24.dp))
        }
        items(cards, key = { it.packageName }) { card ->
            PlayerCard(app, card, byPackage[card.packageName])
        }
    }
}

@Composable
private fun AccessCard(app: Launcher) {
    val context = LocalContext.current
    Card {
        Text(stringResource(R.string.music_access_needed), color = Color.White)
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.restricted_settings_hint),
            color = Dim,
            fontSize = 13.sp,
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { context.startActivity(app.media.accessSettingsIntent()) }) {
                Text(stringResource(R.string.grant_access), color = Color.White)
            }
            TextButton(onClick = {
                context.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
                )
            }) { Text(stringResource(R.string.info), color = Dim) }
        }
    }
}

@Composable
private fun PlayerCard(app: Launcher, state: PlayerState, entry: AppEntry?) {
    val open = { app.apps.launchPackage(state.packageName) }
    Card(Modifier.clickable(onClick = open)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            entry?.let { AppIcon(it.key, app.apps, Modifier.size(18.dp)) }
            Spacer(Modifier.width(8.dp))
            Text(entry?.label ?: state.packageName, color = Dim, fontSize = 13.sp)
        }
        Spacer(Modifier.height(12.dp))
        when (state) {
            is PlayerState.Idle -> Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.nothing_playing), color = Dim, modifier = Modifier.weight(1f))
                OutlinedButton(onClick = open) { Text(stringResource(R.string.open), color = Color.White) }
            }
            is PlayerState.Active -> ActivePlayer(state) { action, seekTo -> app.media.send(state.packageName, action, seekTo) }
        }
    }
}

@Composable
private fun ActivePlayer(state: PlayerState.Active, send: (Action, Long) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(64.dp).clip(RoundedCornerShape(8.dp)).border(1.dp, Line, RoundedCornerShape(8.dp))) {
            state.art?.let { GrayImage(it, Modifier.fillMaxSize()) }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(state.title ?: "—", color = Color.White, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            state.artist?.let { Text(it, color = Dim, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
    }
    Progress(state, onSeek = { send(Action.Seek, it) })
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { send(Action.Previous, 0) }, enabled = Action.Previous in state.actions) {
            Icon(Icons.Filled.SkipPrevious, stringResource(R.string.previous), tint = if (Action.Previous in state.actions) Color.White else Line)
        }
        IconButton(onClick = { send(Action.PlayPause, 0) }, modifier = Modifier.size(56.dp)) {
            Icon(
                if (state.playback == Playback.Playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                stringResource(R.string.play_pause),
                tint = Color.White,
                modifier = Modifier.size(40.dp),
            )
        }
        IconButton(onClick = { send(Action.Next, 0) }, enabled = Action.Next in state.actions) {
            Icon(Icons.Filled.SkipNext, stringResource(R.string.next), tint = if (Action.Next in state.actions) Color.White else Line)
        }
    }
}

@Composable
private fun Progress(state: PlayerState.Active, onSeek: (Long) -> Unit) {
    val duration = state.durationMs ?: return
    val position by produceState(state.positionNow() ?: 0L, state) {
        while (state.playback == Playback.Playing) {
            value = state.positionNow() ?: 0L
            delay(500)
        }
        value = state.positionNow() ?: 0L
    }
    var dragging by remember { mutableStateOf<Float?>(null) }
    val fraction = dragging ?: (position.toFloat() / duration).coerceIn(0f, 1f)

    Spacer(Modifier.height(8.dp))
    Slider(
        value = fraction,
        onValueChange = { dragging = it },
        onValueChangeFinished = { dragging?.let { onSeek((it * duration).toLong()) }; dragging = null },
        enabled = Action.Seek in state.actions,
        colors = SliderDefaults.colors(
            thumbColor = Color.White,
            activeTrackColor = Color.White,
            inactiveTrackColor = Line,
            disabledThumbColor = Dim,
            disabledActiveTrackColor = Dim,
            disabledInactiveTrackColor = Line,
        ),
    )
    Row {
        Text(formatTime((fraction * duration).toLong()), color = Dim, fontSize = 12.sp, modifier = Modifier.weight(1f))
        Text(formatTime(duration), color = Dim, fontSize = 12.sp)
    }
}

private fun formatTime(ms: Long): String {
    val s = ms / 1000
    return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%d:%02d".format(s / 60, s % 60)
}

private val PickerRow = 56.dp

@Composable
private fun MusicAppsPicker(
    app: Launcher,
    byPackage: Map<String, AppEntry>,
    allowed: List<String>,
    livePackages: Set<String>,
    onDone: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var showAll by rememberSaveable { mutableStateOf(false) }
    val suggested = remember { app.media.mediaAppPackages() } + livePackages
    val enabled = allowed.mapNotNull(byPackage::get)
    val others = (if (showAll) byPackage.keys else suggested)
        .filter { it !in allowed }
        .mapNotNull(byPackage::get)
        .sortedBy { it.label.lowercase() }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.music_apps_title), fontSize = 24.sp, color = Color.White, modifier = Modifier.weight(1f))
                TextButton(onClick = onDone) { Text(stringResource(R.string.done), color = Color.White) }
            }
            Text(stringResource(R.string.music_apps_hint), color = Dim, fontSize = 13.sp)
            Spacer(Modifier.height(12.dp))
        }
        item {
            ReorderableApps(app, enabled, onOrder = { order -> scope.launch { app.settings.setMusicOrder(order) } })
        }
        if (enabled.isNotEmpty() && others.isNotEmpty()) item { HorizontalDivider(color = Line, modifier = Modifier.padding(vertical = 8.dp)) }
        items(others, key = { it.packageName }) { entry ->
            PickerRow(app, entry, checked = false, handle = null)
        }
        item {
            TextButton(onClick = { showAll = !showAll }, modifier = Modifier.padding(top = 8.dp)) {
                Text(if (showAll) stringResource(R.string.show_suggested) else stringResource(R.string.show_all_apps), color = Dim)
            }
        }
    }
}

/** Enabled apps in display order. Dragging the ≡ handle moves a row; the order is saved on release. */
@Composable
private fun ReorderableApps(app: Launcher, entries: List<AppEntry>, onOrder: (List<String>) -> Unit) {
    // One state object for the composable's lifetime: the drag handlers (keyed by package) keep a reference to it.
    var order by remember { mutableStateOf(entries) }
    var dragging by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(entries) { if (dragging == null) order = entries }
    var offset by remember { mutableFloatStateOf(0f) }
    val rowPx = with(LocalDensity.current) { PickerRow.toPx() }

    fun finish() {
        if (dragging != null) onOrder(order.map { it.packageName })
        dragging = null
        offset = 0f
    }

    Column {
        order.forEach { entry ->
            key(entry.packageName) {
                val pkg = entry.packageName
                val handle = Modifier.pointerInput(pkg) {
                    detectVerticalDragGestures(
                        onDragStart = { dragging = pkg; offset = 0f },
                        onDragEnd = ::finish,
                        onDragCancel = ::finish,
                    ) { change, dy ->
                        change.consume()
                        offset += dy
                        val i = order.indexOfFirst { it.packageName == pkg }
                        // Swap with a neighbour once the row is dragged past half of it; keep it under the finger.
                        if (offset > rowPx / 2 && i < order.lastIndex) {
                            order = order.toMutableList().apply { add(i + 1, removeAt(i)) }
                            offset -= rowPx
                        } else if (offset < -rowPx / 2 && i > 0) {
                            order = order.toMutableList().apply { add(i - 1, removeAt(i)) }
                            offset += rowPx
                        }
                    }
                }
                val lifted = dragging == pkg
                Box(
                    Modifier
                        .zIndex(if (lifted) 1f else 0f)
                        .graphicsLayer { if (lifted) translationY = offset }
                        .background(Color.Black),
                ) {
                    PickerRow(app, entry, checked = true, handle = handle)
                }
            }
        }
    }
}

@Composable
private fun PickerRow(app: Launcher, entry: AppEntry, checked: Boolean, handle: Modifier?) {
    val scope = rememberCoroutineScope()
    Row(
        Modifier
            .fillMaxWidth()
            .height(PickerRow)
            .clickable { scope.launch { app.settings.setMusicApp(entry.packageName, !checked) } },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (handle != null) {
            Icon(Icons.Filled.DragHandle, stringResource(R.string.drag), tint = Dim, modifier = handle.size(40.dp).padding(8.dp))
        } else {
            Spacer(Modifier.width(40.dp))
        }
        AppIcon(entry.key, app.apps, Modifier.size(32.dp))
        Spacer(Modifier.width(16.dp))
        Text(entry.label, color = Color.White, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = { scope.launch { app.settings.setMusicApp(entry.packageName, it) } },
            colors = monoSwitch(),
        )
    }
}

@Composable
private fun monoSwitch() = SwitchDefaults.colors(
    checkedThumbColor = Color.Black,
    checkedTrackColor = Color.White,
    uncheckedThumbColor = Dim,
    uncheckedTrackColor = Color.Black,
    uncheckedBorderColor = Line,
)

@Composable
private fun Card(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, Line, RoundedCornerShape(16.dp))
            .padding(16.dp),
    ) { content() }
}
