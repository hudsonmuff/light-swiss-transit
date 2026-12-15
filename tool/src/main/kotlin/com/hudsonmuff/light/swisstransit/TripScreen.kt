package com.hudsonmuff.light.swisstransit

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewModelScope
import com.thelightphone.sdk.LightScreen
import com.thelightphone.sdk.LightViewModel
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextField
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.gridUnitsAsDp
import com.thelightphone.sdk.ui.lightClickable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

class TripViewModel(private val store: TransitStore) : LightViewModel<Unit>() {
    private val _from = MutableStateFlow<Station?>(null)
    val from: StateFlow<Station?> = _from

    private val _to = MutableStateFlow<Station?>(null)
    val to: StateFlow<Station?> = _to

    private val _after = MutableStateFlow<LocalDateTime?>(null)
    val after: StateFlow<LocalDateTime?> = _after

    init {
        // start from the last trip searched, which is usually the commute
        viewModelScope.launch {
            val (lastFrom, lastTo) = store.lastTrip()
            if (_from.value == null) _from.value = lastFrom
            if (_to.value == null) _to.value = lastTo
        }
    }

    fun setFrom(station: Station) {
        _from.value = station
        persist()
    }

    fun setTo(station: Station) {
        _to.value = station
        persist()
    }

    fun setAfter(localDateTime: LocalDateTime) {
        _after.value = localDateTime
    }

    fun clearAfter() {
        _after.value = null
    }

    fun swap() {
        val oldFrom = _from.value
        _from.value = _to.value
        _to.value = oldFrom
        persist()
    }

    private fun persist() {
        viewModelScope.launch { store.saveTrip(_from.value, _to.value) }
    }
}

/** Pick two stations and search connections between them, leaving now. */
class TripScreen(sealedActivity: SealedLightActivity) :
    LightScreen<Unit, TripViewModel>(sealedActivity) {

    override val viewModelClass = TripViewModel::class.java

    override fun createViewModel() = TripViewModel(TransitStore(lightContext.dataStore))

    @Composable
    override fun Content() {
        val from by viewModel.from.collectAsState()
        val to by viewModel.to.collectAsState()
        val after by viewModel.after.collectAsState()
        val canSearch = from != null && to != null && from?.id != to?.id

        TransitScaffold(
            title = "Trip",
            onBack = { goBack() },
            bottomItems = listOf(
                LightBarButton.Text(
                    text = "SEARCH",
                    enabled = canSearch,
                    onClick = {
                        val a = from
                        val b = to
                        val c = after
                        if (a != null && b != null) navigateTo({ ConnectionsScreen(it, a, b, c) })
                    },
                ),
            ),
        ) {
            val fieldSpacing = Modifier.padding(end = 1f.gridUnitsAsDp(), bottom = 1f.gridUnitsAsDp())
            LightTextField(
                label = "From:",
                value = from?.name.orEmpty(),
                placeholder = "Station",
                onClick = { pickStation(title = "From") { viewModel.setFrom(it) } },
                modifier = fieldSpacing,
            )
            LightTextField(
                label = "To:",
                value = to?.name.orEmpty(),
                placeholder = "Station",
                onClick = { pickStation(title = "To") { viewModel.setTo(it) } },
                modifier = fieldSpacing,
            )
            if (from != null || to != null) {
                LightText(
                    text = "Swap",
                    variant = LightTextVariant.Copy,
                    underline = true,
                    modifier = Modifier
                        .lightClickable(onClick = viewModel::swap)
                        .padding(bottom = 1f.gridUnitsAsDp()),
                )
            }
            LightTextField(
                label = "When:",
                value = whenLabel(after, LocalDate.now(SWISS_ZONE)),
                placeholder = "",
                onClick = { navigateTo({ DateTimePickerScreen(it, after) }) { picked -> viewModel.setAfter(picked) } },
                modifier = fieldSpacing,
            )
            if (after != null) {
                LightText(
                    text = "Leave now",
                    variant = LightTextVariant.Copy,
                    underline = true,
                    modifier = Modifier
                        .lightClickable(onClick = viewModel::clearAfter)
                        .padding(bottom = 1f.gridUnitsAsDp()),
                )
            }
        }
    }
}
