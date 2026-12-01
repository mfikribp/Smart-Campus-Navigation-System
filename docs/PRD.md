# PRD — Smart Campus Navigation System

|  |  |
|---|---|
| Versi | 2.0 (implementasi final — UAS PBO) |
| Platform | Java desktop (Java Swing, Maven, Java 17) |
| Dokumen terkait | `ARCHITECTURE.md` (desain teknis), `TASKS.md` (pembagian kerja & skenario uji) |
| Status | **SELESAI DIIMPLEMENTASIKAN** — 31 automated tests lulus |

---

## 1. Ringkasan

**Smart Campus Navigation System** adalah aplikasi desktop berbasis Java Swing yang membantu pengguna menemukan lokasi di lingkungan Kampus 2 Universitas Siliwangi (Fakultas Teknik) dan mendapatkan **rute terpendek** antara dua lokasi menggunakan algoritma Dijkstra. Aplikasi mengelola 13 gedung dan 62 ruangan (kelas + lab) FT Unsil, bekerja sepenuhnya offline dengan data dari file CSV lokal, dan menampilkan rute pada peta kampus raster dengan animasi overlay. Project ini merupakan tugas UAS mata kuliah Pemrograman Berorientasi Objek (PBO).

---

## 2. Tujuan dan Ukuran Keberhasilan

| # | Tujuan | Ukuran Keberhasilan |
|---|---|---|
| G1 | Pengguna bisa melihat dan memilih lokasi kampus (gedung, kelas, lab) | 75 lokasi tampil di daftar sidebar dan opsi dropdown, dapat difilter per kategori |
| G2 | Pengguna mendapat rute terpendek yang benar | Hasil Dijkstra sama dengan perhitungan manual untuk semua kasus di §10 |
| G3 | Kesalahan input tidak membuat aplikasi crash | Setiap kasus di §8 menampilkan pesan yang bisa dipahami, tanpa stack trace ke pengguna |
| G4 | Konsep PBO terlihat jelas di kode | Semua butir checklist PBO di §11 punya lokasi kode yang bisa ditunjuk |
| G5 | Memenuhi syarat penilaian UAS | Min 10 skenario uji (tercapai: 17 skenario, 31 automated tests) |
| G6 | Hierarki kelas merepresentasikan jenis ruangan | `Classroom` dan `Laboratory` mewarisi `Room`, rute ruangan otomatis memakai anchor gedung induk |
| G7 | Rute room-ke-room melewati gedung induknya | Dijkstra pada `getRouteAnchorId()` memastikan jalur melewati gedung sebelum masuk ruangan |
| G8 | Peta kampus ditampilkan dengan animasi rute | `MapPanel` menampilkan `campus-map.jpg` dengan overlay rute animasi dan pin lokasi |

---

## 3. Pengguna

| Persona | Kebutuhan |
|---|---|
| **Mahasiswa baru** | Mencari gedung atau ruang kelas/lab yang belum dikenal dan tahu harus lewat mana |
| **Tamu kampus** | Menemukan lokasi tertentu dari titik awal yang dikenal (gedung atau ruang) |
| **Admin data kampus** *(sekunder)* | Menambah, mengubah, menghapus lokasi lewat `LocationManager`. Pada versi ini tidak ada layar admin khusus. |

---

## 4. Ruang Lingkup

### 4.1 Termasuk (In scope)

- Daftar 75 lokasi kampus FT Unsil: 13 gedung (G01–G13) + 62 ruangan (kelas & lab).
- Hierarki `Location` → `Building` / `Room` → `Classroom` / `Laboratory`.
- 140 jalur (78 antar-gedung + 62 ruangan ke gedung induk).
- Filter kategori lokasi: Semua / Gedung / Kelas / Lab.
- Pencarian nama lokasi di sidebar.
- Pilih lokasi awal dan tujuan → cari rute terpendek (Dijkstra).
- Tampilan urutan lokasi yang dilewati dan total jarak.
- Peta kampus raster (`campus-map.jpg`) dengan pin lokasi dan animasi rute overlay.
- Zoom dan pan pada peta.
- Penanganan input kosong, lokasi tidak dikenal, dan lokasi tidak terhubung.
- Data dari file CSV lokal dengan seed data sebagai cadangan.

### 4.2 Tidak termasuk (Out of scope)

GPS, peta real-time, login/akun, API eksternal, database online, jalur satu arah, bobot selain jarak (waktu tempuh, kemacetan, aksesibilitas), dark mode.

---

## 5. Kebutuhan Fungsional

