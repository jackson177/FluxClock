package com.flux.clock.alarm

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import com.flux.clock.data.Repo
import com.flux.clock.data.daysText
import com.flux.clock.ui.Challenge
import com.flux.clock.ui.RingScreen
import com.flux.clock.ui.theme.FluxTheme

/** Full-screen ringing UI. Shows over the lock screen (see manifest). */
class RingActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )

        val night = Repo.darkRoom && java.time.LocalTime.now().hour !in 6..20
        if (night) window.attributes = window.attributes.apply { screenBrightness = 0.09f }
        setContent {
            val intent = Repo.active
            if (intent == null) {
                LaunchedEffect(Unit) { finish() }
                return@setContent
            }
            key(intent) {
                val id = intent.getIntExtra(AlarmScheduler.EXTRA_ID, 0)
                val label = intent.getStringExtra(AlarmScheduler.EXTRA_LABEL) ?: "Alarm"
                val kind = intent.getIntExtra(AlarmScheduler.EXTRA_KIND, AlarmScheduler.KIND_ALARM)
                val sub =
                    when (kind) {
                        AlarmScheduler.KIND_TIMER -> "Timer"
                        AlarmScheduler.KIND_SNOOZE -> "Snoozed"
                        AlarmScheduler.KIND_TEST -> "Test"
                        AlarmScheduler.KIND_CHECK -> "Wake-up check"
                        else ->
                            Repo.alarms.firstOrNull { it.id == id }?.let { daysText(it.days) }
                                ?: "Alarm"
                    }

                fun send(action: String, minutes: Int = 0) {
                    startService(
                        Intent(this, AlarmService::class.java)
                            .setAction(action)
                            .putExtra(AlarmScheduler.EXTRA_ID, id)
                            .putExtra(AlarmScheduler.EXTRA_LABEL, label)
                            .putExtra("solved", true)
                            .putExtra(AlarmScheduler.EXTRA_MIN, minutes)
                    )
                }

                FluxTheme(forceDark = night) {
                    val a = Repo.alarms.find { it.id == id }
                    var solving by remember { mutableStateOf(false) }
                    BackHandler {}
                    if (solving && a != null) Challenge(a) { send(AlarmService.ACTION_DISMISS) }
                    RingScreen(
                        label = label,
                        sub = sub,
                        defaultSnooze = a?.snooze?.takeIf { it > 0 } ?: Repo.snoozeMin,
                        onSnooze = { send(AlarmService.ACTION_SNOOZE, it) },
                        onDismiss = {
                            if (a != null && a.challenge != "None") solving = true
                            else send(AlarmService.ACTION_DISMISS)
                        },
                    )
                }
            }
        }
    }
}
