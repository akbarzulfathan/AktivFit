# Product Requirement Document (PRD) — AktivFit

| Atribut | Detail |
| :--- | :--- |
| **Nama Produk** | AktivFit — Sport Tracking & Wellness App |
| **Platform** | Android (Native Kotlin + Jetpack Compose) |
| **Minimum SDK** | Android 8.0 (API Level 26) |
| **Target SDK** | Android 15 (API Level 35) |
| **Bahasa Utama** | Bahasa Indonesia |
| **Versi Dokumen** | 1.0 (Siap Eksekusi) |

---

## 1. Ringkasan Eksekutif & Tujuan
**AktivFit** adalah aplikasi pelacakan olahraga dan kebugaran (*sport tracking & wellness*) berbasis Android yang menggabungkan pemantauan aktivitas harian, panduan pemanasan & *coaching*, pencarian fasilitas olahraga terdekat via Google Maps, pemindaian statistik *smartwatch* berbasis gambar (OCR), serta rekomendasi belanja peralatan olahraga dalam satu antarmuka yang bersih, sporty, dan menenangkan.

### Tujuan Utama:
1.  Membantu pengguna melacak berbagai jenis olahraga secara akurat sekaligus memantau metrik kesehatan (langkah, tidur, yoga, detak jantung, dan pemulihan).
2.  Menjembatani pengguna *smartwatch* non-sinkronisasi otomatis melalui fitur **OCR Image Scan**.
3.  Memudahkan pengguna menemukan lapangan olahraga terdekat dan membuat rute lari di sekitar lokasi mereka.

---

## 2. Peran Pengguna (User Roles) & Autentikasi

### 2.1 Pengguna (User)
*   Mendaftar & masuk menggunakan Email/Password atau Google Sign-In.
*   Mengakses seluruh fitur pelacakan olahraga, pemanasan, *coaching*, OCR scanner, peta lapangan, rekomendasi toko, dan pengaturan profil.

### 2.2 Admin
*   Masuk menggunakan kredensial khusus Admin (verifikasi *role* di Firestore).
*   Mengakses **Panel Admin** untuk melakukan CRUD (Create, Read, Update, Delete) pada:
    *   Daftar kategori olahraga.
    *   Konten video/panduan pemanasan & program *coaching*.
    *   Daftar rekomendasi produk & tautan toko online.

---

## 3. Spesifikasi Fitur (Functional Requirements)

### FR-01: Dashboard Kebugaran & Analisis Data
*   **Target Harian (Progress Ring)**: Menampilkan jumlah langkah kaki harian terhadap target (misal: `10.452 / 12.000 langkah`) dengan cincin progres berwarna aksen *Teal*.
*   **Metrik Wellness**: Kartu terpisah bergaya *glassmorphism* halus untuk:
    *   **Kualitas Tidur** (durasi & status, misal: `7j 45m - Baik`).
    *   **Durasi Yoga / Mindfulness** (menit).
    *   **Skor Pemulihan (Recovery Score)** dalam persentase (`82% - Sangat Siap`).
    *   **Grafik Detak Jantung (Heart Rate)** dengan kurva halus berwarna merah mawar (*Rose Red*).
*   **Rekap & Analisis**: Ringkasan data harian, mingguan, dan bulanan berdasarkan seluruh aktivitas yang telah dicatat.

### FR-02: Pilihan Olahraga Lengkap & Live Tracking
*   **Kategori Olahraga**: Lari, Jalan Kaki, Badminton, Futsal, Mini Soccer, Padel, Gym/Fitness, Yoga, Bersepeda, Renang, dan Basket.
*   **Live Tracking**:
    *   Timer real-time, estimasi kalori terbakar, jarak tempuh (GPS untuk *outdoor*), dan *pace*.
    *   Berjalan di latar belakang menggunakan *Foreground Service* agar tidak terhenti saat layar terkunci.

### FR-03: Pemanasan (Warm-Up) & Coaching
*   **Pemanasan**: Rekomendasi gerakan pemanasan spesifik sebelum memulai olahraga tertentu, dilengkapi panduan langkah dan *countdown timer*.
*   **Coaching**: Program latihan terstruktur (misal: *Pemula 5K*, *Stamina Badminton*, *Fat Burn 14 Hari*) dengan pelacakan progres penyelesaian.

### FR-04: Pemindai Statistik Smartwatch (OCR Image Scan)
*   Pengguna dapat mengambil foto layar *smartwatch* / *fitness tracker* atau memilih gambar dari galeri.
*   Sistem menggunakan **Google ML Kit Text Recognition** untuk membaca teks pada gambar.
*   Algoritma *parser* mengekstrak metrik utama: **Langkah (Steps)**, **Kalori (Kcal)**, **Detak Jantung (BPM)**, dan **Durasi**.
*   Pengguna dapat meninjau/mengedit hasil ekstraksi sebelum menyimpannya ke riwayat aktivitas.

