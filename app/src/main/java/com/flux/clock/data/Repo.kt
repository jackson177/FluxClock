package com.flux.clock.data

import android.content.Context
import android.content.SharedPreferences
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.flux.clock.alarm.AlarmScheduler
import org.json.JSONArray
import org.json.JSONObject

/** Single source of truth: observable state + SharedPreferences persistence. */
object Repo {
    private lateinit var app: Context
    lateinit var prefs: SharedPreferences
        private set

    var theme by mutableIntStateOf(0)
    var dynamic by mutableStateOf(true)
    var themedHeaderIcon by mutableStateOf(false)
    var darkRoom by mutableStateOf(false)
    var bedtime by mutableStateOf(false)
    var notifyNext by mutableStateOf(false)
    var awake by mutableStateOf(false)
    var walked by mutableStateOf(false)

    fun options() {
        prefs
            .edit()
            .putInt("theme", theme)
            .putBoolean("dynamic", dynamic)
            .putBoolean("themedHeaderIcon", themedHeaderIcon)
            .putBoolean("darkRoom", darkRoom)
            .putBoolean("bedtime", bedtime)
            .putBoolean("notifyNext", notifyNext)
            .putBoolean("awake", awake)
            .putBoolean("walked", walked)
            .apply()
        Signals.refresh(app)
    }

    fun reload() {
        use24h = prefs.getBoolean("h24", false)
        vibrate = prefs.getBoolean("vib", true)
        snoozeMin = prefs.getInt("snooze", 10)
        readOptions()
        alarms.clear()
        cities.clear()
        pinned.clear()
        loadAlarms()
        loadList("cities", cities)
        loadList("pinned", pinned)
    }

    private fun readOptions() {
        theme = prefs.getInt("theme", 0)
        dynamic = prefs.getBoolean("dynamic", true)
        themedHeaderIcon = prefs.getBoolean("themedHeaderIcon", false)
        darkRoom = prefs.getBoolean("darkRoom", false)
        bedtime = prefs.getBoolean("bedtime", false)
        notifyNext = prefs.getBoolean("notifyNext", false)
        awake = prefs.getBoolean("awake", false)
        walked = prefs.getBoolean("walked", false)
    }

    val alarms = mutableStateListOf<Alarm>()
    val cities = mutableStateListOf<String>()
    val pinned = mutableStateListOf<String>()

    var use24h by mutableStateOf(false)
        private set

    var vibrate by mutableStateOf(true)
        private set

    var snoozeMin by mutableIntStateOf(10)
        private set

    /** true while an alarm is ringing (service sets it, RingActivity observes it). */
    var lastDismiss = 0L
    var visible by mutableStateOf(false)
    var active by mutableStateOf<android.content.Intent?>(null)
    var ringing by mutableStateOf(false)

    // ---- timer
    var timerSetMs by mutableLongStateOf(300_000L)
    val timers = mutableStateListOf<Countdown>()

    // ---- stopwatch (in memory)
    var swRunning by mutableStateOf(false)
        private set

    private var swStart = 0L
    private var swAccum by mutableLongStateOf(0L)
    val laps = mutableStateListOf<Long>()

    fun init(ctx: Context) {
        if (::prefs.isInitialized) return
        app = ctx.applicationContext
        prefs = app.getSharedPreferences("flux", Context.MODE_PRIVATE)
        use24h = prefs.getBoolean("h24", false)
        vibrate = prefs.getBoolean("vib", true)
        snoozeMin = prefs.getInt("snooze", 10)
        readOptions()
        val saved = JSONArray(prefs.getString("timers", "[]"))
        repeat(saved.length()) {
            val o = saved.getJSONObject(it)
            timers.add(
                Countdown(
                    o.getInt("id"),
                    o.getString("name"),
                    o.getLong("total"),
                    o.getLong("end"),
                    o.getLong("left"),
                )
            )
        }
        if (prefs.getLong("t_total", 0) > 0) {
            timers.add(
                Countdown(
                    0,
                    "Timer",
                    prefs.getLong("t_total", 0),
                    prefs.getLong("t_end", 0),
                    prefs.getLong("t_left", 0),
                )
            )
            saveTimers()
        }

        if (!prefs.getBoolean("seeded", false)) {
            listOf("Europe/London", "America/New_York", "Asia/Tokyo", "Asia/Dubai").forEach {
                cities.add(it)
            }
            pinned.add("Europe/London")
            prefs.edit().putBoolean("seeded", true).putInt("nid", 5).apply()
            saveAlarms()
            saveLists()
        } else {
            loadAlarms()
            if (!prefs.getBoolean("instantVolumeV12", false)) {
                // 1.1 wrote its implicit 18 second ramp to every saved alarm.
                alarms.indices.forEach { i ->
                    if (alarms[i].fade == 18) alarms[i] = alarms[i].copy(fade = 0)
                }
                saveAlarms()
            }
            loadList("cities", cities)
            loadList("pinned", pinned)
        }
        prefs.edit().putBoolean("instantVolumeV12", true).apply()
    }

