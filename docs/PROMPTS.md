# PROMPTS — Menjalankan Smart Campus Navigation dengan AI Agent

Prompt siap tempel untuk Claude Code (atau agent lain yang bisa membaca file, menjalankan `mvn`, dan memakai `git`). Semua prompt mengacu ke `PRD.md`, `ARCHITECTURE.md`, `TASKS.md`, dan `TASK.md` di repo, jadi isi dokumen tidak diulang di sini.

## Urutan menjalankan

```
Anda (manusia)  ──► Putuskan D1–D13 dan pertanyaan terbuka (T-003)
        │
        ▼
Prompt 0 (setup, 1 agent)  ──► repo + pom + stub semua class, merge ke main
        │
        ├──► Prompt A1 (worktree 1) ─┐
        ├──► Prompt A2 (worktree 2) ─┼─► berjalan PARALEL
        └──► Prompt A3 (worktree 3) ─┘
                                      │
                                      ▼
                        Prompt Integrasi (Tahap 2, 1 agent)
                                      │
                                      ▼
                          Tahap 3: uji, screenshot, laporan
```

**Siapa menunggu siapa**

| Pekerjaan | Butuh sebelum mulai | Bisa jalan bersamaan dengan |
|---|---|---|
| Prompt 0 | Keputusan Anda atas D1–D13 | — (harus selesai dulu) |
| A1 | Prompt 0 selesai | A2, A3 |
| A2 | Prompt 0 selesai | A1, A3 |
| A3 (UI, storage, Main) | Prompt 0 selesai | A1, A2 |
| Integrasi dan `AppIntegrationTest` | A1, A2, A3 sudah merge ke `main` | — |

Jalankan tiap agent di **git worktree terpisah** supaya tidak saling menimpa file:

```bash
git worktree add ../scn-a1 -b feature/location-management
git worktree add ../scn-a2 -b feature/navigation-route
git worktree add ../scn-a3 -b feature/ui-integration
```

Lalu buka satu sesi agent di masing-masing folder.

## Aturan umum (sudah disertakan di tiap prompt)

- Hanya edit file milik sendiri. Butuh perubahan di file lain: berhenti dan laporkan, jangan edit.
- Signature di `ARCHITECTURE.md` §4 adalah kontrak. Jangan diubah.
- Selesai hanya jika `mvn test` hijau dan `git status` hanya menampilkan file milik sendiri.
- Tidak boleh force push, tidak boleh push ke `main`.

---

## Prompt 0 — Setup repo dan stub (jalankan sekali, paling awal)

> Catatan: ini satu-satunya tahap di mana satu agent menyentuh file semua anggota. Alasannya agar ketiga modul bisa compile sejak awal. Catat di log keputusan `TASKS.md` bahwa ini pengecualian satu kali.

