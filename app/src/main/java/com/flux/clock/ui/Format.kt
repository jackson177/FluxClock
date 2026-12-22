package com.flux.clock.ui

import java.time.Duration
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs

private val EN: Locale = Locale.ENGLISH

/** Returns ("07:30", "AM") or ("19:30", "") */
fun hm(h: Int, m: Int, use24: Boolean, pad: Boolean = true): Pair<String, String> {
    if (use24) return String.format(EN, "%02d:%02d", h, m) to ""
    val h12 = if (h % 12 == 0) 12 else h % 12
    val txt = String.format(EN, if (pad) "%02d:%02d" else "%d:%02d", h12, m)
    return txt to (if (h < 12) "AM" else "PM")
}

fun zonedHm(t: ZonedDateTime, use24: Boolean, pad: Boolean = false) =
    hm(t.hour, t.minute, use24, pad)

fun dateText(t: ZonedDateTime): String = t.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", EN))

fun cityName(id: String): String = id.substringAfterLast('/').replace('_', ' ')

fun regionName(id: String): String = id.substringBefore('/').replace('_', ' ')

fun relText(local: ZonedDateTime, other: ZonedDateTime): String {
    val dayDiff = ChronoUnit.DAYS.between(local.toLocalDate(), other.toLocalDate())
    val day =
        when (dayDiff) {
            0L -> "Today"
            1L -> "Tomorrow"
            -1L -> "Yesterday"
            else -> other.format(DateTimeFormatter.ofPattern("EEE", EN))
        }
    val diff = (other.offset.totalSeconds - local.offset.totalSeconds) / 60
    val off =
        if (diff == 0) {
            "same time"
        } else {
            val a = abs(diff)
            val h = a / 60
            val m = a % 60
            val hm =
                when {
                    m == 0 -> "${h}h"
                    h == 0 -> "${m}m"
                    else -> "${h}h ${m}m"
                }
            hm + if (diff > 0) " ahead" else " behind"
        }
    return "$day · $off"
}

fun durText(d: Duration): String {
    val m = if (d.seconds < 60) 0L else (d.seconds + 59) / 60
    return when {
        m < 1 -> "less than a minute"
        m < 60 -> "${m}m"
        else -> "${m / 60}h ${m % 60}m"
    }
}

/** Timer remaining: 04:59 or 1:02:03 (rounds up so it hits 00:00 exactly at the end). */
fun hms(ms: Long): String {
    val s = (ms + 999) / 1000
    val h = s / 3600
    val m = s % 3600 / 60
    val sec = s % 60
    return if (h > 0) String.format(EN, "%d:%02d:%02d", h, m, sec)
    else String.format(EN, "%02d:%02d", m, sec)
}

/** Stopwatch: 00:12.34 */
fun swText(ms: Long): String {
    val cs = ms / 10 % 100
    val s = ms / 1000 % 60
    val m = ms / 60000 % 60
    val h = ms / 3600000
    return if (h > 0) String.format(EN, "%d:%02d:%02d.%02d", h, m, s, cs)
    else String.format(EN, "%02d:%02d.%02d", m, s, cs)
}
