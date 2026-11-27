# ARCHITECTURE — Smart Campus Navigation System

| | |
|---|---|
| Versi | 1.0 (usulan, dibekukan setelah Tahap 0) |
| Dokumen terkait | `PRD.md` (apa yang dibangun), `TASKS.md` (siapa mengerjakan apa) |

> **Status kontrak.** Bagian 2 dan 4 adalah *kontrak bersama*. Nilai di sana adalah usulan yang melengkapi `TASK.md` §5 (checklist kontrak). Setelah ketiga anggota menyetujui di Tahap 0, perubahan hanya lewat Pull Request yang disetujui semua.

---

## 1. Gambaran Umum

Aplikasi berlapis sederhana. Semua dependency mengalir satu arah, dan satu titik (`app.Main`) yang merakit objek.

```
              ┌──────────────┐
              │   app.Main   │  composition root: membuat dan menghubungkan objek
              └──────┬───────┘
        ┌────────────┼──────────────┐
        ▼            ▼              ▼
   ┌────────┐   ┌──────────┐   ┌─────────┐
   │   ui   │   │ storage  │   │ (wiring)│
   └───┬────┘   └────┬─────┘   └─────────┘
       │             │
       ▼             │
 ┌────────────┐      │
 │ navigation │      │
 └─────┬──────┘      │
       ▼             │
 ┌────────────┐      │
 │  manager   │      │
 └─────┬──────┘      │
       ▼             ▼
 ┌─────────────────────────┐
 │          model          │  tidak bergantung ke package lain
 └─────────────────────────┘
```

**Aturan dependency (diperiksa saat review PR)**

| Package | Boleh meng-import |
|---|---|
| `model` | tidak ada (hanya JDK) |
| `manager` | `model` |
| `navigation` | `model`, `manager` |
| `storage` | `model` |
| `ui` | `model`, `manager`, `navigation` (hanya `RouteFinder` dan `Route`) |
| `app` | semua |

Tidak boleh ada siklus. `storage` tidak mengenal `manager` maupun `navigation`: ia hanya mengembalikan daftar objek model. Yang memasukkannya ke manager dan graph adalah `Main`.

## 2. Keputusan Arsitektur

Melengkapi checklist `TASK.md` §5. Semua berstatus **Usulan** sampai disetujui di Tahap 0.

| # | Topik | Keputusan | Alasan |
|---|---|---|---|
| D1 | Package root | Tanpa prefix: `app`, `model`, `manager`, `navigation`, `storage`, `ui` | Sesuai struktur di `TASK.md` §4 |
| D2 | Java dan build | Java 17 atau lebih baru, Maven, JUnit 5 untuk test. Versi plugin dan dependency dicek di Maven Central saat `pom.xml` dibuat | Java 17 sudah LTS dan mendukung `record` serta `switch` ekspresi |
| D3 | Tipe ID | `String` (`G01`, `R01`) | Sesuai `TASK.md` |
| D4 | Satuan jarak | meter, `double`, nilai ≥ 0 | Sederhana dan cukup presisi |
| D5 | Arah jalur | Dua arah. `NavigationGraph.addPath` menyimpan arah balik otomatis | Rekomendasi `TASK.md` |
| D6 | Rute tidak ada | `Optional<Route>` kosong | Rekomendasi `TASK.md` |
| D7 | Siapa pemilik data lokasi | `LocationManager` adalah satu-satunya sumber kebenaran untuk objek `Location`. Graph hanya menyimpan **ID** | Menghindari referensi usang setelah lokasi diubah, dan menghindari duplikasi data |
| D8 | Validasi lokasi pada rute | `RouteFinder` menerima `NavigationGraph` dan `LocationManager` lewat constructor. ID dicek ke `LocationManager`, hasil rute diubah ke objek `Location` lewat `LocationManager` | Membedakan "lokasi tidak dikenal" dari "lokasi tidak terhubung" |
| D9 | Penanganan error | Exception bawaan JDK (`IllegalArgumentException`, `NoSuchElementException`) dengan pesan berbahasa Indonesia yang layak tampil. Tidak membuat class exception baru | Daftar file di `TASK.md` tidak memuat class exception, dan tambahan class butuh persetujuan tim |
| D10 | Format data | CSV (`data/locations.csv`, `data/paths.csv`) dengan seed bawaan di kode sebagai cadangan | Mudah diedit manual, tanpa library |
| D11 | Perakitan objek | `app.Main` yang membuat semua objek dan menyuntikkannya lewat constructor | Satu tempat untuk melihat seluruh ketergantungan, mudah diuji |
| D12 | Kepemilikan file bersama | `pom.xml`, `README.md`, `.gitignore`, `data/*.csv` → **Anggota 3** (integrator). `src/test/java/**` → pemilik modul yang diuji. `TASK.md`, `PRD.md`, `ARCHITECTURE.md`, `TASKS.md` → ubah via PR yang disetujui semua | `TASK.md` tidak menentukan pemilik file-file ini, padahal paling rawan konflik |
| D13 | Tambahan kontrak di luar `TASK.md` | `NavigationGraph.removeNode(String id)` dan `containsNode(String id)` (A2), constructor `RouteFinder(graph, locations)` (D8), serta `DataStorage.getWarnings()` (A3) | Agar penghapusan lokasi tidak meninggalkan jalur yatim dan agar pesan data tampil di UI. Perlu persetujuan A2 dan A3 |

