package com.hudsonmuff.light.swisstransit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewModelScope
import com.thelightphone.sdk.LightScreen
import com.thelightphone.sdk.LightViewModel
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.ui.LightBarButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class StationResultsViewModel(private val query: String) : LightViewModel<Station>() {
    private val api = TransitApi()

    private val _state = MutableStateFlow<LoadState<List<Station>>>(LoadState.Loading)
    val state: StateFlow<LoadState<List<Station>>> = _state

    init {
        load()
    }

    fun load() {
        _state.value = LoadState.Loading
        viewModelScope.launch(Dispatchers.IO) {
            _state.value = runCatching { api.searchStations(query) }.fold(
                onSuccess = { LoadState.Loaded(it) },
                onFailure = { LoadState.Failed(it.userMessage()) },
            )
        }
    }

    override fun onCleared() {
        api.close()
        super.onCleared()
    }
}

/** Matching stations for a search. Tapping one returns it to the screen that opened this. */
class StationResultsScreen(
    sealedActivity: SealedLightActivity,
    private val query: String,
) : LightScreen<Station, StationResultsViewModel>(sealedActivity) {

    override val viewModelClass = StationResultsViewModel::class.java

    override fun createViewModel() = StationResultsViewModel(query)

    @Composable
    override fun Content() {
        val state by viewModel.state.collectAsState()
        TransitScaffold(
            title = "Stations",
            onBack = { goBack() },
            bottomItems = (state as? LoadState.Failed)?.let {
                listOf(LightBarButton.Text("TRY AGAIN", onClick = viewModel::load))
            },
        ) {
            when (val s = state) {
                LoadState.Loading -> StatusMessage("Searching…")
                is LoadState.Failed -> StatusMessage(s.message)
                is LoadState.Loaded ->
                    if (s.data.isEmpty()) {
                        StatusMessage("No stations found for \"$query\".")
                    } else {
                        TransitList {
                            s.data.forEach { station ->
                                TransitRow(primary = station.name, onClick = { goBack(station) })
                            }
                        }
                    }
            }
        }
    }
}
