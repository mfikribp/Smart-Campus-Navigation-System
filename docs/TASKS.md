# TASKS â€” Smart Campus Navigation System

Daftar kerja operasional. Acuan: `PRD.md` (apa), `ARCHITECTURE.md` (bagaimana), `TASK.md` (aturan awal).

**Cara pakai**
- Centang `[x]` hanya setelah kriteria "Selesai bila" terpenuhi, PR direview dan di-merge, lalu hasilnya diverifikasi.
- Gunakan `[~]` untuk pekerjaan yang implementasinya sudah ada atau sudah diuji lokal, tetapi masih parsial/belum di-merge. Biarkan `[ ]` jika belum dikerjakan atau belum ada bukti.
- Satu file satu pemilik. Butuh perubahan di file orang lain? Ajukan lewat grup atau PR, jangan edit langsung.
- Tanda `â›“` menunjukkan dependensi tugas lain. Tugas tanpa `â›“` bisa langsung dikerjakan.
- Singkatan: **A1** = Anggota 1 (Data Lokasi), **A2** = Anggota 2 (Jalur dan Rute), **A3** = Anggota 3 (ketua/koordinator, UI, Storage, Integrasi), **ALL** = ketiganya.

> **Snapshot progres lokal â€” 2026-11-28.** Di branch `fikri`, `mvn clean test`
> berhasil: 30 test, 0 failure, 0 error. Working tree berisi perubahan lokal
> pada `README.md`, `MainFrame.java`, `NavigationPanel.java`, dan pembaruan
> status dalam `TASKS.md` ini. Belum ada
> bukti uji GUI manual, pengujian di komputer ketiga anggota, review/merge PR,
> atau clone bersih; karena itu belum ada task yang ditandai `[x]`.
>
> Catatan hasil scan: `DataStorage` saat ini hanya memakai seed (belum membaca
> CSV); `AppIntegrationTest` dan file `data/*.csv` belum ada. Beberapa kontrak
> lokasi juga masih perlu dilengkapi: validasi constructor/setter, validasi
> jumlah lantai, enum `RoomType` yang konsisten, dan `getAllLocations()` yang
> harus tidak dapat dimodifikasi.

**Ringkasan tahap**

| Tahap | Isi | Pelaksana |
|---|---|---|
| 0 | Persiapan, keputusan kontrak, dan pembagian kerja | A3 mengoordinasikan; ALL menyepakati |
| 1 | Pengerjaan modul sesuai kepemilikan | A1, A2, A3 paralel; A3 memantau progres |
| 2 | Integrasi lintas modul dan perbaikan | A3 memimpin; A1/A2 memperbaiki modul miliknya |
| 3 | Uji penerimaan, dokumentasi, dan finalisasi | A3 mengoordinasikan; ALL menguji dan menyetujui |

## Peran, Wewenang, dan Koordinasi

### A3 â€” Ketua tim dan integrator

A3 bertanggung jawab menjaga seluruh pekerjaan A1 dan A2 tetap terkoordinasi
dan dapat diintegrasikan. Tanggung jawab ketua bukan mengambil alih kode milik
anggota lain.

- Memimpin kick-off, menyepakati target/urutan kerja, memecah pekerjaan menjadi
  PR kecil, dan memastikan setiap task memiliki pemilik serta kriteria selesai.
- Menjaga daftar status task dan dependensi di dokumen ini; meminta pembaruan
  singkat dari A1 dan A2 saat ada progres, hambatan, atau perubahan estimasi.
- Menjadi penghubung untuk kontrak antar-modul. Jika ada perubahan API, minta
  pemilik modul mengusulkan perubahan dan minta persetujuan tim sebelum kode
  lintas modul diubah.
- Menyiapkan integrasi UI, storage, konfigurasi Maven, dan dokumentasi; mengatur
  urutan merge agar branch integrasi selalu dapat dibangun.
- Mengatur review dan pengujian lintas modul. Setiap anggota tetap bertanggung
  jawab memperbaiki kode pada file miliknya sendiri.
