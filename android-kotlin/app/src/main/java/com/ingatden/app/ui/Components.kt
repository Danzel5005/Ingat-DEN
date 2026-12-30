package com.ingatden.app.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ingatden.app.data.Warna
import com.ingatden.app.ui.theme.AppTheme
import com.ingatden.app.ui.theme.DarkColors
import com.ingatden.app.ui.theme.Radius
import com.ingatden.app.ui.theme.Spacing

/** The habit colour as a filled area; white text is readable on all six in both themes. */
val Warna.fill: Color get() = Color(argb)

/** The habit colour as a line or icon on the page, lighter in the dark theme. */
val Warna.line: Color
    @Composable get() = if (AppTheme.colors == DarkColors) lerp(fill, Color.White, 0.45f) else fill

val Warna.tint: Color
    @Composable get() = line.copy(alpha = 0.12f)

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier.semantics { heading() }, style = AppTheme.typography.body, fontWeight = FontWeight.Bold, color = AppTheme.colors.ink)
}

@Composable
fun Note(text: String, modifier: Modifier = Modifier, color: Color = AppTheme.colors.text2) {
    Text(text, modifier, style = AppTheme.typography.foot, color = color)
}

@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(Radius.group)).background(AppTheme.colors.surface).padding(horizontal = 14.dp, vertical = 4.dp),
        content = content,
    )
}

@Composable
fun ItemIcon(path: String, warna: Warna, modifier: Modifier = Modifier, onFill: Boolean = false) {
    Box(
        modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(if (onFill) Color.White.copy(alpha = 0.2f) else warna.tint),
        contentAlignment = Alignment.Center,
    ) { Icon(path, color = if (onFill) Color.White else warna.line) }
}

@Composable
fun IconButton(icon: AppIcon, label: String, modifier: Modifier = Modifier, background: Color = Color.Transparent, onClick: () -> Unit) {
    Box(
        modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(background)
            .clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { Icon(icon.path, color = AppTheme.colors.ink) }
}

@Composable
fun Button(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, primary: Boolean = false, danger: Boolean = false, enabled: Boolean = true) {
    val colors = AppTheme.colors
    Box(
        modifier.heightIn(min = 52.dp).clip(RoundedCornerShape(16.dp))
            .background((if (primary) colors.green else colors.line).copy(alpha = if (enabled) 1f else 0.5f))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.s4, vertical = Spacing.s2),
        contentAlignment = Alignment.Center,
    ) {
        val color = if (primary) colors.actionInk else if (danger) colors.red else colors.ink
        Text(
            text, style = AppTheme.typography.sub, fontWeight = FontWeight.SemiBold,
            color = if (enabled) color else color.copy(alpha = 0.5f), textAlign = TextAlign.Center,
        )
    }
}

/** One choice out of a few, side by side. */
@Composable
fun <T> Segmented(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    Row(modifier.clip(RoundedCornerShape(15.dp)).background(colors.line).padding(3.dp).selectableGroup()) {
        for (option in options) {
            val active = option == selected
            Box(
                Modifier.weight(1f).heightIn(min = 46.dp).clip(RoundedCornerShape(12.dp))
                    .background(if (active) colors.surface else Color.Transparent)
                    .selectable(active, role = Role.RadioButton) { onSelect(option) }
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label(option), style = AppTheme.typography.foot, fontWeight = FontWeight.SemiBold,
                    color = if (active) colors.ink else colors.text2, textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** Minus, an editable number, plus. */
@Composable
fun NumberField(value: Int, onValue: (Int) -> Unit, label: String, modifier: Modifier = Modifier, range: IntRange = 1..9999, step: Int = 1) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(15.dp)
    Row(modifier.clip(shape).background(colors.field).border(1.dp, colors.fieldLine, shape), verticalAlignment = Alignment.CenterVertically) {
        IconButton(AppIcon.Minus, "Kurangi $label") { onValue((value - step).coerceIn(range)) }
        BasicTextField(
            // Empty while typing counts as 0; the owner of the value decides whether 0 may be saved.
            value = if (value == 0) "" else value.toString(),
            onValueChange = { text -> if (text.all(Char::isDigit)) onValue((text.take(4).toIntOrNull() ?: 0).coerceAtMost(range.last)) },
            modifier = Modifier.width(56.dp).semantics { contentDescription = label },
            textStyle = AppTheme.typography.body.copy(color = colors.ink, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, fontFeatureSettings = "tnum"),
            singleLine = true,
            cursorBrush = SolidColor(colors.green),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            decorationBox = { field ->
                Box(contentAlignment = Alignment.Center) {
                    if (value == 0) Text("0", style = AppTheme.typography.body, color = colors.muted)
                    field()
                }
            },
        )
        IconButton(AppIcon.Plus, "Tambah $label") { onValue((value + step).coerceIn(range)) }
    }
}

@Composable
fun SwitchRow(title: String, note: String?, checked: Boolean, onChange: (Boolean) -> Unit, enabled: Boolean = true) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).toggleable(checked, enabled, Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s3),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = AppTheme.typography.sub, fontWeight = FontWeight.SemiBold, color = AppTheme.colors.ink)
            if (note != null) Note(note)
        }
        Switch(checked, onCheckedChange = null, enabled = enabled)
    }
}

/** The round check mark of a card and the square one of a task. */
@Composable
fun CheckButton(done: Boolean, label: String, enabled: Boolean, color: Color, mark: Color, round: Boolean, onClick: () -> Unit) {
    val shape = if (round) CircleShape else RoundedCornerShape(7.dp)
    val box: Dp = if (round) 40.dp else 24.dp
    val shown by animateFloatAsState(if (done) 1f else 0f, label = "check")
    Box(
        Modifier.size(48.dp).clip(CircleShape).toggleable(done, enabled, Role.Checkbox, onValueChange = { onClick() }).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(box).clip(shape).background(color.copy(alpha = color.alpha * shown))
                .border(2.dp, if (done) color else AppTheme.colors.fieldLine.copy(alpha = if (enabled) 1f else 0.4f), shape),
            contentAlignment = Alignment.Center,
        ) { if (done) Icon(AppIcon.Check.path, size = box / 2, color = mark, stroke = 3f) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Sheet(title: String, onDismiss: () -> Unit, footer: (@Composable RowScope.() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = AppTheme.colors.body,
        contentColor = AppTheme.colors.ink,
    ) {
        Column(Modifier.padding(horizontal = Spacing.s5).navigationBarsPadding()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, Modifier.weight(1f).semantics { heading() }, style = AppTheme.typography.title, color = AppTheme.colors.ink)
                IconButton(AppIcon.Close, "Tutup", onClick = onDismiss)
            }
            Spacer(Modifier.height(Spacing.s2))
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(bottom = Spacing.s4),
                verticalArrangement = Arrangement.spacedBy(Spacing.s4),
                content = content,
            )
            if (footer != null) {
                Row(Modifier.fillMaxWidth().padding(vertical = Spacing.s3), horizontalArrangement = Arrangement.spacedBy(10.dp), content = footer)
            }
        }
    }
}
