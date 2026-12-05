package com.minimal.launcher.ui

import android.content.ActivityNotFoundException
import androidx.compose.foundation.background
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.minimal.launcher.Launcher
import com.minimal.launcher.apps.AppEntry
import com.minimal.launcher.usage.Usage
import com.minimal.launcher.usage.formatDuration
import com.minimal.launcher.usage.startOfDay

private enum class Period(val label: String, val days: Long) { Today("Dziś", 0), Week("7 dni", 6) }

private val MIN_SHOWN_MS = 60_000L

@Composable
fun UsagePage(app: Launcher, apps: List<AppEntry>) {
    val repo = app.usage
    var period by rememberSaveable { mutableStateOf(Period.Today) }
    var access by remember { mutableStateOf(repo.hasAccess()) }
    var refresh by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        access = repo.hasAccess()
        refresh++
    }
    val usage by produceState<Map<String, Usage>?>(null, period, access, refresh) {
        if (!access) return@produceState
        value = repo.load(startOfDay(period.days), System.currentTimeMillis())
    }
    // Usage events cover the personal profile; match them to its launcher entries for label and icon.
    val byPackage = remember(apps) { apps.filter { !it.isWorkProfile }.associateBy { it.packageName } }
    val rows = usage.orEmpty()
        .mapNotNull { (pkg, u) -> byPackage[pkg]?.let { it to u } }
        .filter { (_, u) -> u.foregroundMs >= MIN_SHOWN_MS || u.serviceMs >= MIN_SHOWN_MS }
        .sortedWith(compareByDescending<Pair<AppEntry, Usage>> { it.second.foregroundMs }.thenByDescending { it.second.serviceMs })
    val maxMs = rows.maxOfOrNull { it.second.foregroundMs }?.coerceAtLeast(1) ?: 1

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
        item {
            Text("Użycie", fontSize = 28.sp, color = Color.White)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Period.entries.forEach { p ->
                    TextButton(onClick = { period = p }) {
                        Text(p.label, color = if (p == period) Color.White else Dim, fontWeight = if (p == period) FontWeight.Bold else null)
                    }
                }
            }
        }
        if (!access) {
            item { AccessCard(app) }
            return@LazyColumn
        }
        item {
            val total = rows.sumOf { it.second.foregroundMs }
            Text("Czas na ekranie: ${formatDuration(total)}", color = Color.White, fontSize = 18.sp, modifier = Modifier.padding(vertical = 8.dp))
            Text("„W tle” = czas działania usługi pierwszoplanowej (np. odtwarzanie, nawigacja).", color = Dim, fontSize = 12.sp)
            Spacer(Modifier.height(12.dp))
        }
        if (usage != null && rows.isEmpty()) item { Text("Brak danych za ten okres.", color = Dim) }
        items(rows, key = { it.first.packageName }) { (entry, u) ->
            UsageRow(app, entry, u, fraction = u.foregroundMs.toFloat() / maxMs)
        }
    }
}

@Composable
private fun UsageRow(app: Launcher, entry: AppEntry, usage: Usage, fraction: Float) {
    val launch = LocalLaunch.current
    Row(
        Modifier.fillMaxWidth().clickable { launch(entry) }.padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(entry.key, app.apps, Modifier.size(36.dp))
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(entry.label, color = Color.White, maxLines = 1, modifier = Modifier.weight(1f))
                Text(formatDuration(usage.foregroundMs), color = Color.White, fontWeight = FontWeight.Medium)
            }
            Spacer(Modifier.height(6.dp))
            Box(Modifier.fillMaxWidth().height(3.dp).background(Line)) {
                Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(3.dp).background(Color.White))
            }
            if (usage.serviceMs >= MIN_SHOWN_MS) {
                Spacer(Modifier.height(4.dp))
                Text("w tle ${formatDuration(usage.serviceMs)}", color = Dim, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun AccessCard(app: Launcher) {
    val context = LocalContext.current
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 16.dp)
            .border(1.dp, Line, RoundedCornerShape(16.dp))
            .padding(16.dp),
    ) {
        Text("Zestawienie wymaga dostępu do danych o użyciu.", color = Color.White)
        Spacer(Modifier.height(4.dp))
        Text("Włącz „Minimal” na liście, potem wróć tutaj.", color = Dim, fontSize = 13.sp)
        Spacer(Modifier.height(12.dp))
        OutlinedButton(onClick = {
            app.usage.accessIntents().firstOrNull { intent ->
                try {
                    context.startActivity(intent); true
                } catch (_: ActivityNotFoundException) {
                    false
                }
            }
        }) { Text("Przyznaj dostęp", color = Color.White) }
    }
}
