package com.ingatden.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ingatden.app.data.Kartu
import com.ingatden.app.data.Ukuran
import com.ingatden.app.domain.DAY_NAMES
import com.ingatden.app.domain.MAX_FOCUS
import com.ingatden.app.domain.amountLabel
import com.ingatden.app.domain.dayProgress
import com.ingatden.app.domain.dayView
import com.ingatden.app.domain.doneOn
import com.ingatden.app.domain.dueLabel
import com.ingatden.app.domain.fullDate
import com.ingatden.app.domain.isTask
import com.ingatden.app.domain.monday
import com.ingatden.app.domain.progressOn
import com.ingatden.app.domain.scheduleLabel
import com.ingatden.app.ui.theme.AppTheme
import com.ingatden.app.ui.theme.Radius
import com.ingatden.app.ui.theme.Spacing
import java.time.LocalDate

@Composable
fun TodayScreen(vm: AppViewModel, cards: List<Kartu>, canNotify: Boolean, exact: Boolean, onSettings: () -> Unit, onOpen: (Kartu) -> Unit) {
    val day = vm.day
    val today = vm.today
    val view = dayView(cards, day, today)
    val haptic = LocalHapticFeedback.current
    // A day that has not come yet can be looked at, not ticked.
    val open = day <= today
    val tap: (Kartu) -> Unit = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        vm.tap(it, day)
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.s5).padding(top = Spacing.s4, bottom = BottomRoom),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        PageHeader(if (day == today) "Hari Ini" else "Lihat hari", fullDate(day)) {
            IconButton(AppIcon.Settings, "Pengaturan", background = AppTheme.colors.surface, onClick = onSettings)
        }
        UpdateBanner()
        if (cards.any { it.pengingat.isNotEmpty() && !it.item.arsip }) PermissionNotice(canNotify, exact)
        if (view.habits.isNotEmpty()) DayRing(view.habits, day)
        WeekRow(cards, day, today) { vm.day = it }
        if (view.focus.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionTitle("Fokus", Modifier.weight(1f))
                    Note("${view.focus.size} dari $MAX_FOCUS")
                }
                Panel {
                    view.focus.forEachIndexed { index, card ->
                        if (index > 0) HorizontalDivider(color = AppTheme.colors.line)
                        FocusRow(card, day, today, open, { tap(card) }, { onOpen(card) })
                    }
                }
            }
        }
        if (view.otherHabits.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionTitle(if (view.focus.isEmpty()) "Habit" else "Habit lain")
                val columns = if (LocalDensity.current.fontScale > 1.3f) 1 else 2
                for (row in view.otherHabits.chunked(columns)) {
                    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        for (card in row) HabitCard(card, day, open, Modifier.weight(1f).fillMaxHeight(), { tap(card) }, { onOpen(card) })
                        if (row.size < columns) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
        if (view.tasks.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionTitle(if (day == today) "Task hari ini" else "Task")
                Panel { TaskRows(view.tasks, today, open, tap, onOpen) }
            }
        }
        if (view.habits.isEmpty() && view.tasks.isEmpty()) {
            Panel {
                Column(Modifier.padding(vertical = Spacing.s4), verticalArrangement = Arrangement.spacedBy(Spacing.s1)) {
                    SectionTitle(if (cards.isEmpty()) "Belum ada habit atau task" else "Tidak ada yang dijadwalkan")
                    Note(if (cards.isEmpty()) "Ketuk + untuk membuat yang pertama." else "Ketuk + untuk menambah, atau pilih hari lain.")
                }
            }
        }
    }
}

@Composable
fun PermissionNotice(canNotify: Boolean, exact: Boolean) {
    val context = LocalContext.current
    if (canNotify && exact) return
    Panel {
        Column(Modifier.padding(vertical = Spacing.s3), verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
            SectionTitle(if (!canNotify) "Pengingat tidak akan muncul" else "Pengingat bisa terlambat")
            Note(if (!canNotify) "Notifikasi Ingat DEN sedang mati di pengaturan HP." else "Izinkan alarm presisi supaya pengingat datang tepat waktu.")
            Button(if (!canNotify) "Nyalakan notifikasi" else "Izinkan", { if (!canNotify) openNotificationSettings(context) else openExactAlarmSettings(context) }, Modifier.fillMaxWidth(), primary = true)
        }
    }
}

