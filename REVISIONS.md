# Daftar Revisi Proyek Strumary

File ini mencatat seluruh daftar revisi dan status pengerjaannya oleh AI Agent.

| No | Deskripsi Revisi | Status | Catatan / Progress |
|----|------------------|--------|--------------------|
| 1  | Integrasi Storage GitHub Gist API & Supabase Credential | `[ ]` PENDING | Menggunakan GitHub Gist API (JSON) untuk lirik, kord, komentar, like/dislike. PAT & Config disimpan aman di Supabase (tidak di-hardcode dalam kode). |
| 2  | Simpan data Playlist secara lokal untuk akses offline | `[ ]` PENDING | Menggunakan Room DB/local cache untuk menyimpan data Playlist & lirik secara offline |
| 3  | Ubah penamaan "Setlist" menjadi "Playlist" di seluruh UI & label | `[ ]` PENDING | Penyesuaian seluruh UI, label, dan variabel dari "Setlist" menjadi "Playlist" |
| 4  | [DIBATALKAN] Fitur rating lagu (1 - 5 bintang) | `[-]` PAUSED | Dibatalkan & digantikan sepenuhnya oleh Fitur Like/Dislike (Revisi #14) |
| 5  | Halaman Editor: Perbaiki navigasi back redundan & pindahkan item ke Header | `[ ]` PENDING | Menghilangkan tombol back ganda & merapikan aksi editor di top bar/header |
| 6  | Halaman Editor: Ubah layout UI menjadi berbasis Tab berdasarkan kategori | `[ ]` PENDING | Pengelompokan form editor lirik, kord, metadata, & sampel ke dalam tab-tab rapi |
| 7  | Halaman Editor: Fetch genre otomatis & izinkan kustomisasi (tambah/hapus) | `[ ]` PENDING | Auto-fetch opsi genre & fitur kelola list genre kustom |
| 8  | Halaman Lirik & Kord: Implementasikan fitur auto-scroll lirik offline | `[ ]` PENDING | Fitur autoscroll dengan kontrol kecepatan saat membaca lirik/kord |
| 9  | Fitur Metronome & Audio Beep terintegrasi untuk latihan ritme | `[ ]` PENDING | Metronom internal dengan BPM adjustable & penanda ritme audio |
| 10 | Interactive Chord Diagram Popover (tampilkan fretboard/posisi jari saat kord di-tap) | `[ ]` PENDING | Visualisasi diagram kord gitar saat kord dalam lirik di-tap |
| 11 | Mode Performa / Stage Mode (kontras tinggi & bebas gangguan untuk di panggung) | `[ ]` PENDING | Tampilan panggung full screen, kontras tinggi, mencegah layar mati (keep screen on) |
| 12 | Fitur Lagu Favorit & Riwayat Lagu Terakhir Dimainkan | `[ ]` PENDING | Akses cepat lagu favorit (terintegrasi status Like) & log riwayat terakhir dibuka |
| 13 | Pengaturan Ukuran Font Lirik & Jarak Baris Kustom | `[ ]` PENDING | Kontrol slider/tombol untuk ukuran teks & spasi baris lirik |
| 14 | Fitur Like & Dislike lagu gaya YouTube (tombol Like & Dislike) | `[ ]` PENDING | Menggantikan rating 1-5 bintang; data disimpan & diperbarui via GitHub Gist JSON |
| 15 | Fitur Komentar Lagu | `[ ]` PENDING | Kolom diskusi/komentar tiap lagu; data disimpan & diperbarui via GitHub Gist JSON |

---

## Log Riwayat Pengerjaan
*(Belum ada riwayat pengerjaan)*