## 3. Struktur Project

Mengikuti `TASK.md` §4, ditambah file test.

```text
smart-campus-navigation/
├── TASK.md  PRD.md  ARCHITECTURE.md  TASKS.md  README.md
├── pom.xml
├── data/
│   ├── locations.csv
│   └── paths.csv
└── src/
    ├── main/java/
    │   ├── app/Main.java                         A3
    │   ├── model/{Location,Building,Room}.java   A1
    │   ├── model/{Path,Route}.java               A2
    │   ├── manager/LocationManager.java          A1
    │   ├── navigation/{NavigationGraph,RouteFinder}.java   A2
    │   ├── storage/DataStorage.java              A3
    │   └── ui/{MainFrame,NavigationPanel}.java   A3
    └── test/java/
        ├── manager/LocationManagerTest.java      A1
        ├── navigation/{NavigationGraphTest,RouteFinderTest}.java   A2
        └── integration/AppIntegrationTest.java   A3
```

## 4. Kontrak Publik

Semua signature di bawah adalah kontrak. Isi method (body) bebas selama perilakunya sesuai.

### 4.1 Package `model` — Anggota 1

```java
package model;

public abstract class Location {
    protected Location(String id, String name, String description);
        // IllegalArgumentException jika id atau name null/kosong/spasi saja
    public String getId();
    public String getName();
    public String getDescription();
    public void setName(String name);              // IAE jika kosong
    public void setDescription(String description);
    public abstract String getLocationInfo();      // teks detail untuk UI
    // equals/hashCode berdasarkan id. toString() -> "Nama (ID)" untuk dipakai JComboBox
}

public class Building extends Location {
    public Building(String id, String name, String description, int floors);  // floors >= 1
    public int getFloors();
    @Override public String getLocationInfo();
}

public class Room extends Location {
    public enum RoomType { CLASSROOM, LABORATORY }   // nested enum, tidak perlu file baru
    public Room(String id, String name, String description, String buildingId, RoomType type);
    public String getBuildingId();
    public RoomType getType();
    @Override public String getLocationInfo();
}
```

### 4.2 Package `manager` — Anggota 1

```java
package manager;

public class LocationManager {
    public LocationManager();
    public void addLocation(Location location);      // IAE: null atau ID sudah ada
    public void updateLocation(Location location);   // NoSuchElementException: ID tidak ada
    public boolean removeLocation(String id);        // false jika ID tidak ada
    public Optional<Location> findById(String id);   // kosong jika null/tidak ada
    public List<Location> getAllLocations();         // salinan tak bisa diubah, urutan penambahan
}
```
Penyimpanan internal: `LinkedHashMap<String, Location>`. `removeLocation` **tidak** menghapus jalur terkait. Itu tanggung jawab pemanggil (lihat §7).

