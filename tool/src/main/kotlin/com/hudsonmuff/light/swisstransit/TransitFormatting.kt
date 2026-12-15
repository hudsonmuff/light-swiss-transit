package com.hudsonmuff.light.swisstransit

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Swiss timetables are always shown in Swiss time, wherever the phone thinks it is. */
val SWISS_ZONE: ZoneId = ZoneId.of("Europe/Zurich")

private val CLOCK = DateTimeFormatter.ofPattern("HH:mm")
private val API_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss[XXX][XX]")
private val DURATION = Regex("""(\d+)d(\d+):(\d+):(\d+)""")

/** The scheduled time of a stop as epoch seconds, departure first. */
fun Stop.scheduledEpochSeconds(): Long? =
    departureTimestamp ?: arrivalTimestamp ?: (departure ?: arrival)?.let(::parseApiTime)

fun Stop.departureEpochSeconds(): Long? =
    departureTimestamp ?: departure?.let(::parseApiTime)

fun Stop.arrivalEpochSeconds(): Long? =
    arrivalTimestamp ?: arrival?.let(::parseApiTime)

internal fun parseApiTime(value: String): Long? =
    runCatching { OffsetDateTime.parse(value, API_TIME).toEpochSecond() }.getOrNull()

fun clockTime(epochSeconds: Long?): String =
    epochSeconds?.let { Instant.ofEpochSecond(it).atZone(SWISS_ZONE).format(CLOCK) } ?: "--:--"

private val DAY = DateTimeFormatter.ofPattern("EEE dd.MM.", Locale.ENGLISH)

fun dayLabel(date: LocalDate, today: LocalDate): String = when (date) {
    today -> "Today"
    today.plusDays(1) -> "Tomorrow"
    today.minusDays(1) -> "Yesterday"
    else -> date.format(DAY)
}

fun whenLabel(after: LocalDateTime?, today: LocalDate): String =
    if (after == null) "Now"
    else "${dayLabel(after.toLocalDate(), today)} ${after.format(CLOCK)}"

fun leavingLabel(after: LocalDateTime?, today: LocalDate): String =
    "Leaving ${whenLabel(after, today)}"

/** "+3'" in the Swiss style, or "" when on time / unknown. */
fun delayLabel(delayMinutes: Int?): String =
    if (delayMinutes != null && delayMinutes > 0) "+$delayMinutes'" else ""

/**
 * Platform text, preferring the live (prognosis) platform. The API marks a changed platform
 * either with a different prognosis platform or with a trailing "!".
 */
fun Stop.platformLabel(): String? {
    val planned = platform?.trim()?.takeIf { it.isNotEmpty() }
    val live = prognosis?.platform?.trim()?.takeIf { it.isNotEmpty() }
    val shown = live ?: planned ?: return null
    val changed = shown.endsWith("!") || (live != null && planned != null && live.trimEnd('!') != planned.trimEnd('!'))
    val clean = shown.trimEnd('!')
    return if (changed) "Pl. $clean (changed)" else "Pl. $clean"
}

/** "IC 1", "S3", "B 31", "T 4": category plus line number, without doubling up. */
fun lineLabel(category: String?, number: String?, name: String? = null): String {
    val cat = category?.trim().orEmpty()
    val num = number?.trim().orEmpty()
    return when {
        cat.isEmpty() && num.isEmpty() -> name?.trim().orEmpty()
        num.isEmpty() -> cat
        cat.isEmpty() -> num
        num.startsWith(cat, ignoreCase = true) -> num
        cat.length == 1 && cat == "S" -> "S$num"
        else -> "$cat $num"
    }
}

fun StationboardEntry.lineLabel(): String = lineLabel(category, number, name)

fun Journey.lineLabel(): String = lineLabel(category, number, name)

/** "43 min", "1 h 5 min", "1 d 2 h" from the API's "00d01:05:00" format. */
fun durationLabel(raw: String?): String {
    val match = raw?.let { DURATION.find(it) } ?: return ""
    val (d, h, m) = match.destructured.let { (d, h, m, _) -> Triple(d.toInt(), h.toInt(), m.toInt()) }
    return when {
        d > 0 -> if (h > 0) "$d d $h h" else "$d d"
        h > 0 -> if (m > 0) "$h h $m min" else "$h h"
        else -> "$m min"
    }
}

fun transfersLabel(transfers: Int?): String = when (transfers) {
    null -> ""
    0 -> "direct"
    1 -> "1 change"
    else -> "$transfers changes"
}

/** Countdown for departures in the next hour: "now", "in 4 min"; otherwise "". */
fun countdownLabel(epochSeconds: Long?, delayMinutes: Int?, nowEpochSeconds: Long): String {
    if (epochSeconds == null) return ""
    val expected = epochSeconds + (delayMinutes ?: 0).coerceAtLeast(0) * 60L
    val minutes = Math.floorDiv(expected - nowEpochSeconds, 60L)
    return when {
        minutes < 0 -> ""
        minutes == 0L -> "now"
        minutes < 60 -> "in $minutes min"
        else -> ""
    }
}

/** A walk between platforms, from seconds. */
fun walkLabel(seconds: Int?): String {
    val minutes = ((seconds ?: 0) + 59) / 60
    return if (minutes > 0) "Walk $minutes min" else "Walk"
}
