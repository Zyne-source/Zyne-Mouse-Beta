package app.zyne.mouse.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.zyne.mouse.ui.theme.Zyne
import app.zyne.mouse.ui.theme.ZyneRadius
import app.zyne.mouse.ui.theme.ZyneSpace
import app.zyne.mouse.ui.theme.ZyneType

@Composable
fun ZText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = ZyneType.body,
    color: Color = Zyne.colors.text,
    maxLines: Int = Int.MAX_VALUE,
) {
    Text(text = text, modifier = modifier, style = style, color = color, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
}

/** Cincin fokus 2 dp untuk pengguna keyboard fisik. Pasang sebelum clickable. */
fun Modifier.focusRing(shape: Shape): Modifier = composed {
    var focused by remember { mutableStateOf(false) }
    this
        .onFocusChanged { focused = it.isFocused }
        .then(if (focused) Modifier.border(2.dp, Zyne.colors.accent, shape) else Modifier)
}

fun Modifier.zClickable(
    shape: Shape,
    role: Role = Role.Button,
    label: String? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
): Modifier = this
    .focusRing(shape)
    .clip(shape)
    .clickable(enabled = enabled, role = role, onClickLabel = label, onClick = onClick)

/** Pil. Kalau bisa diketuk, area sentuhnya minimal 48 dp walau tampilannya lebih kecil. */
@Composable
fun Pill(
    container: Color,
    modifier: Modifier = Modifier,
    description: String? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val shape = RoundedCornerShape(ZyneRadius.pill)
    val visible = @Composable {
        Row(
            modifier = Modifier
                .height(32.dp)
                .clip(shape)
                .background(container)
                .padding(horizontal = ZyneSpace.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ZyneSpace.sm),
            content = content,
        )
    }
    val sem = if (description != null) Modifier.semantics { contentDescription = description } else Modifier
    if (onClick != null) {
        Box(
            modifier = modifier
                .defaultMinSize(minHeight = ZyneSpace.touchMin)
                .then(sem)
                .zClickable(shape, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) { visible() }
    } else {
        Box(modifier = modifier.then(sem), contentAlignment = Alignment.Center) { visible() }
    }
}

@Composable
fun ZCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(ZyneRadius.card))
            .background(Zyne.colors.surface)
            .padding(ZyneSpace.cardPadding),
        verticalArrangement = Arrangement.spacedBy(ZyneSpace.xs),
    ) {
        if (title != null) {
            ZText(title, style = ZyneType.caption, color = Zyne.colors.textMuted, modifier = Modifier.padding(bottom = ZyneSpace.xs))
        }
        content()
    }
}

@Composable
fun ZButton(
    text: String,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(ZyneRadius.button)
    val bg = when {
        !enabled -> Zyne.colors.surfaceInset
        primary -> Zyne.colors.accent
        else -> Zyne.colors.surfaceInset
    }
    val fg = when {
        !enabled -> Zyne.colors.textDisabled
        primary -> Zyne.colors.onAccent
        else -> Zyne.colors.text
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = ZyneSpace.touchMin)
            .zClickable(shape, enabled = enabled, onClick = onClick)
            .background(bg),
        contentAlignment = Alignment.Center,
    ) {
        ZText(text, style = ZyneType.title, color = fg)
    }
}

/** Satu baris di kartu: label di kiri, nilai redup dan panah di kanan. Tinggi 48 dp. */
@Composable
fun ListRow(
    label: String,
    modifier: Modifier = Modifier,
    value: String? = null,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(ZyneRadius.chip)
    val base = modifier
        .fillMaxWidth()
        .defaultMinSize(minHeight = ZyneSpace.rowHeight)
    val clickable = if (onClick != null) base.zClickable(shape, enabled = enabled, onClick = onClick) else base
    Row(
        modifier = clickable.padding(horizontal = ZyneSpace.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        ZText(label, color = if (enabled) Zyne.colors.text else Zyne.colors.textDisabled)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ZyneSpace.sm)) {
            if (value != null) ZText(value, style = ZyneType.label, color = Zyne.colors.textMuted)
            if (onClick != null) ZText("›", style = ZyneType.title, color = Zyne.colors.textMuted)
        }
    }
}

