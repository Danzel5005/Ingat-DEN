package com.ingatden.app.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ingatden.app.data.Db
import com.ingatden.app.data.Item
import com.ingatden.app.data.Jadwal
import com.ingatden.app.data.Jenis
import com.ingatden.app.data.Kartu
import com.ingatden.app.data.KartuDao
import com.ingatden.app.data.SETIAP_HARI
import com.ingatden.app.data.Tingkat
import com.ingatden.app.data.Warna
import com.ingatden.app.data.Ukuran
import com.ingatden.app.data.Waktu
import com.ingatden.app.domain.doneOn
import com.ingatden.app.domain.isTask
import com.ingatden.app.reminder.Reminders
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** What the form holds while it is open. */
data class Draft(val item: Item, val jadwal: Jadwal, val times: List<LocalTime> = emptyList(), val tingkat: Tingkat = Tingkat.BIASA) {
    val isTask: Boolean get() = item.jenis == Jenis.TASK

    /** What stops this from being saved, in the user's words. */
    val problem: String?
        get() = when {
            item.nama.isBlank() -> "Isi namanya dulu."
            isTask -> null
            jadwal.perMinggu == null && jadwal.hari == 0 -> "Pilih minimal satu hari."
            jadwal.selesai != null && jadwal.selesai < jadwal.mulai -> "Tanggal selesai harus setelah tanggal mulai."
            else -> null
        }

    /** Drops choices the form hid again after the user changed their mind. */
    fun cleaned(today: LocalDate): Draft = copy(
        item = item.copy(
            nama = item.nama.trim(),
            ukuran = if (isTask) Ukuran.YA_TIDAK else item.ukuran,
            waktu = if (isTask) Waktu.KAPAN_SAJA else item.waktu,
            target = if (isTask || item.ukuran == Ukuran.YA_TIDAK) 1 else item.target.coerceAtLeast(1),
        ),
        jadwal = if (isTask) jadwal.copy(hari = SETIAP_HARI, perMinggu = null, selesai = jadwal.selesai ?: today) else jadwal,
        times = times.distinct().sorted(),
    )
}

class AppViewModel(private val app: Application) : AndroidViewModel(app) {
    private val dao = Db.dao(app)

    /** Null until the first read. */
    val cards: StateFlow<List<Kartu>?> = dao.watch().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    var today: LocalDate by mutableStateOf(LocalDate.now())
        private set
    var day: LocalDate by mutableStateOf(today)
    var draft: Draft? by mutableStateOf(null)

    /** The app may have been left open since yesterday, or stopped before a reminder. */
    fun onVisible() {
        val now = LocalDate.now()
        if (now != today) {
            today = now
            day = now
        }
        viewModelScope.launch { Reminders.sync(app) }
    }

    private fun change(itemId: Long, action: suspend KartuDao.() -> Unit) = viewModelScope.launch {
        dao.action()
        Reminders.sync(app, quiet = itemId)
    }

    fun newDraft(jenis: Jenis) {
        // Cards differ in the ring only by colour, so each new one starts on the least used.
        val used = cards.value.orEmpty().filter { !it.item.arsip }.groupingBy { it.item.warna }.eachCount()
        draft = Draft(Item(jenis = jenis, warna = Warna.entries.minBy { used[it] ?: 0 }), Jadwal(mulai = today))
    }

    fun edit(card: Kartu) {
        draft = Draft(card.item, card.jadwal, card.pengingat.map { it.jam }.sorted(), card.pengingat.firstOrNull()?.tingkat ?: Tingkat.BIASA)
    }

    fun save() {
        val ready = draft?.takeIf { it.problem == null }?.cleaned(today) ?: return
        draft = null
        viewModelScope.launch {
            val id = dao.save(ready.item, ready.jadwal, ready.times, ready.tingkat, LocalDateTime.now())
            // Its buttons point at reminders that were just replaced.
            Reminders.cancel(app, id)
            Reminders.sync(app, quiet = id)
        }
    }

    /** The one tap on a card: a task or yes/no habit flips, a counted one goes up by [step]. */
    fun tap(card: Kartu, day: LocalDate) = change(card.item.id) {
        val now = LocalDateTime.now()
        when {
            card.isTask -> if (card.doneOn(day)) reopen(card.item.id) else finish(card.item.id, today, now)
            card.item.ukuran == Ukuran.YA_TIDAK -> setValue(card.item.id, day, if (card.doneOn(day)) 0 else 1, now)
            else -> add(card.item.id, day, card.step, now)
        }
    }

    fun setValue(card: Kartu, day: LocalDate, value: Int) = change(card.item.id) { setValue(card.item.id, day, value, LocalDateTime.now()) }

    fun archive(card: Kartu, arsip: Boolean) = change(card.item.id) { archive(card.item.id, arsip) }

    fun delete(card: Kartu) = change(card.item.id) {
        delete(card.item.id)
        Reminders.cancel(app, card.item.id)
    }
}

val Kartu.step: Int get() = if (item.ukuran == Ukuran.MENIT) minOf(10, item.target) else 1
