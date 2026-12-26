package com.dozeoff.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** A permission the chosen action cannot work without. */
enum class Need { NOTIFICATION_ACCESS, ACCESSIBILITY }

/**
 * Asked for when Start is first tapped. Google Play requires saying what the access is used
 * for and getting a clear yes before opening the settings.
 */
@Composable
fun AccessSheet(
    need: Need,
    restrictedHint: Boolean,
    onAllow: () -> Unit,
    onDecline: () -> Unit,
    onAppInfo: () -> Unit,
) {
    val (title, detail) = when (need) {
        Need.ACCESSIBILITY -> "Allow Accessibility" to
            "DozeOff uses it to tap Power off, Force stop or Close all when your timer ends. Nothing on your screen is saved or sent."
        Need.NOTIFICATION_ACCESS -> "Allow notification access" to
            "DozeOff uses it to pause the app you picked. It never reads your notifications."
    }
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 28.dp).padding(bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        Text(detail, style = MaterialTheme.typography.bodyMedium, color = Grey, textAlign = TextAlign.Center)
        Spacer(Modifier.height(12.dp))
        PrimaryButton("Agree and continue", onClick = onAllow)
        TextButton(onDecline) { Text("Not now", color = Grey) }
        if (restrictedHint) {
            TextButton(onAppInfo) {
                Text("Switch greyed out? Open App info", style = MaterialTheme.typography.bodySmall, color = Grey)
            }
        }
    }
}