- Mengangkat hambatan lebih awal dan menyepakati pembagian ulang atau
  penyederhanaan scope bersama tim, bukan mengubah scope sepihak.
- Menyampaikan status akhir, risiko, dan keputusan yang masih terbuka kepada
  seluruh anggota.

### A1 â€” Pemilik modul data lokasi

- Mengerjakan `Location`, `Building`, `Room`, `LocationManager`, dan unit test
  terkait sesuai kontrak.
- Menjaga validasi, pesan exception, dan perilaku manager tetap sesuai PRD.
- Mengirim PR dengan test yang relevan sudah lulus, membantu review integrasi,
  dan menangani bug pada file miliknya.

### A2 â€” Pemilik modul jalur dan rute

- Mengerjakan `Path`, `Route`, `NavigationGraph`, `RouteFinder`, dan unit test
  terkait sesuai kontrak.
- Menjaga validasi jalur dua arah, penggantian pasangan jalur, dan hasil rute
  Dijkstra sesuai PRD.
- Mengirim PR dengan test yang relevan sudah lulus, membantu review integrasi,
  dan menangani bug pada file miliknya.

### Aturan kerja bersama

- A3 memfasilitasi dan mengoordinasikan keputusan; keputusan kontrak dan
  perubahan scope tetap dibahas dan disetujui bersama.
- Semua anggota membuat branch pribadi dari branch dasar terbaru sebelum
  coding, mengikuti prosedur branch di `README.md`, dan tidak coding langsung
  di `main`.
- Pemilik file mengerjakan perubahan di file miliknya. Perubahan kontrak atau
  file lintas pemilik dibahas lebih dulu dan dikirim lewat PR.
- Setiap PR menyertakan ringkasan, test yang dijalankan, dan dampak ke modul
  lain. Minimal satu anggota lain melakukan review sebelum merge.
- A3 tidak menggabungkan PR yang gagal build/test atau memiliki konflik kontrak.
  Jangan force-push ke branch bersama atau `main`.
- Perbarui status task di dokumen ini setelah PR di-merge dan hasilnya
  diverifikasi di branch dasar, bukan hanya setelah commit dibuat.

---

## Tahap 0 â€” Persiapan Bersama

- [~] **T-001** (A3, ketua) Siapkan repository dan struktur folder sesuai `ARCHITECTURE.md` Â§3, termasuk `.gitignore` (`target/`, `.idea/`, `*.class`). Pastikan branch dasar terlindungi dari perubahan langsung bila pengaturan repository memungkinkan.
  - Selesai bila: semua anggota bisa clone repository dan melihat struktur yang sama.
- [~] **T-002** (A3) â›“ T-003 Siapkan `pom.xml`: versi Java sesuai keputusan D2, JUnit 5, plugin compiler dan Surefire. Pastikan perintah build terdokumentasi.
  - Selesai bila: `mvn clean test` berjalan di komputer ketiga anggota.
- [ ] **T-003** (A3 memimpin, ALL menyetujui) Adakan rapat kontrak: setujui keputusan D1â€“D13 di `ARCHITECTURE.md` Â§2 dan jawab pertanyaan terbuka di `PRD.md` Â§13 (CRUD via UI? versi Java? simpan ke file?).
  - Selesai bila: tiga orang menyatakan setuju di grup, dan perubahan hasil rapat sudah dimasukkan ke dokumen lewat PR.
- [~] **T-004** (A1) â›“ T-003 PR stub: `Location`, `Building`, `Room`, `LocationManager` dengan signature persis `ARCHITECTURE.md` Â§4.1â€“4.2. Body sementara boleh `throw new UnsupportedOperationException()`.
- [~] **T-005** (A2) â›“ T-003 PR stub: `Path`, `Route`, `NavigationGraph`, `RouteFinder` sesuai Â§4.3â€“4.4.
- [~] **T-006** (A3) â›“ T-003 PR stub: `DataStorage`, `MainFrame`, `NavigationPanel`, `Main` sesuai Â§4.5â€“4.6.
  - T-004 sampai T-006: stub dibuat oleh pemilik file masing-masing agar aturan kepemilikan tidak dilanggar sejak awal.