@Composable
fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        ZText(label, style = ZyneType.label, color = Zyne.colors.textMuted)
        ZText(value, style = ZyneType.label, maxLines = 1)
    }
}

data class SegmentOption(val label: String, val locked: Boolean = false)

/** Dua atau lebih pilihan. Pilihan terkunci tampil dengan gembok dan tetap bisa diketuk untuk memberi tahu alasannya. */
@Composable
fun Segmented(
    options: List<SegmentOption>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onLockedTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(ZyneRadius.pill)
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ZyneSpace.sm)) {
        options.forEachIndexed { index, option ->
            val selected = index == selectedIndex && !option.locked
            val bg = if (selected) Zyne.colors.accent else Zyne.colors.surfaceInset
            val fg = when {
                selected -> Zyne.colors.onAccent
                option.locked -> Zyne.colors.textDisabled
                else -> Zyne.colors.textMuted
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = ZyneSpace.touchMin)
                    .semantics {
                        role = Role.RadioButton
                        this.selected = selected
                        if (option.locked) stateDescription = "Terkunci, perlu premium"
                    }
                    .zClickable(shape, role = Role.RadioButton) { if (option.locked) onLockedTap() else onSelect(index) }
                    .background(bg),
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ZyneSpace.sm)) {
                    if (option.locked) Icon(Icons.Filled.Lock, contentDescription = null, tint = fg, modifier = Modifier.size(14.dp))
                    ZText(option.label, style = ZyneType.label, color = fg)
                }
            }
        }
    }
}

@Composable
fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    range: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    steps: Int = 0,
    hint: String? = null,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            ZText(label, style = ZyneType.title)
            ZText(valueText, style = ZyneType.label, color = Zyne.colors.accent)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = Zyne.colors.accent,
                activeTrackColor = Zyne.colors.accent,
                inactiveTrackColor = Zyne.colors.surfaceInset,
            ),
            modifier = Modifier.semantics { stateDescription = valueText },
        )
        if (hint != null) ZText(hint, style = ZyneType.caption, color = Zyne.colors.textMuted)
    }
}

@Composable
fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = ZyneSpace.rowHeight),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f).padding(end = ZyneSpace.md)) {
            ZText(label, style = ZyneType.title)
            if (description != null) ZText(description, style = ZyneType.caption, color = Zyne.colors.textMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Zyne.colors.onAccent,
                checkedTrackColor = Zyne.colors.accent,
                uncheckedThumbColor = Zyne.colors.textMuted,
                uncheckedTrackColor = Zyne.colors.surfaceInset,
                uncheckedBorderColor = Zyne.colors.border,
            ),
        )
    }
}

@Composable
fun StatChip(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(ZyneRadius.chip))
            .background(Zyne.colors.accentContainer)
            .padding(vertical = ZyneSpace.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ZText(label, style = ZyneType.caption, color = Zyne.colors.textMuted)
        ZText(value, style = ZyneType.title, maxLines = 1)
    }
}

@Composable
fun StatusChip(text: String, ok: Boolean) {
    val bg = if (ok) Zyne.colors.statusOkBg else Zyne.colors.surfaceInset
    val fg = if (ok) Zyne.colors.statusOkText else Zyne.colors.danger
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(ZyneRadius.pill))
            .background(bg)
            .padding(horizontal = ZyneSpace.md, vertical = ZyneSpace.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ZyneSpace.sm),
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(fg))
        ZText(text, style = ZyneType.caption, color = fg)
    }
}

val ZyneCardBorder: BorderStroke
    @Composable get() = BorderStroke(1.dp, Zyne.colors.border)
