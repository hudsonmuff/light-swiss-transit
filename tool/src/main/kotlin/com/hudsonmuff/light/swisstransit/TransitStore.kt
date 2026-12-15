package com.hudsonmuff.light.swisstransit

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * Everything the tool keeps on the phone: saved stations and the last trip searched.
 * Stored as JSON in the tool's private DataStore. No account, no sync.
 */
class TransitStore(private val dataStore: DataStore<Preferences>) {

    private object Keys {
        val SAVED = stringPreferencesKey("saved_stations")
        val TRIP_FROM = stringPreferencesKey("trip_from")
        val TRIP_TO = stringPreferencesKey("trip_to")
    }

    val savedStations: Flow<List<Station>> = dataStore.data.map { prefs ->
        prefs[Keys.SAVED]?.let { decodeStations(it) }.orEmpty()
    }

    suspend fun isSaved(station: Station): Boolean =
        savedStations.first().any { it.id == station.id }

    suspend fun toggleSaved(station: Station): Boolean {
        var nowSaved = false
        dataStore.edit { prefs ->
            val current = prefs[Keys.SAVED]?.let { decodeStations(it) }.orEmpty()
            val updated = if (current.any { it.id == station.id }) {
                current.filterNot { it.id == station.id }
            } else {
                nowSaved = true
                current + station
            }
            prefs[Keys.SAVED] = transitJson.encodeToString(updated)
        }
        return nowSaved
    }

    suspend fun lastTrip(): Pair<Station?, Station?> {
        val prefs = dataStore.data.first()
        return prefs[Keys.TRIP_FROM]?.let { decodeStation(it) } to
            prefs[Keys.TRIP_TO]?.let { decodeStation(it) }
    }

    suspend fun saveTrip(from: Station?, to: Station?) {
        dataStore.edit { prefs ->
            if (from != null) prefs[Keys.TRIP_FROM] = transitJson.encodeToString(from) else prefs.remove(Keys.TRIP_FROM)
            if (to != null) prefs[Keys.TRIP_TO] = transitJson.encodeToString(to) else prefs.remove(Keys.TRIP_TO)
        }
    }

    private fun decodeStations(json: String): List<Station>? =
        runCatching { transitJson.decodeFromString<List<Station>>(json) }.getOrNull()

    private fun decodeStation(json: String): Station? =
        runCatching { transitJson.decodeFromString<Station>(json) }.getOrNull()
}
