# Rencana Pengembangan (Planning) & Panduan Eksekusi — AktivFit

Dokumen ini berisi rencana teknis, arsitektur, timeline pengembangan, serta **prompt eksekusi khusus untuk Antigravity** agar proses *coding* aplikasi Android Kotlin berjalan terstruktur dan minim *error*.

---

## 1. Tech Stack & Arsitektur Teknis
*   **Bahasa Pemrograman**: Kotlin (100%)
*   **UI Toolkit**: Jetpack Compose + Material 3 (mendukung *Dynamic Light/Dark Mode* & efek *Glassmorphism* halus).
*   **Arsitektur**: MVVM (Model-View-ViewModel) + Clean Architecture (Presentation, Domain, Data).
*   **Dependency Injection**: Dagger Hilt.
*   **Asynchronous**: Kotlin Coroutines & StateFlow / SharedFlow.
*   **Database Lokal**: Room Database (untuk menyimpan riwayat aktivitas *offline* & *caching*).
*   **Backend & Auth**: Firebase Authentication (Email/Password & Google Sign-In), Cloud Firestore (Data User, Admin, Coaching, Toko), Firebase Storage (Foto Profil & Thumbnail).
*   **Maps & Lokasi**: OpenStreetMap (`osmdroid`) tanpa Google Maps API Key, Overpass API (pencarian lapangan terdekat), OSRM API (pembuatan rute lari/jalan), Intent Google Maps (navigasi eksternal), dan `FusedLocationProviderClient` (`play-services-location`) untuk pelacakan GPS.
*   **AI / OCR Scanner**: Google ML Kit Text Recognition v2 (membaca statistik dari foto layar *smartwatch*).
*   **Networking & Image**: Retrofit2 + OkHttp3, Coil (untuk memuat gambar/foto profil).
*   **Background Tracking**: Android Foreground Service (`LocationService`) agar pelacakan GPS tetap berjalan saat layar mati.

---

## 2. Struktur Folder Proyek (Clean Architecture)
```text
com.aktivfit.app
├── core/
│   ├── theme/          # Color.kt (Light/Dark), Type.kt, Theme.kt, GlassmorphismModifier.kt
│   ├── utils/          # Constants, Extensions, DateFormatter, Resource wrapper
│   └── components/     # ProgressRing, HeartRateChart, GlassCard, BottomNavBar
├── data/
│   ├── local/          # Room Database, DAO, Entities
│   ├── remote/         # Firebase services, Google Places/Directions API (Retrofit)
│   └── repository/     # Implementasi Repository
├── domain/
│   ├── model/          # Data class murni (Workout, UserProfile, Venue, Product, OcrResult)
│   ├── repository/     # Interface Repository
│   └── usecase/        # Logika bisnis (GetNearbyVenuesUseCase, ParseSmartwatchImageUseCase, dll)
├── presentation/
│   ├── auth/           # Login, Register, Role Selection (User/Admin)
│   ├── dashboard/      # Beranda (Progress Ring, Tidur, Yoga, Recovery, Heart Rate)
│   ├── workout/        # Pilihan Olahraga, Live Tracking (GPS), Pemanasan & Coaching
│   ├── explore/        # Peta OpenStreetMap (osmdroid) Lapangan Terdekat (Overpass), Buat Rute Lari (OSRM), OCR Scanner
│   ├── shop/           # Bilah Rekomendasi Toko Online & Produk Olahraga
│   ├── profile/        # Edit Profil, Upload Foto, Pengaturan Mode Terang/Gelap
│   └── admin/          # Panel Admin (Kelola Olahraga, Video Pemanasan, Coaching, Toko)
└── service/            # Foreground TrackingService untuk GPS & Timer
```

---

## 3. Roadmap & Timeline Pengembangan (16 Minggu / 4 Fase)

### Fase 1: Fondasi, Setup & Design System (Minggu 1–3)
*   **Minggu 1**: Setup proyek Android Studio, konfigurasi Gradle (Compose, Hilt, Room, Firebase, Maps, ML Kit), dan setup *API Keys* di `local.properties`.
*   **Minggu 2**: Implementasi **Design System** (Mode Terang & Mode Gelap sesuai palet warna, tipografi angka, komponen *GlassCard*, *ProgressRing*, dan grafik *Heart Rate*).
*   **Minggu 3**: Implementasi Navigasi (`NavHost`), *Bottom Navigation Bar*, dan alur Autentikasi (Login/Register User & Admin via Firebase Auth).

