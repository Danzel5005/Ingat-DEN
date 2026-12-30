package com.ingatden.app.domain

import com.ingatden.app.data.Jadwal
import com.ingatden.app.data.Jenis
import com.ingatden.app.data.Kartu
import com.ingatden.app.data.SETIAP_HARI
import com.ingatden.app.data.Ukuran
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale

const val MAX_FOCUS = 3
const val HARI_KERJA = 0b0011111
const val AKHIR_PEKAN = 0b1100000

val Kartu.isTask: Boolean get() = item.jenis == Jenis.TASK

/** The day a task was finished, null while it is open. */
val Kartu.finishedOn: LocalDate? get() = catatan.firstOrNull { it.selesaiPada != null }?.tanggal

fun Kartu.valueOn(day: LocalDate): Int = catatan.firstOrNull { it.tanggal == day }?.nilai ?: 0

fun Kartu.doneOn(day: LocalDate): Boolean =
    if (isTask) finishedOn != null else catatan.any { it.tanggal == day && it.selesaiPada != null }

fun Kartu.progressOn(day: LocalDate): Float =
    if (doneOn(day)) 1f else (valueOn(day).toFloat() / item.target).coerceIn(0f, 1f)

fun monday(day: LocalDate): LocalDate = day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

fun hasDay(mask: Int, day: DayOfWeek): Boolean = mask and (1 shl day.ordinal) != 0

/** Whether a habit is on the list on [day]. A weekly habit stays until its week has enough done days. */
fun Kartu.scheduledOn(day: LocalDate): Boolean {
    if (day < jadwal.mulai || jadwal.selesai?.let { day > it } == true) return false
    val goal = jadwal.perMinggu ?: return hasDay(jadwal.hari, day.dayOfWeek)
    val start = monday(day)
    return catatan.count { it.tanggal >= start && it.tanggal < day && it.selesaiPada != null } < goal
}

/** An overdue task moves along to today; a finished one stays on the day it was finished. */
private fun Kartu.taskOn(day: LocalDate, today: LocalDate): Boolean {
    finishedOn?.let { return it == day }
    val deadline = jadwal.selesai ?: return false
    return deadline == day || (day == today && deadline < today)
}

/** Everything on one day's page. [habits] is all of them, for the ring; [otherHabits] leaves out the ones in [focus]. */
data class DayView(val focus: List<Kartu>, val habits: List<Kartu>, val otherHabits: List<Kartu>, val tasks: List<Kartu>)

fun dayView(cards: List<Kartu>, day: LocalDate, today: LocalDate): DayView {
    val active = cards.filter { !it.item.arsip }
    val habits = active.filter { !it.isTask && it.scheduledOn(day) }.sortedWith(compareBy({ it.item.waktu }, { it.item.id }))
    val tasks = active.filter { it.isTask && it.taskOn(day, today) }.sortedWith(compareBy({ it.jadwal.selesai }, { it.item.id }))
    val focus = (habits + tasks).filter { it.item.fokus }.take(MAX_FOCUS)
    return DayView(focus, habits, habits - focus.toSet(), tasks - focus.toSet())
}

/** Share of the habits done on [day], for the small rings in the week row. */
fun dayProgress(cards: List<Kartu>, day: LocalDate): Float {
    val habits = cards.filter { !it.item.arsip && !it.isTask && it.scheduledOn(day) }
    return if (habits.isEmpty()) 0f else habits.count { it.doneOn(day) }.toFloat() / habits.size
}

/** Focus places taken by other cards; a finished task gives its place back. */
fun focusTaken(cards: List<Kartu>, except: Long): Int =
    cards.count { it.item.fokus && !it.item.arsip && it.item.id != except && !(it.isTask && it.finishedOn != null) }

// Labels

private val ID = Locale.forLanguageTag("id-ID")
private fun format(pattern: String) = DateTimeFormatter.ofPattern(pattern, ID)
private val FULL = format("EEEE, d MMMM")
private val DATE = format("d MMM yyyy")
private val TIME = format("HH.mm")

fun fullDate(day: LocalDate): String = FULL.format(day)
fun shortDate(day: LocalDate): String = DATE.format(day)
fun timeLabel(time: LocalTime): String = TIME.format(time)

val DAY_NAMES = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")

/** "tiap hari", "Sen–Sab", "Sen, Rab, Jum" or "3× seminggu". */
fun scheduleLabel(jadwal: Jadwal): String {
    jadwal.perMinggu?.let { return "$it× seminggu" }
    val days = DAY_NAMES.indices.filter { jadwal.hari and (1 shl it) != 0 }
    return when {
        days.isEmpty() -> "pilih hari"
        jadwal.hari == SETIAP_HARI -> "tiap hari"
        jadwal.hari == AKHIR_PEKAN -> "akhir pekan"
        days.size > 2 && days.last() - days.first() == days.size - 1 -> "${DAY_NAMES[days.first()]}–${DAY_NAMES[days.last()]}"
        else -> days.joinToString { DAY_NAMES[it] }
    }
}

fun Kartu.amountLabel(day: LocalDate): String {
    val value = valueOn(day)
    return when (item.ukuran) {
        Ukuran.YA_TIDAK -> if (doneOn(day)) "Selesai" else "Belum selesai"
        Ukuran.HITUNGAN -> "$value dari ${item.target}"
        Ukuran.MENIT -> "$value dari ${item.target} menit"
    }
}

fun Kartu.dueLabel(today: LocalDate): String {
    if (finishedOn != null) return "Selesai"
    val deadline = jadwal.selesai ?: return ""
    return when (val left = ChronoUnit.DAYS.between(today, deadline)) {
        0L -> "Hari ini" + (pengingat.minOfOrNull { it.jam }?.let { ", ${timeLabel(it)}" } ?: "")
        1L -> "Besok"
        in 2L..Long.MAX_VALUE -> "$left hari lagi"
        else -> "Terlambat ${-left} hari"
    }
}
