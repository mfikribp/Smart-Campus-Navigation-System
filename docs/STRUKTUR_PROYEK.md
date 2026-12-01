# STRUKTUR PROYEK — Smart Campus Navigation System

|  |  |
|---|---|
| Versi | 2.0 (implementasi final — UAS PBO) |
| Build | Maven (Java 17) |
| Status | **SELESAI** — 31 automated tests lulus |

---

## Pohon Direktori Lengkap

```
smart-campus-navigation/
│
├── pom.xml                          Maven build descriptor (Java 17, JUnit 5)
├── README.md                        Cara build, run, dan struktur project
│
├── data/                            File CSV data kampus (UTF-8)
│   ├── locations.csv                75 lokasi: 13 gedung + 62 ruangan (kelas & lab)
│   ├── paths.csv                    140 jalur: 78 antar-gedung + 62 room-ke-gedung
│   └── pins.csv                     Koordinat pin pada campus-map.jpg (x,y per ID gedung)
│
├── diagrams/                        Diagram UML dalam format PlantUML (.plantext)
│   ├── 01-use-case-diagram.plantext            Use Case Diagram (UC1–UC7, 2 aktor)
│   ├── 02-conceptual-class-diagram.plantext    Conceptual Class Diagram (OOA)
│   ├── 03-design-class-diagram.plantext        Design Class Diagram lengkap (OOD)
│   ├── 04-sequence-cari-rute.plantext          Sequence: Pencarian Rute (Dijkstra)
│   ├── 05-sequence-filter-cari-lokasi.plantext Sequence: Filter & Highlight Lokasi
│   ├── 06-sequence-load-data-csv.plantext      Sequence: Load CSV saat startup
│   ├── 07-activity-cari-rute.plantext          Activity: Alur Pencarian Rute
│   ├── 08-activity-jelajah-lokasi.plantext     Activity: Eksplorasi & Filter Lokasi
│   └── 09-ooa-ood-analisis.plantext            Dokumentasi prosa OOA/OOD
│
├── docs/                            Dokumentasi project
│   ├── PRD.md                       Product Requirements Document (kebutuhan fungsional & non-fungsional)
│   ├── ARCHITECTURE.md              Arsitektur teknis, kontrak kelas, pemetaan OOP
│   ├── STRUKTUR_PROYEK.md           Panduan direktori dan deskripsi file (file ini)
│   └── TASKS.md                     Pembagian kerja, status task, skenario uji
│
└── src/
    ├── main/
    │   ├── java/
    │   │   │
    │   │   ├── app/
    │   │   │   └── Main.java                   Entry point. Merakit semua objek dan meluncurkan UI
    │   │   │
    │   │   ├── model/                          Kelas domain — tidak bergantung ke package lain
    │   │   │   ├── Location.java               Abstract base. Field: id (final), name, description
    │   │   │   │                               Method abstract: getLocationInfo()
    │   │   │   │                               Method konkret: getRouteAnchorId() → default = id
    │   │   │   ├── Building.java               extends Location. Tambahan: floors (>= 1)
    │   │   │   ├── Room.java                   extends Location. Field: buildingId, RoomType (enum)
    │   │   │   │                               Overrides getRouteAnchorId() → buildingId
    │   │   │   ├── Classroom.java              extends Room. RoomType.CLASSROOM di-set otomatis
    │   │   │   ├── Laboratory.java             extends Room. RoomType.LABORATORY di-set otomatis
    │   │   │   ├── Path.java                   Jalur antara dua ID lokasi (fromId, toId, distance > 0)
    │   │   │   └── Route.java                  Hasil rute: immutable List<Location> + totalDistance
    │   │   │
    │   │   ├── manager/
    │   │   │   └── LocationManager.java        CRUD lokasi. Penyimpanan: LinkedHashMap (urutan insert)
    │   │   │                                   addLocation: throws IAE jika ID duplikat
    │   │   │                                   updateLocation: throws NoSuchElementException jika tidak ada
    │   │   │                                   getAllLocations(): unmodifiable List
    │   │   │
    │   │   ├── navigation/
    │   │   │   ├── NavigationGraph.java        Graf adjacency: Map<String, Map<String, Double>>
    │   │   │   │                               addPath() menyimpan dua arah otomatis
    │   │   │   ├── RoadNetwork.java            Abstraksi jaringan jalan (interface/enum)
    │   │   │   ├── RouteFinder.java            Dijkstra dengan PriorityQueue; O((V+E) log V)
    │   │   │   │                               findShortestRoute() → Optional<Route>
    │   │   │   │                               Memanggil getRouteAnchorId() secara polimorfik
    │   │   │   └── TravelMode.java             Enum mode perjalanan (WALK, dsb.)
    │   │   │
    │   │   ├── storage/
    │   │   │   └── DataStorage.java            Membaca locations.csv dan paths.csv
    │   │   │                                   Membuat Classroom/Laboratory berdasarkan kolom roomType
    │   │   │                                   Fallback ke seedLocations() + seedPaths() jika CSV tidak ada
    │   │   │                                   getWarnings(): baris CSV yang dilewati
    │   │   │
    │   │   └── ui/
    │   │       ├── MainFrame.java              JFrame utama (1280x800, light theme)
    │   │       ├── NavigationPanel.java        Panel UI utama: sidebar 280px + area konten kanan
    │   │       │                               Sidebar: judul, search, filter tab, daftar lokasi, detail
    │   │       │                               Konten: form cari rute, MapPanel, kartu hasil rute
    │   │       ├── MapPanel.java               Peta raster campus-map.jpg dengan fitur:
    │   │       │                               - Zoom (+/–) dan pan (drag)
    │   │       │                               - Pin lokasi berwarna (merah/hijau/abu)
    │   │       │                               - Animasi rute overlay (garis putus-putus, javax.swing.Timer)
    │   │       │                               - resolvePinKey() & resolveBuildingId() → polimorfik via getRouteAnchorId()
    │   │       └── SchematicMapPanel.java      Peta skematik vektor sederhana (opsional/alternatif)
    │   │
    │   └── resources/
    │       └── images/
    │           └── campus-map.jpg              Peta kampus FT Unsil (raster, digunakan MapPanel)
    │
    └── test/
        └── java/
            ├── integration/
            │   └── AppIntegrationTest.java     Uji end-to-end: seed → wiring → Dijkstra → hasil rute
            │                                   Memvalidasi instanceof Classroom/Laboratory
            │                                   Memvalidasi getRouteAnchorId() pada Room
            │                                   4 test methods
            │
            ├── manager/
            │   └── LocationManagerTest.java    Unit test CRUD LocationManager
            │                                   11 test methods (s01–s05, edge cases)
            │
            ├── navigation/
            │   ├── NavigationGraphTest.java    Unit test addPath, removeNode, getNeighbors
            │   │                               8 test methods
            │   └── RouteFinderTest.java        Unit test Dijkstra: rute tersedia, tidak terhubung,
            │                                   sama-dengan-tujuan, jalur tidak langsung
            │                                   6 test methods
            │
            └── ui/
                ├── MapPanelTest.java           Smoke test: MapPanel dapat dibuat tanpa crash
                │                               1 test method
                └── NavigationPanelTest.java    Smoke test: NavigationPanel dapat dibuat tanpa crash
                                                1 test method
```