- [x] **T-007** (ALL) â›“ T-004, T-005, T-006 Merge ketiga PR stub ke `main`, lalu verifikasi dari clone baru: `git pull`, `mvn compile` tanpa error.
  - Selesai bila: tidak ada error compile pada `main`. Setelah ini kontrak **dibekukan**.

---

## Tahap 1 â€” Pengerjaan Mandiri

Setiap anggota bekerja di branch pribadi yang dibuat dari `main` terbaru,
mengikuti panduan nama branch di `README.md`. A3 memastikan semua anggota mulai
dari branch dasar yang sama dan melaporkan progres serta hambatan saat check-in.

### Anggota 1 â€” Modul Data Lokasi

File: `model/Location.java`, `Building.java`, `Room.java`, `manager/LocationManager.java`, `src/test/java/manager/LocationManagerTest.java`

- [~] **T-101** `Location` abstract: field `private`, constructor memvalidasi `id` dan `name` (tidak null/kosong/spasi saja), getter, setter `name` dan `description`, `getLocationInfo()` abstract, `equals`/`hashCode` berdasarkan `id`, `toString()` â†’ `"Nama (ID)"`.
  - Selesai bila: `Location` tidak bisa di-instansiasi langsung, `id` tidak punya setter.
- [~] **T-102** â›“ T-101 `Building`: field `floors` (â‰¥ 1), `getFloors()`, override `getLocationInfo()`.
- [~] **T-103** â›“ T-101 `Room`: enum bersarang `RoomType {CLASSROOM, LABORATORY}`, field `buildingId` dan `type`, getter, override `getLocationInfo()` yang menyebut tipe dan gedung.
- [~] **T-104** â›“ T-101 `LocationManager` dengan `LinkedHashMap`: `addLocation`, `updateLocation`, `removeLocation`, `findById`, `getAllLocations` sesuai kontrak (Â§4.2).
  - Selesai bila: ID ganda ditolak (`IllegalArgumentException`), update ID tidak ada melempar `NoSuchElementException`, `removeLocation` mengembalikan `false` jika tidak ada, `getAllLocations()` tidak bisa dipakai untuk mengubah isi manager.
- [~] **T-105** â›“ T-102, T-103, T-104 Tulis `LocationManagerTest` (JUnit 5) dengan fixture sendiri yang meniru `PRD.md` Â§9:
  - `s01_addValidLocation`, `s02_addDuplicateIdRejected`, `s03_updateLocation`, `s04_removeLocation`, `s05_findById`
  - Tambahan: `x01_blankNameRejected`, `x02_updateUnknownId`, `x03_removeUnknownReturnsFalse`, `x04_findByIdNullOrUnknownIsEmpty`, `x05_orderFollowsInsertion`, `x06_polymorphicInfoDiffersByType`
  - Selesai bila: `mvn test` hijau.
- [~] **T-106** â›“ T-105 Review diri, pastikan hanya file milik sendiri yang berubah (`git status`), commit, push, buka PR ke `main`.

### Anggota 2 â€” Modul Jalur dan Pencarian Rute

File: `model/Path.java`, `model/Route.java`, `navigation/NavigationGraph.java`, `navigation/RouteFinder.java`, `src/test/java/navigation/*Test.java`

- [~] **T-201** `Path`: constructor menolak ID kosong, `fromId == toId`, jarak negatif/NaN/infinite. Getter `getFromId()`, `getToId()`, `getDistance()`.
- [~] **T-202** `Route` immutable: menyalin list lokasi, `getLocations()` tak bisa diubah, `getTotalDistance()`.
- [~] **T-203** â›“ T-201 `NavigationGraph` dengan `HashMap<String, List<Path>>`: `addPath` (otomatis dua arah, pasangan sama â†’ jarak diganti), `getNeighbors` (kosong jika tidak ada), `containsNode`, `removeNode`.
  - Selesai bila: `addPath(A,B,100)` membuat `getNeighbors("B")` memuat jalur ke A.