/** One arc per habit in its own colour, filled as far as the habit is. */
@Composable
private fun DayRing(habits: List<Kartu>, day: LocalDate) {
    val done = habits.count { it.doneOn(day) }
    val track = AppTheme.colors.line
    val arcs = habits.map { it.item.warna.line to animateFloatAsState(it.progressOn(day), label = "arc").value }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s5)) {
        Box(Modifier.size(156.dp).clearAndSetSemantics { contentDescription = "$done dari ${habits.size} habit selesai" }, contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val part = 360f / arcs.size
                val gap = if (arcs.size == 1) 0f else minOf(18f, part * 0.45f)
                // Round ends reach past the arc, so many short arcs get a thinner line.
                val width = minOf(12.dp.toPx(), size.minDimension * 3.1f * gap / 360f * 0.8f).let { if (arcs.size == 1) 12.dp.toPx() else it }
                val style = Stroke(width, cap = StrokeCap.Round)
                val area = Size(size.width - width, size.height - width)
                arcs.forEachIndexed { index, (color, value) ->
                    val start = -90f + index * part + gap / 2
                    drawArc(track, start, part - gap, false, Offset(width / 2, width / 2), area, style = style)
                    if (value > 0f) drawArc(color, start, (part - gap) * value, false, Offset(width / 2, width / 2), area, style = style)
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$done/${habits.size}", style = AppTheme.typography.large.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.ExtraBold, color = AppTheme.colors.ink)
                Note("selesai")
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (card in habits.take(LEGEND)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s2)) {
                    Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(card.item.warna.line))
                    Text(card.item.nama, style = AppTheme.typography.foot, fontWeight = FontWeight.Medium, color = AppTheme.colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (habits.size > LEGEND) Note("+${habits.size - LEGEND} lainnya")
        }
    }
}

private const val LEGEND = 5

@Composable
private fun WeekRow(cards: List<Kartu>, day: LocalDate, today: LocalDate, onDay: (LocalDate) -> Unit) {
    val colors = AppTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (index in 0..6) {
            val date = monday(today).plusDays(index.toLong())
            val active = date == day
            val progress = if (date > today) 0f else dayProgress(cards, date)
            val ring = if (active) colors.actionInk else colors.green
            val track = if (active) colors.actionInk.copy(alpha = 0.3f) else colors.line
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(if (active) colors.green else Color.Transparent)
                    .selectable(active, role = Role.Tab) { onDay(date) }
                    .clearAndSetSemantics { contentDescription = "${fullDate(date)}, ${(progress * 100).toInt()}% habit selesai" }
                    .padding(vertical = Spacing.s2),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(DAY_NAMES[index], style = AppTheme.typography.min, fontWeight = FontWeight.Medium, color = if (active) colors.actionInk else colors.text2, maxLines = 1)
                Box(contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(36.dp)) {
                        val style = Stroke(3.dp.toPx(), cap = StrokeCap.Round)
                        val inset = 1.5.dp.toPx()
                        val area = Size(size.width - inset * 2, size.height - inset * 2)
                        drawArc(track, 0f, 360f, false, Offset(inset, inset), area, style = style)
                        if (progress > 0f) drawArc(ring, -90f, 360f * progress, false, Offset(inset, inset), area, style = style)
                    }
                    Text(
                        date.dayOfMonth.toString(), style = AppTheme.typography.foot.copy(fontFeatureSettings = "tnum"),
                        fontWeight = if (active || date == today) FontWeight.ExtraBold else FontWeight.Medium,
                        color = if (active) colors.actionInk else if (date == today) colors.green else colors.text2, maxLines = 1,
                    )
                }
            }
        }
    }
}

private fun tapLabel(card: Kartu, done: Boolean) = if (done) "Batalkan ${card.item.nama}" else "Centang ${card.item.nama}"

/** Counted habits show how much one tap adds. Once done they open, because one stray tap should not wipe a count. */
@Composable
private fun TapButton(card: Kartu, day: LocalDate, enabled: Boolean, onFill: Boolean, onTap: () -> Unit, onOpen: () -> Unit) {
    val done = card.doneOn(day)
    val color = card.item.warna
    if (card.isTask || card.item.ukuran == Ukuran.YA_TIDAK || done) {
        val counted = !card.isTask && card.item.ukuran != Ukuran.YA_TIDAK
        CheckButton(
            done, if (counted) "Ubah jumlah ${card.item.nama}" else tapLabel(card, done), enabled,
            color = if (onFill) Color.White else color.fill, mark = if (onFill) color.fill else Color.White, round = true,
            onClick = if (counted) onOpen else onTap,
        )
    } else {
        Box(
            Modifier.heightIn(min = 48.dp).clip(CircleShape).background(AppTheme.colors.greenPale.copy(alpha = if (enabled) 1f else 0.4f))
                .clickable(enabled = enabled, role = Role.Button, onClick = onTap)
                .semantics { contentDescription = "Tambah ${card.step} ke ${card.item.nama}" }
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center,
        ) { Text("+${card.step}", style = AppTheme.typography.sub, fontWeight = FontWeight.Bold, color = AppTheme.colors.ink.copy(alpha = if (enabled) 1f else 0.4f)) }
    }
}

