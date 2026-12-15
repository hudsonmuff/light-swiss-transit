package com.hudsonmuff.light.swisstransit

import androidx.compose.runtime.Composable
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.SimpleLightScreen

/** Step-by-step view of one connection. */
class ConnectionDetailScreen(
    sealedActivity: SealedLightActivity,
    private val connection: Connection,
) : SimpleLightScreen<Unit>(sealedActivity) {

    @Composable
    override fun Content() {
        TransitScaffold(
            title = connection.summaryPrimary(),
            onBack = { goBack() },
        ) {
            TransitList {
                val summary = listOf(durationLabel(connection.duration), transfersLabel(connection.transfers))
                    .filter { it.isNotEmpty() }
                    .joinToString(" · ")
                if (summary.isNotEmpty()) SectionLabel(summary)
                connection.legRows().forEach { leg -> TransitRow(primary = leg.primary, secondary = leg.secondary) }
            }
        }
    }
}
