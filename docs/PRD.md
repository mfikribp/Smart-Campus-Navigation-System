# PRD — Smart Campus Navigation System

| | |
|---|---|
| Versi | 1.0 (draft untuk disepakati tim) |
| Sumber | `TASK.md` |
| Dokumen terkait | `ARCHITECTURE.md` (desain teknis), `TASKS.md` (pembagian kerja) |
| Platform | Java desktop (Java Swing) |

---

## 1. Ringkasan

Smart Campus Navigation System adalah aplikasi desktop sederhana yang membantu pengguna menemukan lokasi di lingkungan kampus (gedung, ruang kelas, laboratorium) dan mendapatkan **rute terpendek** antara dua lokasi berdasarkan jalur dan jarak yang tersimpan. Aplikasi memakai data simulasi kampus, berjalan offline, dan menjadi project UAS mata kuliah PBO yang dikerjakan 3 orang secara paralel dengan pembagian kepemilikan file.

## 2. Tujuan dan Ukuran Keberhasilan

| # | Tujuan | Ukuran keberhasilan |
|---|---|---|
| G1 | Pengguna bisa melihat dan memilih lokasi kampus | Seluruh lokasi seed tampil di daftar dan di pilihan awal/tujuan |
| G2 | Pengguna mendapat rute terpendek yang benar | Hasil Dijkstra sama dengan perhitungan manual untuk semua kasus di §10 |
| G3 | Kesalahan input tidak membuat aplikasi crash | Setiap kasus di §8 menampilkan pesan yang bisa dipahami, tanpa stack trace ke pengguna |
| G4 | Tiga anggota bekerja paralel tanpa konflik file | Tidak ada file yang diubah oleh lebih dari satu anggota (cek riwayat Git) |
| G5 | Konsep PBO terlihat jelas di kode | Semua butir checklist PBO di `TASK.md` §9 punya lokasi kode yang bisa ditunjuk |
| G6 | Memenuhi syarat penilaian UAS | Minimal 10 skenario uji terdokumentasi (target 12+), disertai laporan, slide, dan video demo |

## 3. Pengguna

| Persona | Kebutuhan |
|---|---|
| **Mahasiswa baru** | Mencari gedung atau ruang yang belum dikenal dan tahu harus lewat mana |
| **Tamu kampus** | Menemukan lokasi tertentu (misalnya perpustakaan) dari titik awal yang dikenal |
| **Admin data kampus** *(sekunder)* | Menambah, mengubah, menghapus lokasi dan jalur. Pada versi ini dilakukan lewat `LocationManager` dan file data, bukan lewat layar khusus admin |

## 4. Ruang Lingkup

### 4.1 Termasuk (In scope)
- Daftar lokasi kampus dengan informasi detail.
- Pengelolaan data gedung, ruang kelas, dan laboratorium.
- Jalur penghubung antarlokasi beserta jaraknya (meter).
- Pilih lokasi awal dan tujuan, lalu cari rute terpendek (Dijkstra).
- Tampilkan urutan lokasi yang dilewati dan total jarak.
- Penanganan input kosong, lokasi tidak dikenal, dan lokasi tidak terhubung.
- Data awal dari file CSV lokal, dengan data seed bawaan di kode sebagai cadangan.

### 4.2 Tidak termasuk (Out of scope)
GPS, peta real-time, login/akun, API eksternal, database online, jalur satu arah, bobot selain jarak (waktu tempuh, kemacetan, aksesibilitas), visualisasi peta grafis.

## 5. Kebutuhan Fungsional

Prioritas memakai MoSCoW. Kolom *Pemilik* menunjukkan anggota yang mengimplementasikan.

