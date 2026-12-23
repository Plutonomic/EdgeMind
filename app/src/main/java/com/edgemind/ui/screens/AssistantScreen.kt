package com.edgemind.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.edgemind.AppGraph
import com.edgemind.BuildConfig
import com.edgemind.assist.*
import com.edgemind.ui.components.*
import com.edgemind.ui.theme.EM
import kotlinx.coroutines.delay
import java.text.DateFormat
import java.util.Date

@Composable
fun AssistantScreen() {
    val ctx = LocalContext.current
    val c = EM.colors
    val store = remember { AppGraph.store(ctx) }
    var tick by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) { tick++; onPauseOrDispose { } }
    LaunchedEffect(Unit) { while (true) { delay(2000); tick++ } }

    val listenerOn = remember(tick) { NotificationManagerCompat.getEnabledListenerPackages(ctx).contains(ctx.packageName) }
    val canPost = remember(tick) { granted(ctx, Manifest.permission.POST_NOTIFICATIONS) }
    val calendarOn = remember(tick) { CalendarSource.hasPermission(ctx) }
    val perms = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { tick++ }

    var alerts by remember { mutableStateOf(store.alertsEnabled) }
    var keywords by remember { mutableStateOf(store.alertKeywords.joinToString(", ")) }
    var hour by remember { mutableIntStateOf(store.digestHour) }
    var cloud by remember { mutableStateOf(store.digestAllowCloud) }
    var summarising by remember { mutableStateOf(false) }
    val lastDigest = remember(tick) { store.lastDigest }
    val lastTime = remember(tick) { store.lastDigestTime }
    var startedAt by remember { mutableStateOf(0L) }
    if (summarising && lastTime > startedAt) summarising = false
    val flagged = remember(tick) {
        NotifStore.get(ctx).since(System.currentTimeMillis() - 86_400_000).filter { it.importance == Importance.HIGH }.distinctBy { it.app to it.title }.take(12)
    }

    LargeTitleScaffold("Assistant", subtitle = "Alerts and your daily summary") {
        // Summary hero
        EMHeroCard(c.gold) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("DAILY SUMMARY", style = EM.type.sectionHeader, color = c.gold, modifier = Modifier.weight(1f))
                if (lastDigest != null) Text(DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(lastTime)) + " · " + relativeTime(lastTime),
                    style = EM.type.caption, color = c.label2)
            }
            Spacer(Modifier.height(10.dp))
            when {
                summarising -> ThinkingLines()
                lastDigest != null -> {
                    // Long summaries collapse so "Summarise now" stays in reach.
                    var expanded by remember(lastDigest) { mutableStateOf(false) }
                    var overflows by remember(lastDigest) { mutableStateOf(false) }
                    Column(Modifier.animateContentSize()) {
                        Text(lastDigest, style = EM.type.callout, color = c.label,
                            maxLines = if (expanded) Int.MAX_VALUE else 8,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            onTextLayout = { if (!expanded) overflows = it.hasVisualOverflow })
                        if (overflows || expanded) Text(if (expanded) "Show less" else "Show more", style = EM.type.subhead,
                            color = c.gold, modifier = Modifier.padding(top = 6.dp).tappable { expanded = !expanded })
                    }
                }
                else -> Text(if (hour >= 0) "Your first summary arrives at %d:00.".format(hour) else "Summaries are off. Pick a time below.",
                    style = EM.type.callout, color = c.label2)
            }
            Spacer(Modifier.height(16.dp))
            EMButton(if (summarising) "Summarising…" else "Summarise now", {
                summarising = true; startedAt = store.lastDigestTime; DigestWorker.runNow(ctx)
            }, kind = ButtonKind.Secondary, enabled = !summarising, icon = EMIcons.Sparkle)
        }

        val allSet = listenerOn && canPost
        EMSection(header = "Setup", footer = if (allSet) null else "EdgeMind needs these to spot important notifications.") {
            SetupRow("Read notifications", "Spots calls, payments and urgent messages", EMIcons.Bell, c.accent, listenerOn) {
                ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            }
            SetupRow("Show alerts", "Lets EdgeMind notify you", EMIcons.Warning, c.warn, canPost) {
                perms.launch(arrayOf(Manifest.permission.POST_NOTIFICATIONS))
            }
            SetupRow("Calendar", "Optional · adds events to your summary", EMIcons.Check, c.info, calendarOn, last = !BuildConfig.HAS_BUBBLE) {
                perms.launch(arrayOf(Manifest.permission.READ_CALENDAR))
            }
            if (BuildConfig.HAS_BUBBLE) BubbleSetupRow(tick)
        }

        EMSection(header = "Important alerts", footer = "Alerts for missed calls, reminders, payments, security notices and urgent messages. OTP codes are never re-shown.") {
            EMRow("Alert me", icon = EMIcons.Bell, trailing = { EMToggle(alerts, { alerts = it; store.alertsEnabled = it }) })
            Column(Modifier.padding(12.dp)) {
                EMTextField(keywords, { keywords = it; store.alertKeywords = it.split(',') }, "Also alert on: a name, a project…")
            }
        }

        EMSection(header = "Daily summary", footer = if (cloud) "Your notifications are sent to your cloud model to write the summary."
            else "Notification text never leaves the phone; the on-device model writes the summary.") {
            Row(Modifier.padding(12.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(-1 to "Off", 8 to "8:00", 13 to "13:00", 18 to "18:00", 20 to "20:00", 22 to "22:00").forEach { (h, label) ->
                    EMChip(label, hour == h, { hour = h; store.digestHour = h; DigestWorker.schedule(ctx, h) })
                }
            }
            androidx.compose.material3.HorizontalDivider(thickness = 0.5.dp, color = c.separator)
            EMRow("Allow cloud", icon = EMIcons.Lock, iconTint = c.gold, divider = false,
                trailing = { EMToggle(cloud, { cloud = it; store.digestAllowCloud = it }) })
        }

        EMSection(header = "Flagged today") {
            if (flagged.isEmpty()) EmptyState(EMIcons.Bell, c.ok, "All quiet", if (listenerOn) "Important notifications from today will show up here." else "Turn on \u201cRead notifications\u201d above to start.")
            flagged.forEachIndexed { i, n ->
                val (icon, tint) = reasonStyle(n.reason)
                EMRow(
                    n.title.ifBlank { n.app },
                    subtitle = listOf(n.reason.trim('"'), n.text.take(60)).filter { it.isNotBlank() }.joinToString(" · "),
                    icon = icon, iconTint = tint, divider = i < flagged.lastIndex,
                ) { Text(relativeTime(n.time), style = EM.type.caption, color = c.label2) }
            }
        }

        EMButton("Clear stored notifications", { NotifStore.get(ctx).clear(); tick++ }, kind = ButtonKind.Plain,
            modifier = Modifier.align(Alignment.CenterHorizontally))
    }
}

