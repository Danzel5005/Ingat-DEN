# Rilis dan pembaruan Ingat DEN

Aplikasi membaca `latest.json` dari GitHub Releases di `Danzel5005/Ingat-DEN`, paling sering setiap
4 jam, mengunduh APK yang `versionCode`-nya lebih tinggi, mencocokkan SHA-256, lalu menampilkan tombol
**Pasang**. Repo harus publik, supaya HP tidak memerlukan token. APK debug tidak memeriksa pembaruan.

## Persiapan sekali saja, sebelum rilis pertama

Empat nilai ini tidak bisa diganti setelah ada HP yang memasang aplikasi:

| Nilai | Isi | Akibat bila berubah |
| --- | --- | --- |
| `applicationId` | `com.ingatden.app` | Terpasang sebagai aplikasi kedua dengan data kosong |
| Kunci tanda tangan | `ingat-den.jks`, alias `ingat-den` | Android menolak pembaruan |
| Repo | `Danzel5005/Ingat-DEN` | Aplikasi berhenti menerima pembaruan |
| Nama APK | `Ingat-DEN-<versi>.apk` | Unduhan gagal |

1. Buat kunci. `keytool` meminta kata sandi; simpan di pengelola kata sandi.

   ```powershell
   & "$env:JAVA_HOME\bin\keytool.exe" -genkeypair -keystore "$env:USERPROFILE\.android\ingat-den.jks" -alias ingat-den -keyalg RSA -keysize 4096 -validity 36500 -dname "CN=Ingat DEN"
   ```

2. Simpan salinan `ingat-den.jks` dan kata sandinya di luar laptop. Kalau hilang, tidak ada versi baru
   yang bisa dipasang di atas aplikasi yang sudah terpasang.
3. Lihat sidik jarinya, lalu isi `CERT_SHA256` di `.github/workflows/release.yml` dengan huruf kecil
   tanpa titik dua. Selama isinya `BELUM_DIISI`, workflow menolak merilis.

   ```powershell
   & "$env:JAVA_HOME\bin\keytool.exe" -list -v -keystore "$env:USERPROFILE\.android\ingat-den.jks" -alias ingat-den
   ```

4. Setelah repo ada di GitHub, isi dua secret. Yang kedua meminta kata sandi kunci.

   ```powershell
   gh secret set ANDROID_KEYSTORE_BASE64 --repo Danzel5005/Ingat-DEN --body ([Convert]::ToBase64String([IO.File]::ReadAllBytes("$env:USERPROFILE\.android\ingat-den.jks")))
   ```

   ```powershell
   gh secret set ANDROID_KEYSTORE_PASSWORD --repo Danzel5005/Ingat-DEN
   ```

## Merilis

Branch menentukan jalurnya: `main` untuk stabil (`1.0.0`), `beta` untuk beta (`0.1.0-beta.1`).

1. Tambahkan bagian `## <versi> (tanggal)` di paling atas `CHANGELOG.md`. Isinya menjadi catatan rilis.
2. Klik dua kali `rilis.bat`. Skrip menaikkan versi, menjalankan tes, meng-commit, lalu mengirim branch
   dan tag setelah kamu mengetik nomor versinya.
3. GitHub Actions menguji, menandatangani, dan menerbitkan APK beserta `latest.json`.

Beta terbit sebagai prerelease. Workflow menyalin `latest.json`-nya ke rilis bertag `jalur-beta`, yang
dibaca HP yang ikut beta. Rilis itu dibuat otomatis; jangan dihapus. HP yang memasang versi beta otomatis
ikut jalur beta.

Kalau workflow gagal, rilis tetap draft dan tidak sampai ke HP. Kalau versi yang terbit ternyata rusak,
terbitkan versi yang lebih tinggi; Android menolak turun versi.

## Yang perlu dipantau

- **Verifikasi developer Google** berlaku di Indonesia sejak 30 September 2026, dan pembaruan aplikasi
  yang tidak terdaftar bisa gagal. Lihat <https://developer.android.com/developer-verification/guides/faq>.
- **Google Play** hanya menerima `USE_EXACT_ALARM` dari aplikasi yang memenuhi kebijakannya. Kalau nanti
  masuk Play, hapus izin itu dan batas `maxSdkVersion` pada `SCHEDULE_EXACT_ALARM`. Kode sudah memeriksa
  izin itu di Android 12 ke atas.
