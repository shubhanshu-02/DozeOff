package com.dozeoff.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.dozeoff.Action
import com.dozeoff.R

/** The list of actions, growing out of the row at [anchor] that was tapped. */
@Composable
fun ActionMenu(anchor: Rect, selected: Action, onPick: (Action) -> Unit, onDismiss: () -> Unit) {
    BackHandler(onBack = onDismiss)
    val state = remember { MutableTransitionState(false).apply { targetState = true } }
    val grow by rememberTransition(state, label = "menu").animateFloat(
        transitionSpec = { spring(dampingRatio = 0.72f, stiffness = 420f) }, label = "grow",
    ) { if (it) 1f else 0f }

    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier.fillMaxSize()
                .background(Color.Black.copy(alpha = (0.55f * grow).coerceIn(0f, 1f)))
                .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
        )
        var height by remember { mutableIntStateOf(0) }
        val density = LocalDensity.current
        val margin = with(density) { 40.dp.toPx() }
        // Ends where the row ends, unless that would push it off the top.
        val top = (anchor.bottom - height).coerceAtLeast(margin)
        val origin = if (height == 0) 1f else ((anchor.center.y - top) / height).coerceIn(0f, 1f)
        Column(
            Modifier.padding(horizontal = 20.dp)
                .offset { IntOffset(0, top.toInt()) }
                .onSizeChanged { height = it.height }
                .graphicsLayer {
                    transformOrigin = TransformOrigin(0.5f, origin)
                    scaleX = 0.88f + 0.12f * grow
                    scaleY = 0.2f + 0.8f * grow
                    alpha = if (height == 0) 0f else grow.coerceIn(0f, 1f)
                }
                .clip(RoundedCornerShape(28.dp))
                .background(Color(0xE6101014))
                .glass(RoundedCornerShape(28.dp))
                .verticalScroll(rememberScrollState())
                .padding(vertical = 8.dp)
        ) {
            Action.entries.forEach { action ->
                Row(
                    Modifier.fillMaxWidth().clickable { onPick(action) }.padding(horizontal = 22.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(action.label, style = MaterialTheme.typography.titleMedium)
                        Text(
                            action.description + if (action.needsPresser) " · needs setup" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = Grey,
                        )
                    }
                    if (action == selected) Icon(painterResource(R.drawable.ic_check), "Selected")
                }
            }
        }
    }
}
