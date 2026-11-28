# Smart Campus Navigation System

Aplikasi desktop Java Swing untuk melihat lokasi kampus dan mencari rute
terpendek berdasarkan jarak antarlokasi. Rute dihitung menggunakan algoritma
Dijkstra. Aplikasi berjalan lokal dan menggunakan data simulasi bawaan.

## Fitur

- Menampilkan daftar gedung, ruang kelas, dan laboratorium.
- Menampilkan detail lokasi yang dipilih.
- Memilih lokasi awal dan tujuan secara terpisah.
- Mencari dan menampilkan urutan lokasi pada rute terpendek beserta total jarak.
- Menampilkan informasi bila lokasi tidak dipilih atau tidak terhubung.
- Menyediakan data seed kampus untuk mencoba aplikasi.

## Teknologi dan prasyarat

- JDK 17 atau lebih baru.
- Apache Maven 3.8 atau lebih baru.
- Git jika ingin clone repository dan push perubahan ke GitHub.
- Sistem operasi dengan desktop/GUI yang mendukung Java Swing.
- Koneksi internet saat Maven pertama kali mengunduh dependency.

### Jika baru menyiapkan komputer

Install kebutuhan berikut sebelum menjalankan proyek:

1. **JDK 17 atau lebih baru** — install JDK, bukan JRE saja, karena proyek
   perlu mengompilasi source Java. Contohnya Eclipse Temurin 17 LTS:
   [unduh Temurin JDK 17](https://adoptium.net/temurin/releases/?version=17).
   Pada installer Windows, aktifkan opsi untuk menambahkan Java ke `PATH` dan
   mengatur `JAVA_HOME` jika tersedia.
2. **Apache Maven 3.8 atau lebih baru** — repository ini belum menyertakan
   Maven Wrapper (`mvnw`), jadi Maven perlu dipasang di komputer. Ikuti
   [panduan instalasi Maven resmi](https://maven.apache.org/install.html) dan
   pastikan folder `bin` Maven masuk ke `PATH`.
3. **Git for Windows** — diperlukan untuk clone, membuat branch, dan push ke
   GitHub. Unduh dari [git-scm.com](https://git-scm.com/download/win).
4. **Editor (opsional)** — misalnya [Visual Studio Code](https://code.visualstudio.com/).
   Jika memakai VS Code, pasang extension pack **Extension Pack for Java**
   agar mendapat dukungan Java, Maven, dan test di editor. Editor tidak wajib
   untuk menjalankan perintah Maven.

Java Swing sudah disertakan dalam JDK. Tidak perlu memasang JavaFX atau JRE
terpisah. JUnit akan diunduh otomatis oleh Maven saat test dijalankan.

Periksa instalasi sebelum mulai:

```powershell
java -version
javac -version
mvn -version
git --version
```

Pastikan versi `java` dan `javac` adalah 17 atau lebih baru. Jika perintah
`java`, `javac`, atau `mvn` tidak dikenali, tutup dan buka kembali PowerShell
setelah instalasi; jika masih gagal, periksa `PATH` dan `JAVA_HOME`. Jalankan
semua perintah proyek dari folder root repository yang berisi `pom.xml`.

## Menjalankan aplikasi GUI

Buka PowerShell di folder root repository, lalu jalankan:

```powershell
mvn compile exec:java
```

Jendela Smart Campus Navigation akan terbuka. Biarkan terminal tetap berjalan
selama aplikasi digunakan. Tutup jendela aplikasi untuk mengakhiri proses.

Data contoh dimuat dari `DataStorage` di dalam kode; aplikasi ini tidak
menggunakan folder prototype yang terpisah.

## Menjalankan automated test

Jalankan seluruh test dengan:

```powershell
mvn clean test
```

Perintah ini membersihkan hasil build lama, mengompilasi source utama dan test,
lalu menjalankan seluruh test JUnit. Sebelum melanjutkan, pastikan Maven
menampilkan `BUILD SUCCESS` dan jumlah `Failures` serta `Errors` adalah `0`.
Jika gagal, jangan push; perbaiki error lalu jalankan kembali perintah tersebut.

Untuk hanya mengompilasi source utama dan test tanpa menjalankan test:

```powershell
mvn clean test-compile
```

Perintah ini bukan pengganti `mvn clean test` untuk pemeriksaan sebelum push.

## Uji GUI manual

Setelah automated test lulus, jalankan aplikasi dengan `mvn compile exec:java`, lalu
periksa skenario berikut. Catat hasil aktual dan ambil screenshot sebagai bukti
uji bila diperlukan untuk laporan/demo.

| No. | Skenario | Hasil yang diharapkan |
|---|---|---|
| 1 | Aplikasi dibuka | Daftar lokasi kampus tampil dan status menunjukkan data bawaan digunakan. |
| 2 | Pilih satu lokasi di daftar | Detail ID, nama, tipe, deskripsi, dan informasi lokasi tampil. |
| 3 | Cari rute G01 ke Lab Komputer | Rute melewati Gedung Fakultas Teknik; total jarak 210 m. |
| 4 | Cari rute Kantin Pusat ke Ruang Kelas A101 | Rute melewati Perpustakaan Pusat dan Gedung Fakultas Teknik; total jarak 220 m. |
| 5 | Cari rute dari satu lokasi ke lokasi yang sama | Satu lokasi ditampilkan dengan total jarak 0 m. |
| 6 | Cari rute G01 ke Gedung Olahraga | Aplikasi menyatakan rute tidak tersedia; aplikasi tetap dapat digunakan. |
| 7 | Tekan Cari Rute tanpa memilih lokasi awal | Pesan meminta pengguna memilih lokasi awal. |
| 8 | Pilih lokasi awal saja, lalu Cari Rute | Pesan meminta pengguna memilih lokasi tujuan. |
| 9 | Setelah pesan error, cari rute valid | Aplikasi tetap merespons dan hasil rute ditampilkan dengan benar. |

Tutup aplikasi setelah uji manual selesai. Jika tampilan GUI tidak bisa dibuka
karena lingkungan tanpa desktop, jalankan automated test dan lakukan uji GUI
pada komputer yang memiliki desktop.

## Struktur proyek

```text
src/
  main/java/
    app/          Entry point aplikasi
    manager/      Pengelolaan lokasi
    model/        Model lokasi, jalur, dan rute
    navigation/   Graf kampus dan pencarian rute
    storage/      Data seed aplikasi
    ui/           Jendela dan panel Swing
  test/java/      Automated test JUnit
docs/             PRD, arsitektur, dan dokumen proyek
pom.xml           Konfigurasi Maven dan dependensi
```

## Alur kerja branch dan push ke GitHub

### Sebelum mulai coding

Setiap anggota wajib membuat dan bekerja di branch sendiri. Jangan coding
langsung di `main` atau memakai branch milik anggota lain. Mulai dari root
repository dengan working tree bersih, lalu perbarui branch dasar:

```powershell
git switch main
git pull origin main
```

Setelah branch dasar terbaru aktif, buat branch pribadi sebelum mengubah file.
Pilih dan jalankan **satu** perintah yang sesuai dengan nama anggota (jangan
jalankan semua contoh):

```powershell
git switch -c fikri
```

Atau untuk anggota lain:

```powershell
git switch -c febri
```

```powershell
git switch -c satria
```

Periksa bahwa branch yang aktif benar sebelum mulai coding:

```powershell
git branch --show-current
```

Ganti `main` pada langkah sebelumnya jika nama branch dasar repository berbeda.
Jika branch pribadi sudah pernah dibuat, gunakan `git switch <nama-branch>`
(jangan membuat ulang dengan `-c`).

### Wajib dilakukan sebelum push

Setiap anggota wajib menjalankan pemeriksaan berikut secara lokal untuk
perubahan yang akan dikirim. Jangan mengandalkan hasil test anggota lain atau
hanya hasil build dari GitHub Actions.

1. Pastikan berada di branch pribadi yang benar dan perubahan sudah tersimpan:

   ```powershell
   git branch --show-current
   ```

2. Jalankan automated test dari root repository:

   ```powershell
   mvn clean test
   ```

   Pastikan hasilnya `BUILD SUCCESS` dan `Failures` serta `Errors` bernilai `0`.
   Jika gagal, jangan push; perbaiki error lalu jalankan kembali.

3. Jika source/UI berubah, jalankan GUI:

   ```powershell
   mvn compile exec:java
   ```

   Selesaikan uji manual yang relevan dari tabel di atas, lalu tutup aplikasi.

4. Periksa patch dan whitespace:

   ```powershell
   git status --short
   git diff --check
   git diff
   ```

   Pastikan tidak ada file sementara, output build, credential, atau perubahan
   yang bukan bagian dari pekerjaan.

5. Stage hanya file yang memang ingin dikirim. Periksa staged diff dan jalankan
   test sekali lagi jika ada perubahan setelah test terakhir:

   ```powershell
   git add <file-yang-diubah>
   git diff --cached --check
   git diff --cached
   mvn clean test
   ```

6. Setelah pemeriksaan lokal lulus, buat commit di branch pribadi dan push:

   ```powershell
   git commit -m "Jelaskan perubahan secara singkat"
   git push -u origin <nama-branch>
   ```

7. Buat Pull Request dari branch pribadi. Sertakan ringkasan perubahan, hasil
   `mvn clean test`, hasil uji GUI yang relevan, dan screenshot bila ada.
   Tinjau hasil CI dan selesaikan review sebelum merge.

**Jangan push perubahan yang gagal compile, memiliki test gagal, atau belum
ditinjau.** Jika ada commit baru atau perubahan tambahan setelah test, ulangi
langkah automated test sebelum push.

## Troubleshooting

- `mvn` tidak dikenali: pasang Maven dan pastikan `mvn` tersedia di `PATH`;
  tutup lalu buka kembali PowerShell.
- Versi Java salah: pastikan `JAVA_HOME` dan `PATH` menunjuk ke JDK 17 atau
  lebih baru, lalu periksa dengan `java -version`.
- Maven gagal mengunduh dependency: periksa koneksi internet/proxy lalu ulangi
  `mvn clean test`.
- GUI tidak muncul: pastikan menjalankan program pada sesi desktop, bukan
  terminal/headless. Lihat pesan error pada terminal.
- Test gagal: baca nama test dan pesan error yang Maven tampilkan. Jangan
  mengabaikan failure dengan menonaktifkan test atau memakai `-DskipTests`.
