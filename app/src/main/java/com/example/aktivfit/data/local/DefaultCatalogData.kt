package com.example.aktivfit.data.local

import com.example.aktivfit.domain.model.CoachingProgram
import com.example.aktivfit.domain.model.CoachingSession
import com.example.aktivfit.domain.model.ShopProduct
import com.example.aktivfit.domain.model.SportItem
import com.example.aktivfit.domain.model.WarmUpItem

/**
 * Katalog data starter berbahasa Indonesia yang digunakan sebagai fallback rapi
 * saat koleksi Firestore belum memiliki data. Begitu Admin menambahkan/mengelola item
 * di Firestore, data dari Firestore otomatis diprioritaskan.
 */
object DefaultCatalogData {

    val sports: List<SportItem> = listOf(
        SportItem(
            id = "starter_sport_lari",
            name = "Lari",
            category = "Kardio",
            caloriesPerMinute = 11,
            description = "Latihan kardio luar ruang untuk meningkatkan daya tahan jantung, stamina, dan pembakaran kalori optimal.",
            isOutdoor = true,
            createdAt = 1_700_000_009L
        ),
        SportItem(
            id = "starter_sport_jalan",
            name = "Jalan",
            category = "Kardio",
            caloriesPerMinute = 5,
            description = "Aktivitas ringan ramah sendi untuk mencapai target langkah harian dan pemulihan aktif.",
            isOutdoor = true,
            createdAt = 1_700_000_008L
        ),
        SportItem(
            id = "starter_sport_badminton",
            name = "Badminton",
            category = "Raket & Tim",
            caloriesPerMinute = 9,
            description = "Olahraga raket cepat yang melatih refleks, kelincahan kaki, koordinasi mata-tangan, dan daya tahan.",
            isOutdoor = false,
            createdAt = 1_700_000_007L
        ),
        SportItem(
            id = "starter_sport_futsal",
            name = "Futsal",
            category = "Raket & Tim",
            caloriesPerMinute = 10,
            description = "Permainan tim bertempo tinggi di lapangan dalam ruang untuk melatih akselerasi, sprint pendek, dan stamina.",
            isOutdoor = false,
            createdAt = 1_700_000_006L
        ),
        SportItem(
            id = "starter_sport_mini_soccer",
            name = "Mini Soccer",
            category = "Raket & Tim",
            caloriesPerMinute = 10,
            description = "Sepak bola lapangan sintetis luar ruang yang menyenangkan untuk melatih daya tahan aerobik dan kerja sama tim.",
            isOutdoor = true,
            createdAt = 1_700_000_005L
        ),
        SportItem(
            id = "starter_sport_padel",
            name = "Padel",
            category = "Raket & Tim",
            caloriesPerMinute = 8,
            description = "Olahraga raket modern yang memadukan strategi pantulan dinding, gerak lateral, dan kelincahan pasangan ganda.",
            isOutdoor = true,
            createdAt = 1_700_000_004L
        ),
        SportItem(
            id = "starter_sport_gym",
            name = "Gym",
            category = "Kekuatan & Fleksibilitas",
            caloriesPerMinute = 8,
            description = "Latihan beban dan fungsional dalam ruang untuk membangun massa otot, postur tubuh, serta kekuatan inti.",
            isOutdoor = false,
            createdAt = 1_700_000_003L
        ),
        SportItem(
            id = "starter_sport_yoga",
            name = "Yoga",
            category = "Kekuatan & Fleksibilitas",
            caloriesPerMinute = 4,
            description = "Rangkaian postur peregangan dan pernapasan sadar untuk meningkatkan fleksibilitas, keseimbangan, dan ketenangan.",
            isOutdoor = false,
            createdAt = 1_700_000_002L
        ),
        SportItem(
            id = "starter_sport_bersepeda",
            name = "Bersepeda",
            category = "Kardio",
            caloriesPerMinute = 9,
            description = "Latihan kardio rendah benturan yang efektif memperkuat otot kaki sambil menikmati rute luar ruang.",
            isOutdoor = true,
            createdAt = 1_700_000_001L
        )
    )

