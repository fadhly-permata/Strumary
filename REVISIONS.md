# Daftar Revisi Proyek Strumary

File ini mencatat seluruh daftar revisi dan status pengerjaannya oleh AI Agent.

| No | Deskripsi Revisi | Status | Catatan / Progress |
|----|------------------|--------|--------------------|
| 1  | Integrasi Storage GitHub Gist API & Supabase Credential | `[x]` COMPLETED | Selesai dikerjakan: Client GitHub Gist API & Supabase Credential Manager siap dipakai tanpa hardcode token |
| 2  | Simpan data Playlist secara lokal untuk akses offline | `[x]` COMPLETED | Selesai dikerjakan: Seluruh Playlist & lagu tersimpan offline di Room DB |
| 3  | Ubah penamaan "Setlist" menjadi "Playlist" di seluruh UI & label | `[x]` COMPLETED | Selesai dikerjakan: Penamaan Setlist telah diperbarui menjadi Playlist di seluruh UI & kamus terjemahan |
| 4  | [DIBATALKAN] Fitur rating lagu (1 - 5 bintang) | `[-]` PAUSED | Dibatalkan & digantikan sepenuhnya oleh Fitur Like/Dislike (Revisi #14) |
| 5  | Halaman Editor: Perbaiki navigasi back redundan & pindahkan item ke Header | `[x]` COMPLETED | Selesai dikerjakan: Header editor memiliki tombol back tunggal & tombol simpan berikon |
| 6  | Halaman Editor: Ubah layout UI menjadi berbasis Tab berdasarkan kategori | `[x]` COMPLETED | Selesai dikerjakan: Form editor terbagi menjadi 3 Tab: Lirik & Kord, Metadata, dan Backsound |
| 7  | Halaman Editor: Fetch genre otomatis & izinkan kustomisasi (tambah/hapus) | `[x]` COMPLETED | Selesai dikerjakan: Genre otomatis terisi saat impor & mendukung tambah/hapus genre kustom |
| 8  | Halaman Lirik & Kord: Implementasikan fitur auto-scroll lirik offline | `[x]` COMPLETED | Selesai dikerjakan: Auto-scroll offline dengan kontrol kecepatan & sync playback |
| 9  | Fitur Metronome & Audio Beep terintegrasi untuk latihan ritme | `[x]` COMPLETED | Selesai dikerjakan: Metronom interaktif dengan audio beep synthesizer, BPM slider, & tap tempo |
| 10 | Interactive Chord Diagram Popover (tampilkan fretboard/posisi jari saat kord di-tap) | `[x]` COMPLETED | Selesai dikerjakan: Popover diagram fretboard interaktif saat kord di-tap |
| 11 | Mode Performa / Stage Mode (kontras tinggi & bebas gangguan untuk di panggung) | `[x]` COMPLETED | Selesai dikerjakan: Theme toggle Stage Mode kontras tinggi untuk panggung |
| 12 | Fitur Lagu Favorit & Riwayat Lagu Terakhir Dimainkan | `[x]` COMPLETED | Selesai dikerjakan: Filter lagu favorit & log riwayat dimainkan di Room DB |
| 13 | Pengaturan Ukuran Font Lirik & Jarak Baris Kustom | `[x]` COMPLETED | Selesai dikerjakan: Ukuran font lirik & jarak baris dapat disesuaikan |
| 14 | Fitur Like & Dislike lagu gaya YouTube (tombol Like & Dislike) | `[x]` COMPLETED | Selesai dikerjakan: Bilah reaksi Like & Dislike bergaya YouTube di bawah lirik lagu |
| 15 | Fitur Komentar Lagu | `[x]` COMPLETED | Selesai dikerjakan: Kolom diskusi & komentar komunitas per lagu |
| 16 | Tampilkan menu Metronome & Guitar Tuner di Halaman Utama (Home) | `[x]` COMPLETED | Selesai dikerjakan: Kartu Metronome & Guitar Tuner ditampilkan di Home screen |
| 17 | Pindahkan Metronome ke Halaman Song Viewer & dapat berjalan bersamaan | `[x]` COMPLETED | Selesai dikerjakan: Tombol Metronome di Song Viewer Top Bar dapat dijalankan bersamaan dengan permainan musik/lirik |
| 18 | Hapus header navigasi internal Song Editor & pindahkan tombol Simpan ke Top Bar utama | `[x]` COMPLETED | Selesai dikerjakan: Header internal editor dihapus & tombol Simpan berada di Top App Bar utama |
| 19 | Hapus tombol Gear (Pengaturan) dari Header Utama aplikasi | `[x]` COMPLETED | Selesai dikerjakan: Ikon Gear di Top Bar utama telah dihapus |
| 20 | Urutan Tab Song Editor: Metadata, Backsound, Lirik & Kord | `[x]` COMPLETED | Selesai dikerjakan: Urutan Tab editor disesuaikan menjadi Metadata (0), Backsound (1), Lirik & Kord (2) |
| 21 | Fix Auto-fetch Genre via Google Search & bersihkan string 'Chordtela Web View' | `[x]` COMPLETED | Selesai dikerjakan: Google Search Jsoup query untuk genre fetcher & pembersihan string WebView |
| 22 | Guitar Tuner Real-Time Pitch Detector berbasis Microphone Input | `[x]` COMPLETED | Selesai dikerjakan: Mengganti nada statis dengan detektor pitch frekuensi mikrofon real-time (Autocorrelation) & pengukur pas/flat/sharp |
| 23 | Auto-set Genre hasil pencarian Google ke komponen Genre Lagu | `[x]` COMPLETED | Selesai dikerjakan: Genre otomatis terisi & diset ke komponen pilihan genre saat impor / auto-fetch |
| 24 | Sanitasi Judul & Artis dari karakter aneh + Auto-fetch Detail Lagu dari Google Search | `[x]` COMPLETED | Selesai dikerjakan: Pembersihan string judul/artis & tombol Auto-Fetch Detail Google di tab Metadata |
| 25 | Komponen Informasi Tambahan Lagu (Tahun Rilis, Album, Komposer, dll) | `[x]` COMPLETED | Selesai dikerjakan: Menambahkan field & kartu Informasi Detail Lagu (Genre, Tahun Rilis, Album, Komposer) |
| 26 | Noise Cancellation & Frequency Filtering untuk Tuner Alat Musik (Gitar, Ukulele, Biola, Piano) | `[x]` COMPLETED | Selesai dikerjakan: Menambahkan YIN algorithm, voice recognition noise suppressor, RMS threshold, & moving average smoothing |
| 27 | Akurasi Pitch Tuner Micro-Hz (Zero-Crossing Period Refinement) & Stepped 5 Hz Gauge Slider | `[x]` COMPLETED | Selesai dikerjakan: Menggunakan raw MIC source tanpa DSP distortion, Zero-crossing period refinement, & animasi slider bergeser presisi dalam kelipatan 5 Hz |
| 28 | Perbaikan Octave/Subharmonic Detection (Deteksi Senar 1 E4 Akurat & Hardware SampleRate Sync) | `[x]` COMPLETED | Selesai dikerjakan: Mengubah pencarian YIN ke First Local Minimum untuk mencegah octave jumping ke D3/E3, memperluas maxFreqHz ke 1200Hz, & sinkronisasi sampleRate hardware |
| 29 | Smooth Continuous Motion for Tuner Needle Gauge & Elimination of Jitter | `[x]` COMPLETED | Selesai dikerjakan: Menerapkan moving-average & hysteresis buffer agar pergerakan slider tuner sangat halus, kontinu, dan tidak meloncat |
| 30 | Tuner Settings: Sensitivity Mode Toggle (Fine/Standard), Color-Coded Segments, A4 Reference Calibration (430-450Hz), & Low-Pass Pitch Filtering | `[x]` COMPLETED | Selesai dikerjakan: Toggle Fine (0.5Hz) vs Standard (5Hz step), segmen warna indikator (Red/Yellow/Green), kalibrasi A4 (432/440/442Hz) dengan auto scaling frekuensi target, dan low-pass filter stabil |
| 31 | Ultra-Smooth Online-Tuner Pitch Motion: Median Filter, Auto-Note Hysteresis Lock, & 50 FPS Update Engine | `[x]` COMPLETED | Selesai dikerjakan: Rolling 5-frame median pitch filter (eliminasi loncatan oktaf/noise), Hysteresis target note locking (cegah lompat dawai), 20ms audio loop (50 FPS), decay hold hysteresis, & NoBouncy spring animation |
| 32 | Advanced DSP Engine: 48kHz Sampling Rate, 4096-Sample Buffer, Hanning Windowing, 1D Kalman Filtering, & Hybrid FFT Parabolic Pitch Processing | `[x]` COMPLETED | Selesai dikerjakan: Menerapkan sampling rate 48kHz dengan buffer 4096 sampel, Hanning windowing untuk menekan spectral leakage, 1D Kalman Filter untuk kelincahan gerakan tanpa lag/jitter, dan algoritma FFT Radix-2 dengan interpolasi parabolik |

---

## Log Riwayat Pengerjaan
- **2026-08-10**: Menyelesaikan revisi #16 - #21 (Menu Metronome & Tuner di Home, Metronome di Song Viewer, header editor bersih & tombol Simpan di Top Bar, hapus ikon Gear, susunan Tab editor [Metadata, Backsound, Lirik & Kord], dan auto-fetch genre Google Search tanpa string 'ChordTela Web View').
- **2026-08-10**: Menyelesaikan revisi #22 - #25 (Guitar Tuner Real-Time Pitch Detector berbasis mikrofon, Auto-set genre & detail lagu dari Google Search, sanitasi judul/artis dari karakter aneh/ChordTela, serta komponen Informasi Detail Lagu [Tahun Rilis, Album, Komposer]).
- **2026-08-10**: Menyelesaikan revisi #26 - #29 (Noise cancellation tuner instrumen, akurasi pitch micro-Hz, fix deteksi oktaf E4, serta animasi slider needle halus, kontinu, tanpa loncatan -/+).
- **2026-08-10**: Menyelesaikan revisi #30 - #32 (Tuner Settings, A4 reference calibration, Hanning windowing, 1D Kalman Filter, 48kHz audio sampling, 4096 FFT buffer, dan pergerakan jarum kontinu ultra-halus sekelas tuner profesional).
