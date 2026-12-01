# TASKS — Smart Campus Navigation System

Daftar kerja operasional. Acuan: `PRD.md` (apa), `ARCHITECTURE.md` (bagaimana).

> **Snapshot progres — 2026-12-01.**
> `mvn clean test` berhasil: **31 test, 0 failure, 0 error.**
> Semua modul (model, manager, navigation, storage, ui) telah diimplementasikan dan diintegrasikan.
> Data CSV: 75 lokasi (13 gedung + 62 ruangan) + 140 jalur.
> Diagram UML: 9 file `.plantext` di folder `diagrams/`.
> Dokumentasi `docs/`: diperbarui sesuai implementasi final.

**Singkatan: A1** = Anggota 1 (Data Lokasi), **A2** = Anggota 2 (Jalur dan Rute), **A3** = Anggota 3 (Ketua/Koordinator, UI, Storage, Integrasi), **ALL** = ketiganya.

---

## Ringkasan Tahap

| Tahap | Isi | Status |
|---|---|---|
| 0 | Persiapan, keputusan kontrak, pembagian kerja | SELESAI |
| 1 | Pengerjaan modul (model, manager, navigation, storage, ui) | SELESAI |
| 2 | Integrasi lintas modul, perbaikan bug, penambahan Classroom/Laboratory | SELESAI |
| 3 | Uji penerimaan, dokumentasi, finalisasi | Dalam proses |

---

## Tahap 0 — Persiapan

- [x] **T-001** (A3) Inisialisasi repo Maven dengan struktur package sesuai `ARCHITECTURE.md`.
- [x] **T-002** (ALL) Sepakati kontrak kelas (ID String, jarak double meter, jalur dua arah, `Optional<Route>`).
- [x] **T-003** (A3) Buat stub kelas dengan signature final dan body `throw new UnsupportedOperationException()`.
- [x] **T-004** (A3) Siapkan `data/locations.csv`, `data/paths.csv`, dan `data/pins.csv`.

---

## Tahap 1 — Implementasi Modul

### A1 — Model & Manager

- [x] **T-101** `Location.java` — abstract class, field `id` (final), `name`, `description`, validasi constructor, `getRouteAnchorId()` default.
- [x] **T-102** `Building.java` — extends Location, field `floors`, validasi >= 1.
- [x] **T-103** `Room.java` — extends Location, field `buildingId` + `RoomType` enum, override `getRouteAnchorId()` → `buildingId`.
- [x] **T-104** `Classroom.java` — extends Room, `RoomType.CLASSROOM` otomatis.
- [x] **T-105** `Laboratory.java` — extends Room, `RoomType.LABORATORY` otomatis.
- [x] **T-106** `LocationManager.java` — `LinkedHashMap`, CRUD, validasi duplikat, `getAllLocations()` unmodifiable.
- [x] **T-107** Unit test `LocationManagerTest` — 11 test, semua lulus.

### A2 — Jalur & Rute

- [x] **T-201** `Path.java` — fromId, toId, distance > 0, validasi IAE.
- [x] **T-202** `Route.java` — immutable list Location + totalDistance.
- [x] **T-203** `NavigationGraph.java` — adjacency map, `addPath()` dua arah, `removeNode()`.
- [x] **T-204** `RouteFinder.java` — Dijkstra PriorityQueue, `findShortestRoute()` → `Optional<Route>`, panggil `getRouteAnchorId()` polimorfik.
- [x] **T-205** `RoadNetwork.java`, `TravelMode.java` — abstraksi pendukung.
- [x] **T-206** Unit test `NavigationGraphTest` — 8 test, semua lulus.
- [x] **T-207** Unit test `RouteFinderTest` — 6 test, semua lulus.

### A3 — UI, Storage, Integrasi

- [x] **T-301** `DataStorage.java` — baca CSV, buat Classroom/Laboratory berdasarkan kolom roomType, seed fallback, `getWarnings()`.
- [x] **T-302** `MainFrame.java` — JFrame 1280×800, light theme, inisialisasi NavigationPanel.
- [x] **T-303** `NavigationPanel.java` — sidebar 280px, search bar, filter tab (FlowLayout), daftar lokasi, detail lokasi, form cari rute, kartu hasil rute.
- [x] **T-304** `MapPanel.java` — raster `campus-map.jpg`, zoom/pan, pin lokasi, animasi rute overlay (javax.swing.Timer), `resolvePinKey()` polimorfik via `getRouteAnchorId()`.
- [x] **T-305** `SchematicMapPanel.java` — peta vektor sederhana (opsional/alternatif).
- [x] **T-306** `Main.java` — composition root: inisialisasi semua objek, load data, launch UI di EDT.
- [x] **T-307** Integration test `AppIntegrationTest` — 4 test (seed count, rute benar, instanceof Classroom/Laboratory, getRouteAnchorId).
- [x] **T-308** Smoke test `MapPanelTest` + `NavigationPanelTest` — 2 test.
- [x] **T-309** Data CSV lengkap: 75 lokasi (13 gedung + 62 ruangan FT Unsil) + 140 jalur.
- [x] **T-310** Diagram UML: 9 file `.plantext` di `diagrams/`.