| ID | Kebutuhan | Prioritas | Pemilik |
|---|---|---|---|
| FR-01 | Menampilkan daftar semua lokasi kampus beserta tipenya | Must | A3 (tampilan), A1 (data) |
| FR-02 | Mengelola lokasi: tambah, ubah, hapus, cari berdasarkan ID, ambil semua | Must | A1 |
| FR-03 | Menyimpan jalur antarlokasi beserta jarak | Must | A2 |
| FR-04 | Memilih lokasi awal dan tujuan | Must | A3 |
| FR-05 | Mencari rute terpendek dari awal ke tujuan | Must | A2 |
| FR-06 | Menampilkan urutan lokasi dan total jarak | Must | A3 |
| FR-07 | Menangani input kosong, lokasi tidak dikenal, lokasi tidak terhubung | Must | A1, A2, A3 sesuai lapisannya |
| FR-08 | Memuat data awal saat aplikasi dibuka | Must | A3 |
| FR-09 | Tambah/ubah/hapus lokasi lewat UI | Could | A3 |
| FR-10 | Menyimpan perubahan data kembali ke file | Could | A3 |
| FR-11 | Kolom pencarian atau filter nama pada daftar lokasi | Could | A3 |

> **Catatan keputusan.** `TASK.md` menyebut "mengelola data lokasi" sebagai fitur wajib, tetapi tugas Anggota 3 hanya "menampilkan daftar atau informasi lokasi". PRD ini menafsirkan FR-02 sebagai kemampuan **di level kode** (`LocationManager`, diuji oleh skenario 1–5), sedangkan CRUD lewat UI (FR-09) bersifat opsional. Jika dosen mensyaratkan CRUD lewat UI, naikkan FR-09 menjadi Must.

### 5.1 Kriteria Penerimaan

**FR-01 Daftar lokasi**
- Saat aplikasi dibuka, daftar memuat semua lokasi hasil pemuatan data.
- Memilih satu item menampilkan detailnya (ID, nama, tipe, deskripsi, atribut khusus) dari `getLocationInfo()`.

**FR-02 Kelola lokasi**
- Menambah lokasi dengan ID baru dan nama terisi: tersimpan dan muncul di `getAllLocations()`.
- Menambah lokasi dengan ID yang sudah ada: ditolak dengan pesan yang menyebut ID tersebut.
- Nama kosong atau hanya spasi: ditolak.
- Mengubah lokasi yang ada: data berubah. Mengubah ID yang tidak ada: ditolak.
- Menghapus lokasi yang ada: hilang dari daftar. Menghapus ID yang tidak ada: tidak merusak data dan mengembalikan `false`.

**FR-03 Jalur**
- Jalur valid (kedua ID terisi, beda, jarak ≥ 0) tersimpan dan dapat dilihat dari kedua ujungnya (dua arah).
- Jarak negatif, `NaN`, atau tak hingga ditolak.
- Jalur untuk pasangan lokasi yang sama ditambahkan lagi: jarak diperbarui, tidak menggandakan jalur.

**FR-04 Pilih awal dan tujuan**
- Dua pilihan terpisah, keduanya diisi dari daftar lokasi yang sama.
- Pilihan awal berupa teks placeholder ("— Pilih lokasi —") dianggap kosong.

**FR-05 Rute terpendek**
- Hasil adalah rute dengan total jarak minimum pada graf (lihat contoh di §10).
- Awal sama dengan tujuan: rute berisi satu lokasi, jarak 0 m.
- Tidak ada jalur sama sekali antara keduanya: hasil kosong, bukan error.

**FR-06 Tampilan hasil**
- Menampilkan urutan nomor (1, 2, 3, ...) nama lokasi dari awal ke tujuan, dan total jarak dalam meter.
- Hasil lama dibersihkan sebelum hasil baru ditampilkan.

**FR-07 Error**
- Setiap kasus di §8 menampilkan pesan sesuai tabel. Aplikasi tetap bisa dipakai setelah pesan.

**FR-08 Muat data**
- Jika `data/locations.csv` dan `data/paths.csv` ada dan valid, data diambil dari sana.
- Jika file tidak ada, aplikasi memakai data seed bawaan dan menampilkan info di status bar.
- Baris CSV yang rusak dilewati, dicatat sebagai peringatan, dan tidak menghentikan aplikasi.

## 6. Aturan Bisnis