```text
Kamu menyiapkan fondasi project Java "Smart Campus Navigation System".

Baca dulu, berurutan: TASK.md, PRD.md, ARCHITECTURE.md, TASKS.md.

Tugasmu = TASKS.md tahap 0: T-001, T-002, T-004, T-005, T-006, T-007 (T-003 sudah
diputuskan manusia; keputusan: Java 17, Maven, JUnit 5, CRUD via UI = opsional).

1. Buat struktur folder persis seperti ARCHITECTURE.md §3 (termasuk data/ dan
   src/test/java/...), plus .gitignore (target/, .idea/, *.class, *.iml).
2. Buat pom.xml: Java 17, JUnit 5 (jupiter) scope test, plugin compiler dan surefire,
   encoding UTF-8, dan exec-maven-plugin dengan mainClass app.Main. Cek versi terbaru
   yang stabil dari Maven Central, jangan menebak dari ingatan.
3. Buat SEMUA class di ARCHITECTURE.md §4 dengan signature PERSIS seperti kontrak:
   - model.Location, Building, Room (nested enum RoomType), Path, Route:
     constructor menyimpan field dan getter berfungsi, TANPA validasi
     (validasi akan ditambahkan pemilik modul). getLocationInfo() mengembalikan
     string sederhana.
   - manager.LocationManager: implementasi minimal yang berfungsi (LinkedHashMap,
     add/update/remove/find/getAll), TANPA validasi duplikat.
   - navigation.NavigationGraph: addPath (dua arah), getNeighbors, containsNode,
     removeNode versi minimal yang berfungsi.
   - navigation.RouteFinder: constructor sesuai kontrak; findShortestRoute melempar
     UnsupportedOperationException("belum diimplementasikan").
   - storage.DataStorage: semua method melempar UnsupportedOperationException,
     kecuali getWarnings() yang mengembalikan list kosong.
   - ui.MainFrame, ui.NavigationPanel: constructor sesuai kontrak, tampilan kosong.
   - app.Main: main() kosong dengan komentar TODO.
   Tambahkan Javadoc satu baris di tiap class publik dengan nama pemilik (A1/A2/A3).
4. Buat README.md singkat (cara build: mvn compile, jalankan: mvn compile exec:java).
5. Verifikasi: mvn -q clean compile harus lolos tanpa error dan tanpa warning import.
   Jangan import java.nio.file.Path di mana pun (bentrok dengan model.Path).
6. Commit ke branch main dengan pesan "chore: scaffold project and contract stubs".

Jangan mengimplementasikan logika di luar stub minimal di atas. Jangan mengubah
signature di kontrak. Jika kontrak ARCHITECTURE.md tidak bisa di-compile atau
saling bertentangan, berhenti dan laporkan temuannya tanpa memperbaikinya sendiri.

Laporan akhir: daftar file yang dibuat, output mvn compile, dan hash commit.
```

---

## Prompt A1 — Modul Data Lokasi

Jalankan di worktree `scn-a1` (branch `feature/location-management`).

```text
Kamu adalah Anggota 1 (A1) pada project "Smart Campus Navigation System".
Kamu mengerjakan modul Data Lokasi. Kamu bekerja di branch
feature/location-management.

BACA DULU, berurutan: TASK.md, PRD.md, ARCHITECTURE.md, TASKS.md.
Tugasmu = TASKS.md T-101 sampai T-106.

FILE MILIKMU (hanya ini yang boleh kamu ubah atau buat):
  src/main/java/model/Location.java
  src/main/java/model/Building.java
  src/main/java/model/Room.java
  src/main/java/manager/LocationManager.java
  src/test/java/manager/LocationManagerTest.java

FILE LAIN DILARANG DISENTUH (milik A2/A3): model/Path.java, model/Route.java,
navigation/*, storage/*, ui/*, app/*, pom.xml, README.md, data/*, dan semua
dokumen .md. Class stub sudah ada di repo; kamu mengganti isi file milikmu
dengan implementasi lengkap.

KONTRAK: signature di ARCHITECTURE.md §4.1 dan §4.2 harus dipertahankan persis
(nama class, package, parameter, tipe nilai balik). Jangan mengubahnya.

YANG HARUS DIBANGUN
1. Location (abstract): semua field private. Constructor melempar
   IllegalArgumentException (pesan bahasa Indonesia yang layak tampil ke
   pengguna) jika id atau name null/kosong/spasi saja. id tidak punya setter.
   setName memvalidasi yang sama. equals/hashCode berdasarkan id.
   toString() = "Nama (ID)". getLocationInfo() abstract.
2. Building: floors >= 1 (validasi), getFloors(), override getLocationInfo().
3. Room: enum bersarang RoomType {CLASSROOM, LABORATORY}, buildingId, type,
   override getLocationInfo() yang menyebut tipe dan gedung induk.
4. LocationManager (LinkedHashMap<String, Location>):
   - addLocation: IAE jika null atau ID sudah ada (pesan menyebut ID-nya)
   - updateLocation: NoSuchElementException jika ID tidak ada, selain itu ganti
   - removeLocation: true jika terhapus, false jika tidak ada
   - findById: Optional kosong untuk null atau tidak ada
   - getAllLocations: salinan tak bisa diubah, urutan penambahan
   removeLocation TIDAK menghapus jalur (itu urusan pemanggil).
5. LocationManagerTest (JUnit 5) dengan fixture buatanmu sendiri yang meniru
   data seed di PRD.md §9. Jangan bergantung pada DataStorage milik A3.
   Nama test persis sesuai TASKS.md T-105 (s01..s05 dan x01..x06).

ATURAN KERJA
- Tidak ada class tambahan, package baru, atau exception custom.
- Kode bersih, Javadoc singkat untuk method publik, tanpa kode mati.
- Jika kontrak terasa kurang atau salah, JANGAN ubah. Berhenti, tulis masalahnya
  di laporan, dan tunggu keputusan manusia.
- Jangan push ke main. Jangan force push.

CARA VERIFIKASI (wajib, jalankan sungguhan)
  mvn -q clean test         -> semua hijau
  git status                -> hanya 5 file milikmu yang berubah
  Pastikan pesan error terbaca natural dalam bahasa Indonesia.

SELESAI: commit kecil dengan pesan jelas di branch feature/location-management,
push branch tersebut, lalu laporkan:
 DONE / NOT DONE / UNVERIFIED / NEXT, daftar test beserta hasilnya, dan
 hal yang menurutmu perlu diputuskan tim.
```