@Composable
private fun FocusRow(card: Kartu, day: LocalDate, today: LocalDate, enabled: Boolean, onTap: () -> Unit, onOpen: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 68.dp).clickable(onClickLabel = "Buka", onClick = onOpen).padding(vertical = Spacing.s2),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ItemIcon(card.item.ikon.path, card.item.warna)
        Column(Modifier.weight(1f)) {
            Text(
                card.item.nama, style = AppTheme.typography.sub, fontWeight = FontWeight.SemiBold, color = AppTheme.colors.ink,
                textDecoration = if (card.isTask && card.doneOn(day)) TextDecoration.LineThrough else null,
            )
            Note(if (card.isTask) "Task · ${card.dueLabel(today)}" else "${card.item.waktu.label} · ${card.amountLabel(day)}")
        }
        TapButton(card, day, enabled, onFill = false, onTap, onOpen)
    }
}

@Composable
private fun HabitCard(card: Kartu, day: LocalDate, enabled: Boolean, modifier: Modifier, onTap: () -> Unit, onOpen: () -> Unit) {
    val done = card.doneOn(day)
    val colors = AppTheme.colors
    val background by animateColorAsState(if (done) card.item.warna.fill else colors.surface, label = "card")
    val ink = if (done) Color.White else colors.ink
    Column(
        modifier.heightIn(min = 186.dp).clip(RoundedCornerShape(Radius.group)).background(background).clickable(onClickLabel = "Buka", onClick = onOpen).padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            ItemIcon(card.item.ikon.path, card.item.warna, onFill = done)
            TapButton(card, day, enabled, onFill = done, onTap, onOpen)
        }
        Column(Modifier.padding(vertical = Spacing.s2)) {
            Note("${card.item.waktu.label} · ${scheduleLabel(card.jadwal)}", color = if (done) Color.White else colors.text2)
            Text(card.item.nama, style = AppTheme.typography.sub, fontWeight = FontWeight.Bold, color = ink, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            WeekBars(card, day, if (done) Color.White else card.item.warna.line, if (done) Color.White.copy(alpha = 0.35f) else colors.line)
            Note(card.amountLabel(day), color = if (done) Color.White else colors.text2)
        }
    }
}

/** The last seven days, [day] on the right. */
@Composable
private fun WeekBars(card: Kartu, day: LocalDate, on: Color, off: Color, height: Dp = 5.dp) {
    Row(
        Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = "${(0L..6L).count { card.doneOn(day.minusDays(it)) }} dari 7 hari terakhir selesai" },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        for (back in 6L downTo 0L) {
            Box(Modifier.weight(1f).height(height).clip(CircleShape).background(if (card.doneOn(day.minusDays(back))) on else off))
        }
    }
}

@Composable
fun TaskRows(tasks: List<Kartu>, today: LocalDate, enabled: Boolean, onTap: (Kartu) -> Unit, onOpen: (Kartu) -> Unit) {
    val colors = AppTheme.colors
    tasks.forEachIndexed { index, card ->
        if (index > 0) HorizontalDivider(color = colors.line)
        val done = card.doneOn(today)
        val late = !done && card.jadwal.selesai?.let { it < today } == true
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(onClickLabel = "Buka") { onOpen(card) },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
        ) {
            CheckButton(done, tapLabel(card, done), enabled, colors.green, colors.actionInk, round = false) { onTap(card) }
            Text(
                card.item.nama, Modifier.weight(1f), style = AppTheme.typography.sub, fontWeight = FontWeight.Medium,
                color = if (done) colors.text2 else colors.ink, textDecoration = if (done) TextDecoration.LineThrough else null,
            )
            Note(card.dueLabel(today), color = if (late) colors.red else colors.text2)
        }
    }
}