---

## Tahap 2 — Integrasi & Perbaikan

- [x] **T-401** Perbaiki `negative dash phase` di `MapPanel` — jaga `dashPhase` dalam `[0, 24f]`.
- [x] **T-402** Perbaiki ambiguitas `Timer` di `SchematicMapPanel` — ganti wildcard import dengan `import javax.swing.Timer`.
- [x] **T-403** Perbaiki `Cursor.OPEN_HAND_CURSOR` → `Cursor.MOVE_CURSOR`.
- [x] **T-404** Tambah `Classroom.java` dan `Laboratory.java`; perbarui `DataStorage` agar membuat objek tipe yang tepat berdasarkan kolom roomType.
- [x] **T-405** Verifikasi `mvn exec:java` berjalan tanpa error dan UI tampil.
- [x] **T-406** Tambah data 62 ruangan (kelas + lab FT Unsil) ke CSV.
- [x] **T-407** Hapus dark mode — UI light only.
- [x] **T-408** Perbaiki tampilan sidebar agar tidak kepotong (FlowLayout wrap untuk tab filter).
- [x] **T-409** Perbarui semua file `docs/` agar sesuai implementasi final.

---

## Tahap 3 — Pengujian dan Finalisasi

- [ ] **T-501** (ALL; A3 mengoordinasikan) Jalankan seluruh skenario uji di bawah, isi kolom hasil aktual dan status, ambil screenshot.
- [ ] **T-502** (pemilik file) Perbaiki bug jika ada, uji ulang.
- [ ] **T-503** (ALL) Petakan checklist PBO ke lokasi kode (class + method) — lihat `ARCHITECTURE.md` §11.
- [ ] **T-504** (ALL) Susun laporan PDF BAB I–VI.
- [ ] **T-505** (ALL) Susun slide presentasi.
- [ ] **T-506** (ALL) Rekam video demonstrasi.
- [ ] **T-507** (A3) Finalisasi `README.md`, pastikan semua PR merge, branch bersih.
- [ ] **T-508** (ALL) Audit kepemilikan file: `git log --stat` per file.

---

## Tabel Skenario Uji

Isi kolom hasil aktual, status, dan bukti selama T-501.