### FR-05: Pencari Lapangan Olahraga & Pembuat Jalur Lari (Google Maps)
*   **Pencarian Lapangan Terdekat**:
    *   Deteksi lokasi pengguna saat ini via GPS.
    *   Filter kategori interaktif: *Badminton, Futsal, Mini Soccer, Padel, Gym, Track Lari*.
    *   Menampilkan pin lokasi lapangan terdekat di peta beserta nama, rating, jarak, dan tombol navigasi ke Google Maps.
*   **Pembuat Jalur Lari (Running Track)**:
    *   Membantu pengguna membuat atau memilih jalur lari/jalan kaki yang aman di sekitar area mereka menggunakan *Google Directions API*.

### FR-06: Bilah Rekomendasi Toko Online
*   Menampilkan katalog kurasi peralatan olahraga pilihan (sepatu lari, raket badminton, matras yoga, *smartwatch*, jersey, dll).
*   Dilengkapi gambar produk, estimasi harga, dan tombol menuju tautan toko online (e-commerce eksternal / WebView).

### FR-07: Manajemen Profil & Pengaturan Tema
*   Pengguna dapat mengedit nama, jenis kelamin, umur, tinggi badan, dan berat badan (digunakan untuk kalkulasi kalori).
*   Mendukung unggah dan ganti **Foto Profil** (kamera/galeri).
*   Pengaturan manual atau otomatis (mengikuti sistem) untuk **Mode Terang (Light Mode)** dan **Mode Gelap (Dark Mode)**.

---

## 4. Design System & Panduan UI/UX

Antarmuka dirancang bersih, modern, sporty, dan menenangkan (terinspirasi dari **Apple Health** dan **Fitbit**) dengan efek **Glassmorphism halus** (*subtle blur/translucent border*) dan tipografi angka yang tegas namun ramah di mata.

### 4.1 Palet Warna (Color Palette)

| Elemen UI | Mode Terang (Light Mode) | Mode Gelap (Dark Mode) | Penggunaan |
| :--- | :--- | :--- | :--- |
| **Background Utama** | `#F8FAFC` (Soft Fresh White) | `#090D16` (Midnight Blue) | Latar belakang utama layar |
| **Surface / Kartu** | `#FFFFFF` (Pure White) | `#131B2E` (Deep Navy) | Kartu metrik, modal, bottom bar |
| **Teks Utama** | `#1E293B` (Dark Slate) | `#F8FAFC` (Off White) | Judul, angka metrik utama |
| **Teks Sekunder** | `#64748B` (Muted Slate) | `#94A3B8` (Cool Gray) | Label, satuan, sub-judul |
| **Aksen Utama (Teal)** | `#0D9488` | `#2DD4BF` | Progress ring, tombol utama, tab aktif |
| **Aksen Heart Rate (Rose)** | `#E11D48` | `#FB7185` | Grafik & ikon detak jantung |

### 4.2 Struktur Navigasi (Bottom Navigation Bar)
1.  **Beranda**: Dashboard metrik harian & analisis singkat.
2.  **Aktivitas**: Pilihan olahraga, pemanasan, *coaching*, dan riwayat latihan.
3.  **Lapangan**: Peta Google Maps lapangan terdekat, pembuat jalur lari, & pintasan OCR Scanner.
4.  **Toko**: Bilah rekomendasi produk & toko peralatan olahraga.
5.  **Profil**: Biodata, foto profil, pengaturan tema, dan akses Panel Admin (khusus Admin).

---

## 5. Model Data Utama (Ringkasan Skema)

*   **`User`**: `uid`, `name`, `email`, `role` (`USER` | `ADMIN`), `photoUrl`, `heightCm`, `weightKg`, `age`, `dailyStepGoal`.
*   **`WorkoutSession`**: `id`, `userId`, `sportType`, `durationSeconds`, `caloriesBurned`, `distanceMeters`, `avgHeartRate`, `source` (`GPS_TRACKING` | `OCR_SCAN` | `MANUAL`), `timestamp`.
*   **`WellnessDailyLog`**: `date`, `steps`, `sleepMinutes`, `yogaMinutes`, `recoveryScore`, `heartRateHistory` (List of BPM).
*   **`CoachingProgram`**: `id`, `title`, `sportCategory`, `difficulty`, `durationDays`, `warmupSteps`.
*   **`ShopProduct`**: `id`, `name`, `category`, `price`, `imageUrl`, `storeName`, `affiliateUrl`.

---

## 6. Persyaratan Non-Fungsional (NFR)
*   **Performa**: Waktu muat layar utama `< 1.5 detik`; animasi *Progress Ring* dan transisi berjalan mulus di 60fps.
*   **Konsumsi Baterai**: Pelacakan GPS menggunakan interval adaptif (`FusedLocationProviderClient`) agar hemat baterai.
*   **Keamanan**: API Key tidak di-*hardcode* di dalam kode sumber; validasi *role* Admin dilakukan di sisi server/Firestore Security Rules.
*   **Offline-First**: Riwayat aktivitas dan metrik harian tetap dapat dilihat tanpa koneksi internet melalui Room Database.