    val warmUps: List<WarmUpItem> = listOf(
        WarmUpItem(
            id = "starter_warmup_leg_swings",
            title = "Ayunan Kaki Dinamis (Leg Swings)",
            sportCategory = "Lari",
            durationSeconds = 45,
            difficulty = "Pemula",
            instructions = "Berdiri tegak sambil bertumpu ringan pada dinding. Ayunkan satu kaki ke depan dan belakang secara terkontrol untuk melonggarkan pinggul dan hamstring, lalu ganti kaki.",
            createdAt = 1_700_000_108L
        ),
        WarmUpItem(
            id = "starter_warmup_high_knees",
            title = "High Knees Ritmis",
            sportCategory = "Lari",
            durationSeconds = 40,
            difficulty = "Menengah",
            instructions = "Lari di tempat sambil mengangkat lutut setinggi pinggul dengan ayunan lengan aktif. Jaga pendaratan ujung kaki tetap ringan untuk menaikkan detak jantung secara bertahap.",
            createdAt = 1_700_000_107L
        ),
        WarmUpItem(
            id = "starter_warmup_ankle_mobility",
            title = "Rotasi Pergelangan Kaki & Betis",
            sportCategory = "Jalan",
            durationSeconds = 45,
            difficulty = "Pemula",
            instructions = "Putar pergelangan kaki perlahan searah dan berlawanan jarum jam masing-masing 10 kali, dilanjutkan jinjit perlahan untuk mengaktifkan otot betis sebelum berjalan.",
            createdAt = 1_700_000_106L
        ),
        WarmUpItem(
            id = "starter_warmup_shoulder_circles",
            title = "Rotasi Bahu & Pergelangan Tangan",
            sportCategory = "Badminton",
            durationSeconds = 45,
            difficulty = "Pemula",
            instructions = "Rentangkan kedua lengan ke samping dan buat putaran kecil hingga besar ke depan dan belakang, lalu putar pergelangan tangan untuk kesiapan pukulan smash dan lob.",
            createdAt = 1_700_000_105L
        ),
        WarmUpItem(
            id = "starter_warmup_lateral_shuffle",
            title = "Side Shuffle & Split Step",
            sportCategory = "Padel",
            durationSeconds = 40,
            difficulty = "Menengah",
            instructions = "Tekuk lutut sedikit, geser langkah ke kiri dan kanan sebanyak 3 langkah secara cepat dengan posisi tubuh rendah agar otot paha dan engkel siap berpindah arah.",
            createdAt = 1_700_000_104L
        ),
        WarmUpItem(
            id = "starter_warmup_hip_openers",
            title = "Hip Openers & Lunge Rotasi",
            sportCategory = "Futsal",
            durationSeconds = 50,
            difficulty = "Pemula",
            instructions = "Langkahkan satu kaki ke depan dalam posisi lunge, lalu putar tubuh bagian atas ke arah lutut depan. Ulangi bergantian untuk mencegah cedera pangkal paha.",
            createdAt = 1_700_000_103L
        ),
        WarmUpItem(
            id = "starter_warmup_butt_kicks",
            title = "Butt Kicks & Akselerasi Ringan",
            sportCategory = "Mini Soccer",
            durationSeconds = 45,
            difficulty = "Menengah",
            instructions = "Jogging di tempat sambil membawa tumit menyentuh bokong secara bergantian untuk mengaktifkan otot paha belakang sebelum bermain di lapangan sintetis.",
            createdAt = 1_700_000_102L
        ),
        WarmUpItem(
            id = "starter_warmup_thoracic_push",
            title = "Inchworm & Aktivasi Core",
            sportCategory = "Gym",
            durationSeconds = 50,
            difficulty = "Menengah",
            instructions = "Dari posisi berdiri, bungkuk dan jalankan kedua tangan ke depan hingga posisi plank tinggi, tahan 2 detik dengan perut kencang, lalu kembali berdiri.",
            createdAt = 1_700_000_101L
        ),
        WarmUpItem(
            id = "starter_warmup_cat_cow",
            title = "Cat-Cow & Pernapasan Dalam",
            sportCategory = "Yoga",
            durationSeconds = 60,
            difficulty = "Pemula",
            instructions = "Ambil posisi merangkak. Tarik napas sambil melengkungkan punggung ke bawah dan angkat dagu, lalu embuskan napas sambil membulatkan punggung perlahan.",
            createdAt = 1_700_000_100L
        ),
        WarmUpItem(
            id = "starter_warmup_quad_cycle",
            title = "Bodyweight Squat & Peregangan Paha",
            sportCategory = "Bersepeda",
            durationSeconds = 45,
            difficulty = "Pemula",
            instructions = "Lakukan squat perlahan tanpa beban dengan punggung netral untuk menghangatkan otot paha depan dan glutes sebelum mulai mengayuh.",
            createdAt = 1_700_000_099L
        )
    )

