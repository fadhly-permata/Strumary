# Laporan Kegiatan Agent Strumary

- **Waktu**: 2026-08-10 01:37:40
- **Jenis Kegiatan**: `add_tuner_noise_cancellation_and_filtering`
- **Deskripsi Ringkas**: Menambahkan fitur Noise Cancellation, Filter Kebisingan Latar Belakang, Algoritma YIN Pitch Detection, Moving Average Smoothing, dan Preset Alat Musik (Gitar, Ukulele, Biola, Piano) pada komponen Real-Time Instrument Tuner.

---

## Detail Perubahan

### 1. Algoritma YIN Pitch Detection dengan CMNDF (`GuitarTunerDialog.kt`)
- Mengganti autocorrelation standar dengan **Algoritma YIN** (Cumulative Mean Normalized Difference Function).
- Algoritma YIN secara otomatis menolak sinyal yang tidak memiliki kejelasan harmonik (*harmonic clarity threshold < 0.45*), sehingga suara obrolan, derau AC, atau kebisingan ruangan tidak lagi dibaca sebagai nada instrumen.
- Menambahkan **Parabolic Interpolation** untuk mengestimasi frekuensi dengan akurasi sub-Hz.

### 2. Hardware Noise Suppressor & Acoustic Gate (`GuitarTunerDialog.kt`)
- Menggunakan `MediaRecorder.AudioSource.VOICE_RECOGNITION` saat Filter Noise aktif untuk memanfaatkan chip peredam bising bawaan perangkat Android.
- Menambahkan **Noise Gate (RMS Volume Threshold)** yang adaptif (350.0 RMS untuk Filter Noise On vs 180.0 RMS Off) agar suara latar yang redup tidak menggetarkan/menggerakkan jarum tuner.
- Menyediakan tombol toggle interaktif **"🛡️ Filter Noise On" / "🔈 Noise Off"** langsung pada dialog tuner.

### 3. Stabilizer Jarum Tuner (Exponential Moving Average Smoothing)
- Menerapkan rumus **Exponential Moving Average (EMA)** ($\alpha = 0.35$) pada pembacaan frekuensi ($f$) dan nilai cents deviation.
- Jarum penunjuk pitch bergerak secara halus dan stabil (*smooth glide*) tanpa meloncat-loncat liar saat digunakan di ruangan berisik.

### 4. Preset Alat Musik Musik Akustik (Gitar, Ukulele, Biola, Piano)
- Menambahkan filter rentang frekuensi (*Bandpass Pitch Range Filter*) sesuai instrumen yang dipilih:
  - 🎸 **Gitar Standard**: 70 Hz – 400 Hz (E2 – E4)
  - 🪕 **Ukulele**: 200 Hz – 500 Hz (G4, C4, E4, A4)
  - 🎻 **Biola / Violin**: 180 Hz – 800 Hz (G3, D4, A4, E5)
  - 🎹 **Piano & Umum / Chromatic**: 50 Hz – 1200 Hz
- Pengguna dapat beralih preset instrumen secara instan dari bilah pilihan instrumen.

---

## Perubahan File
- `/app/src/main/java/fp/strumary/ui/components/GuitarTunerDialog.kt`
- `/REVISIONS.md`

---

## Status Build & Verifikasi
- **compile_applet**: SUCCEEDED (Build aplikasi sukses tanpa error).
