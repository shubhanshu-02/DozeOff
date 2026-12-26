package com.dozeoff.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.IconButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dozeoff.Action
import com.dozeoff.AppEntry
import com.dozeoff.R

@Composable
fun AppIcon(packageName: String, size: Dp = 36.dp) {
    val context = LocalContext.current
    val image = remember(packageName) {
        runCatching {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            val bitmap = Bitmap.createBitmap(132, 132, Bitmap.Config.ARGB_8888)
            drawable.setBounds(0, 0, 132, 132)
            drawable.draw(Canvas(bitmap))
            bitmap.asImageBitmap()
        }.getOrNull()
    }
    Box(Modifier.size(size)) {
        if (image != null) Image(image, null, Modifier.size(size))
    }
}

/** A search button that unrolls into a field, pushing the title aside. */
@Composable
private fun SearchHeader(title: String, query: String, onQuery: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 24.dp).height(52.dp)) {
        val width by animateDpAsState(
            if (open) maxWidth else 48.dp, spring(dampingRatio = 0.8f, stiffness = 350f), label = "search",
        )
        val fade by animateFloatAsState(if (open) 0f else 1f, label = "title")
        Text(
            title,
            Modifier.align(Alignment.CenterStart).graphicsLayer { alpha = fade; translationX = (fade - 1) * 80.dp.toPx() },
            style = MaterialTheme.typography.titleLarge,
        )
        Row(
            Modifier.align(Alignment.CenterEnd).width(width).height(48.dp).glass(CircleShape),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton({ open = true }) { Icon(painterResource(R.drawable.ic_search), "Search apps") }
            if (open) {
                BasicTextField(
                    query, onQuery,
                    Modifier.weight(1f).focusRequester(focus),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = White),
                    cursorBrush = SolidColor(White),
                    singleLine = true,
                    decorationBox = { field ->
                        if (query.isEmpty()) Text("Search apps", color = Grey)
                        field()
                    },
                )
                IconButton({ open = false; onQuery("") }) {
                    Icon(painterResource(R.drawable.ic_close), "Close search", tint = Grey)
                }
                LaunchedEffect(Unit) { focus.requestFocus() }
            }
        }
    }
}

/** [mediaCount] is how many apps at the start of [apps] play music or video. */
@Composable
fun AppSheet(apps: List<AppEntry>, mediaCount: Int, onPick: (AppEntry) -> Unit) {
    var query by remember { mutableStateOf("") }
    val matches = apps.withIndex().filter { it.value.label.contains(query.trim(), ignoreCase = true) }

    @Composable
    fun Entry(app: AppEntry) {
        Row(
            Modifier.fillMaxWidth().clickable { onPick(app) }.padding(horizontal = 28.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIcon(app.packageName)
            Spacer(Modifier.size(14.dp))
            Text(app.label, style = MaterialTheme.typography.bodyLarge)
        }
    }

    @Composable
    fun Section(text: String) = Text(
        text,
        Modifier.padding(start = 28.dp, top = 16.dp, bottom = 4.dp),
        style = MaterialTheme.typography.labelLarge,
        color = Grey,
    )

    Column {
        SearchHeader("Choose an app", query) { query = it }
        Spacer(Modifier.height(4.dp))
        LazyColumn {
            val media = matches.filter { it.index < mediaCount }
            val others = matches.filter { it.index >= mediaCount }
            if (media.isNotEmpty()) {
                item { Section("Music and video") }
                items(media) { Entry(it.value) }
            }
            if (others.isNotEmpty()) {
                item { Section("Other apps") }
                items(others) { Entry(it.value) }
            }
        }
    }
}

@Composable
fun TimeDialog(minutes: Int, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    var text by remember { mutableStateOf(minutes.toString()) }
    val value = text.toIntOrNull()?.takeIf { it in 1..720 }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Set a time") },
        text = {
            OutlinedTextField(
                text, { text = it.filter(Char::isDigit).take(3) },
                label = { Text("Minutes (1 to 720)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                isError = value == null,
            )
        },
        confirmButton = { TextButton({ value?.let(onPick) }, enabled = value != null) { Text("Set") } },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } },
    )
}