### Fase 2: Fitur Inti Tracking, Pemanasan & Profil (Minggu 4–8)
*   **Minggu 4–5**: Pembuatan layar **Dashboard Utama** (Langkah kaki, Kualitas Tidur, Durasi Yoga, Skor Pemulihan, Grafik Detak Jantung) & integrasi Room DB.
*   **Minggu 6**: Implementasi **Multi-Sport Tracking** (Lari, Jalan, Badminton, Futsal, Mini Soccer, Padel, Gym, Yoga, dll) + `Foreground Service` untuk pelacakan GPS & Timer real-time.
*   **Minggu 7**: Fitur **Pemanasan (Warm-Up) & Coaching** (daftar gerakan, timer pemanasan, rencana latihan harian).
*   **Minggu 8**: Fitur **Manajemen Profil** (Edit biodata fisik, upload foto profil ke Firebase Storage, toggle Light/Dark Mode).

### Fase 3: Fitur Cerdas (OCR, Maps, Toko) & Panel Admin (Minggu 9–13)
*   **Minggu 9–10**: Implementasi **OCR Smartwatch Scanner** menggunakan ML Kit Text Recognition + Regex parser untuk mengekstrak angka (Steps, Kcal, BPM, Durasi) dari foto *smartwatch*.
*   **Minggu 11–12**: Integrasi **OpenStreetMap (`osmdroid`)** tanpa Google Maps API Key:
    *   Filter kategori lapangan (Badminton, Futsal, Mini Soccer, Padel, Gym, Track Lari).
    *   Pemanggilan **Overpass API** untuk menampilkan lapangan olahraga terdekat + **Intent Google Maps** untuk navigasi.
    *   Pembuatan rute lari/jalan di sekitar lokasi user menggunakan **OSRM API** dan visualisasi rute pada `osmdroid`.
*   **Minggu 13**: Implementasi **Bilah Rekomendasi Toko Online** (link afiliasi/e-commerce) & **Panel Admin** (CRUD konten pemanasan, coaching, dan produk toko).

### Fase 4: Testing, Optimasi & Rilis (Minggu 14–16)
*   **Minggu 14**: Unit Testing (ViewModel & UseCase) dan UI Testing pada komponen kritis.
*   **Minggu 15**: Optimasi baterai pada `Foreground Service` GPS, perbaikan bug *edge-case* OCR, dan audit tampilan di Mode Terang & Gelap.
*   **Minggu 16**: Build APK/AAB Release, konfigurasi ProGuard/R8, dan persiapan rilis internal / Play Store.

---

## 4. Checklist Persiapan Sebelum Eksekusi
1.  Buat proyek di **Firebase Console**, aktifkan *Authentication*, *Firestore*, dan *Storage*, lalu unduh `google-services.json`.
2.  Konfigurasi Peta (Sesi 5 & Sesi 6):
    *   Aplikasi menggunakan **OpenStreetMap (`osmdroid`) + Overpass API + OSRM API + Intent Google Maps** (tidak memerlukan billing / Google Maps API Key).
    *   Tetap gunakan `FusedLocationProviderClient` (`play-services-location`) untuk GPS dan pastikan `Configuration.getInstance().userAgentValue = packageName` disetel di `AktivFitApp`.

---

## 5. Prompt Tambahan untuk Eksekusi di Antigravity

Gunakan *prompt* di bawah ini secara bertahap di **Antigravity** agar AI Agent dapat mengeksekusi proyek dengan rapi, konsisten, dan mengikuti spesifikasi PRD.

