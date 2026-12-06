# Aturan Proyek (Project Rules) — AktivFit

Dokumen ini adalah aturan wajib yang harus dipatuhi pada setiap sesi pengembangan aplikasi Android **AktivFit**. Baca bersama `@docs/prd_aktivfit.md` dan `@docs/planning_aktivfit.md` sebelum menulis atau mengubah kode.

---

## 1. Tech Stack & Larangan Keras
* **Bahasa:** 100% Kotlin (Kotlin DSL untuk Gradle: `build.gradle.kts`).
* **UI Framework:** **WAJIB 100% Jetpack Compose + Material 3**.
  * **DILARANG** membuat file layout XML baru (`res/layout/*.xml`) atau mencampur Fragment/ViewBinding dengan Compose.
  * Pengecualian XML hanya untuk `AndroidManifest.xml`, `strings.xml`, `themes.xml` dasar (splash/system bar), icon launcher, dan vector drawable.
  * Untuk komponen yang belum memiliki native Compose penuh (seperti `PreviewView` CameraX), bungkus dengan aman menggunakan `AndroidView`.
* **Dependency Management:** Semua library dan versi **WAJIB** dikelola melalui `gradle/libs.versions.toml` (Gradle Version Catalog). Dilarang menulis versi library secara langsung (*hardcode*) di `app/build.gradle.kts`.
* **Minimum & Target SDK:** `minSdk = 26` (Android 8.0), `targetSdk = 35`.

---

## 2. Arsitektur & Struktur Kode
* **Pola Arsitektur:** MVVM + Clean Architecture ringan dengan pemisahan layer ketat:
  * `core/` — Theme, warna, tipografi, komponen UI reusable, dan utility.
  * `data/` — Room Database (`local/`), Firebase & Retrofit API (`remote/`), dan implementasi Repository.
  * `domain/` — Model data murni, interface Repository, dan UseCase.
  * `presentation/` — Screen Compose, UI State, dan ViewModel per fitur (`auth`, `dashboard`, `workout`, `explore`, `shop`, `profile`, `admin`).
  * `service/` — Android Foreground Service untuk pelacakan GPS & timer latar belakang.
  * `di/` — Modul Dependency Injection (Dagger Hilt).
* **State Management:**
  * Gunakan `StateFlow` / `MutableStateFlow` di ViewModel dan konsumsi di Compose dengan `collectAsStateWithLifecycle()`.
  * Terapkan *Unidirectional Data Flow (UDF)*: UI hanya memancarkan event ke ViewModel, dan ViewModel memperbarui satu objek `UiState` yang immutable (`data class`).
* **Asynchronous:** Gunakan Kotlin Coroutines (`viewModelScope`, `Dispatchers.IO` untuk operasi database/jaringan/OCR). Dilarang melakukan operasi berat di *Main Thread*.
* **Dependency Injection:** Gunakan **Dagger Hilt** dengan **KSP** (bukan `kapt` kecuali terpaksa oleh library tertentu).

---

## 3. Aturan Design System & UI/UX
* **Gaya Visual:** Bersih, modern, sporty, dan menenangkan (referensi Apple Health & Fitbit) dengan efek *glassmorphism* halus serta tipografi angka yang tegas (`FontFeatureSettings = "tnum"` / tabular numbers untuk angka metrik dan timer).
* **Dukungan Penuh Mode Terang & Mode Gelap:**
  * **DILARANG** melakukan *hardcode* kode warna hex di dalam file Screen atau Component.
  * Semua warna wajib diambil dari `MaterialTheme.colorScheme` atau `LocalAktivFitColors.current`.
* **Token Warna Baku:**
  * **Light Mode:** Background `#F8FAFC`, Card `#FFFFFF`, Primary Text `#1E293B`, Secondary Text `#64748B`, Accent Teal `#0D9488`, Heart Rate Rose `#E11D48`.
  * **Dark Mode:** Background `#090D16`, Card `#131B2E`, Primary Text `#F8FAFC`, Secondary Text `#94A3B8`, Accent Teal `#2DD4BF`, Heart Rate Rose `#FB7185`.
* **Preview Wajib:** Setiap komponen UI di `core/components/` dan layar utama di `presentation/` wajib menyertakan `@Preview` untuk Light Mode dan Dark Mode agar mudah diverifikasi di Android Studio.
* **Bahasa Antarmuka:** Seluruh teks UI yang tampil ke pengguna wajib menggunakan **Bahasa Indonesia** yang natural dan konsisten.

---

## 4. Keamanan, Izin & Stabilitas Android
* **Arsitektur Peta & API Key:**
  * Peta aplikasi (Sesi 5 pelacakan rute & Sesi 6 eksplorasi lapangan/rute lari) menggunakan **OpenStreetMap (`osmdroid`) + Overpass API + OSRM API + Intent Google Maps** (gratis tanpa Google Maps API Key), sementara pelacakan GPS tetap memakai `FusedLocationProviderClient` (`play-services-location`).
  * **DILARANG** menulis API Key atau rahasia pihak ketiga langsung di dalam kode Kotlin atau `AndroidManifest.xml`. Simpan rahasia opsional di `local.properties` bila diperlukan.
* **Runtime Permissions:** Tangani izin sensitif (`ACCESS_FINE_LOCATION`, `CAMERA`, `POST_NOTIFICATIONS`) secara elegan di Compose dengan penjelasan manfaat izin sebelum meminta akses dan fallback yang aman jika ditolak.
* **Offline-First & Error Handling:**
  * Simpan riwayat latihan dan log harian di Room Database agar tetap bisa dibuka tanpa internet.
  * Setiap layar yang memuat data asinkron wajib memiliki 3 state yang jelas: **Loading**, **Content**, dan **Error / Empty State**.
* **Role Security:** Pemisahan akses `USER` dan `ADMIN` harus dicek dari dokumen user di Firestore, bukan hanya dari tombol/toggle lokal.

---

## 5. Protokol Eksekusi Agen (Antigravity Workflow)
1. **Fokus Satu Fase:** Hanya buat atau ubah file yang relevan dengan fase/fitur yang sedang diminta. **DILARANG** mengubah atau menghapus fitur dari fase sebelumnya yang sudah berjalan normal tanpa instruksi eksplisit.
2. **Rencana Sebelum Eksekusi:** Untuk perubahan lintas file (> 2 file), paparkan daftar file yang akan dibuat/diubah terlebih dahulu dan tunggu persetujuan sebelum menulis kode.
3. **Kode Lengkap & Bersih:** Jangan pernah meninggalkan placeholder seperti `// TODO: implementasi nanti` pada logika inti yang diminta pada fase berjalan.
4. **Verifikasi Build Wajib:** Setelah selesai menulis atau mengubah kode, wajib jalankan perintah berikut di terminal:
   ```bash
   ./gradlew assembleDebug
   ```
   Perbaiki seluruh error kompilasi, missing import, atau konflik dependency sampai status akhir **`BUILD SUCCESSFUL`** sebelum menyatakan tugas selesai.
5. **Pengujian Logika Kritis:** Untuk logika parsing (seperti `SmartwatchOcrParser` dan rumus `Recovery Score`), wajib sertakan Unit Test dan verifikasi dengan `./gradlew testDebugUnitTest`.