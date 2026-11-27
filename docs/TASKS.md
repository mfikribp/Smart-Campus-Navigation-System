# TASKS — Smart Campus Navigation System

Daftar kerja operasional. Acuan: `PRD.md` (apa), `ARCHITECTURE.md` (bagaimana), `TASK.md` (aturan awal).

**Cara pakai**
- Centang `[x]` hanya setelah kriteria "Selesai bila" terpenuhi dan perubahan sudah di-push.
- Satu file satu pemilik. Butuh perubahan di file orang lain? Ajukan lewat grup atau PR, jangan edit langsung.
- Tanda `⛓` menunjukkan dependensi tugas lain. Tugas tanpa `⛓` bisa langsung dikerjakan.
- Singkatan: **A1** = Anggota 1 (Data Lokasi), **A2** = Anggota 2 (Jalur dan Rute), **A3** = Anggota 3 (UI, Storage, Integrasi), **ALL** = ketiganya.

**Ringkasan tahap**

| Tahap | Isi | Pelaksana |
|---|---|---|
| 0 | Persiapan bersama dan kontrak | ALL |
| 1 | Pengerjaan mandiri modul | A1, A2, A3 paralel |
| 2 | Integrasi | A3 memimpin, A1 dan A2 mendukung |
| 3 | Pengujian dan finalisasi | ALL |

---

## Tahap 0 — Persiapan Bersama

- [ ] **T-001** (A3) Buat repository dan struktur folder sesuai `ARCHITECTURE.md` §3, termasuk `.gitignore` (`target/`, `.idea/`, `*.class`).
  - Selesai bila: semua anggota bisa `git clone` dan melihat struktur folder.
- [ ] **T-002** (A3) ⛓ T-003 Buat `pom.xml`: Java sesuai keputusan D2, JUnit 5, plugin compile dan surefire. Cek versi terbaru di Maven Central.
  - Selesai bila: `mvn -q compile` dan `mvn -q test` berjalan di komputer ketiganya.
- [ ] **T-003** (ALL) Rapat kontrak singkat: setujui semua keputusan D1–D13 di `ARCHITECTURE.md` §2 dan jawab pertanyaan terbuka di `PRD.md` §13 (CRUD via UI? versi Java? simpan ke file?).
  - Selesai bila: tiga orang menyatakan setuju di grup, dan perubahan hasil rapat sudah dimasukkan ke dokumen lewat PR.
- [ ] **T-004** (A1) ⛓ T-003 PR stub: `Location`, `Building`, `Room`, `LocationManager` dengan signature persis `ARCHITECTURE.md` §4.1–4.2. Body sementara boleh `throw new UnsupportedOperationException()`.
- [ ] **T-005** (A2) ⛓ T-003 PR stub: `Path`, `Route`, `NavigationGraph`, `RouteFinder` sesuai §4.3–4.4.
- [ ] **T-006** (A3) ⛓ T-003 PR stub: `DataStorage`, `MainFrame`, `NavigationPanel`, `Main` sesuai §4.5–4.6.
  - T-004 sampai T-006: stub dibuat oleh pemilik file masing-masing agar aturan kepemilikan tidak dilanggar sejak awal.
- [ ] **T-007** (ALL) ⛓ T-004, T-005, T-006 Merge ketiga PR stub ke `main`, lalu verifikasi dari clone baru: `git pull`, `mvn compile` tanpa error.
  - Selesai bila: tidak ada error compile pada `main`. Setelah ini kontrak **dibekukan**.

---

## Tahap 1 — Pengerjaan Mandiri

Setiap anggota bekerja di branch miliknya (`feature/location-management`, `feature/navigation-route`, `feature/ui-integration`), dibuat dari `main` terbaru.

### Anggota 1 — Modul Data Lokasi

File: `model/Location.java`, `Building.java`, `Room.java`, `manager/LocationManager.java`, `src/test/java/manager/LocationManagerTest.java`