---

## Prompt A2 — Modul Jalur dan Pencarian Rute

Jalankan di worktree `scn-a2` (branch `feature/navigation-route`).

```text
Kamu adalah Anggota 2 (A2) pada project "Smart Campus Navigation System".
Kamu mengerjakan modul Jalur dan Pencarian Rute. Kamu bekerja di branch
feature/navigation-route.

BACA DULU, berurutan: TASK.md, PRD.md, ARCHITECTURE.md, TASKS.md.
Tugasmu = TASKS.md T-201 sampai T-207.

FILE MILIKMU (hanya ini yang boleh kamu ubah atau buat):
  src/main/java/model/Path.java
  src/main/java/model/Route.java
  src/main/java/navigation/NavigationGraph.java
  src/main/java/navigation/RouteFinder.java
  src/test/java/navigation/NavigationGraphTest.java
  src/test/java/navigation/RouteFinderTest.java

FILE LAIN DILARANG DISENTUH (milik A1/A3): model/Location.java, Building.java,
Room.java, manager/*, storage/*, ui/*, app/*, pom.xml, README.md, data/*, dan
semua dokumen .md. Jangan membuat class Location tandingan.

KONTRAK: signature di ARCHITECTURE.md §4.3 dan §4.4 harus dipertahankan persis.

YANG HARUS DIBANGUN
1. Path: validasi di constructor (ID kosong, fromId == toId, jarak negatif/NaN/
   infinite -> IllegalArgumentException berpesan Indonesia). Jarak 0 diperbolehkan.
2. Route: immutable, menyalin list, getLocations() tak bisa diubah.
3. NavigationGraph (HashMap<String, List<Path>>): addPath otomatis dua arah
   (pasangan yang sama -> jarak diganti, tidak ganda), getNeighbors (kosong jika
   tidak ada), containsNode, removeNode.
4. RouteFinder: Dijkstra sesuai pseudocode ARCHITECTURE.md §6 dengan PriorityQueue
   dan entri antrean berupa kelas/record private di dalam RouteFinder.
   - ID null/kosong atau tidak ada di LocationManager -> IAE (pesan Indonesia)
   - awal == tujuan -> Optional.of(Route berisi 1 lokasi, jarak 0)
   - tidak terhubung -> Optional.empty()
   - node yang tidak ada di LocationManager dilewati (jalur yatim)
5. Tes (JUnit 5) dengan nama persis seperti TASKS.md T-206 (s06..s09, x10..x16).
   PENTING soal dependensi: LocationManager asli milik A1 mungkin belum selesai.
   Di test, buat fixture sendiri:
     - lokasi: pakai Building/Room dari stub (constructor sudah berfungsi)
     - LocationManager: boleh subclass test-only di folder test milikmu
       (mis. FakeLocationManager extends LocationManager) atau pakai
       LocationManager stub yang sudah berfungsi minimal
   Fixture meniru data seed PRD.md §9. Verifikasi semua baris PRD.md §10:
   G01->R03 = 210 m, G01->R04 = 235 m, G04->R01 = 220 m (via G03, bukan jalur
   langsung), G01->R05 = 220 m, G02->R06 = 175 m, G01->G01 = 0 m, G01->G05 = kosong.

ATURAN KERJA
- Tidak ada class tambahan di package main selain yang ada di kontrak.
- Jangan mengubah signature kontrak. Kekurangan kontrak -> berhenti dan laporkan.
- Jangan import java.nio.file.Path.
- Jangan push ke main. Jangan force push.

CARA VERIFIKASI (wajib, jalankan sungguhan)
  mvn -q clean test         -> semua hijau
  git status                -> hanya file milikmu yang berubah
  Hitung ulang manual minimal 2 rute dari data seed dan cocokkan dengan hasil test.

SELESAI: commit di branch feature/navigation-route, push branch itu, lalu laporkan:
 DONE / NOT DONE / UNVERIFIED / NEXT, daftar test beserta hasil, dan hal yang
 perlu diputuskan tim.
```

