package com.flux.clock.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.flux.clock.data.Repo

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        Repo.init(ctx)
        val id = intent.getIntExtra(AlarmScheduler.EXTRA_ID, 0)
        val kind = intent.getIntExtra(AlarmScheduler.EXTRA_KIND, AlarmScheduler.KIND_ALARM)
        if (kind == AlarmScheduler.KIND_BED) {
            com.flux.clock.data.Signals.bed(ctx)
            return
        }
        if (kind == AlarmScheduler.KIND_CHECK || kind == AlarmScheduler.KIND_SNOOZE)
            Repo.clearPending(id, kind)
        Repo.onFired(ctx, id, kind)
        ContextCompat.startForegroundService(
            ctx,
            Intent(ctx, AlarmService::class.java)
                .setAction(AlarmService.ACTION_RING)
                .putExtras(intent),
        )
    }
}