- [ ] **T-101** `Location` abstract: field `private`, constructor memvalidasi `id` dan `name` (tidak null/kosong/spasi saja), getter, setter `name` dan `description`, `getLocationInfo()` abstract, `equals`/`hashCode` berdasarkan `id`, `toString()` → `"Nama (ID)"`.
  - Selesai bila: `Location` tidak bisa di-instansiasi langsung, `id` tidak punya setter.
- [ ] **T-102** ⛓ T-101 `Building`: field `floors` (≥ 1), `getFloors()`, override `getLocationInfo()`.
- [ ] **T-103** ⛓ T-101 `Room`: enum bersarang `RoomType {CLASSROOM, LABORATORY}`, field `buildingId` dan `type`, getter, override `getLocationInfo()` yang menyebut tipe dan gedung.
- [ ] **T-104** ⛓ T-101 `LocationManager` dengan `LinkedHashMap`: `addLocation`, `updateLocation`, `removeLocation`, `findById`, `getAllLocations` sesuai kontrak (§4.2).
  - Selesai bila: ID ganda ditolak (`IllegalArgumentException`), update ID tidak ada melempar `NoSuchElementException`, `removeLocation` mengembalikan `false` jika tidak ada, `getAllLocations()` tidak bisa dipakai untuk mengubah isi manager.
- [ ] **T-105** ⛓ T-102, T-103, T-104 Tulis `LocationManagerTest` (JUnit 5) dengan fixture sendiri yang meniru `PRD.md` §9:
  - `s01_addValidLocation`, `s02_addDuplicateIdRejected`, `s03_updateLocation`, `s04_removeLocation`, `s05_findById`
  - Tambahan: `x01_blankNameRejected`, `x02_updateUnknownId`, `x03_removeUnknownReturnsFalse`, `x04_findByIdNullOrUnknownIsEmpty`, `x05_orderFollowsInsertion`, `x06_polymorphicInfoDiffersByType`
  - Selesai bila: `mvn test` hijau.
- [ ] **T-106** ⛓ T-105 Review diri, pastikan hanya file milik sendiri yang berubah (`git status`), commit, push, buka PR ke `main`.

### Anggota 2 — Modul Jalur dan Pencarian Rute

File: `model/Path.java`, `model/Route.java`, `navigation/NavigationGraph.java`, `navigation/RouteFinder.java`, `src/test/java/navigation/*Test.java`

- [ ] **T-201** `Path`: constructor menolak ID kosong, `fromId == toId`, jarak negatif/NaN/infinite. Getter `getFromId()`, `getToId()`, `getDistance()`.
- [ ] **T-202** `Route` immutable: menyalin list lokasi, `getLocations()` tak bisa diubah, `getTotalDistance()`.
- [ ] **T-203** ⛓ T-201 `NavigationGraph` dengan `HashMap<String, List<Path>>`: `addPath` (otomatis dua arah, pasangan sama → jarak diganti), `getNeighbors` (kosong jika tidak ada), `containsNode`, `removeNode`.
  - Selesai bila: `addPath(A,B,100)` membuat `getNeighbors("B")` memuat jalur ke A.
- [ ] **T-204** ⛓ T-202, T-203 `RouteFinder` dengan Dijkstra (`ARCHITECTURE.md` §6) menggunakan `PriorityQueue`, melewati entri usang, dan merekonstruksi jalur dari `prev`.
- [ ] **T-205** ⛓ T-204 Kasus tepi: ID null/kosong, ID tidak ada di `LocationManager`, awal sama dengan tujuan (rute 1 lokasi, jarak 0), tidak terhubung (`Optional.empty()`), jalur yatim dilewati.
- [ ] **T-206** ⛓ T-205 Tulis `NavigationGraphTest` dan `RouteFinderTest` dengan fixture meniru `PRD.md` §9 dan §10:
  - `s06_addValidPath`, `s07_negativeDistanceRejected`, `s08_routeFoundWhenPathExists`, `s09_unreachableDestinationIsEmpty`
  - Tambahan: `x10_routePrefersIndirectShorterPath` (G04→R01 = 220 m via G03), `x11_startEqualsDestination`, `x12_unknownIdThrows`, `x13_pathIsBidirectional`, `x14_duplicatePairReplacesDistance`, `x15_zeroDistanceAllowed`, `x16_removeNodeDropsItsPaths`
  - Selesai bila: semua kasus `PRD.md` §10 menghasilkan rute dan jarak yang tepat.
