package com.ingatden.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ingatden.app.data.Ikon
import com.ingatden.app.data.Jenis
import com.ingatden.app.data.Kartu
import com.ingatden.app.data.SETIAP_HARI
import com.ingatden.app.data.Tingkat
import com.ingatden.app.data.Ukuran
import com.ingatden.app.data.Waktu
import com.ingatden.app.data.Warna
import com.ingatden.app.domain.AKHIR_PEKAN
import com.ingatden.app.domain.DAY_NAMES
import com.ingatden.app.domain.HARI_KERJA
import com.ingatden.app.domain.MAX_FOCUS
import com.ingatden.app.domain.focusTaken
import com.ingatden.app.domain.scheduleLabel
import com.ingatden.app.domain.shortDate
import com.ingatden.app.domain.timeLabel
import com.ingatden.app.ui.theme.AppTheme
import com.ingatden.app.ui.theme.Spacing
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

private class Idea(val nama: String, val ikon: Ikon, val waktu: Waktu, val ukuran: Ukuran = Ukuran.YA_TIDAK, val target: Int = 1)

private val IDEAS = listOf(
    Idea("Minum air", Ikon.AIR, Waktu.KAPAN_SAJA, Ukuran.HITUNGAN, 8),
    Idea("Bergerak 30 menit", Ikon.GERAK, Waktu.PAGI, Ukuran.MENIT, 30),
    Idea("Baca 10 halaman", Ikon.BUKU, Waktu.MALAM, Ukuran.HITUNGAN, 10),
    Idea("Rapikan meja", Ikon.MEJA, Waktu.PAGI),
    Idea("Catat pengeluaran", Ikon.UANG, Waktu.MALAM),
    Idea("Tidur sebelum jam 11", Ikon.TIDUR, Waktu.MALAM),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ItemForm(vm: AppViewModel, draft: Draft, cards: List<Kartu>, onSave: () -> Unit) {
    val colors = AppTheme.colors
    val (item, jadwal) = draft
    val isNew = item.id == 0L
    var showProblem by rememberSaveable { mutableStateOf(false) }
    var more by rememberSaveable { mutableStateOf(jadwal.perMinggu != null || jadwal.selesai != null && !draft.isTask) }
    var idea by rememberSaveable { mutableIntStateOf(0) }
    fun set(next: Draft) { vm.draft = next }

    Sheet(
        title = if (isNew) "Buat baru" else if (draft.isTask) "Ubah task" else "Ubah habit",
        onDismiss = { vm.draft = null },
        footer = {
            Button("Batal", { vm.draft = null })
            Button(if (draft.isTask) "Simpan task" else "Simpan habit", { if (draft.problem == null) onSave() else showProblem = true }, Modifier.weight(1f), primary = true)
        },
    ) {
        if (isNew) {
            Segmented(Jenis.entries, item.jenis, { if (it == Jenis.HABIT) "Habit" else "Task" }, { set(draft.copy(item = item.copy(jenis = it))) }, Modifier.fillMaxWidth())
        }
        if (!draft.isTask) Preview(draft)
        Field("Nama") {
            OutlinedTextField(
                item.nama, { set(draft.copy(item = item.copy(nama = it.take(60)))) }, Modifier.fillMaxWidth().semantics { contentDescription = "Nama" },
                textStyle = AppTheme.typography.body, singleLine = true, shape = RoundedCornerShape(15.dp),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                trailingIcon = if (draft.isTask) null else ({
                    IconButton(AppIcon.Idea, "Beri ide habit") {
                        val next = IDEAS[idea++ % IDEAS.size]
                        set(draft.copy(item = item.copy(nama = next.nama, ikon = next.ikon, waktu = next.waktu, ukuran = next.ukuran, target = next.target)))
                    }
                }),
            )
        }
        if (draft.isTask) {
            Field("Tenggat") { DateButton("Tenggat", jadwal.selesai ?: vm.today) { set(draft.copy(jadwal = jadwal.copy(selesai = it))) } }
        } else {
            Look(draft, ::set)
            Field("Waktu") { Segmented(Waktu.entries, item.waktu, { it.label }, { set(draft.copy(item = item.copy(waktu = it))) }, Modifier.fillMaxWidth()) }
            Field("Jenis") {
                Segmented(Ukuran.entries, item.ukuran, { it.label }, { set(draft.copy(item = item.copy(ukuran = it, target = if (it == Ukuran.MENIT) 30 else 1))) }, Modifier.fillMaxWidth())
                if (item.ukuran != Ukuran.YA_TIDAK) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s3)) {
                        NumberField(item.target, { set(draft.copy(item = item.copy(target = it))) }, "target", step = if (item.ukuran == Ukuran.MENIT) 5 else 1)
                        Note(if (item.ukuran == Ukuran.MENIT) "menit sehari" else "kali sehari")
                    }
                }
            }
            if (jadwal.perMinggu == null) Days(jadwal.hari, item.warna, scheduleLabel(jadwal)) { set(draft.copy(jadwal = jadwal.copy(hari = it))) }
        }
        Field("Pengingat") { Reminders(draft, ::set) }
        val focusFull = !item.fokus && focusTaken(cards, item.id) >= MAX_FOCUS
        SwitchRow(
            "Fokus", if (focusFull) "Sudah ada $MAX_FOCUS kartu Fokus. Lepas salah satunya dulu." else "Selalu di atas. Maksimal $MAX_FOCUS kartu.",
            item.fokus, { set(draft.copy(item = item.copy(fokus = it))) }, enabled = !focusFull,
        )
        if (!draft.isTask) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(15.dp)).background(colors.line)
                    .clickable(role = Role.Button, onClickLabel = if (more) "Tutup" else "Buka") { more = !more }.padding(horizontal = Spacing.s4),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Lainnya: rentang tanggal, target mingguan", Modifier.weight(1f), style = AppTheme.typography.foot, fontWeight = FontWeight.SemiBold, color = colors.ink)
                Icon(AppIcon.Down.path, Modifier.rotate(if (more) 180f else 0f), size = 18.dp, color = colors.ink)
            }
            if (more) More(draft, ::set)
        }
        if (showProblem) draft.problem?.let { Note(it, Modifier.semantics { liveRegion = LiveRegionMode.Assertive }, color = colors.red) }
    }
}

