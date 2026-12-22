package com.flux.clock.ui

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.flux.clock.alarm.AlarmScheduler
import com.flux.clock.data.Repo
import com.flux.clock.data.SettingsFile
import com.flux.clock.ui.theme.Muted
import com.flux.clock.ui.theme.Slate
import com.flux.clock.ui.theme.Surf

@Composable
private fun SettingCard(title: String, sub: String, trailing: @Composable () -> Unit) {
    Row(
        Modifier.semantics(mergeDescendants = true) {}
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Surf)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Txt(title, 18)
            Txt(sub, 14, color = Muted)
        }
        trailing()
    }
}

@Composable
fun MenuScreen() {
    val ctx = LocalContext.current
    var guide by remember { mutableStateOf(false) }
    if (guide) Permissions { guide = false }
    var restore by remember { mutableStateOf<Uri?>(null) }
    val save =
        rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument("application/json")
        ) { uri ->
            if (uri != null) SettingsFile.export(ctx, uri)
        }
    val load =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { restore = it }
    restore?.let { uri ->
        AlertDialog(
            onDismissRequest = { restore = null },
            title = { Text("Restore settings?") },
            text = {
                Text(
                    "This replaces your alarms, city list and preferences. Timers keep running. Choose local songs again if you change phones."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        restore = null
                        SettingsFile.restore(ctx, uri)
                    }
                ) {
                    Text("Restore")
                }
            },
            dismissButton = { TextButton(onClick = { restore = null }) { Text("Cancel") } },
        )
    }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        FluxHeader("flux menu", Icons.Rounded.Settings)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Choices("Appearance", listOf("System", "Dark", "Light"), Repo.theme) {
                Repo.theme = it
                Repo.options()
            }
            if (Build.VERSION.SDK_INT >= 31)
                Option("Wallpaper colors", "Use your Material You palette", Repo.dynamic) {
                    Repo.dynamic = it
                }
            Option(
                "Themed top icon",
                "Tint the header app icon to match your theme",
                Repo.themedHeaderIcon,
            ) {
                Repo.themedHeaderIcon = it
            }
            Option("Dark room", "Dim the ringing screen from 9 PM to 6 AM", Repo.darkRoom) {
                Repo.darkRoom = it
            }
            Option("Keep screen on", "While viewing a running timer or stopwatch", Repo.awake) {
                Repo.awake = it
            }
            Option("Next alarm", "Show in the notification shade", Repo.notifyNext) {
                Repo.notifyNext = it
            }
            Option("Bedtime reminder", "Eight hours before the next alarm", Repo.bedtime) {
                Repo.bedtime = it
            }
            SettingCard("24-hour time", "Use 19:30 instead of 7:30 PM") {
                FluxSwitch(Repo.use24h) { Repo.setUse24h(it) }
            }
            SettingCard("Vibrate", "Vibrate while an alarm rings") {
                FluxSwitch(Repo.vibrate) { Repo.setVibrate(it) }
            }
            Column(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Surf)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Txt("Default snooze", 18)
                val opts = listOf(5, 10, 15)
                SegmentedPill(
                    opts.map { "$it min" },
                    opts.indexOf(Repo.snoozeMin).coerceAtLeast(0),
                ) {
                    Repo.setSnooze(opts[it])
                }
            }
            if (
                Build.VERSION.SDK_INT in 31..32 &&
                    ctx.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() ==
                        false
            ) {
                SettingCard("Alarms & reminders", "Allow Flux Clock to ring on time") {
                    FluxButton("Allow", null, true) {
                        ctx.startActivity(
                            Intent(
                                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                Uri.parse("package:" + ctx.packageName),
                            )
                        )
                    }
                }
            }
            if (
                Build.VERSION.SDK_INT >= 34 &&
                    ctx.getSystemService(NotificationManager::class.java)
                        ?.canUseFullScreenIntent() == false
            ) {
                SettingCard(
                    "Full-screen alarms",
                    "Allow Flux Clock to take over the screen when an alarm rings",
                ) {
                    FluxButton("Allow", null, true) {
                        ctx.startActivity(
                            Intent(
                                    Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                                    Uri.parse("package:" + ctx.packageName),
                                )
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            FluxButton(
                "Ring in 5 seconds (test)",
                Icons.Rounded.Alarm,
                true,
                Modifier.fillMaxWidth(),
            ) {
                AlarmScheduler.scheduleAt(
                    ctx,
                    AlarmScheduler.RC_TEST,
                    0,
                    "Test alarm",
                    AlarmScheduler.KIND_TEST,
                    System.currentTimeMillis() + 5_000L,
                )
            }
            FluxButton("Permissions and battery", null, false, Modifier.fillMaxWidth()) {
                guide = true
            }
            FluxButton("Back up settings", null, false, Modifier.fillMaxWidth()) {
                save.launch("FluxClock-settings.json")
            }
            FluxButton("Restore settings", null, false, Modifier.fillMaxWidth()) {
                load.launch(arrayOf("application/json", "text/plain"))
            }
            Txt("Flux Clock 1.4 · Material 3", 13, color = Muted, modifier = Modifier.padding(8.dp))
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun Option(name: String, sub: String, value: Boolean, change: (Boolean) -> Unit) {
    SettingCard(name, sub) {
        FluxSwitch(value) {
            change(it)
            Repo.options()
        }
    }
}

@Composable
fun Permissions(close: () -> Unit) {
    val c = LocalContext.current
    val nm = requireNotNull(c.getSystemService(NotificationManager::class.java))
    val pm = requireNotNull(c.getSystemService(android.os.PowerManager::class.java))
    val am = requireNotNull(c.getSystemService(AlarmManager::class.java))
    var page by remember { mutableIntStateOf(0) }
    var revision by remember { mutableIntStateOf(0) }
    val permission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            revision++
            if (it) {
                AlarmScheduler.rescheduleAll(c)
                page = 1
            }
        }
    val settings =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            revision++
            AlarmScheduler.rescheduleAll(c)
        }
    val titles =
        listOf(
            "Alarm notifications",
            "Full-screen alarms",
            "Alarms & reminders",
            "Battery settings",
        )
    val help =
        listOf(
            "Allow notifications for alarm controls and countdowns.",
            "Allow alarms to open over your lock screen. When unlocked, Android may show a banner.",
            "Allow exact timing for alarms and timers.",
            "Check that Flux Clock can run in the background. If your phone delays alarms, choose Unrestricted under Battery.",
        )
    val ok =
        remember(page, revision) {
            when (page) {
                0 -> nm.areNotificationsEnabled()
                1 -> Build.VERSION.SDK_INT < 34 || nm.canUseFullScreenIntent()
                2 -> Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()
                else -> pm.isIgnoringBatteryOptimizations(c.packageName)
            }
        }
    AlertDialog(
        onDismissRequest = close,
        title = { Text(titles[page]) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Txt("Step ${page+1} of 4", 14, color = Slate)
                Text(help[page])
                if (ok) Txt("Ready", 16, color = Slate)
                else
                    FluxButton("Open settings", null, true) {
                        if (
                            page == 0 &&
                                Build.VERSION.SDK_INT >= 33 &&
                                !Repo.prefs.getBoolean("asked", false)
                        ) {
                            Repo.prefs.edit().putBoolean("asked", true).apply()
                            permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            val uri = Uri.parse("package:" + c.packageName)
                            val details = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri)
                            val i =
                                when (page) {
                                    0 ->
                                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                            .putExtra(Settings.EXTRA_APP_PACKAGE, c.packageName)
                                    1 ->
                                        Intent(
                                            Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                                            uri,
                                        )
                                    2 -> Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, uri)
                                    else -> details
                                }
                            runCatching { settings.launch(i) }
                                .onFailure { settings.launch(details) }
                        }
                    }
            }
        },
        confirmButton = {
            TextButton(onClick = { if (page < 3) page++ else close() }) {
                Text(if (page == 3) "Done" else "Next")
            }
        },
        dismissButton = { TextButton(onClick = close) { Text("Later") } },
    )
}