- [ ] **T-207** ⛓ T-206 Pastikan hanya file milik sendiri yang berubah, commit, push, buka PR ke `main`.

### Anggota 3 — Antarmuka, Penyimpanan, dan Integrasi

File: `ui/MainFrame.java`, `ui/NavigationPanel.java`, `storage/DataStorage.java`, `app/Main.java`, `pom.xml`, `README.md`, `data/*.csv`, `src/test/java/integration/AppIntegrationTest.java`

- [ ] **T-301** `DataStorage.seedLocations()` dan `seedPaths()` sesuai `PRD.md` §9 (11 lokasi, 12 jalur).
  - Selesai bila: jumlah dan isi sama dengan tabel di PRD.
- [ ] **T-302** ⛓ T-301 `DataStorage` membaca `data/locations.csv` dan `data/paths.csv` sesuai `ARCHITECTURE.md` §8, dengan fallback seed, `getWarnings()`, dan tanpa meng-import `java.nio.file.Path`. Buat kedua file CSV berisi data seed.
  - Selesai bila: file hilang → seed dipakai + peringatan. Baris rusak → dilewati + peringatan. Aplikasi tidak crash.
- [ ] **T-303** `MainFrame`: jendela utama, status bar, menampilkan pesan awal (dari `Main`), memuat `NavigationPanel`.
- [ ] **T-304** ⛓ T-303 `NavigationPanel`: daftar lokasi + kotak detail, dua combo box dengan placeholder, tombol "Cari Rute" (dan "Tukar" bila sempat), area hasil.
- [ ] **T-305** ⛓ T-304 Validasi dan pesan sesuai `PRD.md` §8: awal kosong, tujuan kosong, awal sama tujuan, rute tidak tersedia, exception → pesan.
  - Selesai bila: tidak ada stack trace yang tampil ke pengguna.
- [ ] **T-306** ⛓ T-302, T-303 `Main`: merakit objek sesuai `ARCHITECTURE.md` §7.1 dan menjalankan UI di EDT.
- [ ] **T-307** ⛓ T-006 Kembangkan UI lebih dulu dengan data dummy atau stub dari `main`. Tidak perlu menunggu A1 dan A2.
- [ ] **T-308** *(Could, FR-09/FR-10)* Tambah/ubah/hapus lokasi lewat UI. Jika dikerjakan, hapus lokasi harus memanggil `removeLocation` lalu `graph.removeNode` (`ARCHITECTURE.md` §7.3).
- [ ] **T-309** ⛓ T-305, T-306 Tulis `README.md` (cara build dan run, struktur data CSV) lalu commit, push, buka PR ke `main`.

---

## Tahap 2 — Integrasi

- [ ] **T-401** (A1, A2) ⛓ T-106, T-207 Uji kompatibilitas model: `RouteFinder` bekerja dengan `LocationManager` asli (bukan stub). Catat masalah di grup.
- [ ] **T-402** (ALL) ⛓ T-106, T-207, T-309 Review silang PR: setiap PR direview minimal satu anggota lain, lalu merge ke `main` (tanpa force push).
  - Selesai bila: `main` compile dan semua test hijau dari clone baru.
- [ ] **T-403** (A3) ⛓ T-402 Hubungkan `LocationManager` dan `RouteFinder` asli ke UI, hapus data dummy atau stub sementara.
- [ ] **T-404** (A3) ⛓ T-403 Tulis `AppIntegrationTest`: seed → wiring seperti `Main` → `RouteFinder`, cocokkan dengan tabel `PRD.md` §10 (7 baris).
- [ ] **T-405** (ALL) ⛓ T-403 Pastikan aplikasi berjalan dari `Main` pada kondisi awal (clone baru, tanpa IDE jika memungkinkan, misalnya `mvn compile exec:java` atau `java -cp target/classes app.Main`).

---

