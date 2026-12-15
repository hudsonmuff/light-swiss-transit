package com.hudsonmuff.light.swisstransit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewModelScope
import com.thelightphone.sdk.LightScreen
import com.thelightphone.sdk.LightViewModel
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.SimpleLightScreen
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightIcons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val REFRESH_EVERY_MS = 60_000L

class DeparturesViewModel(
    private val station: Station,
    private val store: TransitStore,
) : LightViewModel<Unit>() {
    private val api = TransitApi()

    private val _state = MutableStateFlow<LoadState<List<DepartureRow>>>(LoadState.Loading)
    val state: StateFlow<LoadState<List<DepartureRow>>> = _state

    private val _saved = MutableStateFlow(false)
    val saved: StateFlow<Boolean> = _saved

    private var refreshJob: Job? = null

    init {
        viewModelScope.launch { _saved.value = store.isSaved(station) }
    }

    // Live times while the screen is open; nothing runs in the background once it's closed.
    override fun onScreenShow(screen: SimpleLightScreen<Unit>) {
        super.onScreenShow(screen)
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch(Dispatchers.IO) {
            while (isActive) {
                fetch(showLoading = _state.value !is LoadState.Loaded)
                delay(REFRESH_EVERY_MS)
            }
        }
    }

    override fun onScreenHide(screen: SimpleLightScreen<Unit>) {
        refreshJob?.cancel()
        super.onScreenHide(screen)
    }

    fun refresh() {
        viewModelScope.launch(Dispatchers.IO) { fetch(showLoading = true) }
    }

    fun toggleSaved() {
        viewModelScope.launch { _saved.value = store.toggleSaved(station) }
    }

    private suspend fun fetch(showLoading: Boolean) {
        if (showLoading) _state.value = LoadState.Loading
        val result = runCatching { api.departures(station) }
        val now = System.currentTimeMillis() / 1000
        result.fold(
            onSuccess = { entries -> _state.value = LoadState.Loaded(entries.map { it.toRow(now) }) },
            onFailure = { error ->
                // keep showing the last good board if a background refresh fails
                if (_state.value !is LoadState.Loaded || showLoading) {
                    _state.value = LoadState.Failed(error.userMessage())
                }
            },
        )
    }

    override fun onCleared() {
        refreshJob?.cancel()
        api.close()
        super.onCleared()
    }
}

/** The next departures from one station: trains, trams, buses and boats. */
class DeparturesScreen(
    sealedActivity: SealedLightActivity,
    private val station: Station,
) : LightScreen<Unit, DeparturesViewModel>(sealedActivity) {

    override val viewModelClass = DeparturesViewModel::class.java

    override fun createViewModel() = DeparturesViewModel(station, TransitStore(lightContext.dataStore))

    @Composable
    override fun Content() {
        val state by viewModel.state.collectAsState()
        val saved by viewModel.saved.collectAsState()
        TransitScaffold(
            title = station.name,
            onBack = { goBack() },
            rightButton = LightBarButton.LightIcon(
                icon = if (saved) LightIcons.STAR else LightIcons.STAR_OUTLINE,
                onClick = viewModel::toggleSaved,
                contentDescription = if (saved) "Remove from saved" else "Save station",
            ),
            bottomItems = listOf(
                LightBarButton.LightIcon(
                    icon = LightIcons.REFRESH,
                    onClick = viewModel::refresh,
                    contentDescription = "Refresh",
                ),
            ),
        ) {
            when (val s = state) {
                LoadState.Loading -> StatusMessage("Loading departures…")
                is LoadState.Failed -> StatusMessage(s.message)
                is LoadState.Loaded ->
                    if (s.data.isEmpty()) {
                        StatusMessage("No departures in the next hours.")
                    } else {
                        TransitList {
                            s.data.forEach { row -> TransitRow(primary = row.primary, secondary = row.secondary) }
                        }
                    }
            }
        }
    }
}
