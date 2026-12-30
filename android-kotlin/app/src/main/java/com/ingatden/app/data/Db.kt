package com.ingatden.app.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.Update
import androidx.room.Upsert
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.flow.Flow

@Dao
abstract class KartuDao {
    // shortcut: loads the whole history on every change, load a date range once a phone holds years of records.
    @Transaction
    @Query("SELECT * FROM item")
    abstract fun watch(): Flow<List<Kartu>>

    @Transaction
    @Query("SELECT * FROM item")
    abstract suspend fun all(): List<Kartu>

    @Query("SELECT * FROM item WHERE id = :id")
    abstract suspend fun item(id: Long): Item?

    @Query("SELECT * FROM catatan WHERE itemId = :itemId AND tanggal = :day")
    protected abstract suspend fun record(itemId: Long, day: LocalDate): Catatan?

    @Insert
    protected abstract suspend fun insert(item: Item): Long

    @Update
    protected abstract suspend fun update(item: Item)

    @Upsert
    protected abstract suspend fun put(jadwal: Jadwal)

    @Insert
    protected abstract suspend fun insert(pengingat: List<Pengingat>)

    @Update
    abstract suspend fun update(pengingat: Pengingat)

    @Query("DELETE FROM pengingat WHERE itemId = :itemId")
    protected abstract suspend fun clearReminders(itemId: Long)

    @Query("UPDATE pengingat SET tunda = :until WHERE id = :id")
    abstract suspend fun snooze(id: Long, until: LocalDateTime)

    @Query("UPDATE item SET arsip = :arsip WHERE id = :id")
    abstract suspend fun archive(id: Long, arsip: Boolean)

    @Query("DELETE FROM item WHERE id = :id")
    abstract suspend fun delete(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract suspend fun put(catatan: Catatan)

    @Query("DELETE FROM catatan WHERE itemId = :itemId AND tanggal = :day")
    protected abstract suspend fun clearRecord(itemId: Long, day: LocalDate)

    /** Creates or changes an item. New reminder times start counting from [now], so none rings for a time already passed. */
    @Transaction
    open suspend fun save(item: Item, jadwal: Jadwal, times: List<LocalTime>, tingkat: Tingkat, now: LocalDateTime): Long {
        val id = if (item.id == 0L) insert(item) else item.id.also { update(item) }
        put(jadwal.copy(itemId = id))
        clearReminders(id)
        insert(times.map { Pengingat(itemId = id, jam = it, tingkat = tingkat, terakhir = now) })
        // Today follows the new target; earlier days keep what they were.
        record(id, now.toLocalDate())?.let { setValue(id, it.tanggal, it.nilai, now) }
        return id
    }

    /** Adds to what is stored, not to what the screen showed, so fast taps all count. */
    @Transaction
    open suspend fun add(itemId: Long, day: LocalDate, amount: Int, now: LocalDateTime) =
        setValue(itemId, day, (record(itemId, day)?.nilai ?: 0) + amount, now)

    @Transaction
    open suspend fun setValue(itemId: Long, day: LocalDate, value: Int, now: LocalDateTime) {
        val target = item(itemId)?.target ?: return
        if (value <= 0) return clearRecord(itemId, day)
        val doneAt = if (value >= target) record(itemId, day)?.selesaiPada ?: now else null
        put(Catatan(itemId, day, value, doneAt))
    }

    /** Never lowers a value that is already past the target. */
    @Transaction
    open suspend fun finish(itemId: Long, day: LocalDate, now: LocalDateTime) {
        val target = item(itemId)?.target ?: return
        setValue(itemId, day, maxOf(target, record(itemId, day)?.nilai ?: 0), now)
    }

    /** A task has one record, on whichever day it was finished. */
    @Query("DELETE FROM catatan WHERE itemId = :itemId")
    abstract suspend fun reopen(itemId: Long)
}

/** ISO text sorts in time order and stays readable in a backup. */
class Converters {
    @TypeConverter fun date(value: String?): LocalDate? = value?.let(LocalDate::parse)
    @TypeConverter fun date(value: LocalDate?): String? = value?.toString()
    @TypeConverter fun time(value: String?): LocalTime? = value?.let(LocalTime::parse)
    @TypeConverter fun time(value: LocalTime?): String? = value?.toString()
    @TypeConverter fun dateTime(value: String?): LocalDateTime? = value?.let(LocalDateTime::parse)
    @TypeConverter fun dateTime(value: LocalDateTime?): String? = value?.truncatedTo(ChronoUnit.SECONDS)?.toString()
}

@Database(entities = [Item::class, Jadwal::class, Pengingat::class, Catatan::class], version = 1)
@TypeConverters(Converters::class)
abstract class Db : RoomDatabase() {
    abstract fun dao(): KartuDao

    companion object {
        @Volatile
        private var instance: Db? = null

        fun dao(context: Context): KartuDao = (
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(context.applicationContext, Db::class.java, "ingat-den.db").build().also { instance = it }
            }
            ).dao()
    }
}
