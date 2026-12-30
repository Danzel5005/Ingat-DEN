package com.ingatden.app.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

// Room stores these enums by name: renaming a constant needs a migration.

enum class Jenis { HABIT, TASK }

enum class Waktu(val label: String) { PAGI("Pagi"), SIANG("Siang"), MALAM("Malam"), KAPAN_SAJA("Kapan saja") }

enum class Ukuran(val label: String) { YA_TIDAK("Ya/tidak"), HITUNGAN("Hitungan"), MENIT("Menit") }

enum class Tingkat(val label: String, val arti: String) {
    BIASA("Biasa", "Satu notifikasi dengan tombol Selesai dan Tunda."),
    BERULANG("Berulang", "Muncul lagi tiap 10 menit sampai selesai, maksimal 6 kali."),
}

enum class Warna(val label: String, val argb: Long) {
    HIJAU("Hijau", 0xFF256F4F),
    TOSKA("Toska", 0xFF1D6B6C),
    BIRU("Biru", 0xFF2A5C94),
    NILA("Nila", 0xFF4B468C),
    COKELAT("Cokelat", 0xFF8A6026),
    MARUN("Marun", 0xFF8C444B),
}

enum class Ikon(val label: String) {
    BUKU("Buku"), GERAK("Gerak"), AIR("Air"), MEJA("Meja"), TIDUR("Tidur"), MUSIK("Musik"),
    MAKAN("Makan"), HATI("Hati"), UANG("Uang"), HP("HP"), BINTANG("Bintang"), BERKAS("Berkas"),
}

@Entity(tableName = "item")
data class Item(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val jenis: Jenis = Jenis.HABIT,
    val nama: String = "",
    val ikon: Ikon = Ikon.BUKU,
    val warna: Warna = Warna.HIJAU,
    val waktu: Waktu = Waktu.PAGI,
    val ukuran: Ukuran = Ukuran.YA_TIDAK,
    val target: Int = 1,
    val fokus: Boolean = false,
    val arsip: Boolean = false,
)

/** [hari] has one bit per weekday, Monday first. For a task [selesai] is its deadline. */
@Entity(
    tableName = "jadwal",
    foreignKeys = [ForeignKey(entity = Item::class, parentColumns = ["id"], childColumns = ["itemId"], onDelete = ForeignKey.CASCADE)],
)
data class Jadwal(
    @PrimaryKey val itemId: Long = 0,
    val hari: Int = SETIAP_HARI,
    val mulai: LocalDate,
    val selesai: LocalDate? = null,
    /** "X kali seminggu"; replaces [hari]. */
    val perMinggu: Int? = null,
)

const val SETIAP_HARI = 0b1111111

/** Times are wall-clock times, so a reminder at 07.00 stays at 07.00 in another time zone. */
@Entity(
    tableName = "pengingat",
    foreignKeys = [ForeignKey(entity = Item::class, parentColumns = ["id"], childColumns = ["itemId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("itemId")],
)
data class Pengingat(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val itemId: Long,
    val jam: LocalTime,
    val tingkat: Tingkat,
    /** Everything up to here has rung or been skipped. */
    val terakhir: LocalDateTime,
    val tunda: LocalDateTime? = null,
)

/**
 * [selesaiPada] decides whether the day counts as done, not [nilai] against the
 * target: raising a target later must not undo the days before it.
 */
@Entity(
    tableName = "catatan",
    primaryKeys = ["itemId", "tanggal"],
    foreignKeys = [ForeignKey(entity = Item::class, parentColumns = ["id"], childColumns = ["itemId"], onDelete = ForeignKey.CASCADE)],
)
data class Catatan(
    val itemId: Long,
    val tanggal: LocalDate,
    val nilai: Int,
    val selesaiPada: LocalDateTime? = null,
)

/** One habit or task with everything that belongs to it. */
data class Kartu(
    @Embedded val item: Item,
    @Relation(parentColumn = "id", entityColumn = "itemId") val jadwal: Jadwal,
    @Relation(parentColumn = "id", entityColumn = "itemId") val pengingat: List<Pengingat> = emptyList(),
    @Relation(parentColumn = "id", entityColumn = "itemId") val catatan: List<Catatan> = emptyList(),
)