- [~] **T-204** â›“ T-202, T-203 `RouteFinder` dengan Dijkstra (`ARCHITECTURE.md` Â§6) menggunakan `PriorityQueue`, melewati entri usang, dan merekonstruksi jalur dari `prev`.
- [~] **T-205** â›“ T-204 Kasus tepi: ID null/kosong, ID tidak ada di `LocationManager`, awal sama dengan tujuan (rute 1 lokasi, jarak 0), tidak terhubung (`Optional.empty()`), jalur yatim dilewati.
- [~] **T-206** â›“ T-205 Tulis `NavigationGraphTest` dan `RouteFinderTest` dengan fixture meniru `PRD.md` Â§9 dan Â§10:
  - `s06_addValidPath`, `s07_negativeDistanceRejected`, `s08_routeFoundWhenPathExists`, `s09_unreachableDestinationIsEmpty`
  - Tambahan: `x10_routePrefersIndirectShorterPath` (G04â†’R01 = 220 m via G03), `x11_startEqualsDestination`, `x12_unknownIdThrows`, `x13_pathIsBidirectional`, `x14_duplicatePairReplacesDistance`, `x15_zeroDistanceAllowed`, `x16_removeNodeDropsItsPaths`
  - Selesai bila: semua kasus `PRD.md` Â§10 menghasilkan rute dan jarak yang tepat.
- [~] **T-207** â›“ T-206 Pastikan hanya file milik sendiri yang berubah, commit, push, buka PR ke `main`.

### Anggota 3 â€” Ketua, Antarmuka, Penyimpanan, dan Integrasi

File: `ui/MainFrame.java`, `ui/NavigationPanel.java`, `storage/DataStorage.java`, `app/Main.java`, `pom.xml`, `README.md`, `data/*.csv`, `src/test/java/integration/AppIntegrationTest.java`

- [~] **T-300** (A3, ketua) Buat papan status task sederhana berdasarkan daftar ini; sepakati target integrasi dan waktu check-in dengan A1 dan A2.
  - Selesai bila: setiap task Tahap 1 memiliki pemilik, dependensi, dan status yang diketahui seluruh anggota.
- [ ] **T-300a** (A3, ketua) Adakan check-in rutin singkat: minta A1/A2 melaporkan yang selesai, berikutnya, dan hambatan; bantu menyelesaikan dependensi atau minta keputusan tim jika kontrak terdampak.
  - Selesai bila: hambatan dan keputusan dicatat di grup/PR, tidak ada dependensi penting yang baru diketahui saat integrasi akhir.
- [~] **T-301** `DataStorage.seedLocations()` dan `seedPaths()` sesuai `PRD.md` Â§9 (11 lokasi, 12 jalur).
  - Selesai bila: jumlah dan isi sama dengan tabel di PRD.
- [~] **T-302** â›“ T-301 `DataStorage` membaca `data/locations.csv` dan `data/paths.csv` sesuai `ARCHITECTURE.md` Â§8, dengan fallback seed, `getWarnings()`, dan tanpa meng-import `java.nio.file.Path`. Buat kedua file CSV berisi data seed.
  - Selesai bila: file hilang â†’ seed dipakai + peringatan. Baris rusak â†’ dilewati + peringatan. Aplikasi tidak crash.
- [~] **T-303** `MainFrame`: jendela utama, status bar, menampilkan pesan awal (dari `Main`), memuat `NavigationPanel`.
- [~] **T-304** â›“ T-303 `NavigationPanel`: daftar lokasi + kotak detail, dua combo box dengan placeholder, tombol "Cari Rute" (dan "Tukar" bila sempat), area hasil.
- [~] **T-305** â›“ T-304 Validasi dan pesan sesuai `PRD.md` Â§8: awal kosong, tujuan kosong, awal sama tujuan, rute tidak tersedia, exception â†’ pesan.
  - Selesai bila: tidak ada stack trace yang tampil ke pengguna.
