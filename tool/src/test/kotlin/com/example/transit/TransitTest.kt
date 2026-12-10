package com.example.transit

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TransitTest {

    // 2026-12-10 14:39 in Zurich (CET, UTC+1)
    private val t1439 = 1796909940L

    private val stationboardJson = """
        {
          "station": {"id": "8503000", "name": "Zürich HB", "score": null,
                      "coordinate": {"type": "WGS84", "x": 47.377847, "y": 8.540502}, "distance": null},
          "stationboard": [
            {
              "stop": {
                "station": {"id": "8503000", "name": "Zürich HB"},
                "arrival": null, "arrivalTimestamp": null,
                "departure": "2026-12-10T14:39:00+0100", "departureTimestamp": $t1439,
                "delay": 3, "platform": "7",
                "prognosis": {"platform": "8", "arrival": null, "departure": "2026-12-10T14:42:00+0100",
                              "capacity1st": "-1", "capacity2nd": 2}
              },
              "name": "IC 1 1057", "category": "IC", "number": "1", "operator": "SBB",
              "to": "Genève-Aéroport", "subcategory": "IC", "passList": []
            },
            {
              "stop": {"departure": "2026-12-10T14:41:00+01:00", "departureTimestamp": null,
                       "delay": 0, "platform": "41/42", "prognosis": {"platform": null}},
              "name": "S3", "category": "S", "number": "3", "operator": null, "to": "Wetzikon ZH",
              "cancelled": true
            }
          ]
        }
    """.trimIndent()

    private val connectionsJson = """
        {"connections": [{
          "from": {"station": {"id": "8503000", "name": "Zürich HB"},
                   "departure": "2026-12-10T14:32:00+0100", "departureTimestamp": 1796909520,
                   "delay": 0, "platform": "16", "prognosis": {"platform": null, "capacity1st": 1}},
          "to": {"station": {"id": "8507000", "name": "Bern"},
                 "arrival": "2026-12-10T15:28:00+0100", "arrivalTimestamp": 1796912880, "platform": "6"},
          "duration": "00d00:56:00", "transfers": 0, "products": ["IC 8"], "capacity1st": null,
          "sections": [
            {"journey": {"name": "IC 8 970", "category": "IC", "number": "8", "operator": "SBB",
                         "to": "Brig", "passList": []},
             "walk": null,
             "departure": {"station": {"id": "8503000", "name": "Zürich HB"},
                           "departure": "2026-12-10T14:32:00+0100", "departureTimestamp": 1796909520,
                           "platform": "16", "prognosis": {}},
             "arrival": {"station": {"id": "8507000", "name": "Bern"},
                         "arrival": "2026-12-10T15:28:00+0100", "arrivalTimestamp": 1796912880,
                         "platform": "6!", "prognosis": {}}},
            {"journey": null, "walk": {"duration": 240},
             "departure": {"station": {"name": "Bern"}},
             "arrival": {"station": {"name": "Bern, Bahnhof"}}}
          ]
        }]}
    """.trimIndent()

    @Test
    fun parsesStationboardWithMixedCapacityTypesAndMissingFields() {
        val board = parseStationboard(stationboardJson)
        assertEquals("Zürich HB", board.station?.name)
        assertEquals(2, board.stationboard.size)
        assertEquals(true, board.stationboard[1].cancelled)
    }

    @Test
    fun formatsDepartureRow() {
        val entry = parseStationboard(stationboardJson).stationboard[0]
        val row = entry.toRow(nowEpochSeconds = t1439 - 5 * 60)
        assertEquals("14:39  IC 1  Genève-Aéroport", row.primary)
        // delay, changed platform, countdown includes the delay (5 + 3 min)
        assertEquals("+3' · Pl. 8 (changed) · in 8 min", row.secondary)
    }

    @Test
    fun fallsBackToIsoTimeAndShowsCancelled() {
        val entry = parseStationboard(stationboardJson).stationboard[1]
        val row = entry.toRow(nowEpochSeconds = t1439)
        assertEquals("14:41  S3  Wetzikon ZH", row.primary)
        assertEquals("Cancelled", row.secondary)
    }

    @Test
    fun formatsConnections() {
        val c = parseConnections(connectionsJson).connections.single()
        assertEquals("14:32 → 15:28", c.summaryPrimary())
        assertEquals("56 min · direct · IC 8 · Pl. 16", c.summarySecondary())

        val legs = c.legRows()
        assertEquals(3, legs.size)
        assertEquals("14:32  Zürich HB", legs[0].primary)
        assertEquals("IC 8 → Brig · Pl. 16", legs[0].secondary)
        assertEquals("15:28  Bern", legs[1].primary)
        assertEquals("arrive · Pl. 6 (changed)", legs[1].secondary)
        assertEquals(LegRow("Walk 4 min", "to Bern, Bahnhof"), legs[2])
    }

    @Test
    fun mergeSkipsDuplicates() {
        val c = parseConnections(connectionsJson).connections.single()
        assertEquals(1, mergeConnections(listOf(c), listOf(c)).size)
    }

    @Test
    fun labels() {
        assertEquals("43 min", durationLabel("00d00:43:00"))
        assertEquals("1 h 5 min", durationLabel("00d01:05:00"))
        assertEquals("2 h", durationLabel("00d02:00:00"))
        assertEquals("1 d 3 h", durationLabel("01d03:10:00"))
        assertEquals("", durationLabel(null))

        assertEquals("S12", lineLabel("S", "12"))
        assertEquals("IR 15", lineLabel("IR", "15"))
        assertEquals("B 31", lineLabel("B", "31"))
        assertEquals("T 4", lineLabel("T", "T 4"))
        assertEquals("EC", lineLabel("EC", ""))

        assertEquals("", delayLabel(0))
        assertEquals("+12'", delayLabel(12))
        assertEquals("2 changes", transfersLabel(2))

        assertEquals("now", countdownLabel(t1439, 0, t1439 - 30))
        assertEquals("", countdownLabel(t1439, 0, t1439 - 3 * 3600))
        assertEquals("", countdownLabel(t1439, 0, t1439 + 120))
    }

    @Test
    fun platforms() {
        assertEquals("Pl. 7", Stop(platform = "7").platformLabel())
        assertEquals("Pl. 7 (changed)", Stop(platform = "7!").platformLabel())
        assertEquals("Pl. 9 (changed)", Stop(platform = "7", prognosis = Prognosis(platform = "9")).platformLabel())
        assertEquals("Pl. 7", Stop(platform = "7", prognosis = Prognosis(platform = "7")).platformLabel())
        assertNull(Stop(platform = "").platformLabel())
    }

    @Test
    fun locationsSkipEntriesWithoutIds() {
        val json = """{"stations": [
            {"id": "8507000", "name": "Bern", "coordinate": {"type": "WGS84", "x": 46.9, "y": 7.4}},
            {"id": null, "name": "Bern, some address"},
            {"id": "8507000", "name": "Bern"}
        ]}"""
        val stations = parseLocations(json).mapNotNull { it.toStation() }.distinctBy { it.id }
        assertEquals(listOf(Station("8507000", "Bern")), stations)
    }

    @Test
    fun parsesApiTimeBothOffsetStyles() {
        assertEquals(t1439, parseApiTime("2026-12-10T14:39:00+0100"))
        assertEquals(t1439, parseApiTime("2026-12-10T14:39:00+01:00"))
        assertTrue(parseApiTime("garbage") == null)
    }
}
