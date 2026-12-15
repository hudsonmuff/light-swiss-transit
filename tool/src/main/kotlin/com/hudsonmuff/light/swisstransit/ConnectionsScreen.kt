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
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime

class ConnectionsViewModel(
    private val from: Station,
    private val to: Station,
    private val after: LocalDateTime? = null,
) : LightViewModel<Unit>() {
    private val api = TransitApi()

    private val _state = MutableStateFlow<LoadState<List<Connection>>>(LoadState.Loading)
    val state: StateFlow<LoadState<List<Connection>>> = _state

    private val _loadingMore = MutableStateFlow(false)
    val loadingMore: StateFlow<Boolean> = _loadingMore

    init {
        load()
    }

    fun load() {
        _state.value = LoadState.Loading
        viewModelScope.launch(Dispatchers.IO) {
            _state.value = runCatching { api.connections(from, to, after) }.fold(
                onSuccess = { LoadState.Loaded(it) },
                onFailure = { LoadState.Failed(it.userMessage()) },
            )
        }
    }

    /** Adds the connections leaving after the last one shown. */
    fun loadLater() {
        val current = (_state.value as? LoadState.Loaded)?.data ?: return
        val lastDeparture = current.lastOrNull()?.from?.departureEpochSeconds() ?: return
        if (_loadingMore.value) return
        _loadingMore.value = true
        viewModelScope.launch(Dispatchers.IO) {
            val after = LocalDateTime.ofInstant(Instant.ofEpochSecond(lastDeparture + 60), SWISS_ZONE)
            runCatching { api.connections(from, to, after = after) }
                .onSuccess { more ->
                    _state.value = LoadState.Loaded(mergeConnections(current, more))
                }
            _loadingMore.value = false
        }
    }

    override fun onCleared() {
        api.close()
        super.onCleared()
    }
}

/** Connections between two stations, earliest first. */
class ConnectionsScreen(
    sealedActivity: SealedLightActivity,
    private val from: Station,
    private val to: Station,
    private val after: LocalDateTime? = null,
) : LightScreen<Unit, ConnectionsViewModel>(sealedActivity) {

    override val viewModelClass = ConnectionsViewModel::class.java

    override fun createViewModel() = ConnectionsViewModel(from, to, after)

    @Composable
    override fun Content() {
        val state by viewModel.state.collectAsState()
        val loadingMore by viewModel.loadingMore.collectAsState()
        val bottom = when (state) {
            is LoadState.Loaded -> listOf(
                LightBarButton.Text(
                    text = if (loadingMore) "LOADING…" else "LATER",
                    enabled = !loadingMore,
                    onClick = viewModel::loadLater,
                ),
            )
            is LoadState.Failed -> listOf(LightBarButton.Text("TRY AGAIN", onClick = viewModel::load))
            LoadState.Loading -> null
        }
        TransitScaffold(
            title = "${from.name} → ${to.name}",
            onBack = { goBack() },
            bottomItems = bottom,
        ) {
            when (val s = state) {
                LoadState.Loading -> StatusMessage("Finding connections…")
                is LoadState.Failed -> StatusMessage(s.message)
                is LoadState.Loaded ->
                    if (s.data.isEmpty()) {
                        StatusMessage("No connections found.")
                    } else {
                        TransitList {
                            if (after != null) SectionLabel(leavingLabel(after, LocalDate.now(SWISS_ZONE)))
                            s.data.forEach { connection ->
                                TransitRow(
                                    primary = connection.summaryPrimary(),
                                    secondary = connection.summarySecondary(),
                                    onClick = { navigateTo({ ConnectionDetailScreen(it, connection) }) },
                                )
                            }
                        }
                    }
            }
        }
    }
}