    val coachingPrograms: List<CoachingProgram> = listOf(
        CoachingProgram(
            id = "prog_lari_5k_pemula",
            title = "Lari 5K Pemula",
            subtitle = "Bangun daya tahan lari bertahap tanpa kelelahan berlebih dalam 7 sesi terstruktur.",
            sportCategory = "Lari",
            difficulty = "Pemula",
            durationLabel = "7 Sesi • Mingguan",
            sessions = listOf(
                CoachingSession(
                    id = "lari5k_s1",
                    programId = "prog_lari_5k_pemula",
                    dayNumber = 1,
                    title = "Interval Jalan & Jogging Ringan",
                    description = "Lakukan 6 repetisi: jogging santai 2 menit diikuti jalan cepat 2 menit.",
                    durationMinutes = 24
                ),
                CoachingSession(
                    id = "lari5k_s2",
                    programId = "prog_lari_5k_pemula",
                    dayNumber = 2,
                    title = "Pemulihan Aktif & Mobilitas Kaki",
                    description = "Jalan santai 20 menit dan peregangan betis serta pinggul.",
                    durationMinutes = 25
                ),
                CoachingSession(
                    id = "lari5k_s3",
                    programId = "prog_lari_5k_pemula",
                    dayNumber = 3,
                    title = "Jogging Stabil 15 Menit",
                    description = "Jaga ritme napas nyaman (zona bicara) tanpa memaksakan kecepatan.",
                    durationMinutes = 20
                ),
                CoachingSession(
                    id = "lari5k_s4",
                    programId = "prog_lari_5k_pemula",
                    dayNumber = 4,
                    title = "Latihan Cadence & Postur Lari",
                    description = "Jogging 20 menit dengan langkah pendek, cepat, dan bahu rileks.",
                    durationMinutes = 25
                ),
                CoachingSession(
                    id = "lari5k_s5",
                    programId = "prog_lari_5k_pemula",
                    dayNumber = 5,
                    title = "Lari Progresif 3 Kilometer",
                    description = "Mulai perlahan di kilometer pertama dan tingkatkan sedikit di kilometer terakhir.",
                    durationMinutes = 28
                ),
                CoachingSession(
                    id = "lari5k_s6",
                    programId = "prog_lari_5k_pemula",
                    dayNumber = 6,
                    title = "Lari Santai 4 Kilometer",
                    description = "Fokus konsistensi tempo dan hidrasi yang cukup sebelum dan sesudah latihan.",
                    durationMinutes = 32
                ),
                CoachingSession(
                    id = "lari5k_s7",
                    programId = "prog_lari_5k_pemula",
                    dayNumber = 7,
                    title = "Tantangan Finis 5K Pertama",
                    description = "Awali dengan pemanasan dinamis 5 menit, lalu selesaikan target 5 km dengan tempo stabil.",
                    durationMinutes = 38
                )
            )
        ),
        CoachingProgram(
            id = "prog_kardio_stamina_7hari",
            title = "Kardio & Stamina 7 Hari",
            subtitle = "Tingkatkan kapasitas paru-paru dan kebugaran harian lewat kombinasi kardio variatif.",
            sportCategory = "Kardio",
            difficulty = "Menengah",
            durationLabel = "7 Hari • Harian",
            sessions = listOf(
                CoachingSession(
                    id = "kardio7_s1",
                    programId = "prog_kardio_stamina_7hari",
                    dayNumber = 1,
                    title = "Jalan Cepat Zona Aerobik",
                    description = "Pertahankan kecepatan langkah konsisten selama 30 menit dengan ayunan lengan penuh.",
                    durationMinutes = 30
                ),
                CoachingSession(
                    id = "kardio7_s2",
                    programId = "prog_kardio_stamina_7hari",
                    dayNumber = 2,
                    title = "Sirkuit Kardio Tanpa Alat",
                    description = "4 ronde Jumping Jacks, High Knees, dan Mountain Climbers masing-masing 40 detik.",
                    durationMinutes = 22
                ),
                CoachingSession(
                    id = "kardio7_s3",
                    programId = "prog_kardio_stamina_7hari",
                    dayNumber = 3,
                    title = "Bersepeda Tempo Stabil",
                    description = "Kayuhan ringan-menengah selama 35 menit untuk melatih efisiensi jantung.",
                    durationMinutes = 35
                ),
                CoachingSession(
                    id = "kardio7_s4",
                    programId = "prog_kardio_stamina_7hari",
                    dayNumber = 4,
                    title = "Peregangan Aktif & Core",
                    description = "Plank 3x45 detik dan peregangan dinamis seluruh tubuh untuk pemulihan.",
                    durationMinutes = 20
                ),
                CoachingSession(
                    id = "kardio7_s5",
                    programId = "prog_kardio_stamina_7hari",
                    dayNumber = 5,
                    title = "Interval Sprint Pendek",
                    description = "8x30 detik lari cepat diselingi 60 detik jalan santai.",
                    durationMinutes = 25
                ),
                CoachingSession(
                    id = "kardio7_s6",
                    programId = "prog_kardio_stamina_7hari",
                    dayNumber = 6,
                    title = "Permainan Tim atau Raket",
                    description = "Mainkan 1 sesi Badminton, Futsal, atau Padel minimal 40 menit.",
                    durationMinutes = 40
                ),
                CoachingSession(
                    id = "kardio7_s7",
                    programId = "prog_kardio_stamina_7hari",
                    dayNumber = 7,
                    title = "Evaluasi Stamina & Pendinginan",
                    description = "Jogging ringan 25 menit dilanjutkan peregangan statis 10 menit.",
                    durationMinutes = 35
                )
            )
        ),
        CoachingProgram(
            id = "prog_mobilitas_yoga_harian",
            title = "Mobilitas & Yoga Harian",
            subtitle = "Kurangi kekakuan bahu, punggung, dan pinggul sekaligus tingkatkan kualitas tidur.",
            sportCategory = "Yoga",
            difficulty = "Semua Level",
            durationLabel = "5 Sesi • Harian",
            sessions = listOf(
                CoachingSession(
                    id = "yoga_s1",
                    programId = "prog_mobilitas_yoga_harian",
                    dayNumber = 1,
                    title = "Pelepasan Tegang Leher & Bahu",
                    description = "Rangkaian Cat-Cow, Thread the Needle, dan Child's Pose dengan napas teratur.",
                    durationMinutes = 15
                ),
                CoachingSession(
                    id = "yoga_s2",
                    programId = "prog_mobilitas_yoga_harian",
                    dayNumber = 2,
                    title = "Pembukaan Pinggul & Hamstring",
                    description = "Low Lunge, Pigeon Pose ringan, dan Forward Fold untuk kelenturan kaki.",
                    durationMinutes = 18
                ),
                CoachingSession(
                    id = "yoga_s3",
                    programId = "prog_mobilitas_yoga_harian",
                    dayNumber = 3,
                    title = "Keseimbangan & Penguatan Core",
                    description = "Tree Pose, Bird-Dog, dan Boat Pose modifikasi untuk stabilitas postur.",
                    durationMinutes = 20
                ),
                CoachingSession(
                    id = "yoga_s4",
                    programId = "prog_mobilitas_yoga_harian",
                    dayNumber = 4,
                    title = "Aliran Sun Salutation Lembut",
                    description = "5 putaran Sun Salutation ritmis untuk energi pagi dan sirkulasi darah.",
                    durationMinutes = 20
                ),
                CoachingSession(
                    id = "yoga_s5",
                    programId = "prog_mobilitas_yoga_harian",
                    dayNumber = 5,
                    title = "Relaksasi Malam & Napas 4-7-8",
                    description = "Peregangan berbaring dan teknik pernapasan dalam menjelang istirahat.",
                    durationMinutes = 15
                )
            )
        ),
        CoachingProgram(
            id = "prog_kelincahan_raket",
            title = "Kelincahan Raket & Lapangan",
            subtitle = "Asah footwork cepat, daya ledak langkah pertama, dan stabilitas bahu untuk Badminton & Padel.",
            sportCategory = "Badminton",
            difficulty = "Menengah",
            durationLabel = "5 Sesi • Mingguan",
            sessions = listOf(
                CoachingSession(
                    id = "raket_s1",
                    programId = "prog_kelincahan_raket",
                    dayNumber = 1,
                    title = "Shadow Footwork 6 Penjuru",
                    description = "Latihan gerak 6 titik lapangan selama 4 set x 90 detik dengan fokus split step.",
                    durationMinutes = 20
                ),
                CoachingSession(
                    id = "raket_s2",
                    programId = "prog_kelincahan_raket",
                    dayNumber = 2,
                    title = "Kekuatan Kaki & Loncatan",
                    description = "Split squat, calf raises, dan lateral hop untuk daya ledak pukulan.",
                    durationMinutes = 25
                ),
                CoachingSession(
                    id = "raket_s3",
                    programId = "prog_kelincahan_raket",
                    dayNumber = 3,
                    title = "Stabilitas Bahu & Pergelangan",
                    description = "Latihan rotasi bahu terkontrol dan penguatan forearm untuk mencegah cedera.",
                    durationMinutes = 18
                ),
                CoachingSession(
                    id = "raket_s4",
                    programId = "prog_kelincahan_raket",
                    dayNumber = 4,
                    title = "Interval Kelincahan Lateral",
                    description = "Shuttle run jarak pendek 10x dengan istirahat aktif 45 detik.",
                    durationMinutes = 22
                ),
                CoachingSession(
                    id = "raket_s5",
                    programId = "prog_kelincahan_raket",
                    dayNumber = 5,
                    title = "Simulasi Pertandingan Intensif",
                    description = "Mainkan 2 gim penuh dengan fokus efisiensi napas di jeda reli.",
                    durationMinutes = 40
                )
            )
        )
    )

