# Product Requirement Document (PRD)
## **Strumary — Digital Songbook & Chord Engine (Android Native)**

---

## 1. Ringkasan Produk & Visi
**Strumary** adalah aplikasi buku lirik dan chord gitar native Android yang dirancang untuk musisi, vokalis, dan pecinta musik dari level pemula hingga profesional. Aplikasi ini menyediakan perpustakaan lirik dan chord yang dapat diakses secara *fast-loading*, fleksibel saat dinyanyikan/dimainkan, diakses secara *offline*, memiliki pemutar *YouTube Backsound* terintegrasi, serta memiliki kemampuan *web scraping on-demand* otomatis saat lagu yang dicari belum ada di database.

* **Nama Produk:** Strumary (*Strum + Summary/Library*)
* **Target Platform:** Android (Native)
* **UI Framework:** Jetpack Compose (Material Design 3)
* **Bahasa Pemrograman:** Kotlin
* **Backend & Auth:** Supabase (PostgreSQL, Supabase Auth, Edge Functions)
* **Model Bisnis:** Freemium (Fitur dasar gratis, akses offline tanpa batas & fitur sinkronisasi via Pro/Account)

---

## 2. Tujuan & Indikator Keberhasilan (KPI)

### Tujuan Utama
* Menjadi aplikasi *digital songbook* Android Native yang responsif, *fast-loading*, dan hemat memori pada smartphone maupun tablet Android.
* Memberikan pengalaman *jamming* dan *stage performance* yang bebas hambatan tanpa ketergantungan koneksi internet.
* Memastikan katalog lagu selalu kaya melalui kombinasi Database Cloud dan *Web Scraping Fallback*.
* Memberikan pengalaman latihan yang interaktif melalui integrasi pemutar *YouTube Backsound* langsung di halaman lirik/chord.

### Key Performance Indicators (KPI)
* **App Performance:** Waktu *render* halaman lirik/chord < 100ms.
* **Offline Usage:** 70%+ interaksi terjadi saat perangkat dalam kondisi *offline* atau *low connectivity*.
* **Memory & Storage:** Ukuran APK < 15 MB, konsumsi RAM yang efisien saat *auto-scroll*.
* **Sync Latency:** Sinkronisasi perpustakaan pribadi antar-perangkat < 2 detik via Supabase.

---

## 3. Target Persona

| Persona | Deskripsi | Kebutuhan Utama |
| :--- | :--- | :--- |
| **Kolektif / Musisi Panggung** | Sering main di lokasi tanpa sinyal stabil. | *Auto-scroll*, *offline mode*, transposed chord instan. |
| **Pembelajar Gitar (Pemula)** | Belum hafal bentuk chord / tempo lagu. | Visual diagram chord, *YouTube Backsound Player* untuk latihan tempo/main bareng. |
| **Penulis Lagu / Jammer** | Sering membuat *setlist* lagu dan chord buatan sendiri. | Editor chord & lirik pribadi, tautkan referensi audio/video YouTube, sinkronisasi antar-perangkat. |

---

## 4. Alur Kerja Utama (Search, Scraping & Backsound Engine Flow)

Ketika pengguna melakukan pencarian lagu:
1. **Local & Supabase DB Lookup:** Aplikasi mencari kata kunci di database lokal (Room DB) / Supabase DB terlebih dahulu.
2. **Web Scraping Fallback:** Jika lagu tidak ditemukan di DB, sistem memicu *Supabase Edge Function* untuk melakukan *scrape* ke situs target secara *real-time*.
3. **Auto-Format & Auto-Cache:** Hasil *scrape* di-parse ke format **ChordPro**, disimpan otomatis ke **Supabase DB**, lalu di-sync ke penyimpanan lokal (Room DB).
4. **Backsound Association:** Jika lagu memiliki `youtube_url` / `youtube_video_id`, widget pemutar *floating* otomatis muncul pada Song Reader.

[KODE_KONTAINER]
[User Search Query]
       │
       ▼
 [ Supabase DB / Room DB ] ──( Ditemukan? )──► [YA] ──► Tampilkan Hasil & Embed YouTube Backsound
       │
      [TIDAK]
       │
       ▼
 [ Supabase Edge Function ] ──► [ Web Scraper Worker ] ──► [ Web Target ]
       │                                                          │
       └◄──────── Simpan ke Supabase DB & Return ◄────────────────┘
[KODE_KONTAINER]

---

## 5. Matriks Kebutuhan Fungsional (Functional Requirements)

### Priority Breakdown:
* **P0 (Must Have - MVP):** Wajib ada untuk peluncuran awal.
* **P1 (Should Have):** Fitur pelengkap bernilai tinggi.
* **P2 (Nice to Have):** Pengembangan tahap lanjut.

