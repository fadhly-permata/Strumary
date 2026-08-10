# Agent Instructions & Revision Workflow Protocol

Dokumen ini mengatur aturan perilaku dan alur pengerjaan revisi proyek bagi AI Agent secara terstruktur dan persisten.

---

## 1. Manajemen Daftar Revisi (Revision Management)

### File Pelacak Utama: `REVISIONS.md`
Seluruh daftar revisi, instruksi perbaikan, dan status pengerjaan disimpan secara persisten di file `/REVISIONS.md` pada root proyek.

### Format Status Task:
- `[ ]` **PENDING**: Tugas belum dikerjakan.
- `[/]` **IN_PROGRESS**: Tugas sedang dalam proses pengerjaan.
- `[x]` **COMPLETED**: Tugas telah selesai dikerjakan dan diverifikasi.
- `[-]` **PAUSED**: Tugas dihentikan / dijeda sementara.

---

## 2. Perintah & Trigger Kata Kunci (Commands)

### A. Tambah Revisi (`tambah revisi` / `revisi baru`)
Saat pengguna memberikan daftar revisi atau poin perubahan baru:
1. AI Agent membaca file `/REVISIONS.md` (atau membuatnya jika belum ada).
2. AI Agent memasukkan poin-poin revisi baru tersebut ke dalam daftar dengan status `[ ] PENDING`.
3. **PENTING**: AI Agent **TIDAK BOLEH** langsung mengedit kode/menjalankan pengerjaan saat penambahan revisi. Pengerjaan baru dimulai hanya ketika ada perintah "mulai revisi".
4. AI Agent memberikan konfirmasi singkat daftar revisi yang telah dicatat.

### B. Mulai Pengerjaan (`mulai revisi` / `start revision`)
Saat pengguna meminta memulai pengerjaan revisi:
1. AI Agent membaca `/REVISIONS.md` dan mengambil item berstatus `[ ] PENDING` teratas.
2. AI Agent mengubah status item menjadi `[/] IN_PROGRESS` di `REVISIONS.md`.
3. AI Agent melakukan perubahan kode sesuai instruksi.
4. AI Agent menjalankan `compile_applet` untuk memverifikasi aplikasi bebas error.
5. Setelah diverifikasi, ubah status tugas menjadi `[x] COMPLETED`.

### C. Hentikan / Jeda Pengerjaan (`stop revisi` / `pause revisi` / `hentikan revisi`)
Saat pengguna meminta menghentikan atau menjeda proses revisi:
1. AI Agent segera menyelesaikan perubahan kode yang sedang berjalan secara aman.
2. AI Agent mengubah status tugas aktif menjadi `[-] PAUSED` di `REVISIONS.md` serta menuliskan catatan checkpoint/kemajuan terakhir.
3. AI Agent melaporkan ringkasan status pengerjaan (yang telah selesai, dijeda, dan tersisa).

### D. Lanjutkan Pengerjaan (`lanjutkan revisi` / `resume revision`)
Saat pengguna meminta melanjutkan proses revisi:
1. AI Agent membaca `/REVISIONS.md` untuk menemukan tugas yang berstatus `[-] PAUSED` atau `[/] IN_PROGRESS`.
2. AI Agent melanjutkan pengerjaan berdasarkan catatan checkpoint terakhir.
3. Jika tidak ada tugas yang dijeda, AI Agent mengambil tugas `[ ] PENDING` berikutnya.

---

## 3. Aturan Eksekusi Agent (Agent Execution Rules)

1. **Selalu Terapkan Kompilasi**: Setiap kali menyelesaikan satu item revisi, wajib jalankan `compile_applet` untuk memastikan build aplikasi tetap sukses.
2. **Sinkronisasi Persisten**: Selalu perbarui file `/REVISIONS.md` secara teratur saat ada perubahan status tugas.
3. **Sistematis & Terukur**: Kerjakan revisi secara bertahap satu per satu untuk menjaga stabilitas codebase.

---

## 4. Laporan Kegiatan (Activity Reporting Protocol)

1. **Wajib Buat Report**: Setiap kali AI Agent melakukan kegiatan / aktivitas apapun (seperti update daftar revisi, pengerjaan revisi, kuis/diskusi, refactoring, perbaikan bug, dll), AI Agent **WAJIB** menuliskan laporan ringkasan aktivitas tersebut ke dalam sebuah file markdown.
2. **Lokasi & Naming Format**:
   - Path Folder: `.agents/reports/`
   - Format Format Nama File: `{{date}}_{{time}}_{{activity_kind}}.md`
   - Contoh: `.agents/reports/2026-08-10_00-00-30_add_reporting_rule.md`
3. **Isi Laporan**: Laporan minimal mencakup:
   - **Waktu**: Tanggal dan waktu kegiatan
   - **Jenis Kegiatan**: (`activity_kind`)
   - **Deskripsi Ringkas**: Ringkasan aktivitas yang telah dilakukan
   - **Perubahan File / Hasil**: File yang diubah/dibuat serta dampaknya
   - **Status Build / Verifikasi**: Hasil verifikasi `compile_applet` (jika ada perubahan kode)

