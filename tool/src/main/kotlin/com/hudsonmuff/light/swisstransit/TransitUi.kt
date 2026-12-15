package com.hudsonmuff.light.swisstransit

import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.thelightphone.sdk.SimpleLightScreen
import com.thelightphone.sdk.textentry.LightTextEditResult
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightBottomBar
import com.thelightphone.sdk.ui.LightIcons
import com.thelightphone.sdk.ui.LightScrollView
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.LightTheme
import com.thelightphone.sdk.ui.LightThemeController
import com.thelightphone.sdk.ui.LightThemeTokens
import com.thelightphone.sdk.ui.LightTopBar
import com.thelightphone.sdk.ui.LightTopBarCenter
import com.thelightphone.sdk.ui.gridUnitsAsDp
import com.thelightphone.sdk.ui.lightClickable
import java.io.IOException

internal const val OFFLINE_MESSAGE =
    "Swiss Transit needs a network connection. Insert a data SIM or connect to Wi-Fi, then try again."

/** What a screen that fetches something is showing. */
sealed interface LoadState<out T> {
    data object Loading : LoadState<Nothing>
    data class Loaded<T>(val data: T) : LoadState<T>
    data class Failed(val message: String) : LoadState<Nothing>
}

internal fun Throwable.userMessage(): String = when (this) {
    is TransitApiException -> message ?: OFFLINE_MESSAGE
    is IOException -> OFFLINE_MESSAGE
    else -> if (cause is IOException) OFFLINE_MESSAGE else "Something went wrong loading the timetable. Please try again."
}

/**
 * The frame every Transit screen uses: Light theme, a top bar with an optional back arrow,
 * a body that fills the rest of the screen, and an optional bottom bar.
 * Put lists in [TransitList] so they scroll; put status text in [StatusMessage].
 */
@Composable
internal fun TransitScaffold(
    title: String,
    onBack: (() -> Unit)?,
    rightButton: LightBarButton? = null,
    bottomItems: List<LightBarButton>? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val themeColors by LightThemeController.colors.collectAsState()
    LightTheme(colors = themeColors) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(LightThemeTokens.colors.background),
        ) {
            LightTopBar(
                leftButton = onBack?.let {
                    LightBarButton.LightIcon(icon = LightIcons.BACK, onClick = it, contentDescription = "Back")
                },
                center = LightTopBarCenter.Text(title),
                rightButton = rightButton,
                modifier = Modifier.padding(bottom = 0.5f.gridUnitsAsDp()),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(start = 1f.gridUnitsAsDp()),
                content = content,
            )
            if (!bottomItems.isNullOrEmpty()) {
                LightBottomBar(items = bottomItems)
            }
        }
    }
}

/** Scrolling body for lists of rows; fills the space left in the scaffold. */
@Composable
internal fun ColumnScope.TransitList(content: @Composable ColumnScope.() -> Unit) {
    LightScrollView(
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth(),
        content = content,
    )
}

/** A tappable two-line row: main text, and an optional lighter detail line. */
@Composable
internal fun TransitRow(
    primary: String,
    secondary: String? = null,
    onClick: (() -> Unit)? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .let { if (onClick != null) it.lightClickable(onClick = onClick) else it }
            .padding(bottom = 1f.gridUnitsAsDp(), end = 1f.gridUnitsAsDp()),
    ) {
        LightText(
            text = primary,
            variant = LightTextVariant.Copy,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (!secondary.isNullOrBlank()) {
            LightText(
                text = secondary,
                variant = LightTextVariant.Detail,
                lighten = true,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun SectionLabel(text: String) {
    LightText(
        text = text,
        variant = LightTextVariant.Detail,
        lighten = true,
        modifier = Modifier.padding(top = 0.5f.gridUnitsAsDp(), bottom = 0.5f.gridUnitsAsDp()),
    )
}

/** Centered message used for loading, empty and error states. */
@Composable
internal fun ColumnScope.StatusMessage(text: String) {
    Box(
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .padding(end = 1f.gridUnitsAsDp()),
        contentAlignment = Alignment.Center,
    ) {
        LightText(text = text, variant = LightTextVariant.Copy, align = TextAlign.Center)
    }
}

/**
 * Asks for a station name, shows matching stations, and hands back the one the user taps.
 * Backing out at either step just returns to the calling screen.
 */
internal fun SimpleLightScreen<*>.pickStation(
    title: String,
    initialText: String = "",
    onPicked: (Station) -> Unit,
) {
    editText(
        title = title,
        text = initialText,
        singleLine = true,
        submitIcon = LightIcons.SEARCH,
    ) { result ->
        val query = (result as? LightTextEditResult.Submitted)?.text?.trim().orEmpty()
        if (query.isNotEmpty()) {
            // The SDK's own editor reports the result before it closes, so wait until it's gone
            // before opening the results; otherwise closing the editor pops the results instead.
            mainHandler.post {
                navigateTo({ StationResultsScreen(it, query) }) { station -> onPicked(station) }
            }
        }
    }
}

private val mainHandler = Handler(Looper.getMainLooper())
