# Struktur Proyek

Dokumen ini merangkum folder dan file pada repository Smart Campus Navigation
System. Folder metadata Git (`.git/`) dan hasil build Maven (`target/`) tidak
ditampilkan karena bukan bagian dari source proyek.

## Tree Repository

```text
smart-campus-navigation/
├── .github/
│   └── modernize/
│       └── java-upgrade/
│           ├── .gitignore
│           └── hooks/
│               └── scripts/
│                   ├── recordToolUse.ps1
│                   └── recordToolUse.sh
├── data/
│   ├── locations.csv
│   ├── paths.csv
│   ├── pins.csv
│   └── roads.csv
├── docs/
│   ├── ARCHITECTURE.md
│   ├── PRD.md
│   ├── PROMPTS.md
│   ├── STRUKTUR_PROYEK.md
│   └── TASKS.md
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   ├── app/
│   │   │   │   └── Main.java
│   │   │   ├── manager/
│   │   │   │   └── LocationManager.java
│   │   │   ├── model/
│   │   │   │   ├── Building.java
│   │   │   │   ├── Location.java
│   │   │   │   ├── Path.java
│   │   │   │   ├── Room.java
│   │   │   │   └── Route.java
│   │   │   ├── navigation/
│   │   │   │   ├── NavigationGraph.java
│   │   │   │   ├── RoadNetwork.java
│   │   │   │   ├── RouteFinder.java
│   │   │   │   └── TravelMode.java
│   │   │   ├── storage/
│   │   │   │   └── DataStorage.java
│   │   │   └── ui/
│   │   │       ├── MainFrame.java
│   │   │       ├── MapPanel.java
│   │   │       ├── NavigationPanel.java
│   │   │       └── SchematicMapPanel.java
│   │   └── resources/
│   │       └── images/
│   │           ├── campus-map.jpg
│   │           └── i.jpg
│   └── test/
│       └── java/
│           ├── integration/
│           │   └── AppIntegrationTest.java
│           ├── manager/
│           │   └── LocationManagerTest.java
│           ├── navigation/
│           │   ├── NavigationGraphTest.java
│           │   └── RouteFinderTest.java
│           └── ui/
│               ├── MapPanelTest.java
│               └── NavigationPanelTest.java
├── .gitignore
├── pom.xml
└── README.md
```

## Isi Folder

### `.github/`

Berisi konfigurasi dan skrip pendukung workflow modernization Java. Skrip
`recordToolUse.ps1` dan `recordToolUse.sh` tersedia untuk PowerShell dan shell.

### `data/`

Berisi data kampus dan data peta dalam format CSV:

- `locations.csv` — data lokasi, seperti ID, tipe, nama, deskripsi, jumlah
  lantai, dan hubungan ruang dengan gedung.
- `paths.csv` — hubungan antar lokasi beserta jaraknya.
- `pins.csv` — posisi pin dan label lokasi pada peta.
- `roads.csv` — data jaringan jalan untuk perhitungan dan tampilan rute di peta.

### `docs/`

- `ARCHITECTURE.md` — desain dan struktur teknis aplikasi.
- `PRD.md` — kebutuhan produk, ruang lingkup, dan kriteria penerimaan.
- `PROMPTS.md` — catatan prompt terkait proyek.
- `TASKS.md` — daftar atau pembagian tugas proyek.
- `STRUKTUR_PROYEK.md` — ringkasan struktur folder dan file repository ini.

### `src/main/java/`

Source code utama aplikasi Java, dikelompokkan berdasarkan tanggung jawab:

- `app/` — titik masuk aplikasi (`Main.java`).
- `manager/` — pengelolaan data lokasi kampus.
- `model/` — model domain seperti gedung, lokasi, ruang, jalur, dan rute.
- `navigation/` — graf navigasi, jaringan jalan, mode perjalanan, dan pencarian
  rute.
- `storage/` — pemuatan atau penyediaan data aplikasi.
- `ui/` — tampilan desktop Java Swing, termasuk jendela, navigasi, dan panel
  peta.

### `src/main/resources/`

Resource aplikasi yang bukan source Java. `images/` menyimpan gambar peta dan
aset gambar lainnya.

### `src/test/java/`

Automated test JUnit untuk integrasi aplikasi, pengelolaan lokasi, navigasi,
serta komponen UI. Struktur package test mengikuti package source yang diuji.

## File di Root

- `pom.xml` — konfigurasi Maven, versi Java, dependency JUnit, dan plugin build.
- `README.md` — ringkasan aplikasi, prasyarat, cara menjalankan, pengujian, dan
  panduan kontribusi.
- `.gitignore` — daftar file atau folder yang tidak perlu dilacak Git.
