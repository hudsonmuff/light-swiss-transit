package com.hudsonmuff.light.swisstransit

/*
 * Turning API data into the lines shown on screen. Kept free of Android/Compose
 * so it can be unit-tested on a plain JVM.
 */

/** One departure, already formatted for display. */
data class DepartureRow(
    val line: String,
    val primary: String,
    val secondary: String,
)

internal fun StationboardEntry.toRow(nowEpochSeconds: Long): DepartureRow {
    val time = stop.departureEpochSeconds()
    val line = lineLabel()
    val destination = to?.takeIf { it.isNotBlank() } ?: "?"
    val details = if (cancelled) {
        listOf("Cancelled")
    } else {
        listOfNotNull(
            delayLabel(stop.delay).takeIf { it.isNotEmpty() },
            stop.platformLabel(),
            countdownLabel(time, stop.delay, nowEpochSeconds).takeIf { it.isNotEmpty() },
        )
    }
    return DepartureRow(
        line = line,
        primary = "${clockTime(time)}  $line  $destination",
        secondary = details.joinToString(" · "),
    )
}

/** Appends [more] to [current], skipping any that were already listed. */
internal fun mergeConnections(current: List<Connection>, more: List<Connection>): List<Connection> {
    fun key(c: Connection) = "${c.from.departureEpochSeconds()}|${c.to.arrivalEpochSeconds()}|${c.products}"
    val seen = current.map(::key).toMutableSet()
    return current + more.filter { seen.add(key(it)) }
}

internal fun Connection.summaryPrimary(): String =
    "${clockTime(from.departureEpochSeconds())} → ${clockTime(to.arrivalEpochSeconds())}"

internal fun Connection.summarySecondary(): String {
    val firstRide = sections.firstOrNull { it.journey != null }
    val parts = listOfNotNull(
        durationLabel(duration).takeIf { it.isNotEmpty() },
        transfersLabel(transfers ?: (sections.count { it.journey != null } - 1).coerceAtLeast(0))
            .takeIf { it.isNotEmpty() },
        firstRide?.journey?.lineLabel()?.takeIf { it.isNotEmpty() },
        (firstRide?.departure ?: from).platformLabel(),
        delayLabel(from.delay).takeIf { it.isNotEmpty() },
    )
    return parts.joinToString(" · ")
}

/** One leg of a trip, ready to show: where/when you board, what you ride, where you get off. */
data class LegRow(val primary: String, val secondary: String)

internal fun Connection.legRows(): List<LegRow> = sections.flatMap { section ->
    val journey = section.journey
    val departure = section.departure
    val arrival = section.arrival
    val fromName = departure.station?.name.orEmpty()
    val toName = arrival.station?.name.orEmpty()
    if (journey == null) {
        // a walk between stops (or platforms)
        listOf(
            LegRow(
                primary = walkLabel(section.walk?.duration),
                secondary = if (toName.isNotEmpty()) "to $toName" else "",
            ),
        )
    } else {
        val ride = listOfNotNull(
            journey.lineLabel().takeIf { it.isNotEmpty() },
            journey.to?.takeIf { it.isNotBlank() }?.let { "→ $it" },
        ).joinToString(" ")
        listOf(
            LegRow(
                primary = "${clockTime(departure.departureEpochSeconds())}  $fromName",
                secondary = listOfNotNull(
                    ride.takeIf { it.isNotEmpty() },
                    departure.platformLabel(),
                    delayLabel(departure.delay).takeIf { it.isNotEmpty() },
                ).joinToString(" · "),
            ),
            LegRow(
                primary = "${clockTime(arrival.arrivalEpochSeconds())}  $toName",
                secondary = listOfNotNull(
                    "arrive",
                    arrival.platformLabel(),
                    delayLabel(arrival.delay).takeIf { it.isNotEmpty() },
                ).joinToString(" · "),
            ),
        )
    }
}
