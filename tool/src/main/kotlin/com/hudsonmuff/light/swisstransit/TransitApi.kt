package com.hudsonmuff.light.swisstransit

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private const val API_BASE = "https://transport.opendata.ch/v1"

internal val transitJson = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
    isLenient = true
}

class TransitApiException(message: String) : Exception(message)

/**
 * Talks to transport.opendata.ch, the free community API over the official Swiss
 * timetable data (opentransportdata.swiss). No key or account is needed.
 * Only the station names/ids the user searches for are sent; nothing else leaves the device.
 */
class TransitApi {
    private val client = HttpClient(OkHttp) {
        install(HttpTimeout) {
            requestTimeoutMillis = 20_000
            connectTimeoutMillis = 10_000
        }
    }

    suspend fun searchStations(query: String): List<Station> {
        val response = client.get("$API_BASE/locations") {
            parameter("query", query.trim())
            parameter("type", "station")
        }
        return parseLocations(response.textOrThrow())
            .mapNotNull { it.toStation() }
            .distinctBy { it.id }
    }

    suspend fun departures(station: Station, limit: Int = 20): List<StationboardEntry> {
        val response = client.get("$API_BASE/stationboard") {
            parameter("id", station.id)
            parameter("limit", limit)
            parameter("showCancelled", 1)
        }
        return parseStationboard(response.textOrThrow()).stationboard
    }

    /** [after] = local Swiss time to search from; null means now. */
    suspend fun connections(
        from: Station,
        to: Station,
        after: LocalDateTime? = null,
        limit: Int = 5,
    ): List<Connection> {
        val response = client.get("$API_BASE/connections") {
            parameter("from", from.id)
            parameter("to", to.id)
            parameter("limit", limit)
            if (after != null) {
                parameter("date", after.format(DateTimeFormatter.ISO_LOCAL_DATE))
                parameter("time", after.format(DateTimeFormatter.ofPattern("HH:mm")))
            }
        }
        return parseConnections(response.textOrThrow()).connections
    }

    fun close() = client.close()

    private suspend fun HttpResponse.textOrThrow(): String {
        if (!status.isSuccess()) {
            throw TransitApiException("Timetable server error (${status.value}).")
        }
        return bodyAsText()
    }
}

internal fun parseLocations(body: String): List<Location> =
    transitJson.decodeFromString<LocationsResponse>(body).stations

internal fun parseStationboard(body: String): StationboardResponse =
    transitJson.decodeFromString<StationboardResponse>(body)

internal fun parseConnections(body: String): ConnectionsResponse =
    transitJson.decodeFromString<ConnectionsResponse>(body)