    // ---------------------------------------------------------------- settings
    @JvmName("updateUse24h")
    fun setUse24h(v: Boolean) {
        use24h = v
        prefs.edit().putBoolean("h24", v).apply()
        Signals.refresh(app)
    }

    @JvmName("updateVibrate")
    fun setVibrate(v: Boolean) {
        vibrate = v
        prefs.edit().putBoolean("vib", v).apply()
    }

    fun setSnooze(m: Int) {
        snoozeMin = m
        prefs.edit().putInt("snooze", m).apply()
    }

    // ---------------------------------------------------------------- alarms
    fun newId(): Int {
        val n = prefs.getInt("nid", 1)
        prefs.edit().putInt("nid", n + 1).apply()
        return n
    }

    fun save(a: Alarm) {
        val i = alarms.indexOfFirst { it.id == a.id }
        if (i >= 0) alarms[i] = a else alarms.add(a)
        saveAlarms()
        if (a.enabled) AlarmScheduler.schedule(app, a)
        else {
            AlarmScheduler.cancel(app, a.id)
            clearPending(a.id)
        }
        Signals.refresh(app)
    }

    fun setEnabled(a: Alarm, enabled: Boolean) = save(a.copy(enabled = enabled))

    fun delete(a: Alarm) {
        alarms.removeAll { it.id == a.id }
        clearPending(a.id)
        saveAlarms()
        AlarmScheduler.cancel(app, a.id)
        Signals.refresh(app)
    }

    /** Called by AlarmReceiver when something fires. */
    fun onFired(ctx: Context, id: Int, kind: Int) {
        when (kind) {
            AlarmScheduler.KIND_ALARM -> {
                val a = alarms.firstOrNull { it.id == id } ?: return
                if (a.days == 0) {
                    alarms[alarms.indexOf(a)] = a.copy(enabled = false)
                    saveAlarms()
                    AlarmScheduler.cancel(ctx, a.id)
                } else {
                    AlarmScheduler.schedule(ctx, a)
                }
            }
            AlarmScheduler.KIND_TIMER -> {
                timers.find { it.id == id }?.let { removeTimer(it) }
            }
        }
        Signals.refresh(ctx)
    }

    fun saveCityOrder(order: List<String>, onlyPinned: Boolean) {
        val target = if (onlyPinned) pinned else cities
        if (order.size != target.size || order.toSet() != target.toSet()) return
        androidx.compose.runtime.snapshots.Snapshot.withMutableSnapshot {
            target.clear()
            target.addAll(order)
        }
        saveLists()
    }

    // ---------------------------------------------------------------- cities
    fun addCity(z: String) {
        if (z !in cities) {
            cities.add(z)
            saveLists()
        }
    }

    fun removeCity(z: String) {
        cities.remove(z)
        pinned.remove(z)
        saveLists()
    }

    fun togglePin(z: String) {
        if (!pinned.remove(z)) pinned.add(z)
        saveLists()
    }

    // ---------------------------------------------------------------- timer
    fun updateTimer(t: Countdown) {
        val i = timers.indexOfFirst { it.id == t.id }
        if (i < 0) timers.add(t) else timers[i] = t
        saveTimers()
        if (t.end > 0)
            AlarmScheduler.scheduleAt(
                app,
                AlarmScheduler.RC_TIMER + t.id,
                t.id,
                t.name,
                AlarmScheduler.KIND_TIMER,
                t.end,
            )
        else AlarmScheduler.cancel(app, AlarmScheduler.RC_TIMER + t.id)
        Signals.timer(app, t)
    }

    fun removeTimer(t: Countdown) {
        timers.removeAll { it.id == t.id }
        saveTimers()
        AlarmScheduler.cancel(app, AlarmScheduler.RC_TIMER + t.id)
        Signals.clear(app, t.id)
    }

    fun restoreTimer(ctx: Context) {
        timers.toList().forEach { t ->
            if (t.end > System.currentTimeMillis()) updateTimer(t)
            else if (t.end == 0L) Signals.timer(ctx, t)
            else if (t.end < System.currentTimeMillis() - 60000L) removeTimer(t)
            else
                AlarmScheduler.scheduleAt(
                    ctx,
                    AlarmScheduler.RC_TIMER + t.id,
                    t.id,
                    t.name,
                    AlarmScheduler.KIND_TIMER,
                    System.currentTimeMillis() + 1000,
                )
        }
        restorePending()
        Signals.refresh(ctx)
    }

