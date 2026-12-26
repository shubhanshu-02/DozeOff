package com.dozeoff.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dozeoff.Action
import com.dozeoff.AppEntry
import com.dozeoff.R

/** What still has to be done before the chosen action can work. */
enum class Need { NOTHING, NOTIFICATION_ACCESS, ACCESSIBILITY }

data class HomeState(
    val minutes: Int,
    val endsAt: String,
    val action: Action,
    val app: AppEntry?,
    val need: Need,
    val showRestrictedHint: Boolean = false,
)

class HomeEvents(
    val minutes: (Int) -> Unit = {},
    val customTime: () -> Unit = {},
    val chooseAction: (Rect) -> Unit = {},
    val chooseApp: () -> Unit = {},
    val fix: () -> Unit = {},
    val appInfo: () -> Unit = {},
    val start: () -> Unit = {},
)

private val presets = listOf(15, 30, 45, 60)

@Composable
fun Wordmark() = Text(
    "DozeOff",
    style = MaterialTheme.typography.titleSmall,
    fontWeight = FontWeight.Medium,
    color = Grey,
    letterSpacing = 1.sp,
)

/** The one solid button on each screen. */
@Composable
fun PrimaryButton(text: String, enabled: Boolean = true, onClick: () -> Unit) = Button(
    onClick, Modifier.fillMaxWidth().padding(vertical = 12.dp).height(58.dp), enabled = enabled,
) {
    Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
}

@Composable
fun HomeScreen(state: HomeState, events: HomeEvents) {
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 28.dp)) {
        Spacer(Modifier.height(16.dp))
        Wordmark()

        BoxWithConstraints(Modifier.weight(1f)) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).fillMaxWidth().heightIn(min = maxHeight),
                verticalArrangement = Arrangement.SpaceEvenly,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                TimePicker(state, events)
                Settings(state, events)
            }
        }

        Notice(state, events)
        PrimaryButton(
            when (state.need) {
                Need.NOTIFICATION_ACCESS -> "Allow access"
                Need.ACCESSIBILITY -> "Set up"
                else -> "Start"
            },
            onClick = if (state.need == Need.NOTHING) events.start else events.fix,
        )
    }
}

@Composable
private fun TimePicker(state: HomeState, events: HomeEvents) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Ring(
            fraction = state.minutes.toFloat() / DIAL_MAX,
            size = 272.dp,
            value = state.minutes,
            onDrag = events.minutes,
        ) {
            Column(
                Modifier.clip(CircleShape)
                    .clickable(onClickLabel = "Type a time", onClick = events.customTime)
                    .padding(horizontal = 28.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "${state.minutes}",
                    style = MaterialTheme.typography.displayLarge,
                    fontSize = 88.sp, lineHeight = 96.sp, fontWeight = FontWeight(200),
                )
                Text("minutes", style = MaterialTheme.typography.bodyMedium, color = Grey)
            }
        }
        Spacer(Modifier.height(4.dp))
        Text("Ends at ${state.endsAt}", style = MaterialTheme.typography.bodyMedium, color = Grey)
        Spacer(Modifier.height(20.dp))
        PresetBar(presets, state.minutes, events.minutes)
    }
}

@Composable
private fun Settings(state: HomeState, events: HomeEvents) {
    // Where the first row is, so the menu can grow out of it.
    var row by remember { mutableStateOf(Rect.Zero) }
    Column(Modifier.padding(top = 12.dp).glass(RoundedCornerShape(24.dp), 0.7f)) {
        Setting(
            "Then", state.action.label, { events.chooseAction(row) },
            Modifier.onGloballyPositioned { row = it.boundsInRoot() },
        )
        if (state.action.needsApp) {
            HorizontalDivider(Modifier.padding(horizontal = 20.dp), color = Line)
            Setting("App", state.app?.label ?: "Choose", events.chooseApp, app = state.app)
        }
    }
}

@Composable
private fun Setting(
    name: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    app: AppEntry? = null,
) {
    Row(
        modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(name, style = MaterialTheme.typography.bodyLarge, color = Grey)
        Text(
            value,
            Modifier.weight(1f).padding(start = 16.dp, end = 4.dp),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.End,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (app != null) {
            Spacer(Modifier.width(6.dp))
            AppIcon(app.packageName, 24.dp)
        }
        Icon(painterResource(R.drawable.ic_chevron), null, Modifier.size(20.dp), tint = Grey)
    }
}

/** A short line above the button when something needs attention. */
@Composable
private fun Notice(state: HomeState, events: HomeEvents) {
    val message = when (state.need) {
        Need.NOTIFICATION_ACCESS ->
            "Pausing another app needs notification access. DozeOff never reads your notifications."
        Need.ACCESSIBILITY -> "This needs one switch in your phone's settings."
        Need.NOTHING -> null
    }
    // What can still stop the action when the time comes.
    val limit = when (state.action) {
        Action.CLOSE_APP, Action.CLOSE_RECENTS ->
            "If the phone is locked when time is up, DozeOff only pauses."
        Action.POWER_OFF -> "Some phones ask you to unlock before turning off."
        else -> null
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (message != null) {
            Text(message, style = MaterialTheme.typography.bodySmall, color = Amber, textAlign = TextAlign.Center)
        }
        if (state.need == Need.NOTIFICATION_ACCESS && state.showRestrictedHint) {
            TextButton(events.appInfo) {
                Text("Switch greyed out? App info › ⋮ › Allow restricted settings", color = Grey, textAlign = TextAlign.Center)
            }
        }
        if (state.need == Need.NOTHING && limit != null) {
            Text(limit, style = MaterialTheme.typography.bodySmall, color = Grey, textAlign = TextAlign.Center)
        }
    }
}