### 4.3 Package `model` — Anggota 2

```java
package model;

public class Path {
    public Path(String fromId, String toId, double distance);
        // IAE: ID kosong, fromId sama dengan toId, jarak negatif/NaN/infinite
    public String getFromId();
    public String getToId();
    public double getDistance();
}

public class Route {                                  // immutable
    public Route(List<Location> locations, double totalDistance);  // menyalin list
    public List<Location> getLocations();             // tak bisa diubah
    public double getTotalDistance();
}
```

### 4.4 Package `navigation` — Anggota 2

```java
package navigation;

public class NavigationGraph {
    public NavigationGraph();
    public void addPath(Path path);                   // dua arah; pasangan yang sama -> jarak diganti
    public List<Path> getNeighbors(String locationId);// Path dengan getFromId()==locationId; kosong jika tidak ada
    public boolean containsNode(String locationId);   // tambahan D13
    public void removeNode(String locationId);        // tambahan D13: hapus node dan semua jalurnya
}

public class RouteFinder {
    public RouteFinder(NavigationGraph graph, LocationManager locations);
    public Optional<Route> findShortestRoute(String startId, String destinationId);
        // IAE: ID null/kosong, atau ID tidak ada di LocationManager (pesan Indonesia)
        // awal == tujuan -> Optional.of(Route berisi 1 lokasi, jarak 0)
        // tidak terhubung -> Optional.empty()
}
```

### 4.5 Package `storage` — Anggota 3

```java
package storage;

public class DataStorage {
    public DataStorage(String dataDir);               // mis. "data"
    public List<Location> loadLocations();            // dari CSV; jika file tidak ada -> seed
    public List<Path> loadPaths();                    // idem
    public List<String> getWarnings();                // baris dilewati, file tidak ada, dll.
    public static List<Location> seedLocations();
    public static List<Path> seedPaths();
}
```

### 4.6 Package `ui` — Anggota 3

```java
package ui;

public class MainFrame extends JFrame {
    public MainFrame(LocationManager locations, RouteFinder finder, List<String> startupMessages);
}
public class NavigationPanel extends JPanel {
    public NavigationPanel(LocationManager locations, RouteFinder finder);
}
```

## 5. Model Data

```mermaid
classDiagram
    class Location {
        <<abstract>>
        -String id
        -String name
        -String description
        +getId() String
        +getName() String
        +getDescription() String
        +getLocationInfo()* String
    }
    class Building {
        -int floors
        +getLocationInfo() String
    }
    class Room {
        -String buildingId
        -RoomType type
        +getLocationInfo() String
    }
    class LocationManager {
        -Map~String, Location~ locations
        +addLocation(Location)
        +updateLocation(Location)
        +removeLocation(String) boolean
        +findById(String) Optional~Location~
        +getAllLocations() List~Location~
    }
    class Path {
        -String fromId
        -String toId
        -double distance
    }
    class NavigationGraph {
        -Map~String, List~Path~~ adjacency
        +addPath(Path)
        +getNeighbors(String) List~Path~
    }
    class Route {
        -List~Location~ locations
        -double totalDistance
    }
    class RouteFinder {
        +findShortestRoute(String, String) Optional~Route~
    }

    Location <|-- Building
    Location <|-- Room
    Room ..> Building : buildingId (association by ID)
    LocationManager o-- Location : aggregation
    NavigationGraph o-- Path : aggregation
    RouteFinder --> NavigationGraph
    RouteFinder --> LocationManager
    RouteFinder ..> Route : creates
    Route o-- Location
```

## 6. Algoritma Pencarian Rute (Dijkstra)

Valid karena semua jarak ≥ 0 (dijamin oleh constructor `Path`).