---

## Prompt A3 — UI, Penyimpanan, dan Integrasi

Jalankan di worktree `scn-a3` (branch `feature/ui-integration`).

```text
Kamu adalah Anggota 3 (A3) pada project "Smart Campus Navigation System".
Kamu mengerjakan UI Java Swing, penyimpanan data, dan entry point. Kamu bekerja
di branch feature/ui-integration.

BACA DULU, berurutan: TASK.md, PRD.md, ARCHITECTURE.md, TASKS.md.
Tugasmu = TASKS.md T-301 sampai T-307 dan T-309 (T-308 opsional, lewati kecuali
diminta).

FILE MILIKMU (hanya ini yang boleh kamu ubah atau buat):
  src/main/java/ui/MainFrame.java
  src/main/java/ui/NavigationPanel.java
  src/main/java/storage/DataStorage.java
  src/main/java/app/Main.java
  pom.xml, README.md, data/locations.csv, data/paths.csv
  src/test/java/integration/AppIntegrationTest.java  (tulis nanti, lihat bawah)

FILE LAIN DILARANG DISENTUH (milik A1/A2): model/*, manager/*, navigation/*.
Kamu hanya memakai method publik sesuai ARCHITECTURE.md §4. A1 dan A2 sedang
mengerjakan implementasi aslinya secara paralel, jadi sebagian method masih berupa
stub minimal. Itu normal.

KONTRAK: signature di ARCHITECTURE.md §4.5 dan §4.6 dipertahankan persis.

YANG HARUS DIBANGUN
1. DataStorage:
   - seedLocations() dan seedPaths() persis data PRD.md §9 (11 lokasi, 12 jalur;
     G05 terisolasi).
   - loadLocations()/loadPaths() membaca data/*.csv sesuai format ARCHITECTURE.md §8.
     File tidak ada -> pakai seed. Baris rusak -> dilewati, dicatat di getWarnings()
     dengan format "baris N: alasan". Jangan crash.
   - Hanya bergantung pada package model. JANGAN import java.nio.file.Path
     (bentrok dengan model.Path); pakai java.io.File dan BufferedReader.
   - Buat data/locations.csv dan data/paths.csv berisi data seed.
2. Main: rakit objek persis seperti ARCHITECTURE.md §7.1 (jalur yang menunjuk
   lokasi tak dikenal dilewati dan dicatat; UI dijalankan di SwingUtilities.invokeLater).
3. MainFrame + NavigationPanel sesuai sketsa ARCHITECTURE.md §9: daftar lokasi +
   kotak detail (getLocationInfo()), dua combo box dengan placeholder
   "— Pilih lokasi —", tombol "Cari Rute", area hasil berurutan + "Total jarak: X m",
   status bar yang menampilkan pesan awal. Semua pesan error persis tabel
   PRD.md §8. Tangkap exception dari RouteFinder dan tampilkan getMessage(),
   tidak boleh ada stack trace ke pengguna.
4. README.md: cara build dan run, format CSV.

CARA BEKERJA TANPA MENUNGGU A1/A2
- Kembangkan UI dan DataStorage memakai stub dari main. LocationManager stub sudah
  berfungsi minimal; RouteFinder.findShortestRoute masih melempar
  UnsupportedOperationException. Untuk menguji tampilan, pakai pembungkus sementara
  di kode UI milikmu SAJA, dan tandai dengan komentar "TEMP-DUMMY" supaya mudah
  dihapus di tahap integrasi. Jangan mengedit RouteFinder.
- AppIntegrationTest (T-404) baru ditulis di tahap integrasi setelah A1 dan A2 merge.
  Sekarang cukup siapkan kerangkanya tanpa @Test yang bergantung RouteFinder.

ATURAN KERJA
- Jangan ubah signature kontrak. Kekurangan kontrak -> berhenti dan laporkan.
- Jangan push ke main. Jangan force push.

CARA VERIFIKASI (wajib, jalankan sungguhan)
  mvn -q clean compile      -> tanpa error
  Jalankan aplikasi (mvn compile exec:java) bila lingkungan punya display;
  jika headless, jelaskan dan tandai sebagai UNVERIFIED.
  Uji manual DataStorage: file CSV hilang -> seed + peringatan; baris rusak ->
  dilewati. Tulis hasilnya di laporan.
  git status -> hanya file milikmu yang berubah.

SELESAI: commit di branch feature/ui-integration, push branch itu, lalu laporkan:
 DONE / NOT DONE / UNVERIFIED / NEXT, plus daftar TEMP-DUMMY yang harus dibuang.
```