| ID | Modul / Fitur | Deskripsi & Aturan Bisnis | Prioritas | Implementation Detail (Kotlin) |
| :--- | :--- | :--- | :--- | :--- |
| **FR-01** | Chord Renderer | Tampilan lirik dan chord rapi dengan *alignment* presisi berbasis format **ChordPro**. | P0 | Custom Canvas / AnnotatedString (Jetpack Compose) |
| **FR-02** | Transposer Engine | Algoritma pengubah chord instan ($\pm 12$ semitone, misal: C $\rightarrow$ D $\rightarrow$ E). | P0 | Pure Kotlin Utility Module |
| **FR-03** | Auto-scroll Engine | Smooth autoscroll dengan kontrol pause/play & pengatur kecepatan (*speed slider*). | P0 | Coroutine / ScrollState (Compose) |
| **FR-04** | Capo Calculator | Opsi kalkulasi posisi Capo (misal: "Capo Fret 2" tanpa mengubah nada dasar asli). | P0 | Pure Kotlin Utility Module |
| **FR-05** | Local Caching (Offline) | Penyimpanan offline-first untuk performa maksimal. | P0 | Room Database & DataStore |
| **FR-06** | Dark / Light / Stage Mode | Tema tampilan terang & gelap (hitam murni `#000000` untuk layar OLED & panggung). | P0 | Material 3 Dynamic Color / Dark Theme |
| **FR-07** | Supabase Authentication | Login/Register via Email/Password & Google Sign-In. | P0 | Supabase Kotlin SDK (`kt-supabase`) |
| **FR-08** | On-Demand Web Scraper | Otomatis *scrape* dari web target via *Edge Function* jika lagu tidak ditemukan di DB. | P0 | Backend (Supabase Edge Function) |
| **FR-09** | HTML-to-ChordPro Converter | Mengubah HTML lirik/chord hasil scrape menjadi format baku `ChordPro`. | P0 | Backend (Supabase) |
| **FR-10** | Chord Visualizer | Popover modal/tooltip gambar bentuk/posisi jari untuk chord (misal: G, Am, Cmaj7). | P1 | Compose Dialog / Canvas Drawing |
| **FR-11** | Setlist Manager | Membuat grup lagu panggung (contoh: "Manggung Sabtu Night") & navigasi *swipe*. | P1 | LazyRow / HorizontalPager (Compose) |
| **FR-12** | Custom Song Creator | Editor Teks untuk input & simpan lagu rakitan *user* sendiri. | P1 | TextField + Shortcut Toolbar |
| **FR-14** | Source Attribution | Menyimpan `source_url` hasil *scrape* di DB sebagai transparansi data dan cegah duplikasi. | P1 | Supabase DB |
| **FR-15** | YouTube Backsound Embedder | Menyimpan & menautkan URL/Video ID YouTube pada lagu sebagai *backing track*. | P1 | Android YouTube Player API / AndroidView WebView |
| **FR-16** | Floating Audio/Video Player | Widget pemutar YouTube melayang (*floating widget*) yang dapat di-*minimize* / *expand* di Song Reader. | P1 | Compose Draggable Floating Card |
| **FR-17** | Backsound Auto-Scroll Sync | Otomatis pemicu *Auto-scroll* halaman lirik/chord saat video YouTube mulai diputar. | P1 | Kotlin Flow / State Listener |
| **FR-18** | Auto-Search YouTube Backsound | Pencarian otomatis ID video YouTube berdasarkan `Judul Lagu + Artis` jika URL belum diisi. | P2 | Backend (Supabase) |

---

## 6. Kebutuhan Non-Fungsional (Non-Functional Requirements)

* **Performa Rendering:** Halaman lirik tidak boleh *lagging* atau mengalami *recomposition overhead* saat *auto-scroll* dan *video playback* berjalan bersamaan (Target: 60-120 FPS).
* **Ukuran APK:** Ukuran file instalasi (APK/AAB) di bawah 15 MB.
* **Ketersediaan Offline:** 100% fitur membaca lirik/chord yang pernah dibuka/disimpan harus berfungsi tanpa koneksi internet.
* **Keamanan & Akses Data:** 
  * Komunikasi data terenkripsi via HTTPS/SSL.
  * Proteksi data menggunakan Supabase Row Level Security (RLS).

---

## 7. Arsitektur Teknis & Teknologi (Tech Stack)

