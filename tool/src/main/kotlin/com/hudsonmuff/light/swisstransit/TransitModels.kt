package com.hudsonmuff.light.swisstransit

import kotlinx.serialization.Serializable

/*
 * Models for the Swiss public transport API (https://transport.opendata.ch/docs.html).
 * Every field is optional: the API leaves fields out or sends null fairly freely, and a
 * missing field must never crash the tool. Unused fields are ignored by the Json config.
 */

@Serializable
data class Coordinate(
    val x: Double? = null,
    val y: Double? = null,
)

@Serializable
data class Location(
    val id: String? = null,
    val name: String? = null,
    val coordinate: Coordinate? = null,
    val distance: Double? = null,
)

@Serializable
data class LocationsResponse(
    val stations: List<Location> = emptyList(),
)

@Serializable
data class Prognosis(
    val platform: String? = null,
    val departure: String? = null,
    val arrival: String? = null,
)

/** A "Stop" / "Checkpoint" in the API: a station plus times and platform. */
@Serializable
data class Stop(
    val station: Location? = null,
    val arrival: String? = null,
    val arrivalTimestamp: Long? = null,
    val departure: String? = null,
    val departureTimestamp: Long? = null,
    val delay: Int? = null,
    val platform: String? = null,
    val prognosis: Prognosis? = null,
)

@Serializable
data class StationboardEntry(
    val stop: Stop = Stop(),
    val name: String? = null,
    val category: String? = null,
    val number: String? = null,
    val to: String? = null,
    val cancelled: Boolean = false,
)

@Serializable
data class StationboardResponse(
    val station: Location? = null,
    val stationboard: List<StationboardEntry> = emptyList(),
)

@Serializable
data class Journey(
    val name: String? = null,
    val category: String? = null,
    val number: String? = null,
    val to: String? = null,
)

@Serializable
data class Walk(
    val duration: Int? = null,
)

@Serializable
data class Section(
    val journey: Journey? = null,
    val walk: Walk? = null,
    val departure: Stop = Stop(),
    val arrival: Stop = Stop(),
)

@Serializable
data class Connection(
    val from: Stop = Stop(),
    val to: Stop = Stop(),
    val duration: String? = null,
    val transfers: Int? = null,
    val products: List<String> = emptyList(),
    val sections: List<Section> = emptyList(),
)

@Serializable
data class ConnectionsResponse(
    val connections: List<Connection> = emptyList(),
)

/** A station the user picked. Stored on the device for saved stations and the last trip. */
@Serializable
data class Station(
    val id: String,
    val name: String,
)

fun Location.toStation(): Station? {
    val stationId = id?.takeIf { it.isNotBlank() } ?: return null
    val stationName = name?.takeIf { it.isNotBlank() } ?: return null
    return Station(stationId, stationName)
}