@Composable
private fun reasonStyle(reason: String): Pair<androidx.compose.ui.graphics.vector.ImageVector, Color> {
    val c = EM.colors
    return when (reason) {
        "Missed call" -> EMIcons.Bell to c.accent
        "Money" -> EMIcons.Lock to c.gold
        "Security" -> EMIcons.Lock to c.accent
        "Reminder" -> EMIcons.Check to c.info
        else -> EMIcons.Warning to c.warn
    }
}

@Composable
private fun SetupRow(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color,
                     ok: Boolean, last: Boolean = false, fix: () -> Unit) {
    EMRow(title, subtitle = subtitle, icon = icon, iconTint = tint, divider = !last, onClick = if (ok) null else fix) {
        if (ok) StatusBadge("On", ok = true) else StatusBadge("Set up", ok = false)
    }
}

/** Floating-button access (full flavor), with the prominent disclosure Play requires. */
@Composable
private fun BubbleSetupRow(tick: Int) {
    val ctx = LocalContext.current
    val store = remember { AppGraph.store(ctx) }
    val serviceOn = remember(tick) { accessibilityServiceOn(ctx) }
    var showDisclosure by remember { mutableStateOf(false) }
    var enabled by remember { mutableStateOf(store.bubbleEnabled) }

    EMRow("Floating button", subtitle = "✨ next to any text field", icon = EMIcons.Sparkle, iconTint = EM.colors.accent,
        divider = false, onClick = if (serviceOn) null else ({ showDisclosure = true })) {
        if (serviceOn) EMToggle(enabled, { enabled = it; store.bubbleEnabled = it }) else StatusBadge("Set up", ok = false)
    }
    if (showDisclosure) AlertDialog(
        onDismissRequest = { showDisclosure = false },
        title = { Text("Allow the floating button?", style = EM.type.headline) },
        text = { Text(
            "EdgeMind uses Android's Accessibility service only to:\n\n" +
            "• notice when you're typing in a text field, to show the ✨ button\n" +
            "• read that field's text when you tap the button\n" +
            "• write the new text back when you tap Replace\n\n" +
            "It skips password fields, reads no other screen content, and keeps text on your phone " +
            "unless you chose a cloud model. You can turn it off any time.",
            style = EM.type.subhead,
        ) },
        confirmButton = { TextButton({
            showDisclosure = false
            ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }) { Text("Open Settings") } },
        dismissButton = { TextButton({ showDisclosure = false }) { Text("Not now") } },
    )
}

private fun accessibilityServiceOn(ctx: Context): Boolean {
    val enabled = Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
    return enabled.split(':').any { it.startsWith(ctx.packageName + "/") }
}

private fun granted(ctx: Context, p: String) = ctx.checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED
