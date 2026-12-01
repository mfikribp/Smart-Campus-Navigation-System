# ARCHITECTURE — Smart Campus Navigation System

|  |  |
|---|---|
| Versi | 2.0 (implementasi final — UAS PBO) |
| Dokumen terkait | `PRD.md` (apa yang dibangun), `TASKS.md` (pembagian kerja) |
| Status | **SELESAI DIIMPLEMENTASIKAN** — 31 automated tests lulus |

---

## 1. Gambaran Umum

Aplikasi berlapis (layered architecture). Semua dependency mengalir satu arah dari atas ke bawah. `app.Main` adalah satu-satunya titik yang merakit semua objek.

```
              ┌──────────────┐
              │   app.Main   │  composition root: membuat dan menghubungkan objek
              └──────┬───────┘
        ┌────────────┼──────────────┐
        ▼            ▼              ▼
   ┌────────┐   ┌──────────┐   ┌─────────┐
   │   ui   │   │ storage  │   │  (wire) │
   └────┬───┘   └────┬─────┘   └─────────┘
        │             │
        ▼             │
 ┌────────────┐       │
 │ navigation │       │
 └──────┬─────┘       │
        ▼             ▼
 ┌──────────────────────────┐
 │         manager          │
 └──────────────────────────┘
        ▼
 ┌──────────────────────────┐
 │          model           │  tidak bergantung ke package lain
 └──────────────────────────┘
```

**Aturan dependency:**

| Package | Boleh meng-import |
|---|---|
| `model` | tidak ada (hanya JDK) |
| `manager` | `model` |
| `navigation` | `model`, `manager` |
| `storage` | `model` |
| `ui` | `model`, `manager`, `navigation` (hanya `RouteFinder` dan `Route`) |
| `app` | semua |

---

## 2. Keputusan Arsitektur

| # | Topik | Keputusan | Alasan |
|---|---|---|---|
| D1 | Package root | Tanpa prefix: `app`, `model`, `manager`, `navigation`, `storage`, `ui` | Sesuai struktur di TASK.md |
| D2 | Java dan build | Java 17, Maven, JUnit 5 | Java 17 LTS, dukungan `record` dan `switch` ekspresi |
| D3 | Tipe ID | `String` (`G01`, `R01`, `FT1-1A`, `L1-01`, dll.) | Fleksibel untuk berbagai format ID |
| D4 | Satuan jarak | meter, `double`, nilai >= 0 | Sederhana dan cukup presisi |
| D5 | Arah jalur | Dua arah. `NavigationGraph.addPath` menyimpan arah balik otomatis | Jalur kampus pada umumnya dua arah |
| D6 | Rute tidak ada | `Optional<Route>` kosong | Hindari null; pemangil wajib cek |
| D7 | Pemilik data lokasi | `LocationManager` satu-satunya sumber kebenaran. Graph hanya menyimpan ID | Hindari referensi usang setelah lokasi diubah |
| D8 | Validasi lokasi pada Dijkstra | RouteFinder memanggil `LocationManager.findById()` sebelum Dijkstra | Gagal cepat dengan pesan jelas |
| D9 | Hierarki Room | `Classroom` dan `Laboratory` masing-masing extends `Room` | Memenuh konsep Inheritance OOP |
| D10 | Anchor peta untuk Room | `Room.getRouteAnchorId()` mengembalikan `buildingId` | Room tidak punya pin sendiri di peta; routing melewati gedung induk |
| D11 | Peta kampus | Raster image `campus-map.jpg` dengan overlay Swing | Lebih realistis dibanding peta skematik vektor |
| D12 | Theme UI | Light only, sage green `#2D5A27` sebagai warna primer | Konsisten, tidak ada dark mode |
| D13 | Data CSV | UTF-8, separator koma, seed fallback jika file tidak ada | Portabel dan mudah diedit |

---

## 3. Struktur Project (Direktori Lengkap)

```
smart-campus-navigation/
├── pom.xml
├── README.md
├── data/
│   ├── locations.csv        (75 lokasi: 13 gedung + 62 ruangan)
│   ├── paths.csv            (140 jalur: 78 antar-gedung + 62 room-ke-gedung)
│   └── pins.csv             (koordinat pin pada campus-map.jpg)
├── diagrams/
│   ├── 01-use-case-diagram.plantext
│   ├── 02-conceptual-class-diagram.plantext
│   ├── 03-design-class-diagram.plantext
│   ├── 04-sequence-cari-rute.plantext
│   ├── 05-sequence-filter-cari-lokasi.plantext
│   ├── 06-sequence-load-data-csv.plantext
│   ├── 07-activity-cari-rute.plantext
│   ├── 08-activity-jelajah-lokasi.plantext
│   └── 09-ooa-ood-analisis.plantext
├── docs/
│   ├── PRD.md
│   ├── ARCHITECTURE.md      (file ini)
│   ├── STRUKTUR_PROYEK.md
│   └── TASKS.md
└── src/
    ├── main/
    │   ├── java/
    │   │   ├── app/
    │   │   │   └── Main.java
    │   │   ├── model/
    │   │   │   ├── Location.java      (abstract)
    │   │   │   ├── Building.java
    │   │   │   ├── Room.java
    │   │   │   ├── Classroom.java     (extends Room)
    │   │   │   ├── Laboratory.java    (extends Room)
    │   │   │   ├── Path.java
    │   │   │   └── Route.java
    │   │   ├── manager/
    │   │   │   └── LocationManager.java
    │   │   ├── navigation/
    │   │   │   ├── NavigationGraph.java
    │   │   │   ├── RoadNetwork.java
    │   │   │   ├── RouteFinder.java
    │   │   │   └── TravelMode.java
    │   │   ├── storage/
    │   │   │   └── DataStorage.java
    │   │   └── ui/
    │   │       ├── MainFrame.java
    │   │       ├── MapPanel.java
    │   │       ├── NavigationPanel.java
    │   │       └── SchematicMapPanel.java
    │   └── resources/
    │       └── images/
    │           └── campus-map.jpg
    └── test/
        └── java/
            ├── integration/
            │   └── AppIntegrationTest.java
            ├── manager/
            │   └── LocationManagerTest.java
            ├── navigation/
            │   ├── NavigationGraphTest.java
            │   └── RouteFinderTest.java
            └── ui/
                ├── MapPanelTest.java
                └── NavigationPanelTest.java
```

---

## 4. Kontrak Kelas (Design Class Diagram)

### 4.1 Package `model`

#### `Location` (abstract)

```java
public abstract class Location {
    private final String id;      // tidak boleh kosong, tidak berubah
    private String name;          // tidak boleh kosong/blank
    private String description;

    public Location(String id, String name, String description)  // throws IAE
    public String getId()
    public String getName()
    public void setName(String name)       // throws IAE jika blank
    public String getDescription()
    public void setDescription(String description)
    public String getRouteAnchorId()       // default: return id; di-override oleh Room
    public abstract String getLocationInfo();
}
```

#### `Building extends Location`

```java
public class Building extends Location {
    private int floors;   // >= 1

    public Building(String id, String name, String description, int floors)
    public int getFloors()
    public void setFloors(int floors)   // throws IAE jika < 1
    @Override public String getLocationInfo()
}
```

#### `Room extends Location`

```java
public class Room extends Location {
    private final String buildingId;   // tidak boleh kosong
    private RoomType roomType;

    public enum RoomType { CLASSROOM, LABORATORY, GENERAL }

    public Room(String id, String name, String description, String buildingId, RoomType roomType)
    public String getBuildingId()
    public RoomType getRoomType()
    @Override public String getRouteAnchorId()   // return buildingId
    @Override public String getLocationInfo()
}
```

#### `Classroom extends Room`

```java
public class Classroom extends Room {
    public Classroom(String id, String name, String description, String buildingId)
    // RoomType.CLASSROOM di-set otomatis di constructor
    @Override public String getLocationInfo()
}
```

#### `Laboratory extends Room`

```java
public class Laboratory extends Room {
    public Laboratory(String id, String name, String description, String buildingId)
    // RoomType.LABORATORY di-set otomatis di constructor
    @Override public String getLocationInfo()
}
```

#### `Path`

```java
public class Path {
    private final String fromId;
    private final String toId;
    private final double distance;   // > 0, bukan NaN/Inf, fromId != toId

    public Path(String fromId, String toId, double distance)   // throws IAE
    public String getFromId()
    public String getToId()
    public double getDistance()
}
```

#### `Route`

```java
public class Route {
    private final List<Location> locations;   // salinan tidak dapat diubah
    private final double totalDistance;

    public Route(List<Location> locations, double totalDistance)
    public List<Location> getLocations()   // unmodifiable
    public double getTotalDistance()
    public boolean isEmpty()
}
```

### 4.2 Package `manager`

#### `LocationManager`

```java
public class LocationManager {
    private final Map<String, Location> locations;   // LinkedHashMap, urutan insert

    public void addLocation(Location location)         // throws IAE jika ID sudah ada
    public void updateLocation(Location location)      // throws NoSuchElementException
    public void removeLocation(String id)              // throws NoSuchElementException
    public Optional<Location> findById(String id)
    public List<Location> getAllLocations()             // unmodifiable list, urutan insert
}
```

### 4.3 Package `navigation`

#### `NavigationGraph`

```java
public class NavigationGraph {
    public void addPath(Path path)                     // simpan dua arah
    public void replacePath(String fromId, String toId, double distance)
    public void removePath(String fromId, String toId)
    public void removeNode(String id)                  // hapus semua jalur ke/dari id
    public Map<String, Double> getNeighbors(String id)
    public Set<String> getAllNodeIds()
}
```

#### `RouteFinder`

```java
public class RouteFinder {
    public RouteFinder(NavigationGraph graph, LocationManager manager)
    public Optional<Route> findShortestRoute(String startId, String endId)
    // Dijkstra dengan PriorityQueue; kompleksitas O((V+E)log V)
    // startId/endId diacukan ke getRouteAnchorId() pada Location yang ditemukan
}
```

### 4.4 Package `storage`

#### `DataStorage`

```java
public class DataStorage {
    public DataStorage(LocationManager manager, NavigationGraph graph)
    public void loadData()                 // baca CSV, fallback ke seed
    public List<String> getWarnings()      // baris CSV yang dilewati
    // Membuat Classroom jika roomType=CLASSROOM, Laboratory jika LABORATORY
}
```

### 4.5 Package `ui`

#### `MainFrame extends JFrame`

Jendela utama. Menginisialisasi `NavigationPanel` sebagai konten utama.

#### `NavigationPanel extends JPanel`

UI utama: sidebar kiri (280px lebar) + area konten kanan. Komponen:
- Sidebar: judul, search bar, tab filter (FlowLayout), daftar lokasi, detail lokasi
- Konten: form cari rute (dropdown awal/tujuan + tombol Cari), `MapPanel`, kartu hasil rute

#### `MapPanel extends JPanel`

Peta raster `campus-map.jpg` dengan fitur:
- Zoom (tombol +/–) dan pan (drag mouse)
- Pin lokasi berwarna (merah = awal, hijau = tujuan, abu = lain)
- Overlay rute animasi (garis putus-putus bergerak, `javax.swing.Timer`)
- `resolvePinKey(location)` dan `resolveBuildingId(location)` memanggil `getRouteAnchorId()` secara polimorfik

---

## 5. Diagram Kelas (Mermaid)

```mermaid
classDiagram
    class Location {
        <<abstract>>
        -String id
        -String name
        -String description
        +getId() String
        +getName() String
        +setName(String)
        +getDescription() String
        +setDescription(String)
        +getRouteAnchorId() String
        +getLocationInfo()* String
    }

    class Building {
        -int floors
        +getFloors() int
        +setFloors(int)
        +getLocationInfo() String
    }

    class Room {
        -String buildingId
        -RoomType roomType
        +getBuildingId() String
        +getRoomType() RoomType
        +getRouteAnchorId() String
        +getLocationInfo() String
    }

    class Classroom {
        +getLocationInfo() String
    }

    class Laboratory {
        +getLocationInfo() String
    }

    class Path {
        -String fromId
        -String toId
        -double distance
        +getFromId() String
        +getToId() String
        +getDistance() double
    }

    class Route {
        -List~Location~ locations
        -double totalDistance
        +getLocations() List~Location~
        +getTotalDistance() double
        +isEmpty() boolean
    }

    class LocationManager {
        -Map~String,Location~ locations
        +addLocation(Location)
        +updateLocation(Location)
        +removeLocation(String)
        +findById(String) Optional~Location~
        +getAllLocations() List~Location~
    }

    class NavigationGraph {
        +addPath(Path)
        +getNeighbors(String) Map~String,Double~
        +getAllNodeIds() Set~String~
        +removeNode(String)
    }

    class RouteFinder {
        +findShortestRoute(String, String) Optional~Route~
    }

    class DataStorage {
        +loadData()
        +getWarnings() List~String~
    }

    Location <|-- Building
    Location <|-- Room
    Room <|-- Classroom
    Room <|-- Laboratory
    LocationManager "1" o-- "*" Location
    NavigationGraph "1" o-- "*" Path
    RouteFinder --> NavigationGraph
    RouteFinder --> LocationManager
    Route "1" *-- "*" Location
    DataStorage --> LocationManager
    DataStorage --> NavigationGraph
```

---

## 6. Alur Data CSV

```
Startup
  └─ DataStorage.loadData()
       ├─ Baca data/locations.csv (UTF-8)
       │    ├─ roomType=BUILDING  → new Building(...)
       │    ├─ roomType=CLASSROOM → new Classroom(...)
       │    ├─ roomType=LABORATORY→ new Laboratory(...)
       │    └─ baris tidak valid  → tambah ke warnings
       ├─ Baca data/paths.csv
       │    └─ tiap baris → graph.addPath(new Path(...))
       └─ Jika CSV tidak ada atau kosong:
            └─ seedLocations() + seedPaths()  (11 lokasi, 12 jalur)
```

Format CSV locations: `id,name,description,type,extra`
Format CSV paths: `fromId,toId,distance`

---

## 7. Alur Pencarian Rute (Sequence)

```
Pengguna → NavigationPanel.cariRuteButtonClicked()
  → validasi input (awal & tujuan tidak null/kosong)
  → RouteFinder.findShortestRoute(startId, endId)
       → LocationManager.findById(startId)   → Location start
       → start.getRouteAnchorId()            → anchorStart (buildingId jika Room)
       → LocationManager.findById(endId)     → Location end
       → end.getRouteAnchorId()              → anchorEnd
       → Dijkstra(anchorStart, anchorEnd) pada NavigationGraph
       → susun Route dari node yang dilalui
  → Optional<Route>
  → NavigationPanel menampilkan hasil atau pesan error
  → MapPanel.highlightRoute(route)           → animasi overlay pada peta
```

---

## 8. Algoritma Dijkstra

Implementasi di `RouteFinder.findShortestRoute()`:

| Aspek | Detail |
|---|---|
| Struktur data | `PriorityQueue<double[], String>` diurutkan berdasarkan jarak terakumulasi |
| Kompleksitas | O((V + E) log V) — V=75, E=140 untuk data FT Unsil |
| Early termination | Keluar segera saat node tujuan di-dequeue |
| Rekonstruksi rute | `Map<String, String> previous` → walk back dari tujuan ke asal |
| Rute sama dengan tujuan | Dijkstra mengembalikan Route dengan 1 lokasi, jarak 0 |
| Tidak terhubung | Mengembalikan `Optional.empty()` |

---

## 9. Desain Antarmuka (UI)

**Theme:** Light only. Warna primer sage green `#2D5A27`, background putih/abu muda.

### Layout Utama

```
┌─────────────────────────────────────────────────────────────┐
│  [Icon] Smart Campus Navigation                 ● 75 aktif  │  Header (56px)
├──────────────────┬──────────────────────────────────────────┤
│  DAFTAR LOKASI   │   Temukan arahmu.           PETA KAMPUS  │
│  ┌────────────┐  │   ─────────────────────────────────────  │
│  │ 🔍 Cari   │  │   [Cari rute terpendek]                  │
│  └────────────┘  │   Lokasi awal: [dropdown ▾]              │
│  [Semua][Ged][Kelas][Lab]  │   Lokasi tujuan: [dropdown ▾]  │
│  ─────────────── │                     [Cari rute →]        │
│  ● Gedung...     │   ┌──────────────────────────────────┐   │
│  ● Gedung...     │   │   campus-map.jpg + route overlay │   │
│  ○ Ruang...      │   │   (zoom/pan, pin, animasi rute)  │   │
│  ○ Lab...        │   └──────────────────────────────────┘   │
│  ─────────────── │   ┌──────────────────────────────────┐   │
│  DETAIL LOKASI   │   │   Hasil rute / pesan             │   │
│  Nama gedung     │   └──────────────────────────────────┘   │
│  ID · Tipe       │                                          │
│  [Jadikan awal →]│                                          │
└──────────────────┴──────────────────────────────────────────┘
     280px                      Sisa lebar
```

### Komponen UI Utama

| Komponen | Kelas Java | Fungsi |
|---|---|---|
| Jendela utama | `MainFrame` | Frame tunggal 1280×800 |
| Panel navigasi | `NavigationPanel` | Layout utama (sidebar + konten) |
| Peta kampus | `MapPanel` | Raster + zoom/pan + animasi rute |
| Peta skematik | `SchematicMapPanel` | Peta vektor sederhana (opsional) |
| Filter tab | `JButton` di FlowLayout | Semua / Gedung / Kelas / Lab |
| Dropdown lokasi | `JComboBox<Location>` | Awal dan tujuan |
| Daftar lokasi | `JList` / panel custom | Sidebar dengan ikon tipe |

---

## 10. Penanganan Error

| Situasi | Dideteksi oleh | Bentuk laporan | Tampil di UI |
|---|---|---|---|
| ID lokasi kosong atau nama kosong | `Location` constructor | `IllegalArgumentException` | Pesan dari exception |
| ID lokasi ganda | `LocationManager.addLocation` | `IllegalArgumentException` | Pesan dari exception |
| Update lokasi yang tidak ada | `LocationManager.updateLocation` | `NoSuchElementException` | Pesan dari exception |
| Jarak negatif/NaN, jalur ke diri sendiri | `Path` constructor | `IllegalArgumentException` | Pesan dari exception |
| Pilihan awal/tujuan kosong | `NavigationPanel` | Cek null di UI | "Pilih lokasi awal/tujuan terlebih dahulu." |
| ID tidak dikenal | `RouteFinder` | `IllegalArgumentException` | "Lokasi tidak ditemukan..." |
| Tidak terhubung | `RouteFinder` | `Optional.empty()` | "Rute ... tidak tersedia..." |
| Awal sama dengan tujuan | `RouteFinder` | Route 1 lokasi, jarak 0 | "Anda sudah berada di lokasi tujuan (0 m)." |
| File data hilang / baris rusak | `DataStorage` | `getWarnings()` | Status bar / pesan seed |

---

## 11. Pemetaan Konsep PBO ke Kode

| Konsep | Wujud di kode | File/Method |
|---|---|---|
| **Class dan Object** | 7 model + 3 nav + 3 ui + 1 storage + 1 manager | seluruh `src/main/java/` |
| **Constructor** | Validasi argumen di constructor | `Location`, `Building`, `Room`, `Classroom`, `Laboratory`, `Path`, `Route` |
| **Encapsulation** | Semua field `private`, akses via getter/setter; `id` tanpa setter | seluruh kelas model |
| **Inheritance** | `Building extends Location`; `Room extends Location`; `Classroom extends Room`; `Laboratory extends Room` | `model/` |
| **Polymorphism** | `getLocationInfo()` di-override per subclass; `getRouteAnchorId()` di-override di `Room`; `MapPanel` memanggil via tipe `Location` | `model/`, `ui/MapPanel.java` |
| **Abstraction** | `Location` abstract dengan `getLocationInfo()` abstract | `model/Location.java` |
| **Association** | `Room` → `Building` via `buildingId`; `RouteFinder` → `NavigationGraph` + `LocationManager` | `model/Room.java`, `navigation/RouteFinder.java` |
| **Aggregation** | `LocationManager` memuat `Location`; `NavigationGraph` memuat `Path` | `manager/`, `navigation/NavigationGraph.java` |
| **Composition** | `Route` memiliki salinan immutable list lokasinya | `model/Route.java` |
| **Exception Handling** | `IAE`, `NoSuchElementException`, `IOException`, `Optional<Route>` | seluruh lapisan |
| **Collection** | `LinkedHashMap` (LocationManager), `HashMap` (graph adjacency), `ArrayList` (route), `PriorityQueue` (Dijkstra) | seluruh lapisan |

---

## 12. Strategi Pengujian

| Jenis | Framework | Kelas Uji | Jumlah Test |
|---|---|---|---|
| Unit — model/manager | JUnit 5 | `LocationManagerTest` | 11 |
| Unit — navigation | JUnit 5 | `NavigationGraphTest`, `RouteFinderTest` | 14 |
| Unit — UI smoke | JUnit 5 | `MapPanelTest`, `NavigationPanelTest` | 2 |
| Integration | JUnit 5 | `AppIntegrationTest` | 4 |
| **Total** | | | **31** |

**Strategi per jenis:**
- **Unit test** ditulis oleh pemilik modul dengan fixture independen (meniru data seed `PRD.md` §9.3).
- **AppIntegrationTest** memvalidasi seed → wiring → Dijkstra → hasil rute, cocok dengan tabel `PRD.md` §10.
- **AppIntegrationTest** juga memvalidasi `instanceof Classroom`/`Laboratory` dan `getRouteAnchorId()`.
- **Uji UI manual** dilakukan dengan screenshot; skenario 10–17 dicatat di tabel `TASKS.md`.

---

## 13. Catatan Teknis

| Hal | Catatan |
|---|---|
| Bentrok nama `Path` | `model.Path` bentrok dengan `java.nio.file.Path`. Di `DataStorage`, gunakan `java.io.File`/`BufferedReader`. |
| `Timer` di Swing | Gunakan `javax.swing.Timer`, bukan `java.util.Timer`. Di `SchematicMapPanel` import eksplisit bukan wildcard. |
| `Cursor.OPEN_HAND_CURSOR` | Tidak ada. Gunakan `Cursor.MOVE_CURSOR` atau `Cursor.HAND_CURSOR`. |
| dashPhase animasi | Jaga `dashPhase` dalam rentang `[0, 24f]` agar tidak overflow float. |
| Urutan data | `getAllLocations()` mengikuti urutan penambahan (`LinkedHashMap`), supaya daftar di UI stabil. |
| Seed vs CSV | `seedLocations()` menghasilkan 11 lokasi (5 gedung + 6 ruangan) untuk unit test. CSV produksi: 75 lokasi, 140 jalur. |