---

## Ringkasan Jumlah

| Kategori | Jumlah |
|---|---|
| Kelas Java (main) | 15 file |
| Kelas Java (test) | 6 file |
| Automated tests | 31 |
| Lokasi data (CSV) | 75 (13 gedung + 62 ruangan) |
| Jalur data (CSV) | 140 |
| Diagram UML (.plantext) | 9 |
| Dokumen (.md) | 4 |

---

## Hierarki Kelas Model

```
Location (abstract)
  │  - id: String (final)
  │  - name: String
  │  - description: String
  │  + getRouteAnchorId(): String  → return id  (default)
  │  + getLocationInfo(): String   → abstract
  │
  ├── Building
  │     - floors: int (>= 1)
  │     + getLocationInfo(): String
  │
  └── Room
        - buildingId: String (final)
        - roomType: RoomType
        + getRouteAnchorId(): String  → return buildingId  (override)
        + getLocationInfo(): String
        │
        ├── Classroom
        │     (roomType = CLASSROOM otomatis)
        │     + getLocationInfo(): String
        │
        └── Laboratory
              (roomType = LABORATORY otomatis)
              + getLocationInfo(): String
```

---

## Dependensi Maven (pom.xml)

| Dependency | Versi | Scope |
|---|---|---|
| JUnit Jupiter API | 5.x | test |
| JUnit Jupiter Engine | 5.x | test |
| Maven Surefire Plugin | 3.x | build |
| Maven Exec Plugin | 3.x | build |

Tidak ada dependency runtime eksternal selain JDK standard library dan Java Swing.

---

## Cara Build dan Menjalankan

```bash
# Compile
mvn compile

# Jalankan semua test
mvn test

# Jalankan aplikasi
mvn exec:java -Dexec.mainClass=app.Main

# Package JAR
mvn package
```

Build berhasil bila semua 31 test lulus (`BUILD SUCCESS`).