- [~] **T-306** â›“ T-302, T-303 `Main`: merakit objek sesuai `ARCHITECTURE.md` Â§7.1 dan menjalankan UI di EDT.
- [~] **T-307** â›“ T-006 Kembangkan UI lebih dulu dengan data dummy atau stub dari `main`. Tidak perlu menunggu A1 dan A2.
- [ ] **T-308** *(Could, FR-09/FR-10)* Tambah/ubah/hapus lokasi lewat UI. Jika dikerjakan, hapus lokasi harus memanggil `removeLocation` lalu `graph.removeNode` (`ARCHITECTURE.md` Â§7.3).
- [~] **T-309** â›“ T-305, T-306 Tulis `README.md` (cara build dan run, struktur data CSV) lalu commit, push, buka PR ke `main`.

---

## Tahap 2 â€” Integrasi

- [~] **T-401** (A3 mengoordinasikan, A1/A2 melaksanakan) â›“ T-106, T-207 Uji kompatibilitas model: `RouteFinder` bekerja dengan `LocationManager` asli (bukan stub). Catat issue, pemilik, dan langkah reproduksi.
- [ ] **T-402** (A3 mengatur; ALL mereview) â›“ T-106, T-207, T-309 Review silang PR: setiap PR direview minimal satu anggota lain. A3 memastikan urutan merge dan integrasi, lalu merge ke `main` sesuai aturan repository (tanpa force push).
  - Selesai bila: `main` compile dan semua test hijau dari clone baru.
- [~] **T-403** (A3, ketua integrasi) â›“ T-402 Hubungkan `LocationManager` dan `RouteFinder` asli ke UI, hapus data dummy atau stub sementara. Minta pemilik modul membantu jika ditemukan mismatch kontrak.
- [x] **T-404** (A3) â›“ T-403 Tulis `AppIntegrationTest`: seed â†’ wiring seperti `Main` â†’ `RouteFinder`, cocokkan dengan tabel `PRD.md` Â§10 (7 baris).
- [~] **T-405** (ALL; A3 mengoordinasikan) â›“ T-403 Pastikan aplikasi berjalan dari `Main` pada kondisi awal (clone baru, tanpa IDE jika memungkinkan, misalnya `mvn compile exec:java`).
  - Selesai bila: aplikasi bisa dijalankan oleh ketiga anggota dan skenario rute utama dapat dicoba.

---

## Tahap 3 â€” Pengujian dan Finalisasi

- [ ] **T-501** (ALL; A3 mengoordinasikan) â›“ T-405 Jalankan seluruh skenario uji di bawah, isi kolom hasil aktual dan status, dan ambil screenshot. A3 memastikan cakupan UI/integrasi, A1 memastikan kasus lokasi, A2 memastikan kasus jalur/rute.
- [ ] **T-502** (pemilik file; A3 melacak) â›“ T-501 Perbaiki bug sesuai pemilik file, catat task/PR yang terkait, lalu uji ulang skenario yang gagal.
- [ ] **T-503** (ALL) â›“ T-501 Petakan checklist PBO (`TASK.md` Â§9) ke lokasi kode memakai tabel `ARCHITECTURE.md` Â§11. Cantumkan nama class dan baris/method.
- [ ] **T-504** (ALL) â›“ T-502 Susun laporan: latar belakang, desain (class diagram dari `ARCHITECTURE.md` Â§5), implementasi, tabel pengujian, penjelasan konsep PBO.
- [ ] **T-505** (ALL) â›“ T-504 Susun slide presentasi.
- [ ] **T-506** (ALL) â›“ T-502 Rekam video demonstrasi: buka aplikasi, lihat daftar lokasi, cari rute berhasil, input kosong, rute tidak tersedia.
- [~] **T-507** (A3, ketua) â›“ T-502 Finalisasi `README.md`, pastikan seluruh PR sudah merge, branch dasar bersih, dan hasil verifikasi akhir dicatat.
- [ ] **T-508** (ALL) Audit akhir kepemilikan: `git log --stat` per file. Tidak boleh ada file yang diubah oleh lebih dari satu anggota (kecuali dokumen bersama lewat PR yang disetujui).

---

## Tabel Skenario Uji

Isi kolom hasil aktual, status, dan bukti selama T-501. Skenario 1â€“12 berasal dari `TASK.md` Â§8, sisanya tambahan.

