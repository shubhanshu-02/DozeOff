package com.dozeoff.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private val points = listOf(
    "What it does" to
        "When your sleep timer ends, DozeOff taps Power off, Force stop or Close all, whichever you chose.",
    "What it can see" to
        "Android's Accessibility service lets an app read the screen. DozeOff looks only for those buttons, and only after your timer ends.",
    "What it keeps" to
        "Nothing. It records and sends nothing, and has no internet permission.",
)

/** Google Play requires this to be shown, and agreed to, before asking for Accessibility. */
@Composable
fun ConsentScreen(restrictedHint: Boolean, onAgree: () -> Unit, onDecline: () -> Unit, onAppInfo: () -> Unit) {
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 28.dp)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(40.dp))
            Text("Let DozeOff press the button for you", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(12.dp))
            Text(
                "This uses Android's Accessibility service.",
                style = MaterialTheme.typography.bodyMedium,
                color = Grey,
            )
            points.forEach { (title, detail) ->
                Spacer(Modifier.height(22.dp))
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(detail, style = MaterialTheme.typography.bodyMedium, color = Grey)
            }
            Spacer(Modifier.height(28.dp))
            Text(
                "Next, open Installed apps, tap DozeOff and switch it on.",
                style = MaterialTheme.typography.bodyMedium,
                color = Amber,
            )
            if (restrictedHint) {
                TextButton(onAppInfo) {
                    Text("Switch greyed out? App info › ⋮ › Allow restricted settings", color = Grey)
                }
            }
        }
        PrimaryButton("I agree", onClick = onAgree)
        TextButton(onDecline, Modifier.align(Alignment.CenterHorizontally).fillMaxWidth()) {
            Text("Not now", color = Grey)
        }
    }
}
