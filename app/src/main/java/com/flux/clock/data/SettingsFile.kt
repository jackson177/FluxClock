package com.flux.clock.data

import android.content.Context
import android.net.Uri
import android.widget.Toast
import com.flux.clock.alarm.AlarmScheduler
import com.flux.clock.ui.cityZone
import kotlinx.coroutines.*
import org.json.*

object SettingsFile {
    private val keys = listOf("h24", "vib", "dynamic", "darkRoom", "bedtime", "notifyNext", "awake")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    fun export(c: Context, uri: Uri) {
        val json =
            JSONObject()
                .put("format", "flux-clock-1")
                .put("theme", Repo.theme)
                .put("snooze", Repo.snoozeMin)
                .put("cities", JSONArray(Repo.cities.toList()))
                .put("pinned", JSONArray(Repo.pinned.toList()))
                .put("alarms", JSONArray(Repo.prefs.getString("alarms", "[]")))
        val values =
            listOf(
                Repo.use24h,
                Repo.vibrate,
                Repo.dynamic,
                Repo.darkRoom,
                Repo.bedtime,
                Repo.notifyNext,
                Repo.awake,
            )
        keys.forEachIndexed { i, k -> json.put(k, values[i]) }
        scope.launch {
            val success =
                runCatching {
                        withContext(Dispatchers.IO) {
                            requireNotNull(c.contentResolver.openOutputStream(uri, "wt"))
                                .bufferedWriter()
                                .use { it.write(json.toString(2)) }
                        }
                    }
                    .isSuccess
            Toast.makeText(c, if (success) "Backup saved" else "Could not write backup", 1).show()
        }
    }

    fun restore(c: Context, uri: Uri) {
        scope.launch {
            val success =
                runCatching {
                        val json =
                            withContext(Dispatchers.IO) {
                                val text =
                                    requireNotNull(c.contentResolver.openInputStream(uri))
                                        .bufferedReader()
                                        .use { r ->
                                            val buf = CharArray(4096)
                                            buildString {
                                                while (true) {
                                                    val n = r.read(buf)
                                                    if (n < 0) break
                                                    append(buf, 0, n)
                                                    require(length <= 1000000)
                                                }
                                            }
                                        }
                                JSONObject(text)
                            }
                        require(json.getString("format") == "flux-clock-1" && !Repo.ringing)
                        val a = json.getJSONArray("alarms")
                        val ids = mutableSetOf<Int>()
                        require(a.length() <= 500)
                        repeat(a.length()) {
                            val o = a.getJSONObject(it)
                            val id = o.getInt("id")
                            require(id in 1..99999 && ids.add(id))
                            require(
                                o.getInt("h") in 0..23 &&
                                    o.getInt("m") in 0..59 &&
                                    o.getInt("d") in 0..127
                            )
                            o.getBoolean("e")
                            require(o.getString("l").length <= 64 && o.optInt("vol", 100) in 1..100)
                            require(
                                o.optInt("sn", 0) in listOf(0, 5, 10, 15) &&
                                    o.optInt("check", 0) in listOf(0, 3, 5)
                            )
                            require(o.optInt("fade", 0) in listOf(0, 18, 60))
                            require(
                                o.optString("task", "None") in
                                    listOf("None", "Math", "Shake", "Scan")
                            )
                            val tone = o.optString("tone", "")
                            if (
                                !tone.startsWith("content://") ||
                                    tone !in Repo.alarms.map { it.tone }
                            )
                                o.put("tone", "")
                        }
                        fun cities(key: String): List<String> {
                            val list = json.getJSONArray(key)
                            return List(list.length()) {
                                    list.getString(it).also { id -> cityZone(id) }
                                }
                                .distinct()
                        }
                        val cities = cities("cities")
                        val pins = cities("pinned").filter { it in cities }
                        val editor = Repo.prefs.edit()
                        keys.forEach { editor.putBoolean(it, json.getBoolean(it)) }
                        val snooze = json.getInt("snooze")
                        require(snooze in listOf(5, 10, 15))
                        editor
                            .putInt("theme", json.getInt("theme").coerceIn(0, 2))
                            .putInt("snooze", snooze)
                            .putString("cities", JSONArray(cities).toString())
                            .putString("pinned", JSONArray(pins).toString())
                            .putInt(
                                "nid",
                                maxOf(Repo.prefs.getInt("nid", 1), (ids.maxOrNull() ?: 0) + 1),
                            )
                            .putString("alarms", a.toString())
                        Repo.alarms.forEach {
                            AlarmScheduler.cancel(c, it.id)
                            Repo.clearPending(it.id)
                        }
                        editor.apply()
                        Repo.reload()
                        AlarmScheduler.rescheduleAll(c)
                    }
                    .isSuccess
            Toast.makeText(
                    c,
                    if (success) "Settings restored · Check custom sounds"
                    else "Unable to restore this file",
                    1,
                )
                .show()
        }
    }
}
