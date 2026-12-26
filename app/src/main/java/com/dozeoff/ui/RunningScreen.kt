package com.dozeoff.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dozeoff.Action

data class RunningState(
    val remaining: String,
    /** Share of the timer still to run. */
    val fraction: Float,
    val endsAt: String,
    val action: Action,
    val appLabel: String?,
)

@Composable
fun RunningScreen(state: RunningState, onExtend: () -> Unit, onCancel: () -> Unit) {
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(16.dp))
        Column(Modifier.fillMaxWidth()) { Wordmark() }
        Spacer(Modifier.weight(1f))
        LiquidOrb(level = state.fraction) {
            Text(
                state.remaining,
                style = MaterialTheme.typography.displayLarge,
                fontSize = if (state.remaining.length > 5) 52.sp else 68.sp,
                fontWeight = FontWeight(200),
            )
        }
        Spacer(Modifier.height(28.dp))
        Text(
            listOfNotNull(state.action.label, state.appLabel.takeIf { state.action.needsApp })
                .joinToString(" · "),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Text("at ${state.endsAt}", style = MaterialTheme.typography.bodyMedium, color = Grey)
        Spacer(Modifier.weight(1f))
        GlassButton("+10 minutes", onClick = onExtend)
        HoldButton("Hold to cancel", Modifier.padding(vertical = 12.dp), onCancel)
    }
}