```
findShortestRoute(startId, destId):
    validasi startId, destId tidak null/kosong          -> IAE
    start = locations.findById(startId) ; dest = ...    -> IAE jika kosong
    jika startId == destId: return Optional.of(Route([start], 0))

    dist  = Map<String,double>   (default +infinity), dist[startId] = 0
    prev  = Map<String,String>
    pq    = PriorityQueue berdasarkan jarak, isi (startId, 0)

    selama pq tidak kosong:
        (u, d) = pq.poll()
        jika d > dist[u]: lanjut                         // entri usang
        jika u == destId: berhenti                       // sudah final
        untuk setiap path p di graph.getNeighbors(u):
            v = p.getToId()
            jika locations.findById(v) kosong: lanjut    // lewati jalur yatim
            nd = d + p.getDistance()
            jika nd < dist[v]: dist[v] = nd; prev[v] = u; pq.add(v, nd)

    jika dist[destId] masih infinity: return Optional.empty()
    susun jalur dengan menelusuri prev dari destId ke startId, balik urutannya
    ubah tiap ID menjadi Location lewat locations.findById(...)
    return Optional.of(new Route(daftarLokasi, dist[destId]))
```

Kompleksitas O((V + E) log V). Entri antrean memakai kelas bersarang `private` (boleh `record` di Java 17) di dalam `RouteFinder`, sehingga tidak menambah file.

## 7. Alur Runtime

### 7.1 Perakitan di `Main`

```java
public static void main(String[] args) {
    DataStorage storage = new DataStorage("data");
    LocationManager locations = new LocationManager();
    NavigationGraph graph = new NavigationGraph();
    List<String> messages = new ArrayList<>();

    for (Location l : storage.loadLocations()) {
        try { locations.addLocation(l); }
        catch (IllegalArgumentException e) { messages.add(e.getMessage()); }
    }
    for (Path p : storage.loadPaths()) {
        boolean ok = locations.findById(p.getFromId()).isPresent()
                  && locations.findById(p.getToId()).isPresent();
        if (ok) graph.addPath(p);
        else messages.add("Jalur " + p.getFromId() + "-" + p.getToId() + " dilewati: lokasi tidak dikenal.");
    }
    messages.addAll(storage.getWarnings());
    RouteFinder finder = new RouteFinder(graph, locations);

    SwingUtilities.invokeLater(() ->
        new MainFrame(locations, finder, messages).setVisible(true));
}
```

`DataStorage` mengembalikan list, dan `Main` yang menyaringnya. Jadi `storage` tetap hanya bergantung pada `model`. ID ganda atau jalur yang menunjuk lokasi tak dikenal dilewati dan dicatat sebagai pesan awal, lalu aplikasi tetap berjalan.

### 7.2 Pencarian rute

```mermaid
sequenceDiagram
    actor U as Pengguna
    participant P as NavigationPanel
    participant F as RouteFinder
    participant M as LocationManager
    participant G as NavigationGraph

    U->>P: pilih awal + tujuan, klik "Cari Rute"
    P->>P: cek pilihan tidak kosong
    P->>F: findShortestRoute(startId, destId)
    F->>M: findById(startId), findById(destId)
    loop Dijkstra
        F->>G: getNeighbors(u)
        F->>M: findById(v)
    end
    F-->>P: Optional<Route>
    alt rute ada
        P-->>U: urutan lokasi + total jarak
    else kosong
        P-->>U: "Rute ... tidak tersedia"
    end
```

### 7.3 Menghapus lokasi (jika FR-09 dikerjakan)

Urutan yang harus dijaga pemanggil (UI/`Main`):
1. `locations.removeLocation(id)`
2. `graph.removeNode(id)`
3. Segarkan daftar dan combo box.

Jika langkah 2 terlewat, `RouteFinder` tetap aman (ia melewati node yang tidak ada di manager), tetapi data graph menjadi kotor.

## 8. Penyimpanan Data

Lokasi: folder `data/` di direktori kerja. Encoding UTF-8. Baris kosong dan baris berawalan `#` diabaikan. Kolom dipisah koma, jadi **nilai tidak boleh mengandung koma**. Baris pertama adalah header.

`data/locations.csv`

