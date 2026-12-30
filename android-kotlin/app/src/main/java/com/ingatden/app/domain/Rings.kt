package com.ingatden.app.domain

import com.ingatden.app.data.Kartu
import com.ingatden.app.data.Pengingat
import com.ingatden.app.data.Tingkat
import java.time.LocalDate
import java.time.LocalDateTime

const val REPEAT_MINUTES = 10L
private const val REPEATS = 6
private const val LATE_HOURS = 2L

/** The day a ring at [time] is about: repeats and snoozes of 23.50 come after midnight. */
fun Pengingat.dayAt(time: LocalDateTime): LocalDate =
    if (time.toLocalTime() >= jam) time.toLocalDate() else time.toLocalDate().minusDays(1)

private fun Pengingat.slots(day: LocalDate): List<LocalDateTime> =
    (0..if (tingkat == Tingkat.BERULANG) REPEATS else 0).map { day.atTime(jam).plusMinutes(it * REPEAT_MINUTES) }

private fun Kartu.needs(day: LocalDate): Boolean =
    !item.arsip && !doneOn(day) && if (isTask) day == jadwal.selesai else scheduledOn(day)

/**
 * Whether [reminder] has something to say at [now] that it has not said yet. Also
 * true for a ring missed while the phone was off, unless that was yesterday.
 */
fun Kartu.isDue(reminder: Pengingat, now: LocalDateTime): Boolean {
    if (!needs(reminder.dayAt(now))) return false
    if (reminder.tunda != null && reminder.tunda > now) return false
    val slot = (reminder.slots(reminder.dayAt(now)) + listOfNotNull(reminder.tunda)).filter { it <= now }.max()
    return slot > reminder.terakhir && (slot.toLocalDate() == now.toLocalDate() || slot >= now.minusHours(LATE_HOURS))
}

/** The next moment [reminder] should ring, null when it has nothing left. */
fun Kartu.nextRing(reminder: Pengingat, now: LocalDateTime): LocalDateTime? {
    reminder.tunda?.let { if (it > now && needs(reminder.dayAt(it))) return it }
    val start = if (isTask) jadwal.selesai ?: return null else maxOf(jadwal.mulai, now.toLocalDate().minusDays(1))
    // Eight days on always include the same weekday again, also when today's ring has passed.
    return (0L..8L).asSequence().map(start::plusDays).filter(::needs).flatMap { reminder.slots(it) }.firstOrNull { it > now }
}
