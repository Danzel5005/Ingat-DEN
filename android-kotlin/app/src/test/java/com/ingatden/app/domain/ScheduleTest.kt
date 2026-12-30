package com.ingatden.app.domain

import com.ingatden.app.data.Catatan
import com.ingatden.app.data.Item
import com.ingatden.app.data.Jadwal
import com.ingatden.app.data.Jenis
import com.ingatden.app.data.Kartu
import com.ingatden.app.data.Pengingat
import com.ingatden.app.data.SETIAP_HARI
import com.ingatden.app.data.Tingkat
import com.ingatden.app.data.Ukuran
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleTest {
    /** A Wednesday. */
    private val today = LocalDate.of(2026, 12, 30)
    private fun at(time: String, day: LocalDate = today): LocalDateTime = day.atTime(LocalTime.parse(time))

    private fun habit(
        id: Long = 1, hari: Int = SETIAP_HARI, perMinggu: Int? = null, selesai: LocalDate? = null, fokus: Boolean = false,
        done: List<LocalDate> = emptyList(), mulai: LocalDate = today.minusDays(60),
    ) = Kartu(Item(id, nama = "h$id", fokus = fokus), Jadwal(id, hari, mulai, selesai, perMinggu), emptyList(), done.map { Catatan(id, it, 1, it.atTime(8, 0)) })

    private fun task(id: Long, deadline: LocalDate, done: LocalDate? = null, fokus: Boolean = false) = Kartu(
        Item(id, Jenis.TASK, "t$id", fokus = fokus), Jadwal(id, mulai = today, selesai = deadline), emptyList(),
        listOfNotNull(done?.let { Catatan(id, it, 1, it.atTime(8, 0)) }),
    )

    private fun ring(jam: String, tingkat: Tingkat = Tingkat.BIASA, terakhir: LocalDateTime = at("00:00", today.minusDays(1)), tunda: LocalDateTime? = null) =
        Pengingat(1, 1, LocalTime.parse(jam), tingkat, terakhir, tunda)

    @Test
    fun `days and date range decide when a habit shows`() {
        assertTrue(habit(hari = HARI_KERJA).scheduledOn(today))
        assertFalse(habit(hari = AKHIR_PEKAN).scheduledOn(today))
        assertTrue(habit(hari = AKHIR_PEKAN).scheduledOn(LocalDate.of(2027, 1, 3)))
        assertFalse(habit(mulai = today.plusDays(1)).scheduledOn(today))
        assertTrue(habit(selesai = today).scheduledOn(today))
        assertFalse(habit(selesai = today).scheduledOn(today.plusDays(1)))
    }

    @Test
    fun `a weekly habit leaves once its week is full and returns on Monday`() {
        val monday = monday(today)
        val card = habit(perMinggu = 2, done = listOf(monday, monday.plusDays(1)))
        assertTrue("the day it was done still shows", card.scheduledOn(monday.plusDays(1)))
        assertFalse(card.scheduledOn(today))
        assertTrue(card.scheduledOn(monday.plusDays(7)))
        assertTrue("last week does not count", habit(perMinggu = 1, done = listOf(monday.minusDays(1))).scheduledOn(today))
    }

    @Test
    fun `overdue tasks move to today and finished ones stay put`() {
        val late = task(1, today.minusDays(3))
        val finished = task(2, today.minusDays(3), done = today.minusDays(1))
        val cards = listOf(late, finished, task(3, today.plusDays(1)))
        assertEquals(listOf(late), dayView(cards, today, today).tasks)
        assertEquals(listOf(finished), dayView(cards, today.minusDays(1), today).tasks)
        assertEquals("Terlambat 3 hari", late.dueLabel(today))
        assertEquals("Besok", cards[2].dueLabel(today))
    }

    @Test
    fun `focus shows three at most and loses nothing`() {
        val cards = (1L..3L).map { habit(it, fokus = true) } + task(4, today, fokus = true)
        val view = dayView(cards, today, today)
        assertEquals(3, view.focus.size)
        assertEquals(listOf(4L), view.tasks.map { it.item.id })
        assertEquals(3, view.habits.size)
        assertEquals(3, focusTaken(cards, except = 1))
        assertEquals(0, focusTaken(listOf(task(4, today, done = today, fokus = true)), except = 0))
    }

    @Test
    fun `raising the target later keeps old days done`() {
        val card = habit(done = listOf(today)).let { it.copy(item = it.item.copy(ukuran = Ukuran.HITUNGAN, target = 8)) }
        assertTrue(card.doneOn(today))
        assertEquals(1f, card.progressOn(today))
    }

    @Test
    fun `schedule labels`() {
        val label = { hari: Int -> scheduleLabel(Jadwal(1, hari, today)) }
        assertEquals("tiap hari", label(SETIAP_HARI))
        assertEquals("Sen–Jum", label(HARI_KERJA))
        assertEquals("akhir pekan", label(AKHIR_PEKAN))
        assertEquals("Sen–Sab", label(0b0111111))
        assertEquals("Sen, Rab, Jum", label(0b0010101))
        assertEquals("3× seminggu", scheduleLabel(Jadwal(1, mulai = today, perMinggu = 3)))
        assertEquals("Rabu, 30 Desember", fullDate(today))
    }

    @Test
    fun `a plain reminder rings once a day until done`() {
        val r = ring("19:30")
        assertFalse(habit().isDue(r, at("19:29")))
        assertTrue(habit().isDue(r, at("19:30")))
        assertFalse(habit().isDue(r.copy(terakhir = at("19:30")), at("19:31")))
        assertFalse(habit(done = listOf(today)).isDue(r, at("19:30")))
        assertEquals(at("19:30"), habit().nextRing(r, at("08:00")))
        assertEquals(at("19:30", today.plusDays(1)), habit().nextRing(r, at("19:30")))
        assertEquals(at("19:30", today.plusDays(1)), habit(done = listOf(today)).nextRing(r, at("08:00")))
        assertEquals(at("19:30", today.plusDays(7)), habit(hari = 0b0000100).nextRing(r, at("20:00")))
    }

    @Test
    fun `a repeating reminder comes back six times`() {
        val r = ring("19:30", Tingkat.BERULANG)
        var now = at("19:29")
        val rings = generateSequence { habit().nextRing(r, now)?.also { now = it } }.take(8).toList()
        assertEquals((0L..6L).map { at("19:30").plusMinutes(it * 10) } + at("19:30", today.plusDays(1)), rings)
    }

    @Test
    fun `repeats after midnight belong to the day before`() {
        val r = ring("23:50", Tingkat.BERULANG, terakhir = at("23:50"))
        val later = at("00:00", today.plusDays(1))
        assertEquals(today, r.dayAt(later))
        assertTrue(habit().isDue(r, later))
        assertFalse(habit(done = listOf(today)).isDue(r, later))
    }

    @Test
    fun `a ring missed while the phone was off comes later the same day only`() {
        assertTrue(habit().isDue(ring("07:00"), at("12:00")))
        assertFalse(habit().isDue(ring("20:00"), at("07:00")))
        assertTrue(habit().isDue(ring("23:30"), at("00:30")))
    }

    @Test
    fun `snooze replaces the next ring`() {
        val r = ring("19:30", Tingkat.BERULANG, terakhir = at("19:30"), tunda = at("19:43"))
        assertEquals(at("19:43"), habit().nextRing(r, at("19:33")))
        assertFalse(habit().isDue(r, at("19:40")))
        assertTrue(habit().isDue(r, at("19:43")))
        assertEquals("done in the meantime", at("19:30", today.plusDays(1)), habit(done = listOf(today)).nextRing(r, at("19:33")))
    }

    @Test
    fun `a task rings on its deadline and an archived card never`() {
        val r = ring("09:00")
        val far = task(1, today.plusDays(90))
        assertEquals(at("09:00", today.plusDays(90)), far.nextRing(r, at("08:00")))
        assertNull(far.nextRing(r, at("10:00", today.plusDays(90))))
        assertNull(task(1, today, done = today).nextRing(r, at("08:00")))
        assertNull(habit().let { it.copy(item = it.item.copy(arsip = true)) }.nextRing(r, at("08:00")))
    }
}
