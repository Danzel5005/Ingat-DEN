package com.ingatden.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.ingatden.app.data.Kartu
import com.ingatden.app.data.Ukuran
import com.ingatden.app.domain.dueLabel
import com.ingatden.app.domain.fullDate
import com.ingatden.app.domain.isTask
import com.ingatden.app.domain.scheduleLabel
import com.ingatden.app.domain.shortDate
import com.ingatden.app.domain.timeLabel
import com.ingatden.app.domain.valueOn
import com.ingatden.app.ui.theme.AppTheme
import com.ingatden.app.ui.theme.Spacing

/** One card: the exact amount of the chosen day, and what can be done with it. */
@Composable
fun DetailSheet(vm: AppViewModel, card: Kartu, onDismiss: () -> Unit) {
    var deleting by rememberSaveable { mutableStateOf(false) }
    val item = card.item
    val kind = if (card.isTask) "task" else "habit"
    Sheet(item.nama, onDismiss) {
        Note(
            if (card.isTask) "Tenggat ${card.jadwal.selesai?.let(::shortDate)} · ${card.dueLabel(vm.today)}"
            else listOfNotNull(
                item.waktu.label, scheduleLabel(card.jadwal), "mulai ${shortDate(card.jadwal.mulai)}",
                card.jadwal.selesai?.let { "sampai ${shortDate(it)}" },
            ).joinToString(" · "),
        )
        if (card.pengingat.isNotEmpty()) {
            Note("Pengingat ${card.pengingat.map { it.jam }.sorted().joinToString { timeLabel(it) }} · ${card.pengingat.first().tingkat.label}")
        }
        if (!card.isTask && item.ukuran != Ukuran.YA_TIDAK && vm.day <= vm.today) {
            SectionTitle(fullDate(vm.day))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s3)) {
                NumberField(card.valueOn(vm.day), { vm.setValue(card, vm.day, it) }, "jumlah", range = 0..9999, step = if (item.ukuran == Ukuran.MENIT) 5 else 1)
                Note(if (item.ukuran == Ukuran.MENIT) "dari ${item.target} menit" else "dari ${item.target}")
            }
        }
        Button("Ubah", { onDismiss(); vm.edit(card) }, Modifier.fillMaxWidth(), primary = true)
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s2)) {
            Button("Arsipkan", { onDismiss(); vm.archive(card, true) }, Modifier.weight(1f))
            Button("Hapus", { deleting = true }, Modifier.weight(1f), danger = true)
        }
    }
    if (deleting) {
        AlertDialog(
            onDismissRequest = { deleting = false },
            title = { Text("Hapus $kind ini?") },
            text = { Text("\"${item.nama}\" dan semua riwayatnya hilang dan tidak bisa dikembalikan. Untuk menyimpan riwayat, pilih Arsipkan.") },
            confirmButton = { TextButton({ onDismiss(); vm.delete(card) }) { Text("Hapus", color = AppTheme.colors.red) } },
            dismissButton = { TextButton({ deleting = false }) { Text("Batal") } },
        )
    }
}
