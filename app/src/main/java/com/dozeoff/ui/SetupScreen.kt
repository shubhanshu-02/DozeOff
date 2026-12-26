package com.dozeoff.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.dozeoff.R

private val steps = listOf(
    "Unlock developer options" to
        "In About phone (Samsung: Software information), tap Build number 7 times. Skip if already done.",
    "Turn on Wireless debugging" to
        "On Wi-Fi, switch it on in Developer options and tick Always allow on this network.",
    "Get a pairing code" to
        "Tap the words Wireless debugging, then Pair device with pairing code.",
    "Reply with the code" to
        "Keep it on screen, pull down your notifications and type it into DozeOff's.",
)

@Composable
fun SetupScreen(done: Boolean, onBack: () -> Unit, onAboutPhone: () -> Unit, onDeveloperOptions: () -> Unit) {
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 28.dp)) {
        IconButton(onBack, Modifier.padding(top = 4.dp)) { Icon(painterResource(R.drawable.ic_back), "Back") }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(8.dp))
            Text(if (done) "You're set" else "Set up once", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(8.dp))
            Text(
                "Android needs this before an app can close others or turn off the phone. Nothing leaves your phone.",
                style = MaterialTheme.typography.bodyMedium,
                color = Grey,
            )
            Spacer(Modifier.height(20.dp))
            steps.forEachIndexed { index, (title, detail) ->
                HorizontalDivider(color = Line)
                Row(Modifier.padding(vertical = 16.dp)) {
                    if (done) {
                        Icon(painterResource(R.drawable.ic_check), "Done", Modifier.width(36.dp).padding(end = 16.dp), tint = Grey)
                    } else {
                        Text("${index + 1}", Modifier.width(36.dp), style = MaterialTheme.typography.titleMedium, color = Grey)
                    }
                    Column {
                        Text(title, style = MaterialTheme.typography.titleMedium)
                        Text(detail, style = MaterialTheme.typography.bodySmall, color = Grey)
                        if (index == 0 && !done) {
                            TextButton(onAboutPhone) { Text("Open About phone") }
                        }
                    }
                }
            }
        }
        PrimaryButton(if (done) "Done" else "Open developer options") {
            if (done) onBack() else onDeveloperOptions()
        }
        if (done) {
            TextButton(onDeveloperOptions, Modifier.align(Alignment.CenterHorizontally)) {
                Text("Pair again", color = Grey)
            }
        }
    }
}