| No | Skenario | Hasil yang diharapkan | Pemilik | Test / langkah | Hasil aktual | Status | Bukti |
|---|---|---|---|---|---|---|---|
| 1 | Menambah lokasi valid | Lokasi tersimpan | A1 | `s01_addValidLocation` | | | |
| 2 | Menambah lokasi dengan ID duplikat | Ditolak dengan pesan sesuai | A1 | `s02_addDuplicateIdRejected` | | | |
| 3 | Mengubah data lokasi | Data berubah | A1 | `s03_updateLocation` | | | |
| 4 | Menghapus lokasi | Lokasi terhapus | A1 | `s04_removeLocation` | | | |
| 5 | Mencari lokasi berdasarkan ID | Lokasi benar ditemukan | A1 | `s05_findById` | | | |
| 6 | Menambah jalur dengan jarak valid | Jalur tersimpan di graph | A2 | `s06_addValidPath` | | | |
| 7 | Menambah jalur dengan jarak negatif | Ditolak | A2 | `s07_negativeDistanceRejected` | | | |
| 8 | Mencari rute saat jalur tersedia | Rute ditemukan | A2 | `s08_routeFoundWhenPathExists` | | | |
| 9 | Mencari rute ke tujuan tidak terhubung | Rute tidak ditemukan, ditangani | A2 | `s09_unreachableDestinationIsEmpty` | | | |
| 10 | Memilih awal dan tujuan dari UI | Rute dan jarak tampil | A3 | Manual: G01 â†’ R03 â†’ 210 m | | | |
| 11 | Input awal/tujuan kosong | Pesan validasi tampil | A3 | Manual: klik "Cari Rute" tanpa memilih | | | |
| 12 | Memuat data awal aplikasi | Lokasi dan jalur tersedia | A3 | Manual + `AppIntegrationTest` | | | |
| 13 | Awal sama dengan tujuan | "Anda sudah berada di lokasi tujuan (0 m)." | A2/A3 | `x11_startEqualsDestination` + manual | | | |
| 14 | Rute melewati jalur tidak langsung | G04 â†’ R01 = 220 m via G03 | A2 | `x10_routePrefersIndirectShorterPath` | | | |
| 15 | Lokasi terisolasi | G01 â†’ G05: rute tidak tersedia | A2/A3 | `s09` + manual | | | |
| 16 | File CSV tidak ada | Seed dipakai, status bar memberi info | A3 | Manual: ganti nama folder `data/` | | | |
| 17 | Baris CSV rusak | Baris dilewati, aplikasi tetap jalan | A3 | Manual: edit CSV | | | |

---

## Definisi Selesai (ringkas)

Per modul (`TASK.md` Â§10): file di lokasi yang benar, tidak ada error compile,
method publik sesuai kontrak, validasi dasar ada, test pemilik lulus, PR sudah
direview dan di-merge, serta hasilnya diverifikasi di branch dasar.

Project selesai bila: aplikasi berjalan, pengguna bisa memilih awal dan tujuan,
rute dan total jarak (atau pesan tidak tersedia) tampil, minimal 10 skenario
sudah dijalankan dan dicatat, seluruh PR sudah direview/di-merge, dan laporan,
slide, serta video sudah ada.

---

## Catatan Kerja Tim

- A1 dan A2 melaporkan progres, blocker, dan perubahan estimasi kepada A3 saat
  check-in; A3 mencatat tindak lanjut dan pemiliknya.
- `git pull origin main` sebelum mulai bekerja. Branch pribadi dibuat dari
  `main` terbaru sebelum coding, mengikuti `README.md`.
- Commit kecil dan sering. Push rutin. Jangan force push ke `main`.
- Jangan menumpuk integrasi di hari terakhir.
- Perubahan kontrak: umumkan di grup, ubah `ARCHITECTURE.md` Â§4 lewat PR, minta persetujuan semua anggota.
- Konflik pada sebuah file diselesaikan oleh pemilik file bersama anggota terkait.

**Log keputusan** (tambahkan baris saat ada keputusan tim)

| Tanggal | Keputusan | Diputuskan oleh |
|---|---|---|
| | | |