| No | Skenario | Hasil yang Diharapkan | Test / Langkah | Hasil Aktual | Status | Bukti |
|---|---|---|---|---|---|---|
| 1 | Menambah lokasi valid | Lokasi tersimpan, muncul di getAllLocations() | `s01_addValidLocation` (LocationManagerTest) | Lulus | LULUS | Auto |
| 2 | Menambah lokasi dengan ID duplikat | Ditolak dengan IAE, pesan menyebut ID | `s02_addDuplicateIdRejected` | Lulus | LULUS | Auto |
| 3 | Mengubah data lokasi | Data berubah, ID sama | `s03_updateLocation` | Lulus | LULUS | Auto |
| 4 | Menghapus lokasi | Lokasi terhapus dari getAllLocations() | `s04_removeLocation` | Lulus | LULUS | Auto |
| 5 | Mencari lokasi berdasarkan ID | Lokasi benar ditemukan | `s05_findById` | Lulus | LULUS | Auto |
| 6 | Menambah jalur dengan jarak valid | Jalur tersimpan di graph (dua arah) | `s06_addValidPath` (NavigationGraphTest) | Lulus | LULUS | Auto |
| 7 | Menambah jalur dengan jarak negatif | Ditolak dengan IAE | `s07_negativeDistanceRejected` | Lulus | LULUS | Auto |
| 8 | Mencari rute saat jalur tersedia | Rute ditemukan, total jarak benar | `s08_routeFoundWhenPathExists` (RouteFinderTest) | Lulus | LULUS | Auto |
| 9 | Mencari rute ke tujuan tidak terhubung | Optional.empty(), ditangani | `s09_unreachableDestinationIsEmpty` | Lulus | LULUS | Auto |
| 10 | Memilih awal dan tujuan dari UI | Rute dan jarak tampil di kartu hasil | Manual: G01 → R03 → 210 m | | | Screenshot |
| 11 | Input awal/tujuan kosong | Pesan validasi tampil, tidak crash | Manual: klik "Cari Rute" tanpa pilih | | | Screenshot |
| 12 | Memuat data awal aplikasi | 75 lokasi tampil di sidebar | AppIntegrationTest + Manual | Lulus (seed 11) | LULUS | Auto+Manual |
| 13 | Awal sama dengan tujuan | "Anda sudah berada di lokasi tujuan (0 m)." | `x11_startEqualsDestination` | Lulus | LULUS | Auto |
| 14 | Rute melewati jalur tidak langsung | G04 → R01 = 220 m via G03 (bukan 250 m langsung) | `x10_routePrefersIndirectShorterPath` | Lulus | LULUS | Auto |
| 15 | Lokasi terisolasi | G01 → G05: Optional.empty() | `s09` (RouteFinderTest) | Lulus | LULUS | Auto |
| 16 | File CSV tidak ada | Seed dipakai, status bar memberi info | Manual: ganti nama folder data/ | | | Screenshot |
| 17 | Baris CSV rusak | Baris dilewati, aplikasi tetap jalan | Manual: edit CSV | | | Screenshot |
| 18 | Room instanceof Classroom | Objek ruang kelas adalah Classroom | AppIntegrationTest | Lulus | LULUS | Auto |
| 19 | Room instanceof Laboratory | Objek lab adalah Laboratory | AppIntegrationTest | Lulus | LULUS | Auto |
| 20 | getRouteAnchorId() Room mengembalikan buildingId | Polimorfisme berjalan benar | AppIntegrationTest | Lulus | LULUS | Auto |
| 21 | Filter Kelas di sidebar | Hanya ruang kelas tampil | Manual: klik tab "Kelas" | | | Screenshot |
| 22 | Filter Lab di sidebar | Hanya lab tampil | Manual: klik tab "Lab" | | | Screenshot |
| 23 | Pencarian nama | Hanya lokasi dengan nama sesuai tampil | Manual: ketik di search bar | | | Screenshot |
| 24 | Zoom peta | Peta membesar/mengecil | Manual: klik tombol +/– | | | Screenshot |

**Jumlah skenario:** 24 (lebih dari minimum 10 yang disyaratkan)
**Automated:** 20 skenario (31 test methods)
**Manual:** 4 skenario (10–11, 16, 21–24)

---

## Pemetaan Ke Laporan (BAB I–VI)

| BAB | Judul | Sumber Utama |
|---|---|---|
| BAB I | Pendahuluan | `PRD.md` §1, §3, §4 |
| BAB II | Object-Oriented Analysis (OOA) | `diagrams/01` (Use Case), `diagrams/02` (Conceptual Class), `PRD.md` §5–§6, `diagrams/09` |
| BAB III | Object-Oriented Design (OOD) | `diagrams/03` (Design Class), `diagrams/04–06` (Sequence), `diagrams/07–08` (Activity), `ARCHITECTURE.md` §4, §9 |
| BAB IV | Object-Oriented Programming (OOP) | `ARCHITECTURE.md` §11, source code |
| BAB V | Pengujian dan Pembahasan | Tabel skenario uji di atas (24 skenario) |
| BAB VI | Kesimpulan dan Saran | Ringkasan implementasi, saran pengembangan |

---

## Definisi Selesai

**Per modul:** file di lokasi yang benar, tidak ada error compile, method publik sesuai kontrak, validasi dasar ada, test pemilik lulus.

**Project selesai bila:**
- Aplikasi berjalan (`mvn exec:java`)
- Pengguna bisa memilih awal dan tujuan → rute tampil
- Minimal 10 skenario uji dijalankan dan dicatat (tercapai: 24)
- Semua 31 automated test lulus
- Laporan, slide, dan video sudah ada

---

## Log Keputusan

| Tanggal | Keputusan | Diputuskan oleh |
|---|---|---|
| 2026-11-xx | Hierarki Room diperluas: `Classroom` dan `Laboratory` masing-masing extends `Room` | ALL |
| 2026-11-xx | UI menggunakan peta raster `campus-map.jpg` (bukan peta skematik vektor saja) | A3 |
| 2026-11-xx | Hapus dark mode — light theme saja | A3 |
| 2026-11-xx | Data CSV diperluas ke 75 lokasi FT Unsil (kelas + lab dari 3 gedung) | A3 |
| 2026-11-xx | `getRouteAnchorId()` di Room mengembalikan `buildingId` untuk routing polimorfik | A1/A3 |
