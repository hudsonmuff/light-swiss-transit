package com.hudsonmuff.light.sbb

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewModelScope
import com.thelightphone.sdk.InitialScreen
import com.thelightphone.sdk.LightScreen
import com.thelightphone.sdk.LightViewModel
import com.thelightphone.sdk.SealedLightActivity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class HomeViewModel(store: TransitStore) : LightViewModel<Unit>() {
    val saved: StateFlow<List<Station>> = store.savedStations
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
}

@InitialScreen
class HomeScreen(sealedActivity: SealedLightActivity) :
    LightScreen<Unit, HomeViewModel>(sealedActivity) {

    override val viewModelClass = HomeViewModel::class.java

    override fun createViewModel() = HomeViewModel(TransitStore(lightContext.dataStore))

    private fun openDepartures(station: Station) {
        navigateTo({ DeparturesScreen(it, station) })
    }

    @Composable
    override fun Content() {
        val saved by viewModel.saved.collectAsState()

        TransitScaffold(title = "SBB", onBack = null) {
            TransitList {
                TransitRow(
                    primary = "Departures",
                    secondary = "Next trains, trams and buses from a station",
                    onClick = { pickStation(title = "Station", onPicked = ::openDepartures) },
                )
                TransitRow(
                    primary = "Trip",
                    secondary = "Connections from A to B",
                    onClick = { navigateTo(::TripScreen) },
                )

                SectionLabel("Saved")
                if (saved.isEmpty()) {
                    TransitRow(
                        primary = "No saved stations",
                        secondary = "Tap the star on a station's departures to save it.",
                    )
                } else {
                    saved.forEach { station ->
                        TransitRow(primary = station.name, onClick = { openDepartures(station) })
                    }
                }

                TransitRow(primary = "About", onClick = { navigateTo(::AboutScreen) })
            }
        }
    }
}