---

## Prompt Integrasi — Tahap 2 (setelah A1, A2, A3 merge ke main)

```text
Kamu mengintegrasikan project "Smart Campus Navigation System".
Baca TASK.md, PRD.md, ARCHITECTURE.md, TASKS.md. Tugasmu = TASKS.md T-401 sampai T-405.
Kamu berperan sebagai A3 (integrator) pada branch baru feature/integration dari main
terbaru; kamu hanya boleh mengubah file milik A3 (ui/*, storage/*, app/*, pom.xml,
README.md, data/*, src/test/java/integration/*).

1. Pastikan main compile dan seluruh test A1 dan A2 hijau (mvn -q clean test).
2. Hapus semua kode bertanda TEMP-DUMMY di file milik A3 dan hubungkan
   LocationManager dan RouteFinder yang asli.
3. Tulis AppIntegrationTest: data seed -> wiring seperti Main -> RouteFinder,
   cocokkan dengan 7 baris tabel PRD.md §10.
4. Jalankan aplikasi dari Main pada kondisi awal (clone baru). Coba skenario
   10, 11, 12 di TASKS.md secara manual jika ada display.
5. Jika ada bug di file milik A1 atau A2, JANGAN memperbaikinya. Tulis laporan bug
   (file, method, langkah reproduksi, hasil aktual vs diharapkan) untuk pemiliknya.

Laporan akhir: DONE / NOT DONE / UNVERIFIED / NEXT, hasil mvn test, dan daftar bug
per pemilik.
```