    fun pend(id: Int, kind: Int, minutes: Int, label: String) {
        if (kind == AlarmScheduler.KIND_CHECK) lastDismiss = SystemClock.elapsedRealtime()
        val at = System.currentTimeMillis() + minutes * 60000L
        val key = "pending_${kind}_$id"
        prefs.edit().putLong(key, at).putString("label$key", label).apply()
        AlarmScheduler.scheduleAt(app, request(kind, id), id, label, kind, at)
    }

    private fun request(kind: Int, id: Int) =
        (if (kind == AlarmScheduler.KIND_CHECK) 400000 else AlarmScheduler.RC_SNOOZE) + id

    fun clearPending(id: Int, kind: Int = 0) {
        for (k in listOf(AlarmScheduler.KIND_SNOOZE, AlarmScheduler.KIND_CHECK)) {
            if (kind != 0 && kind != k) continue
            val key = "pending_${k}_$id"
            prefs.edit().remove(key).remove("label$key").apply()
            AlarmScheduler.cancel(app, request(k, id))
        }
    }

    fun restorePending(opened: Boolean = false) {
        prefs.all.keys
            .filter { it.startsWith("pending_") }
            .forEach { key ->
                val (_, k, i) = key.split("_")
                val kind = k.toInt()
                val id = i.toInt()
                val at = prefs.getLong(key, 0)
                if (
                    (opened && kind == AlarmScheduler.KIND_CHECK) ||
                        at < System.currentTimeMillis() - 60000
                )
                    clearPending(id, kind)
                else if (!opened)
                    AlarmScheduler.scheduleAt(
                        app,
                        request(kind, id),
                        id,
                        prefs.getString("label$key", "Alarm")!!,
                        kind,
                        at,
                    )
            }
    }

    // ---------------------------------------------------------------- stopwatch
    fun swElapsed(): Long =
        if (swRunning) swAccum + (SystemClock.elapsedRealtime() - swStart) else swAccum

    fun swToggle() {
        if (swRunning) {
            swAccum = swElapsed()
            swRunning = false
        } else {
            swStart = SystemClock.elapsedRealtime()
            swRunning = true
        }
    }

    fun swLap() {
        laps.add(swElapsed())
    }

    fun swReset() {
        swRunning = false
        swAccum = 0
        laps.clear()
    }

    // ---------------------------------------------------------------- persistence
    private fun saveTimers() {
        val list = JSONArray()
        timers.forEach { t ->
            list.put(
                JSONObject()
                    .put("id", t.id)
                    .put("name", t.name)
                    .put("total", t.total)
                    .put("end", t.end)
                    .put("left", t.left)
            )
        }
        prefs.edit().remove("t_total").putString("timers", list.toString()).apply()
    }

    private fun saveAlarms() {
        val arr = JSONArray()
        alarms.forEach {
            arr.put(
                JSONObject()
                    .put("id", it.id)
                    .put("h", it.hour)
                    .put("m", it.minute)
                    .put("l", it.label)
                    .put("d", it.days)
                    .put("e", it.enabled)
                    .put("tone", it.tone)
                    .put("vol", it.volume)
                    .put("buzz", it.buzz)
                    .put("sn", it.snooze)
                    .put("fade", it.fade)
                    .put("check", it.check)
                    .put("task", it.challenge)
                    .put("code", it.code)
                    .put("skip", it.skip)
            )
        }
        prefs.edit().putString("alarms", arr.toString()).apply()
    }

    private fun loadAlarms() {
        val s = prefs.getString("alarms", null) ?: return
        val arr = JSONArray(s)
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            alarms.add(
                Alarm(
                    o.getInt("id"),
                    o.getInt("h"),
                    o.getInt("m"),
                    o.getString("l"),
                    o.getInt("d"),
                    o.getBoolean("e"),
                    o.optString("tone", ""),
                    o.optInt("vol", 100),
                    if (o.has("buzz")) o.getBoolean("buzz") else null,
                    o.optInt("sn", 0),
                    o.optInt("fade", 0),
                    o.optInt("check", 0),
                    o.optString("task", "None"),
                    o.optString("code", ""),
                    o.optLong("skip", -1L),
                )
            )
        }
    }

    private fun saveLists() {
        prefs
            .edit()
            .putString("cities", JSONArray(cities.toList()).toString())
            .putString("pinned", JSONArray(pinned.toList()).toString())
            .apply()
    }

    private fun loadList(key: String, into: MutableList<String>) {
        val s = prefs.getString(key, null) ?: return
        val arr = JSONArray(s)
        for (i in 0 until arr.length()) into.add(arr.getString(i))
    }
}
