package com.ingatden.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ingatden.app.data.Kartu
import com.ingatden.app.domain.finishedOn
import com.ingatden.app.domain.isTask
import com.ingatden.app.ui.theme.Spacing

@Composable
fun TaskScreen(vm: AppViewModel, cards: List<Kartu>, onOpen: (Kartu) -> Unit) {
    val (done, open) = cards.filter { it.isTask && !it.item.arsip }.partition { it.finishedOn != null }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.s5).padding(top = Spacing.s4, bottom = BottomRoom),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        PageHeader("Task", if (open.isEmpty()) "Tidak ada yang menunggu" else "${open.size} belum selesai")
        if (open.isEmpty() && done.isEmpty()) Panel { Note("Ketuk + untuk membuat task.", Modifier.padding(vertical = Spacing.s4)) }
        if (open.isNotEmpty()) Panel { TaskRows(open.sortedBy { it.jadwal.selesai }, vm.today, true, { vm.tap(it, vm.today) }, onOpen) }
        if (done.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionTitle("Selesai")
                Panel { TaskRows(done.sortedByDescending { it.finishedOn }, vm.today, true, { vm.tap(it, vm.today) }, onOpen) }
            }
        }
    }
}