| ID | Aturan |
|---|---|
| BR-01 | ID lokasi bertipe `String` (contoh `G01`, `R01`), unik, tidak kosong, tidak berubah setelah dibuat |
| BR-02 | Nama lokasi tidak boleh kosong atau hanya spasi |
| BR-03 | Jarak dalam meter, tipe `double`, nilai ≥ 0 |
| BR-04 | Jalur berlaku dua arah |
| BR-05 | Rute dihitung dengan algoritma Dijkstra (valid karena semua jarak non-negatif) |
| BR-06 | Gedung memiliki jumlah lantai ≥ 1. Ruang memiliki tipe (kelas atau laboratorium) dan ID gedung induk |
| BR-07 | Rute tidak ditemukan dikembalikan sebagai `Optional.empty()`, bukan `null` dan bukan exception |

## 7. Kebutuhan Non-Fungsional

| Aspek | Target |
|---|---|
| Teknologi | Java 17 atau lebih baru, Java Swing, Maven. Tanpa library runtime tambahan. JUnit 5 hanya untuk test |
| Kinerja | Aplikasi terbuka < 3 detik. Pencarian rute < 100 ms untuk hingga 100 lokasi |
| Keandalan | Tidak ada exception yang lolos ke pengguna. Semua error input menjadi pesan di UI |
| Kegunaan | Bahasa Indonesia. Layar minimal 800×600 tetap terbaca. Semua kontrol bisa dipakai dengan keyboard (Tab dan Enter) |
| Kode | Public API ber-Javadoc singkat. Penamaan Java standar. Encoding UTF-8 |
| Keamanan | Data hanya lokal. File CSV dibaca sebagai data, tidak pernah dieksekusi |
| Kolaborasi | Satu file satu pemilik. Perubahan kontrak lewat PR yang disetujui ketiga anggota |

## 8. Pesan untuk Pengguna

| Situasi | Pesan di UI |
|---|---|
| Lokasi awal belum dipilih | "Pilih lokasi awal terlebih dahulu." |
| Lokasi tujuan belum dipilih | "Pilih lokasi tujuan terlebih dahulu." |
| Awal sama dengan tujuan | "Anda sudah berada di lokasi tujuan (0 m)." |
| ID lokasi tidak ditemukan | "Lokasi tidak ditemukan. Muat ulang data lalu coba lagi." |
| Tidak ada jalur ke tujuan | "Rute dari {awal} ke {tujuan} tidak tersedia. Kedua lokasi tidak terhubung." |
| File data tidak ada | Status bar: "File data tidak ditemukan, memakai data bawaan." |
| Baris CSV rusak | Status bar: "{n} baris data dilewati karena format tidak valid." |
| Rute ditemukan | Daftar urutan lokasi dan "Total jarak: {x} m" |

## 9. Data Referensi (Seed)

Data ini dipakai bersama sebagai acuan uji. Pemilik `DataStorage` (A3) memasukkannya ke kode dan `data/*.csv`. A1 dan A2 membuat fixture uji sendiri dengan nilai yang sama.

**Lokasi**

| ID | Tipe | Nama | Keterangan |
|---|---|---|---|
| G01 | Gedung | Gedung Rektorat | 3 lantai |
| G02 | Gedung | Gedung Fakultas Teknik | 4 lantai |
| G03 | Gedung | Perpustakaan Pusat | 3 lantai |
| G04 | Gedung | Kantin Pusat | 1 lantai |
| G05 | Gedung | Gedung Olahraga | 2 lantai, **sengaja tidak terhubung** |
| R01 | Ruang | Ruang Kelas A101 | Gedung G02, kelas |
| R02 | Ruang | Ruang Kelas A102 | Gedung G02, kelas |
| R03 | Ruang | Lab Komputer | Gedung G02, laboratorium |
| R04 | Ruang | Lab Jaringan | Gedung G02, laboratorium |
| R05 | Ruang | Lab Multimedia | Gedung G03, laboratorium |
| R06 | Ruang | Ruang Kelas C101 | Gedung G01, kelas |

**Jalur (dua arah, meter)**

