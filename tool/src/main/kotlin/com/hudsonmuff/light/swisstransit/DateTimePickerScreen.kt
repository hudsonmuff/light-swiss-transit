package com.hudsonmuff.light.swisstransit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.thelightphone.sdk.LightScreen
import com.thelightphone.sdk.LightViewModel
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.gridUnitsAsDp
import com.thelightphone.sdk.ui.lightClickable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

class DateTimePickerViewModel(initial: LocalDateTime) : LightViewModel<LocalDateTime>() {
    private val _value = MutableStateFlow(initial)
    val value: StateFlow<LocalDateTime> = _value

    fun addDays(days: Long) {
        _value.value = _value.value.plusDays(days)
    }

    fun addHours(hours: Long) {
        _value.value = _value.value.plusHours(hours)
    }

    fun addMinutes(minutes: Long) {
        _value.value = _value.value.plusMinutes(minutes)
    }
}

class DateTimePickerScreen(
    sealedActivity: SealedLightActivity,
    private val initial: LocalDateTime?,
) : LightScreen<LocalDateTime, DateTimePickerViewModel>(sealedActivity) {

    override val viewModelClass = DateTimePickerViewModel::class.java
    override fun createViewModel() = DateTimePickerViewModel(initial ?: nextQuarterHour())


    @Composable
    override fun Content() {
        val value by viewModel.value.collectAsState()
        TransitScaffold(
            title = "Leave at",
            onBack = { goBack() },
            bottomItems = listOf(
                LightBarButton.Text(
                    "DONE",
                    onClick = { goBack(value) })
            ),
        ) {
            Stepper(
                label = dayLabel(value.toLocalDate(), LocalDate.now(SWISS_ZONE)),
                onMinus = { viewModel.addDays(-1) },
                onPlus = { viewModel.addDays(1) })
            Stepper(
                label = "%02d".format(value.hour),
                onMinus = { viewModel.addHours(-1) },
                onPlus = { viewModel.addHours(1) })
            Stepper(
                label = "%02d".format(value.minute),
                onMinus = { viewModel.addMinutes(-15) },
                onPlus = { viewModel.addMinutes(15) })
        }
    }
}

@Composable
private fun Stepper(
    label: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(end = 1f.gridUnitsAsDp(), bottom = 1f.gridUnitsAsDp()),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        LightText(
            text = "−",
            variant = LightTextVariant.Button,
            modifier = Modifier
                .lightClickable(onClick = onMinus)
                .padding(horizontal = 2f.gridUnitsAsDp(), vertical = 1f.gridUnitsAsDp())
        )
        LightText(
            text = label,
            variant = LightTextVariant.Copy,
        )
        LightText(
            text = "+",
            variant = LightTextVariant.Button,
            modifier = Modifier
                .lightClickable(onClick = onPlus)
                .padding(horizontal = 2f.gridUnitsAsDp(), vertical = 1f.gridUnitsAsDp())
        )
    }
}

internal fun nextQuarterHour(now: LocalDateTime = LocalDateTime.now(SWISS_ZONE)): LocalDateTime {
    val time = now.truncatedTo(ChronoUnit.MINUTES)
    return time.plusMinutes((15 - time.minute % 15).toLong())
}
