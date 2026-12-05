package com.minimal.launcher.ui

import androidx.compose.ui.res.stringResource
import com.minimal.launcher.R
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minimal.launcher.Launcher
import com.minimal.launcher.apps.AppEntry
import com.minimal.launcher.apps.AppKey
import com.minimal.launcher.apps.DrawerRow
import com.minimal.launcher.apps.drawerModel
import com.minimal.launcher.settings.Settings
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.material3.TextButton
import kotlinx.coroutines.launch

@Composable
fun DrawerPage(app: Launcher, apps: List<AppEntry>, settings: Settings, isCurrent: Boolean) {
    val home = settings.homeApps
    val launch = LocalLaunch.current
    var query by rememberSaveable { mutableStateOf("") }
    var showHidden by rememberSaveable { mutableStateOf(false) }
    val hidden = settings.hiddenApps
    // Hidden apps leave the list and search; the "Ukryte" view lists only them.
    val listed = remember(apps, hidden, showHidden) { apps.filter { (it.key in hidden) == showHidden } }
    val model = remember(listed, query) { drawerModel(listed, query) }
    val hiddenCount = apps.count { it.key in hidden }
    val listState = rememberLazyListState()
    var activeLetter by remember { mutableStateOf<Char?>(null) }
    val haptic = LocalHapticFeedback.current
    val homeSet = remember(home) { home.values.toSet() }

    // The pager keeps this page composed next to home; without this the window's initial focus lands
    // in the search field and the keyboard pops up over the home screen.
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(isCurrent) {
        if (!isCurrent) {
            focusManager.clearFocus()
            keyboard?.hide()
            query = ""
            showHidden = false
        }
    }

    LaunchedEffect(query) { listState.scrollToItem(0) }
    LaunchedEffect(activeLetter) {
        val letter = activeLetter ?: return@LaunchedEffect
        model.letterIndex[letter]?.let { listState.scrollToItem(it) }
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        SearchField(
            focusable = isCurrent,
            query = query,
            onQueryChange = { query = it },
            onGo = { model.rows.firstNotNullOfOrNull { (it as? DrawerRow.App)?.entry }?.let(launch) },
        )
        Box(Modifier.weight(1f)) {
            LazyColumn(state = listState, contentPadding = PaddingValues(start = 16.dp, end = 40.dp, bottom = 16.dp)) {
                items(model.rows, key = { row ->
                    when (row) {
                        is DrawerRow.Header -> "h${row.letter}"
                        is DrawerRow.App -> row.entry.key.stableId
                    }
                }) { row ->
                    when (row) {
                        is DrawerRow.Header -> Text(
                            row.letter.toString(),
                            color = Dim,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
                        )
                        is DrawerRow.App -> AppRow(
                            app,
                            row.entry,
                            onHome = row.entry.key in homeSet,
                            hidden = row.entry.key in hidden,
                            braked = row.entry.packageName in settings.brakedApps,
                        )
                    }
                }
                if (query.isBlank() && (hiddenCount > 0 || showHidden)) item(key = "hidden-toggle") {
                    TextButton(onClick = { showHidden = !showHidden }, modifier = Modifier.padding(top = 16.dp)) {
                        Text(if (showHidden) stringResource(R.string.back_to_all_apps) else stringResource(R.string.hidden_count, hiddenCount), color = Dim)
                    }
                }
            }
            if (query.isBlank()) {
                AlphabetRail(
                    letters = model.letterIndex.keys.toList(),
                    active = activeLetter,
                    onLetter = { activeLetter = it },
                    modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(32.dp).padding(vertical = 8.dp),
                )
            }
            activeLetter?.let {
                Box(
                    Modifier.align(Alignment.Center).size(88.dp).background(Color.White, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { Text(it.toString(), color = Color.Black, fontSize = 40.sp) }
            }
        }
    }
}

@Composable
private fun SearchField(focusable: Boolean, query: String, onQueryChange: (String) -> Unit, onGo: () -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            textStyle = TextStyle(color = Color.White, fontSize = 20.sp),
            cursorBrush = SolidColor(Color.White),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = { onGo() }),
            modifier = Modifier.fillMaxWidth().focusProperties { canFocus = focusable },
            decorationBox = { inner ->
                Box {
                    if (query.isEmpty()) Text(stringResource(R.string.search), color = Dim, fontSize = 20.sp)
                    inner()
                }
            },
        )
        Spacer(Modifier.height(8.dp))
        HorizontalDivider(color = Line)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppRow(app: Launcher, entry: AppEntry, onHome: Boolean, hidden: Boolean, braked: Boolean) {
    val launch = LocalLaunch.current
    var menu by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Box {
        Row(
            Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = { launch(entry) }, onLongClick = { menu = true })
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIcon(entry.key, app.apps, Modifier.size(36.dp))
            Spacer(Modifier.width(16.dp))
            Text(entry.label, color = Color.White, fontSize = 17.sp)
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(
                text = { Text(if (onHome) stringResource(R.string.remove_from_home) else stringResource(R.string.add_to_home)) },
                onClick = {
                    scope.launch { if (onHome) app.settings.removeFromHome(entry.key) else app.settings.addToHome(entry.key) }
                    menu = false
                },
            )
            DropdownMenuItem(
                text = { Text(if (hidden) stringResource(R.string.show_in_list) else stringResource(R.string.hide)) },
                onClick = {
                    scope.launch { app.settings.setHidden(entry.key, !hidden) }
                    menu = false
                },
            )
            BrakeMenuItem(app, entry, braked, onDone = { menu = false })
            DropdownMenuItem(text = { Text(stringResource(R.string.app_info)) }, onClick = {
                app.apps.openAppInfo(entry.key); menu = false
            })
        }
    }
}
