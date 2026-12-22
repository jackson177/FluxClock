package com.flux.clock.data

import android.app.*
import android.appwidget.*
import android.content.*
import android.os.Build
import android.service.quicksettings.*
import android.widget.RemoteViews
import com.flux.clock.MainActivity
import com.flux.clock.R
import com.flux.clock.alarm.AlarmScheduler
import java.time.*
import java.time.format.DateTimeFormatter

data class Countdown(
    val id: Int,
    val name: String,
    val total: Long,
    val end: Long,
    val left: Long = 0,
) {
    fun remaining(now: Long = System.currentTimeMillis()) =
        if (end == 0L) left else (end - now).coerceAtLeast(0)
}

object Signals {
    fun next(now: ZonedDateTime = ZonedDateTime.now()) =
        Repo.alarms.filter { it.enabled }.minByOrNull { it.nextTrigger(now) }

    fun title(a: Alarm?): String {
        if (a == null) return "No upcoming alarm"
        return a.nextTrigger()
            .format(DateTimeFormatter.ofPattern(if (Repo.use24h) "EEE HH:mm" else "EEE h:mm a")) +
            "  ·  " +
            a.label
    }

    private fun open(c: Context) =
        PendingIntent.getActivity(
            c,
            0,
            Intent(c, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )

    private fun nm(c: Context) = requireNotNull(c.getSystemService(NotificationManager::class.java))

    private fun note(c: Context, name: String, reminder: Boolean = false): Notification.Builder {
        val id = if (reminder) "bedtime" else "clocks"
        nm(c)
            .createNotificationChannel(
                NotificationChannel(
                    id,
                    if (reminder) "Bedtime" else "Timers and next alarm",
                    if (reminder) 3 else 2,
                )
            )
        return Notification.Builder(c, id)
            .setSmallIcon(R.drawable.ic_stat_alarm)
            .setContentTitle(name)
            .setContentIntent(open(c))
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
    }

    fun timer(c: Context, t: Countdown) {
        val n = note(c, t.name).setOngoing(true).setCategory(Notification.CATEGORY_STATUS)
        if (t.end > 0)
            n.setWhen(t.end)
                .setShowWhen(true)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
        else n.setContentText("Paused  ·  " + com.flux.clock.ui.hms(t.left))
        nm(c).notify("timer", t.id, n.build())
    }

    fun clear(c: Context, id: Int) = nm(c).cancel("timer", id)

    fun bed(c: Context) {
        if (!Repo.bedtime) return
        val a = next() ?: return
        nm(c)
            .notify(
                81,
                note(c, "Time to wind down", true)
                    .setContentText("8 hours until " + title(a))
                    .setAutoCancel(true)
                    .build(),
            )
    }

    fun refresh(c: Context) {
        val a = next()
        if (a != null && Repo.notifyNext)
            nm(c).notify(82, note(c, "Next alarm").setContentText(title(a)).build())
        else nm(c).cancel(82)
        AlarmScheduler.cancel(c, 500000)
        if (a != null && Repo.bedtime) {
            val at = a.nextTrigger().minusHours(8).toInstant().toEpochMilli()
            if (at > System.currentTimeMillis()) AlarmScheduler.reminder(c, at)
        }
        val manager = AppWidgetManager.getInstance(c)
        val widget = ComponentName(c, ClockWidget::class.java)
        if (manager.getAppWidgetIds(widget).isNotEmpty()) {
            val views = RemoteViews(c.packageName, R.layout.clock_widget)
            views.setTextViewText(R.id.next_alarm, title(a))
            views.setOnClickPendingIntent(R.id.widget, open(c))
            manager.updateAppWidget(widget, views)
        }
    }
}

class ClockWidget : AppWidgetProvider() {
    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) {
        Signals.refresh(c)
    }
}

class AlarmTile : TileService() {
    override fun onStartListening() {
        val a = Signals.next()
        qsTile?.apply {
            state = if (a == null) Tile.STATE_INACTIVE else Tile.STATE_ACTIVE
            label = "Flux Clock"
            if (Build.VERSION.SDK_INT >= 29) subtitle = Signals.title(a)
            updateTile()
        }
    }

    override fun onClick() {
        val i =
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra("alarms", true)
        if (Build.VERSION.SDK_INT >= 34)
            startActivityAndCollapse(
                PendingIntent.getActivity(
                    this,
                    91,
                    i,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
            )
        else startActivityAndCollapse(i)
    }
}
