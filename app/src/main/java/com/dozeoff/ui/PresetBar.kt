package com.dozeoff.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp

/** A glass track whose pill stretches toward the new choice: front edge first, back after. */
@Composable
fun PresetBar(options: List<Int>, selected: Int, onPick: (Int) -> Unit) {
    val index = options.indexOf(selected)
    // With a custom time the pill fades out where it last was.
    val last = remember { mutableIntStateOf(index.coerceAtLeast(0)) }
    if (index >= 0) last.intValue = index
    val shown by animateFloatAsState(if (index >= 0) 1f else 0f, label = "pill")

    val move = updateTransition(last.intValue, label = "glide")
    val leading = spring<Float>(dampingRatio = 0.75f, stiffness = 700f)
    val trailing = spring<Float>(dampingRatio = 0.85f, stiffness = 220f)
    val left by move.animateFloat({ if (targetState > initialState) trailing else leading }, "left") { it.toFloat() }
    val right by move.animateFloat({ if (targetState > initialState) leading else trailing }, "right") { it.toFloat() }

    Row(
        Modifier.fillMaxWidth().height(56.dp).glass(CircleShape, 0.7f).padding(5.dp)
            .drawBehind {
                val slot = size.width / options.size
                drawRoundRect(
                    White.copy(alpha = shown),
                    topLeft = Offset(left * slot, 0f),
                    size = Size(((right - left + 1) * slot).coerceAtLeast(size.height), size.height),
                    cornerRadius = CornerRadius(size.height / 2),
                )
            }
    ) {
        options.forEach { option ->
            val color by animateColorAsState(if (option == selected) Black else Grey, label = "text")
            Box(
                Modifier.weight(1f).fillMaxHeight().selectable(
                    selected = option == selected,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { onPick(option) },
                ),
                contentAlignment = Alignment.Center,
            ) {
                Text("$option", style = MaterialTheme.typography.titleMedium, color = color)
            }
        }
    }
}