| Dari | Ke | Jarak |
|---|---|---|
| G01 | G02 | 150 |
| G01 | G03 | 200 |
| G01 | G04 | 120 |
| G02 | G03 | 100 |
| G02 | G04 | 250 |
| G03 | G04 | 90 |
| G01 | R06 | 25 |
| G02 | R01 | 30 |
| G02 | R02 | 40 |
| G02 | R03 | 60 |
| R03 | R04 | 25 |
| G03 | R05 | 20 |

## 10. Hasil Rute yang Diharapkan (dihitung manual dari data seed)

| Awal | Tujuan | Rute | Total |
|---|---|---|---|
| G01 | R03 | G01 → G02 → R03 | 210 m |
| G01 | R04 | G01 → G02 → R03 → R04 | 235 m |
| G04 | R01 | G04 → G03 → G02 → R01 | 220 m |
| G01 | R05 | G01 → G03 → R05 | 220 m |
| G02 | R06 | G02 → G01 → R06 | 175 m |
| G01 | G01 | G01 | 0 m |
| G01 | G05 | tidak ada rute | — |

Kasus G04 → R01 sengaja dipilih: jalur langsung G04–G02 (250 m) lebih panjang daripada lewat G03 (90 + 100 m), sehingga menguji bahwa algoritma tidak sekadar mengambil jalur langsung.

## 11. Pelacakan ke Skenario Uji

| Skenario (`TASK.md` §8) | Kebutuhan | Pemilik |
|---|---|---|
| 1–5 Tambah, duplikat, ubah, hapus, cari ID | FR-02 | A1 |
| 6–7 Jalur valid, jarak negatif | FR-03 | A2 |
| 8–9 Rute tersedia, tujuan tidak terhubung | FR-05, FR-07 | A2 |
| 10 Pilih awal dan tujuan dari UI | FR-04, FR-06 | A3 |
| 11 Input kosong | FR-07 | A3 |
| 12 Muat data awal | FR-08 | A3 |

Detail kasus tambahan ada di `TASKS.md`.

## 12. Deliverables

1. Source code di repository (`main`) dengan Pull Request yang sudah direview.
2. `README.md`: cara build dan menjalankan.
3. Hasil pengujian: tabel skenario dengan hasil aktual, status lulus/gagal, dan screenshot.
4. Laporan, slide presentasi, dan video demonstrasi.

## 13. Asumsi, Risiko, dan Pertanyaan Terbuka

**Asumsi**
- Tim memakai Java Swing dan Maven (jika tidak, sepakati sebelum mulai).
- Data simulasi cukup, tidak perlu data kampus asli.
- Semua anggota memiliki JDK yang sama atau lebih baru dari versi yang disepakati.

**Risiko**

| Risiko | Dampak | Mitigasi |
|---|---|---|
| Kontrak method berubah sepihak | Modul gagal compile saat integrasi | Kontrak di `ARCHITECTURE.md` §4 dibekukan setelah Tahap 0. Perubahan lewat PR yang disetujui semua |
| Integrasi menumpuk di hari terakhir | Bug terlambat ketahuan | Stub dan integrasi awal (Tahap 0 dan 2), commit kecil rutin |
| File bersama tanpa pemilik (`pom.xml`, `README.md`, `data/*.csv`) | Konflik merge | Ditetapkan milik A3 selaku integrator (`ARCHITECTURE.md` §2) |
| Nama `Path` bentrok dengan `java.nio.file.Path` | Error compile yang membingungkan | Jangan meng-import `java.nio.file.Path`. Gunakan `java.io.File` atau nama lengkap di `DataStorage` |
| Menghapus lokasi meninggalkan jalur yatim di graph | Rute menunjuk lokasi yang sudah tidak ada | Graph punya `removeNode`, `RouteFinder` melewati node yang tidak ada di `LocationManager` |

**Pertanyaan terbuka (putuskan di Tahap 0)**
1. Apakah dosen mewajibkan CRUD lewat UI? (menentukan prioritas FR-09)
2. Versi Java yang dipakai tim (17 atau 21)?
3. Apakah perlu menyimpan perubahan kembali ke file (FR-10)?