```csv
id,type,name,description,floors,buildingId,roomType
G01,BUILDING,Gedung Rektorat,Pusat administrasi kampus,3,,
G02,BUILDING,Gedung Fakultas Teknik,Gedung kuliah Fakultas Teknik,4,,
R01,ROOM,Ruang Kelas A101,Ruang kuliah lantai 1,,G02,CLASSROOM
R03,ROOM,Lab Komputer,Laboratorium pemrograman,,G02,LABORATORY
```

`data/paths.csv`

```csv
from,to,distance
G01,G02,150
G02,R03,60
```

Aturan pemuatan:

| Kondisi | Perilaku |
|---|---|
| File tidak ada | Pakai seed bawaan, tambahkan peringatan |
| Jumlah kolom salah, tipe tidak dikenal, angka tidak valid, jarak negatif | Lewati baris itu, tambahkan peringatan `"baris N: alasan"` |
| ID ganda di CSV | Baris kedua dilewati dan dicatat |
| `IOException` saat membaca | Pakai seed bawaan, tambahkan peringatan |

Data seed di kode harus sama dengan tabel di `PRD.md` §9.

## 9. Desain Antarmuka

Satu jendela (`MainFrame`) dengan `NavigationPanel` sebagai konten utama dan status bar di bawah.

```
┌──────────────────────────────────────────────────────────────┐
│ Smart Campus Navigation                                      │
├───────────────────────┬──────────────────────────────────────┤
│ Daftar Lokasi         │ Lokasi awal   [ Pilih lokasi     ▼ ] │
│ ┌───────────────────┐ │ Tujuan        [ Pilih lokasi     ▼ ] │
│ │ Gedung Rektorat   │ │               [Tukar]  [Cari Rute]   │
│ │ Gedung Fakultas…  │ │ ──────────────────────────────────── │
│ │ Ruang Kelas A101  │ │ Hasil rute                           │
│ │ …                 │ │  1. Gedung Rektorat (G01)            │
│ └───────────────────┘ │  2. Gedung Fakultas Teknik (G02)     │
│ Detail:               │  3. Lab Komputer (R03)               │
│ Gedung · 4 lantai …   │  Total jarak: 210 m                  │
├───────────────────────┴──────────────────────────────────────┤
│ Status: 11 lokasi dimuat                                     │
└──────────────────────────────────────────────────────────────┘
```

Perilaku:
- Dua `JComboBox` diisi dari `getAllLocations()`. Item pertama adalah placeholder `— Pilih lokasi —` yang dianggap kosong.
- Memilih item di daftar menampilkan `getLocationInfo()` di kotak detail.
- "Cari Rute" memvalidasi pilihan, memanggil `findShortestRoute`, lalu menampilkan hasil atau pesan dari `PRD.md` §8. Exception ditangkap dan `getMessage()` dipakai sebagai pesan.
- Semua kode Swing berjalan di Event Dispatch Thread (`SwingUtilities.invokeLater` di `Main`). Pencarian sangat cepat sehingga tidak perlu `SwingWorker`.
- Tombol "Tukar" menukar pilihan awal dan tujuan (opsional).
- Look and feel sistem (`UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName())`).

## 10. Penanganan Error

| Situasi | Dideteksi oleh | Bentuk laporan | Tampil di UI |
|---|---|---|---|
| ID lokasi kosong atau nama kosong | `Location` constructor / setter | `IllegalArgumentException` | Pesan dari exception |
| ID lokasi ganda | `LocationManager.addLocation` | `IllegalArgumentException` | Pesan dari exception |
| Update lokasi yang tidak ada | `LocationManager.updateLocation` | `NoSuchElementException` | Pesan dari exception |
| Jarak negatif/NaN, jalur ke diri sendiri | `Path` constructor | `IllegalArgumentException` | Pesan dari exception |
| Pilihan awal/tujuan kosong | `NavigationPanel` (sebelum memanggil finder) | Cek `null` di UI | "Pilih lokasi awal/tujuan terlebih dahulu." |
| ID tidak dikenal | `RouteFinder` | `IllegalArgumentException` | "Lokasi tidak ditemukan…" |
| Tidak terhubung | `RouteFinder` | `Optional.empty()` | "Rute … tidak tersedia…" |
| Awal sama dengan tujuan | `RouteFinder` | Rute 1 lokasi, jarak 0 | "Anda sudah berada di lokasi tujuan (0 m)." |
| File data hilang / baris rusak | `DataStorage` | `getWarnings()` | Status bar |