## Tahap 3 — Pengujian dan Finalisasi

- [ ] **T-501** (ALL) ⛓ T-405 Jalankan seluruh skenario uji di bawah, isi kolom hasil aktual dan status, dan ambil screenshot.
- [ ] **T-502** (pemilik file) ⛓ T-501 Perbaiki bug sesuai pemilik file, lalu uji ulang skenario yang gagal.
- [ ] **T-503** (ALL) ⛓ T-501 Petakan checklist PBO (`TASK.md` §9) ke lokasi kode memakai tabel `ARCHITECTURE.md` §11. Cantumkan nama class dan baris/method.
- [ ] **T-504** (ALL) ⛓ T-502 Susun laporan: latar belakang, desain (class diagram dari `ARCHITECTURE.md` §5), implementasi, tabel pengujian, penjelasan konsep PBO.
- [ ] **T-505** (ALL) ⛓ T-504 Susun slide presentasi.
- [ ] **T-506** (ALL) ⛓ T-502 Rekam video demonstrasi: buka aplikasi, lihat daftar lokasi, cari rute berhasil, input kosong, rute tidak tersedia.
- [ ] **T-507** (A3) ⛓ T-502 Finalisasi `README.md`, pastikan `main` bersih dan seluruh PR sudah merge.
- [ ] **T-508** (ALL) Audit akhir kepemilikan: `git log --stat` per file. Tidak boleh ada file yang diubah oleh lebih dari satu anggota (kecuali dokumen bersama lewat PR yang disetujui).

---

## Tabel Skenario Uji

Isi kolom hasil aktual, status, dan bukti selama T-501. Skenario 1–12 berasal dari `TASK.md` §8, sisanya tambahan.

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
| 10 | Memilih awal dan tujuan dari UI | Rute dan jarak tampil | A3 | Manual: G01 → R03 → 210 m | | | |
| 11 | Input awal/tujuan kosong | Pesan validasi tampil | A3 | Manual: klik "Cari Rute" tanpa memilih | | | |
| 12 | Memuat data awal aplikasi | Lokasi dan jalur tersedia | A3 | Manual + `AppIntegrationTest` | | | |
| 13 | Awal sama dengan tujuan | "Anda sudah berada di lokasi tujuan (0 m)." | A2/A3 | `x11_startEqualsDestination` + manual | | | |
| 14 | Rute melewati jalur tidak langsung | G04 → R01 = 220 m via G03 | A2 | `x10_routePrefersIndirectShorterPath` | | | |
| 15 | Lokasi terisolasi | G01 → G05: rute tidak tersedia | A2/A3 | `s09` + manual | | | |
| 16 | File CSV tidak ada | Seed dipakai, status bar memberi info | A3 | Manual: ganti nama folder `data/` | | | |
| 17 | Baris CSV rusak | Baris dilewati, aplikasi tetap jalan | A3 | Manual: edit CSV | | | |

---

## Definisi Selesai (ringkas)

Per modul (`TASK.md` §10): file di lokasi yang benar, tidak ada error compile, method publik sesuai kontrak, validasi dasar ada, sudah diuji pemilik, sudah di-push, PR sudah dibuat.

Project selesai bila: aplikasi berjalan, pengguna bisa memilih awal dan tujuan, rute dan total jarak (atau pesan tidak tersedia) tampil, minimal 10 skenario sudah dijalankan dan dicatat, dan laporan, slide, serta video sudah ada.

---

## Catatan Kerja Tim

- `git pull origin main` sebelum mulai bekerja. Branch dibuat dari `main` terbaru.
- Commit kecil dan sering. Push rutin. Jangan force push ke `main`.
- Jangan menumpuk integrasi di hari terakhir.
- Perubahan kontrak: umumkan di grup, ubah `ARCHITECTURE.md` §4 lewat PR, minta persetujuan semua anggota.
- Konflik pada sebuah file diselesaikan oleh pemilik file bersama anggota terkait.

**Log keputusan** (tambahkan baris saat ada keputusan tim)

| Tanggal | Keputusan | Diputuskan oleh |
|---|---|---|
| | | |