    val shopProducts: List<ShopProduct> = listOf(
        ShopProduct(
            id = "starter_shop_sepatu_lari",
            name = "Sepatu Lari AeroStride Pro",
            category = "Sepatu",
            price = 899_000L,
            imageUrl = "https://images.unsplash.com/photo-1542291026-7eec264c27ff?w=600",
            storeName = "AktivFit Official Store",
            affiliateUrl = "https://www.tokopedia.com/search?q=sepatu+lari+running+shoes",
            description = "Bantalan responsif ringan dengan upper mesh bernapas untuk lari harian hingga 10K.",
            createdAt = 1_700_000_208L
        ),
        ShopProduct(
            id = "starter_shop_raket_badminton",
            name = "Raket Badminton Carbon Strike 4U",
            category = "Raket & Bola",
            price = 645_000L,
            imageUrl = "https://images.unsplash.com/photo-1626224583764-f87db24ac4ea?w=600",
            storeName = "SportHub Nusantara",
            affiliateUrl = "https://www.tokopedia.com/search?q=raket+badminton+carbon",
            description = "Frame grafit ringan seimbang untuk kontrol netting presisi dan smash bertenaga.",
            createdAt = 1_700_000_207L
        ),
        ShopProduct(
            id = "starter_shop_smartwatch",
            name = "Smartwatch GPS PulseTrack S2",
            category = "Smartwatch",
            price = 1_250_000L,
            imageUrl = "https://images.unsplash.com/photo-1579586337278-3befd40fd17a?w=600",
            storeName = "WearTech Indonesia",
            affiliateUrl = "https://www.tokopedia.com/search?q=smartwatch+olahraga+gps",
            description = "Pemantau detak jantung 24 jam, GPS bawaan, dan baterai tahan hingga 12 hari.",
            createdAt = 1_700_000_206L
        ),
        ShopProduct(
            id = "starter_shop_jersey",
            name = "Jersey Dry-Fit AktivPulse",
            category = "Pakaian",
            price = 185_000L,
            imageUrl = "https://images.unsplash.com/photo-1521572163474-6864f9cf17ab?w=600",
            storeName = "AktivWear Studio",
            affiliateUrl = "https://www.tokopedia.com/search?q=kaos+olahraga+dry+fit",
            description = "Bahan cepat kering ultra ringan dengan sirkulasi udara optimal saat olahraga intens.",
            createdAt = 1_700_000_205L
        ),
        ShopProduct(
            id = "starter_shop_matras_yoga",
            name = "Matras Yoga Anti-Slip TPE 6mm",
            category = "Aksesoris",
            price = 249_000L,
            imageUrl = "https://images.unsplash.com/photo-1601925260368-ae2f83cf8b7f?w=600",
            storeName = "ZenMove Indonesia",
            affiliateUrl = "https://www.tokopedia.com/search?q=matras+yoga+tpe+anti+slip",
            description = "Empuk menopang lutut dan pergelangan tangan, dilengkapi tali jinjing praktis.",
            createdAt = 1_700_000_204L
        ),
        ShopProduct(
            id = "starter_shop_raket_padel",
            name = "Raket Padel Control Foam Core",
            category = "Raket & Bola",
            price = 1_490_000L,
            imageUrl = "https://images.unsplash.com/photo-1554068865-24cecd4e34b8?w=600",
            storeName = "CourtZone Pro",
            affiliateUrl = "https://www.tokopedia.com/search?q=raket+padel",
            description = "Sweet spot luas dengan inti EVA lembut untuk kenyamanan reli panjang.",
            createdAt = 1_700_000_203L
        ),
        ShopProduct(
            id = "starter_shop_sepatu_futsal",
            name = "Sepatu Futsal GripMax Indoor",
            category = "Sepatu",
            price = 450_000L,
            imageUrl = "https://images.unsplash.com/photo-1511886929837-354d827aae26?w=600",
            storeName = "ArenaGear ID",
            affiliateUrl = "https://www.tokopedia.com/search?q=sepatu+futsal+indoor",
            description = "Sol karet non-marking berdaya cengkeram tinggi untuk akselerasi cepat di lapangan.",
            createdAt = 1_700_000_202L
        ),
        ShopProduct(
            id = "starter_shop_botol_insulated",
            name = "Botol Minum Olahraga Insulated 750ml",
            category = "Aksesoris",
            price = 165_000L,
            imageUrl = "https://images.unsplash.com/photo-1602143407151-7111542de6e8?w=600",
            storeName = "AktivFit Official Store",
            affiliateUrl = "https://www.tokopedia.com/search?q=botol+minum+olahraga+insulated",
            description = "Menjaga air tetap dingin hingga 18 jam dengan tutup anti bocor sekali tekan.",
            createdAt = 1_700_000_201L
        )
    )
}