### A. Master System Prompt (Tempelkan saat memulai proyek di Antigravity)
```text
Kamu adalah Senior Android Developer spesialis Kotlin, Jetpack Compose, dan Clean Architecture.
Tugasmu adalah membangun aplikasi Android bernama "AktivFit" berdasarkan dokumen `prd_aktivfit.md` dan `planning_aktivfit.md` yang ada di workspace ini.

Aturan Eksekusi:
1. Gunakan Kotlin, Jetpack Compose (Material 3), MVVM + Clean Architecture, Dagger Hilt, Room, Coroutines/Flow, Firebase, Google Maps SDK, dan Google ML Kit.
2. Terapkan Design System secara ketat:
   - Light Mode: Background #F8FAFC, Card #FFFFFF, Text #1E293B, Accent Teal #0D9488, Heart Rate Rose #E11D48.
   - Dark Mode: Background #090D16, Card #131B2E, Text #F8FAFC, Accent Teal #2DD4BF, Heart Rate Rose #FB7185.
   - Gaya UI: Minimalis, bersih, menenangkan (seperti Apple Health & Fitbit) dengan efek glassmorphism halus dan tipografi angka yang tegas.
3. Jangan membuat semua fitur sekaligus. Kerjakan secara bertahap sesuai instruksi fase yang saya berikan, pastikan setiap file bebas dari syntax error, dan gunakan best practice Android modern.
```

### B. Prompt Eksekusi Per Tahap (Jalankan berurutan)

*   **Tahap 1 (Setup & Theme):**
    ```text
    Baca `prd_aktivfit.md` dan `planning_aktivfit.md`. Mulai dari Fase 1: Buatkan struktur folder proyek, konfigurasi `build.gradle.kts` (app & project), serta file Design System di `core/theme/` (Color.kt, Type.kt, Theme.kt, dan Modifier Glassmorphism) yang mendukung Light Mode dan Dark Mode sesuai spesifikasi hex warna di PRD.
    ```

*   **Tahap 2 (Auth & Navigasi):**
    ```text
    Lanjutkan ke sistem Autentikasi dan Navigasi. Buatkan layar Login & Register yang mendukung role "Pengguna" dan "Admin" menggunakan Firebase Auth, serta setup Navigation Graph (`NavHost`) dengan Bottom Navigation Bar (Beranda, Aktivitas, Lapangan, Toko, Profil) sesuai gaya UI modern AktivFit.
    ```

*   **Tahap 3 (Dashboard & Komponen Visual):**
    ```text
    Buatkan layar Beranda (Dashboard) di `presentation/dashboard/` lengkap dengan komponen custom Compose:
    1. Progress Ring Target Harian (warna aksen Teal).
    2. Kartu Glassmorphism untuk Kualitas Tidur, Durasi Yoga, dan Skor Pemulihan (Recovery Score).
    3. Grafik Detak Jantung (Heart Rate) menggunakan warna Rose Red (#E11D48 / #FB7185).
    Sertakan ViewModel dengan data dummy realistis yang terhubung ke Room Database.
    ```

*   **Tahap 4 (Multi-Sport Tracking, Pemanasan & Coaching):**
    ```text
    Implementasikan fitur Aktivitas (`presentation/workout/`) yang mencakup:
    1. Pilihan olahraga lengkap (Lari, Jalan, Badminton, Futsal, Mini Soccer, Padel, Gym, Yoga, dll).
    2. Modul Pemanasan (Warm-Up) dengan timer dan panduan gerakan, serta modul Coaching.
    3. Live Tracking Screen + Android Foreground Service untuk mencatat durasi, jarak GPS, dan estimasi kalori.
    ```

*   **Tahap 5 (Google Maps Lapangan & OCR Smartwatch):**
    ```text
    Implementasikan layar Eksplor & Pindai (`presentation/explore/`):
    1. Integrasi Google Maps + Places API dengan chip filter (Badminton, Futsal, Mini Soccer, Padel, Gym, Track Lari) untuk menampilkan lapangan terdekat dari lokasi user.
    2. Fitur "Buat Jalur Lari / Running Track" di sekitar lokasi user menggunakan Directions API.
    3. Fitur OCR Smartwatch Scanner menggunakan Google ML Kit Text Recognition untuk mengambil foto layar smartwatch, mengekstrak teks (Steps, Kcal, BPM, Durasi) dengan Regex, lalu menyimpannya ke riwayat aktivitas.
    ```

*   **Tahap 6 (Toko, Profil & Panel Admin):**
    ```text
    Selesaikan fitur terakhir:
    1. Bilah Rekomendasi Toko Online (`presentation/shop/`) berisi katalog peralatan olahraga pilihan yang mengarah ke tautan e-commerce.
    2. Layar Profil (`presentation/profile/`) untuk edit biodata, upload foto profil, dan switch Light/Dark Mode.
    3. Panel Admin (`presentation/admin/`) khusus role Admin untuk mengelola daftar olahraga, materi pemanasan/coaching, dan produk rekomendasi toko.
    ```