Prioritas MoSCoW.

| ID | Kebutuhan | Prioritas | Status |
|---|---|---|---|
| FR-01 | Menampilkan daftar semua lokasi kampus beserta tipenya | Must | DONE |
| FR-02 | Mengelola lokasi: tambah, ubah, hapus, cari berdasarkan ID, ambil semua | Must | DONE |
| FR-03 | Menyimpan jalur antarlokasi beserta jarak | Must | DONE |
| FR-04 | Memilih lokasi awal dan tujuan | Must | DONE |
| FR-05 | Mencari rute terpendek dari awal ke tujuan (Dijkstra) | Must | DONE |
| FR-06 | Menampilkan urutan lokasi yang dilewati dan total jarak | Must | DONE |
| FR-07 | Menangani input kosong, lokasi tidak dikenal, lokasi tidak terhubung | Must | DONE |
| FR-08 | Memuat data awal dari CSV saat aplikasi dibuka | Must | DONE |
| FR-09 | Filter lokasi berdasarkan kategori (Semua / Gedung / Kelas / Lab) | Should | DONE |
| FR-10 | Pencarian nama lokasi di sidebar | Should | DONE |
| FR-11 | Visualisasi rute pada peta kampus raster dengan animasi | Should | DONE |
| FR-12 | Zoom dan pan pada peta | Could | DONE |
| FR-13 | Hierarki kelas Classroom dan Laboratory mewarisi Room | Must (OOP) | DONE |

### 5.1 Kriteria Penerimaan

**FR-01 Daftar lokasi**
- Saat aplikasi dibuka, sidebar memuat semua 75 lokasi dari CSV.
- Memilih item menampilkan detail (ID, nama, tipe, gedung induk) di panel bawah sidebar.

**FR-02 Kelola lokasi**
- Menambah lokasi dengan ID baru: tersimpan dan muncul di `getAllLocations()`.
- Menambah lokasi dengan ID duplikat: ditolak dengan `IllegalArgumentException`.
- Nama kosong atau hanya spasi: ditolak.
- Mengubah lokasi yang ada: data berubah.
- Menghapus lokasi yang ada: hilang dari `getAllLocations()` dan `findById()`.

**FR-05 Dijkstra**
- Rute yang dikembalikan adalah rute terpendek (berdasarkan total jarak).
- Room menggunakan `getRouteAnchorId()` → `buildingId` sebagai anchor Dijkstra.

**FR-11 Peta dengan animasi rute**
- Rute digambar sebagai garis putus-putus animasi di atas `campus-map.jpg`.
- Pin berwarna menandai lokasi awal (merah) dan tujuan (hijau).

---

## 6. Kebutuhan Non-Fungsional

| ID | Kebutuhan | Target |
|---|---|---|
| NFR-01 | Waktu pencarian rute | < 100 ms untuk graph dengan 75 node |
| NFR-02 | Kestabilan UI | Tidak ada crash pada input valid maupun tidak valid |
| NFR-03 | Portabilitas | Berjalan di Windows/macOS/Linux dengan JDK 17+ |
| NFR-04 | Keterbacaan kode | Semua konsep OOP terdokumentasi dan dapat ditelusuri di `ARCHITECTURE.md` §11 |
| NFR-05 | Waktu load data | CSV 75 lokasi + 140 jalur terbaca < 1 detik |

---

## 7. Arsitektur Tingkat Tinggi

```
app.Main  →  storage.DataStorage  →  CSV (75 lokasi, 140 jalur)
         →  manager.LocationManager
         →  navigation.NavigationGraph + RouteFinder (Dijkstra)
         →  ui.MainFrame → NavigationPanel + MapPanel
```

Hierarki model:
```
Location (abstract)
  ├── Building  (floors)
  └── Room  (buildingId, RoomType)  →  getRouteAnchorId() = buildingId
        ├── Classroom  (RoomType.CLASSROOM)
        └── Laboratory (RoomType.LABORATORY)
```

---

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

---

## 9. Data Referensi

### 9.1 Data CSV (data/locations.csv — 75 lokasi)