[KODE_KONTAINER]
[ Android Native Application (Kotlin) ]
  ├── UI Layer: Jetpack Compose + Material3 + Navigation Compose
  ├── Architecture: Clean Architecture + MVVM (Model-View-ViewModel)
  │
  ├── Media & Sync Engine:
  │     ├── Android YouTube Player IFrame Library / WebView
  │     └── Coroutine Flow Auto-scroll Trigger
  │
  ├── Dependency Injection & Local Storage:
  │     ├── Hilt (Dependency Injection)
  │     ├── Room Database (Offline Songs & Setlists)
  │     └── Jetpack DataStore (User Preferences)
  │
  └── Backend / Cloud (Supabase Services):
        ├── Supabase Kotlin SDK (`io.github.jan-tennert.supabase`)
        │     ├── Auth
        │     └── Postgrest
        └── Supabase Edge Functions (Web Scraper Engine)
[KODE_KONTAINER]

* **Language:** Kotlin 1.9+
* **UI Engine:** Jetpack Compose
* **Asynchronous & State Management:** Kotlin Coroutines & StateFlow / SharedFlow
* **Dependency Injection:** Dagger Hilt
* **Local Database:** Room Persistence Library
* **Network & API:** Ktor Client / Retrofit + Supabase Kotlin SDK
* **YouTube Player Library:** `PierfrancescoSoffritti/android-youtube-player`
* **Data Parser Standard:** `ChordPro` format

---

## 8. Skema Database Supabase (PostgreSQL Schema)

[KODE_KONTAINER]sql
-- 1. Tabel Utama Lagu (Katalog Publik & Hasil Scrape)
CREATE TABLE public.songs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    title VARCHAR(255) NOT NULL,
    artist VARCHAR(255) NOT NULL,
    original_key VARCHAR(10),
    content_chordpro TEXT NOT NULL, -- Format standar ChordPro
    youtube_url TEXT,
    youtube_video_id VARCHAR(50),
    is_scraped BOOLEAN DEFAULT FALSE,
    source_url TEXT,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT NOW()
);

-- Indeks Pencarian Cepat (Full-Text Search)
CREATE INDEX songs_search_idx ON public.songs 
USING gin(to_tsvector('english', title || ' ' || artist));

-- 2. Tabel Custom Songs milik User
CREATE TABLE public.user_custom_songs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES auth.users(id) ON DELETE CASCADE,
    title VARCHAR(255) NOT NULL,
    artist VARCHAR(255),
    content_chordpro TEXT NOT NULL,
    youtube_url TEXT,
    youtube_video_id VARCHAR(50),
    created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW()
);

-- 3. Tabel Setlist User
CREATE TABLE public.setlists (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES auth.users(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW()
);

-- 4. Tabel Relasi Setlist - Lagu
CREATE TABLE public.setlist_songs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    setlist_id UUID REFERENCES public.setlists(id) ON DELETE CASCADE,
    song_id UUID REFERENCES public.songs(id) ON DELETE CASCADE,
    song_order INT NOT NULL
);
[KODE_KONTAINER]

---

## 9. Desain Antarmuka (UI/UX Guidelines)

* **Stage-Friendly UI & Floating Backsound Player:**
  * Ukuran font lirik dan chord dapat diubah secara dinamis (*Font Resizer Slider*).
  * Player YouTube melayang berbentuk kapsul (*Floating Card*) yang dipasang persis di atas bottom navigation/toolbar. Bisa di-*expand* atau di-*minimize*.
  * Tombol Toggle *"Sync Scroll with Video"* untuk otomatis menjalankan auto-scroll bersamaan dengan playback audio.
  * Pengaturan *Keep Screen Awake* via Android Window Flags (`FLAG_KEEP_SCREEN_ON`).
* **Feedback Indikator Scraping:**
  * Tampilkan *Shimmer Progress Indicator* (Compose) saat scraping web berjalan dengan keterangan: *"Mencari lagu di perpustakaan web..."*.

---

## 10. Rencana Tahapan Peluncuran (Roadmap)

* **Fase 1: Core Engine & Offline Reader (Sprint 1–3)**
  * Setup Android Project (Jetpack Compose, Hilt, Room DB, Supabase SDK).
  * Implementasi ChordPro Parser, Transpose Logic, dan Auto-scroll.
  * Integration Room Database for Local Offline Caching.
* **Fase 2: Web Scraping Engine, Auth & YouTube Integration (Sprint 4–5)**
  * Supabase Auth (Email & Google Sign-In Native).
  * Integration `android-youtube-player` & Floating Backsound Widget.
* **Fase 3: Personalization & Performance Tuning (Sprint 6–7)**
  * Fitur Favorites, Setlist Manager, dan Custom Song Editor.
  * Auto-sync Backsound dengan Auto-scroll Timer.
  * Performance Optimization (Compose Recomposition Audit & Memory Leak Checking).
  * Beta Testing (Internal / Open Beta via Google Play Console).