package com.hudsonmuff.light.sbb

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.SimpleLightScreen
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.gridUnitsAsDp

/** Where the data comes from and what leaves the phone (required by Light's privacy guideline). */
class AboutScreen(sealedActivity: SealedLightActivity) : SimpleLightScreen<Unit>(sealedActivity) {

    @Composable
    override fun Content() {
        TransitScaffold(title = "About", onBack = { goBack() }) {
            TransitList {
                listOf(
                    "Timetables for Swiss public transport: SBB and every other operator, " +
                        "including trams, buses, boats and cable cars.",
                    "Data comes from transport.opendata.ch, a free community service built on the " +
                        "official Swiss open data (opentransportdata.swiss).",
                    "Only the station names you search for and the stations you look up are sent to it. " +
                        "Saved stations and your last trip stay on this phone.",
                    "Not affiliated with SBB CFF FFS.",
                ).forEach { paragraph ->
                    LightText(
                        text = paragraph,
                        variant = LightTextVariant.Paragraph,
                        modifier = Modifier.padding(end = 1f.gridUnitsAsDp(), bottom = 1f.gridUnitsAsDp()),
                    )
                }
            }
        }
    }
}
