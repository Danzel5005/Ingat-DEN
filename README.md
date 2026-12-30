# Ingat DEN

Aplikasi Android offline untuk habit dan task, dengan pengingat yang tingkat ketegasannya bisa dipilih
per kartu. Semua data ada di HP. Internet hanya dipakai untuk memeriksa pembaruan aplikasi.

Kotlin, Jetpack Compose, Room, dan AlarmManager. Android 8.0 ke atas.

| Folder | Isi |
| --- | --- |
| `android-kotlin/app/src/main/java/com/ingatden/app/data` | Tabel dan database |
| `.../domain` | Aturan jadwal dan kapan pengingat berbunyi, tanpa kode Android, diuji di `src/test` |
| `.../reminder` | Alarm dan notifikasi |
| `.../ui` | Layar |
| `.../update` | Pembaruan dari GitHub Releases |

Membangun dan menguji (perlu JDK 21 dan Android SDK 36):

```powershell
cd android-kotlin; .\gradlew testDebugUnitTest assembleDebug
```

APK debug memakai id `com.ingatden.app.debug`, jadi terpasang di samping versi rilis dengan data
sendiri.

Merilis: lihat [UPDATER.md](UPDATER.md).

## Tahap

- [x] 0. Fondasi
- [x] 1. Kartu
- [x] 2. Pengingat Biasa dan Berulang
- [ ] Syarat lanjut: dipakai 7 hari, semua pengingat muncul, termasuk setelah HP dinyalakan ulang
- [ ] 3. Streak, persentase 30 hari, kalender riwayat
- [ ] 4. Tingkat Alarm
- [ ] 5. Widget
- [ ] 6. Ekspor dan impor
- [ ] 7. Uji dan rilis 1.0.0