@Composable
private fun Field(label: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(label, style = AppTheme.typography.foot, fontWeight = FontWeight.SemiBold, color = AppTheme.colors.ink)
        content()
    }
}

/** The card as it will look, following every choice. */
@Composable
private fun Preview(draft: Draft) {
    val item = draft.item
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(item.warna.fill).padding(Spacing.s4),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ItemIcon(item.ikon.path, item.warna, onFill = true)
        Column(Modifier.weight(1f)) {
            Text(item.nama.ifBlank { "Nama habit" }, style = AppTheme.typography.body, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Note("${item.waktu.label} · ${scheduleLabel(draft.jadwal)}", color = Color.White)
            val amount = when (item.ukuran) {
                Ukuran.YA_TIDAK -> null
                Ukuran.HITUNGAN -> "${item.target}× sehari"
                Ukuran.MENIT -> "${item.target} menit sehari"
            }
            val ring = if (draft.times.isEmpty()) null else "${draft.times.sorted().joinToString { timeLabel(it) }} · ${draft.tingkat.label}"
            val text = listOfNotNull(amount, ring).joinToString(" · ")
            if (text.isNotEmpty()) Note(text, color = Color.White)
        }
    }
}

@Composable
private fun Look(draft: Draft, set: (Draft) -> Unit) {
    val item = draft.item
    Field("Tampilan") {
        Row(Modifier.fillMaxWidth()) {
            for (color in Warna.entries) {
                val active = color == item.warna
                Box(
                    Modifier.weight(1f).heightIn(min = 48.dp).selectable(active, role = Role.RadioButton) { set(draft.copy(item = item.copy(warna = color))) }
                        .semantics { contentDescription = "Warna ${color.label}" },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.size(38.dp).then(if (active) Modifier.border(2.5.dp, color.line, RoundedCornerShape(13.dp)) else Modifier).padding(5.dp).clip(RoundedCornerShape(10.dp)).background(color.fill))
                }
            }
        }
        for (row in Ikon.entries.chunked(6)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (icon in row) {
                    val active = icon == item.ikon
                    Box(
                        Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp)).background(if (active) item.warna.fill else AppTheme.colors.surface)
                            .selectable(active, role = Role.RadioButton) { set(draft.copy(item = item.copy(ikon = icon))) }
                            .semantics { contentDescription = "Ikon ${icon.label}" },
                        contentAlignment = Alignment.Center,
                    ) { Icon(icon.path, color = if (active) Color.White else AppTheme.colors.ink) }
                }
            }
        }
    }
}

