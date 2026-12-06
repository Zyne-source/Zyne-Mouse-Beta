package app.zyne.mouse.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.zyne.mouse.ui.theme.Zyne
import app.zyne.mouse.ui.theme.ZyneRadius
import app.zyne.mouse.ui.theme.ZyneShape
import app.zyne.mouse.ui.theme.ZyneType
import kotlin.math.roundToInt

/**
 * Geser sampai ujung untuk memulai. Alternatif tanpa geser: pembaca layar (ketuk dua kali) dan keyboard (Enter atau tombol tengah).
 */
@Composable
fun SwipeToStart(
    label: String,
    onComplete: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val shape = ZyneShape(ZyneRadius.pill)
    val handleSize = 72.dp
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(shape)
            .border(1.dp, Zyne.colors.border, shape),
    ) {
        val maxPx = with(LocalDensity.current) { (maxWidth - handleSize).toPx() }
        var offset by remember { mutableFloatStateOf(0f) }

        ZText(
            text = label,
            style = ZyneType.label,
            color = Zyne.colors.textMuted,
            modifier = Modifier.align(Alignment.Center),
        )

        Box(
            modifier = Modifier
                .offset { IntOffset(offset.roundToInt(), 0) }
                .size(handleSize, 56.dp)
                .clip(shape)
                .background(if (enabled) Zyne.colors.accent else Zyne.colors.surfaceInset)
                .semantics(mergeDescendants = true) {
                    contentDescription = label
                    role = Role.Button
                    onClick(label = label) {
                        if (enabled) onComplete()
                        true
                    }
                }
                .focusRing(shape)
                .onKeyEvent { event ->
                    val isConfirm = event.key == Key.Enter || event.key == Key.DirectionCenter || event.key == Key.NumPadEnter
                    if (enabled && isConfirm && event.type == KeyEventType.KeyUp) {
                        onComplete()
                        true
                    } else false
                }
                .focusable(enabled)
                .draggable(
                    enabled = enabled,
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta -> offset = (offset + delta).coerceIn(0f, maxPx) },
                    onDragStopped = {
                        val reached = offset >= maxPx * 0.9f
                        offset = 0f
                        if (reached) onComplete()
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = if (enabled) Zyne.colors.onAccent else Zyne.colors.textDisabled,
                    modifier = Modifier.size(32.dp),
                )
            }
        }
    }
}
