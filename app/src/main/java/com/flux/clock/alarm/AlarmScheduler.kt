package com.flux.clock.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.flux.clock.MainActivity
import com.flux.clock.data.Alarm
import com.flux.clock.data.Repo
import com.flux.clock.data.nextTrigger

/** Uses setAlarmClock for exact alarms, with permissions declared in the manifest. */
object AlarmScheduler {
    const val EXTRA_ID = "alarm_id"
    const val EXTRA_LABEL = "label"
    const val EXTRA_KIND = "kind"
    const val EXTRA_MIN = "minutes"

    const val KIND_ALARM = 0
    const val KIND_SNOOZE = 1
    const val KIND_TIMER = 2
    const val KIND_TEST = 3
    const val KIND_CHECK = 4
    const val KIND_BED = 5

    const val RC_SNOOZE = 100000
    const val RC_TIMER = 200000
    const val RC_TEST = 300000

    private fun am(ctx: Context): AlarmManager =
        requireNotNull(ctx.getSystemService(AlarmManager::class.java))

    private fun showIntent(ctx: Context): PendingIntent =
        PendingIntent.getActivity(
            ctx,
            0,
            Intent(ctx, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    private fun firePi(ctx: Context, rc: Int, id: Int, label: String, kind: Int): PendingIntent =
        PendingIntent.getBroadcast(
            ctx,
            rc,
            Intent(ctx, AlarmReceiver::class.java)
                .putExtra(EXTRA_ID, id)
                .putExtra(EXTRA_LABEL, label)
                .putExtra(EXTRA_KIND, kind),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    fun reminder(ctx: Context, at: Long) {
        am(ctx)
            .setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                at,
                firePi(ctx, 500000, 0, "Bedtime", KIND_BED),
            )
    }

    fun schedule(ctx: Context, a: Alarm) =
        scheduleAt(ctx, a.id, a.id, a.label, KIND_ALARM, a.nextTrigger().toInstant().toEpochMilli())

    fun scheduleAt(ctx: Context, rc: Int, id: Int, label: String, kind: Int, millis: Long) {
        val manager = am(ctx)
        if (android.os.Build.VERSION.SDK_INT >= 31 && !manager.canScheduleExactAlarms()) return
        manager.setAlarmClock(
            AlarmManager.AlarmClockInfo(millis, showIntent(ctx)),
            firePi(ctx, rc, id, label, kind),
        )
    }

    fun cancel(ctx: Context, rc: Int) {
        val pi =
            PendingIntent.getBroadcast(
                ctx,
                rc,
                Intent(ctx, AlarmReceiver::class.java),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
            )
        if (pi != null) {
            am(ctx).cancel(pi)
            pi.cancel()
        }
    }

    fun rescheduleAll(ctx: Context) {
        Repo.init(ctx)
        Repo.alarms.filter { it.enabled }.forEach { schedule(ctx, it) }
        Repo.restoreTimer(ctx)
    }
}
