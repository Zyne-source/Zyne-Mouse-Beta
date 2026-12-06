package app.zyne.mouse.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.zyne.mouse.ui.theme.Zyne
import app.zyne.mouse.ui.theme.ZyneRadius
import app.zyne.mouse.ui.theme.ZyneShape
import app.zyne.mouse.ui.theme.ZyneSpace
import app.zyne.mouse.ui.theme.dialogEnter
import app.zyne.mouse.ui.theme.rememberReduceMotion

/**
 * Dialog tengah dengan fade + skala 0.96 -> 1. Tutup: tombol Kembali, ketuk di luar, atau Esc.
 * Latar di belakangnya dikaburkan oleh ZyneApp saat dialog terbuka.
 */
@Composable
fun ZyneDialog(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val reduce = rememberReduceMotion()
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        AnimatedVisibility(visible = shown, enter = dialogEnter(reduce)) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(
                    modifier = modifier
                        .widthIn(max = 620.dp)
                        .fillMaxWidth(0.775f)
                        .fillMaxHeight(0.92f)
                        .clip(ZyneShape(ZyneRadius.dialog))
                        .background(Zyne.colors.surface)
                        .semantics { contentDescription = title }
                        .padding(ZyneSpace.xl)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(ZyneSpace.md),
                ) {
                    ZText(title, style = app.zyne.mouse.ui.theme.ZyneType.title)
                    content()
                }
            }
        }
    }
}
