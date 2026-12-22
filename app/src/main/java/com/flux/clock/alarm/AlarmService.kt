package com.flux.clock.alarm

import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.flux.clock.FluxApp
import com.flux.clock.R
import com.flux.clock.data.Repo

/** Foreground service that plays the sound + vibration while an alarm / timer rings. */
class AlarmService : Service() {
    companion object {
        const val ACTION_RING = "com.flux.clock.RING"
        const val ACTION_SNOOZE = "com.flux.clock.SNOOZE"
        const val ACTION_DISMISS = "com.flux.clock.DISMISS"
        private const val NOTIF_ID = 42
        private const val AUTO_STOP_MS = 5 * 60_000L
    }

    private var player: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private val handler = Handler(Looper.getMainLooper())
    private var vol = 0.1f
    private var target = 1f
    private var step = 0.05f
    private val queue = java.util.ArrayDeque<Intent>()
    private var current: Intent? = null

    private val ramp =
        object : Runnable {
            override fun run() {
                vol = (vol + step).coerceAtMost(target)
                player?.setVolume(vol, vol)
                if (vol < target) handler.postDelayed(this, 1000)
            }
        }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (
            intent != null &&
                intent.action != ACTION_RING &&
                current != null &&
                intent.getIntExtra(AlarmScheduler.EXTRA_ID, -1) !=
                    current!!.getIntExtra(AlarmScheduler.EXTRA_ID, -1)
        )
            return START_NOT_STICKY
        when (intent?.action) {
            ACTION_RING -> if (current == null) ring(intent) else queue.addLast(intent)
            ACTION_SNOOZE -> {
                val id = intent.getIntExtra(AlarmScheduler.EXTRA_ID, 0)
                val label = intent.getStringExtra(AlarmScheduler.EXTRA_LABEL) ?: "Alarm"
                val settings = Repo.alarms.find { it.id == id }
                val min =
                    intent.getIntExtra(
                        AlarmScheduler.EXTRA_MIN,
                        settings?.snooze?.takeIf { it > 0 } ?: Repo.snoozeMin,
                    )
                Repo.pend(id, AlarmScheduler.KIND_SNOOZE, min, label)
                stopAll()
            }
            ACTION_DISMISS -> {
                val id = intent.getIntExtra(AlarmScheduler.EXTRA_ID, 0)
                val a = Repo.alarms.find { it.id == id }
                val kind = current?.getIntExtra(AlarmScheduler.EXTRA_KIND, 0)
                if (a != null && a.challenge != "None" && !intent.getBooleanExtra("solved", false))
                    return START_NOT_STICKY
                if (a != null && a.check > 0 && kind != AlarmScheduler.KIND_CHECK)
                    Repo.pend(id, AlarmScheduler.KIND_CHECK, a.check, "Wake-up check · " + a.label)
                stopAll()
            }
            else -> stopAll()
        }
        return START_NOT_STICKY
    }

    private fun ring(i: Intent) {
        releaseMedia()
        val label = i.getStringExtra(AlarmScheduler.EXTRA_LABEL) ?: "Alarm"
        current = i
        val id = i.getIntExtra(AlarmScheduler.EXTRA_ID, 0)
        val a = Repo.alarms.find { it.id == id }
        Repo.active = i
        Repo.ringing = true

        val open =
            PendingIntent.getActivity(
                this,
                1,
                Intent(this, RingActivity::class.java)
                    .putExtras(i)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )

        fun action(code: Int, act: String, title: String) =
            NotificationCompat.Action(
                0,
                title,
                PendingIntent.getService(
                    this,
                    code,
                    Intent(this, AlarmService::class.java).setAction(act).putExtras(i),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                ),
            )

        val n =
            NotificationCompat.Builder(this, FluxApp.CHANNEL)
                .setSmallIcon(R.drawable.ic_stat_alarm)
                .setContentTitle(label)
                .setContentText("Tap to open")
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setOngoing(true)
                .setFullScreenIntent(open, true)
                .setContentIntent(open)
                .addAction(action(2, ACTION_SNOOZE, "Snooze"))
                .apply {
                    if (a == null || a.challenge == "None")
                        addAction(action(3, ACTION_DISMISS, "Dismiss"))
                    else addAction(0, "Solve", open)
                }
                .build()

        ServiceCompat.startForeground(
            this,
            NOTIF_ID,
            n,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
        )

        target = (a?.volume ?: 100) / 100f
        val fade = a?.fade ?: 0
        vol = if (fade == 0) target else target * 0.1f
        step = target * 0.9f / fade.coerceAtLeast(1)
        val tones =
            listOfNotNull(
                a?.tone?.takeIf { it.isNotBlank() }?.let(android.net.Uri::parse),
                RingtoneManager.getActualDefaultRingtoneUri(this, RingtoneManager.TYPE_ALARM),
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE),
            )
        fun play(index: Int) {
            if (current !== i || index >= tones.size) return
            val p = MediaPlayer()
            player = p
            fun fallback() {
                if (player !== p) return
                player = null
                p.release()
                play(index + 1)
            }
            try {
                p.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                p.setOnErrorListener { _, _, _ ->
                    fallback()
                    true
                }
                p.setOnPreparedListener {
                    if (player === p) {
                        p.isLooping = true
                        p.setVolume(vol, vol)
                        p.start()
                        if (fade > 0) handler.postDelayed(ramp, 1000)
                    }
                }
                p.setDataSource(this, tones[index])
                p.prepareAsync()
            } catch (_: Exception) {
                fallback()
            }
        }
        play(0)
        if (a?.buzz ?: Repo.vibrate) {
            vibrator = getSystemService(Vibrator::class.java)
            vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 600, 400), 0))
        }
        handler.postDelayed({ stopAll() }, AUTO_STOP_MS)
    }

    private fun releaseMedia() {
        handler.removeCallbacksAndMessages(null)
        try {
            player?.stop()
        } catch (_: Exception) {}
        player?.release()
        player = null
        vibrator?.cancel()
    }

    private fun stopAll() {
        releaseMedia()
        current = null
        if (queue.isNotEmpty()) {
            ring(queue.removeFirst())
            return
        }
        Repo.active = null
        Repo.ringing = false
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        releaseMedia()
        Repo.active = null
        Repo.ringing = false
        super.onDestroy()
    }
}