| Kelompok | ID | Jumlah | Contoh |
|---|---|---|---|
| Gedung FT Unsil | G01–G13 | 13 | G07 = GD Labtek 1 (IF & SI), G08 = GD FT 1 (Kelas IF/SI) |
| Lab IF & SI | L1-01 – L1-06 | 6 | Lab Pemrograman, Lab Sistem Informasi, Lab Dasar 1–3, Lab Komputer |
| Lab Sipil | LS-01 – LS-05 | 5 | Lab Struktur, Lab Bahan, Lab Mekanika Tanah, Lab Hidrolika, Lab Jalan |
| Lab Elektro | LE-01 – LE-05 | 5 | Lab Dasar TE, Lab Tenaga, Lab Elektronika, Lab Telkom, Ruang Riset |
| Kelas FT 1 | FT1-1A – FT1-2N | 17 | Gedung FT 1 (Informatika & Sisfor) |
| Kelas FT 2 | FT2-1A – FT2-2N | 16 | Gedung FT 2 (Sipil) |
| Kelas FT 3 | FT3-1A – FT3-2J | 13 | Gedung FT 3 (Elektro) |

### 9.2 Data Jalur (data/paths.csv — 140 jalur)

- 78 jalur antar-gedung (G01–G13, dua arah)
- 62 jalur ruangan ke gedung induknya (masing-masing `Room.buildingId`)

### 9.3 Seed Data (DataStorage.seedLocations() — cadangan saat CSV tidak ada)

Data seed minimal yang dipakai unit test (`AppIntegrationTest`):

| ID | Tipe | Nama |
|---|---|---|
| G01 | Gedung | Gedung Rektorat |
| G02 | Gedung | Gedung Fakultas Teknik |
| G03 | Gedung | Perpustakaan Pusat |
| G04 | Gedung | Kantin Pusat |
| G05 | Gedung | Gedung Olahraga (sengaja tidak terhubung) |
| R01 | Classroom | Ruang Kelas A101 (G02) |
| R02 | Classroom | Ruang Kelas A102 (G02) |
| R03 | Laboratory | Lab Komputer (G02) |
| R04 | Laboratory | Lab Jaringan (G02) |
| R05 | Laboratory | Lab Multimedia (G03) |
| R06 | Classroom | Ruang Kelas C101 (G01) |

> Seed menghasilkan 11 lokasi dan 12 jalur. Ini yang divalidasi `AppIntegrationTest`.
> Data produksi yang sesungguhnya berasal dari `data/locations.csv` (75 lokasi, 140 jalur).

---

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

Kasus G04 → R01 menguji bahwa Dijkstra tidak sekadar memilih jalur langsung (G04–G02 = 250 m lebih panjang dari G04–G03–G02 = 190 m).

---

## 11. Pemetaan Konsep PBO ke Kode

| Konsep OOP | Implementasi |
|---|---|
| **Class dan Object** | 7 kelas model + 3 kelas navigasi + 3 kelas UI + 1 storage + 1 manager + 1 app |
| **Constructor** | Validasi argumen di constructor `Location`, `Building`, `Room`, `Classroom`, `Laboratory`, `Path`, `Route` |
| **Encapsulation** | Semua field `private`, akses via getter/setter; `id` tanpa setter |
| **Inheritance** | `Building extends Location`, `Room extends Location`, `Classroom extends Room`, `Laboratory extends Room` |
| **Polymorphism** | `getLocationInfo()` dan `getRouteAnchorId()` di-override per subclass; `MapPanel` memanggil via tipe `Location` |
| **Abstraction** | `Location` abstract dengan `getLocationInfo()` abstract |
| **Association** | `Room` → `Building` via `buildingId`; `RouteFinder` → `NavigationGraph` + `LocationManager` |
| **Aggregation** | `LocationManager` memuat `Location`; `NavigationGraph` memuat `Path` |
| **Composition** | `Route` memiliki salinan list lokasinya (immutable, hidup dan mati bersama `Route`) |
| **Exception Handling** | `IllegalArgumentException`, `NoSuchElementException`, `IOException`, `Optional<Route>` |
| **Collection** | `LinkedHashMap`, `HashMap`, `ArrayList`, `PriorityQueue` |

---

## 12. Deliverables

| # | Deliverable | Status |
|---|---|---|
| 1 | Source code di repository dengan struktur Maven | DONE |
| 2 | `data/locations.csv` (75 lokasi) dan `data/paths.csv` (140 jalur) | DONE |
| 3 | `diagrams/` — 9 file `.plantext` PlantUML (Use Case, Class, Sequence, Activity) | DONE |
| 4 | `docs/` — PRD, ARCHITECTURE, STRUKTUR_PROYEK, TASKS | DONE |
| 5 | 31 automated tests (JUnit 5) — semua lulus | DONE |
| 6 | Laporan Project (PDF) BAB I–VI | Dalam proses |
| 7 | Slide presentasi | Dalam proses |
| 8 | Video demonstrasi | Dalam proses |
