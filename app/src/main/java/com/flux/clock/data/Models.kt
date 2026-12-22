package com.flux.clock.data

import java.time.ZonedDateTime

/** days = bitmask, bit0 = Monday ... bit6 = Sunday. 0 = rings once. */
data class Alarm(
    val id: Int,
    val hour: Int,
    val minute: Int,
    val label: String,
    val days: Int,
    val enabled: Boolean,
    val tone: String = "",
    val volume: Int = 100,
    val buzz: Boolean? = null,
    val snooze: Int = 0,
    val fade: Int = 0,
    val check: Int = 0,
    val challenge: String = "None",
    val code: String = "",
    val skip: Long = -1L,
)

object Days {
    val short = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    const val WEEKDAYS = 31
    const val WEEKEND = 96
    const val EVERY = 127
}

fun daysText(d: Int): String =
    when (d) {
        0 -> "Once"
        Days.EVERY -> "Every day"
        Days.WEEKDAYS -> "Mon–Fri"
        Days.WEEKEND -> "Sat, Sun"
        else -> Days.short.filterIndexed { i, _ -> ((d shr i) and 1) == 1 }.joinToString(", ")
    }

fun Alarm.nextTrigger(now: ZonedDateTime = ZonedDateTime.now()): ZonedDateTime {
    var c = now
    for (i in 0..14) {
        val date = now.toLocalDate().plusDays(i.toLong())
        c = date.atTime(hour, minute).atZone(now.zone)
        if (
            c.isAfter(now) &&
                date.toEpochDay() != skip &&
                (days == 0 || ((days shr (date.dayOfWeek.value - 1)) and 1) == 1)
        )
            return c
    }
    return c
}