Prinsip: validasi dilakukan **di tempat data dibuat** (constructor dan manager), bukan hanya di UI, sehingga modul aman dipakai tanpa UI. UI tetap mengecek input kosong karena itu bukan pelanggaran kontrak model.

## 11. Pemetaan Konsep PBO ke Kode

| Konsep | Wujud di kode |
|---|---|
| Class dan Object | `Location`, `Building`, `Room`, `Path`, `Route`, `LocationManager`, `NavigationGraph`, `RouteFinder` |
| Constructor | Semua model memvalidasi argumen di constructor (`Location`, `Path`, `Route`) |
| Encapsulation | Semua field `private`, akses lewat getter/setter. `id` tanpa setter. `Route.getLocations()` mengembalikan list tak bisa diubah |
| Inheritance | `Building extends Location`, `Room extends Location` |
| Polymorphism | `getLocationInfo()` di-override. UI memanggilnya lewat tipe `Location` |
| Abstraction | `Location` abstract dengan `getLocationInfo()` abstract |
| Association | `Room` → `Building` lewat `buildingId`. `RouteFinder` → `NavigationGraph` dan `LocationManager` |
| Aggregation | `LocationManager` memuat `Location`. `NavigationGraph` memuat `Path` (keduanya bisa ada tanpa pemiliknya) |
| Composition | `Route` memiliki salinan list lokasinya, yang hidup dan mati bersama `Route` |
| Collection | `LinkedHashMap`, `HashMap`, `ArrayList`, `PriorityQueue` |
| Exception handling | `IllegalArgumentException`, `NoSuchElementException`, `Optional`, penanganan `IOException` di `DataStorage` |

## 12. Strategi Pengujian

- **Unit test (JUnit 5)** oleh pemilik modul, dengan fixture sendiri yang meniru data seed (`PRD.md` §9). Test modul tidak boleh bergantung pada `DataStorage` milik A3.
- **Integration test** oleh A3: `DataStorage` seed → `Main`-style wiring → `RouteFinder`, lalu cocokkan dengan tabel `PRD.md` §10.
- **Uji UI** manual dengan screenshot. Skenario 10 dan 11 dicatat pada tabel hasil uji.
- Tiap skenario di `TASK.md` §8 punya minimal satu test atau langkah uji manual dengan nama yang memuat nomor skenario (mis. `s08_routeFoundWhenPathExists`).

## 13. Catatan Teknis dan Risiko

| Hal | Catatan |
|---|---|
| Bentrok nama `Path` | `model.Path` bentrok dengan `java.nio.file.Path`. Di `DataStorage` gunakan `java.io.File`/`BufferedReader` dan jangan meng-import `java.nio.file.Path`. Jika terpaksa, tulis nama lengkap |
| Perubahan kontrak | Umumkan di grup, ubah §4 lewat PR, minta persetujuan semua anggota, baru integrasikan |
| Stub lebih dulu | Tahap 0 menghasilkan class dengan signature final dan body sementara (`throw new UnsupportedOperationException()`), supaya semua modul bisa compile sejak hari pertama |
| Mock lokasi | A2 boleh memakai `LocationManager` stub dari A1 atau subclass anonim `Location` di test. Dilarang membuat class `Location` tandingan |
| Urutan data | `getAllLocations()` mengikuti urutan penambahan, supaya daftar di UI stabil dan sama dengan urutan CSV |
| Pengembangan lanjutan | Jalur satu arah dapat ditambahkan dengan field `bidirectional` pada `Path` tanpa mengubah `RouteFinder`. Bobot selain jarak dapat ditambahkan lewat strategi bobot di `RouteFinder` |