@Composable
private fun Days(mask: Int, warna: Warna, label: String, onMask: (Int) -> Unit) {
    val colors = AppTheme.colors
    Field("Hari") {
        Segmented(listOf(SETIAP_HARI, HARI_KERJA, AKHIR_PEKAN), mask, {
            when (it) {
                SETIAP_HARI -> "Setiap hari"
                HARI_KERJA -> "Hari kerja"
                else -> "Akhir pekan"
            }
        }, onMask, Modifier.fillMaxWidth())
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            DAY_NAMES.forEachIndexed { index, name ->
                val bit = 1 shl index
                val on = mask and bit != 0
                Box(
                    Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp)).background(if (on) warna.fill else colors.surface)
                        .toggleable(on, role = Role.Checkbox) { onMask(mask xor bit) },
                    contentAlignment = Alignment.Center,
                ) { Text(name, style = AppTheme.typography.foot, fontWeight = FontWeight.SemiBold, color = if (on) Color.White else colors.ink, maxLines = 1) }
            }
        }
        if (mask == 0) Note(label, color = colors.red)
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun Reminders(draft: Draft, set: (Draft) -> Unit) {
    val colors = AppTheme.colors
    var asking by rememberSaveable { mutableStateOf(false) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s2), verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
        for (time in draft.times) {
            Row(
                Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(13.dp)).background(colors.green)
                    .clickable(role = Role.Button) { set(draft.copy(times = draft.times - time)) }
                    .semantics { contentDescription = "Hapus pengingat ${timeLabel(time)}" }.padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
            ) {
                Text(timeLabel(time), style = AppTheme.typography.sub.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.Bold, color = colors.actionInk)
                Icon(AppIcon.Close.path, size = 14.dp, color = colors.actionInk)
            }
        }
        Button(if (draft.times.isEmpty()) "+ Tambah jam" else "+ Jam lain", { asking = true })
    }
    if (draft.times.isNotEmpty()) {
        Segmented(Tingkat.entries, draft.tingkat, { it.label }, { set(draft.copy(tingkat = it)) }, Modifier.fillMaxWidth())
        Note(draft.tingkat.arti)
    }
    if (asking) {
        val state = rememberTimePickerState(initialHour = 19, initialMinute = 0, is24Hour = true)
        AlertDialog(
            onDismissRequest = { asking = false },
            confirmButton = {
                TextButton({
                    asking = false
                    set(draft.copy(times = (draft.times + LocalTime.of(state.hour, state.minute)).distinct().sorted()))
                }) { Text("Pilih") }
            },
            dismissButton = { TextButton({ asking = false }) { Text("Batal") } },
            title = { Text("Jam pengingat") },
            text = { TimePicker(state) },
        )
    }
}

@Composable
private fun More(draft: Draft, set: (Draft) -> Unit) {
    val jadwal = draft.jadwal
    SwitchRow("Target mingguan", "Hari bebas, asal jumlahnya tercapai. Menggantikan pilihan hari.", jadwal.perMinggu != null, {
        set(draft.copy(jadwal = jadwal.copy(perMinggu = if (it) 3 else null)))
    })
    if (jadwal.perMinggu != null) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s3)) {
            NumberField(jadwal.perMinggu, { set(draft.copy(jadwal = jadwal.copy(perMinggu = it.coerceIn(1, 7)))) }, "target mingguan", range = 1..7)
            Note("kali seminggu")
        }
    }
    Field("Mulai") { DateButton("Mulai", jadwal.mulai) { set(draft.copy(jadwal = jadwal.copy(mulai = it))) } }
    SwitchRow("Ada tanggal selesai", null, jadwal.selesai != null, {
        set(draft.copy(jadwal = jadwal.copy(selesai = if (it) jadwal.mulai.plusDays(29) else null)))
    })
    if (jadwal.selesai != null) DateButton("Selesai", jadwal.selesai) { set(draft.copy(jadwal = jadwal.copy(selesai = it))) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateButton(label: String, value: LocalDate, onValue: (LocalDate) -> Unit) {
    var asking by rememberSaveable { mutableStateOf(false) }
    Button(shortDate(value), { asking = true }, Modifier.fillMaxWidth().semantics { contentDescription = "$label, ${shortDate(value)}, ketuk untuk mengubah" })
    if (!asking) return
    // The picker speaks UTC midnights.
    val state = rememberDatePickerState(initialSelectedDateMillis = value.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
    DatePickerDialog(
        onDismissRequest = { asking = false },
        confirmButton = {
            TextButton({
                asking = false
                state.selectedDateMillis?.let { onValue(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
            }) { Text("Pilih") }
        },
        dismissButton = { TextButton({ asking = false }) { Text("Batal") } },
    ) { DatePicker(state) }
}
