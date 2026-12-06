# D11 Incident Response

Proyek ini adalah aplikasi desktop berbasis Java Swing yang dibuat untuk mensimulasikan alur kerja di dalam *Security Operations Center* (SOC). Lewat aplikasi ini, proses penanganan insiden keamanan siber bisa dipantau mulai dari laporan pertama kali masuk, perhitungan tingkat risikonya, pembagian tugas ke analis, sampai insiden tersebut benar-benar selesai ditangani.

## Gambaran Fitur

* **Pencatatan Laporan & Hitung Risiko (`BR-01`)**
  Setiap laporan insiden baru akan otomatis dihitung skor risikonya berdasarkan tingkat dampak (*impact*), kemungkinan kejadian (*likelihood*), dan bobot kategori ancamannya dengan rumus:
  $$\text{Skor Awal} = \text{Impact} \times \text{Likelihood} \times \text{Bobot Kategori}$$
  Dari angka ini, insiden akan dikelompokkan ke level `LOW`, `MEDIUM`, `HIGH`, atau `CRITICAL`. Sebelum laporan dikirim, pelapor juga bisa mengecek perkiraan risikonya terlebih dahulu lewat fitur pratinjau.

* **Antrean Prioritas (`KF-04`)**
  Laporan yang sudah masuk akan disusun ulang secara otomatis di halaman antrean agar insiden dengan tingkat urgensi paling tinggi dan waktu lapor paling awal selalu berada di urutan teratas. Tersedia juga kolom pencarian serta filter untuk memudahkan pencarian berdasarkan status, level risiko, atau kategori.

* **Pembagian Tugas ke Analis (`BR-02` & `BR-03`)**
  Untuk insiden yang sudah masuk kategori `CRITICAL`, penugasannya tidak bisa sembarangan—hanya analis dengan spesialisasi di kategori tersebut yang boleh menanganinya. Selain itu, satu analis dibatasi maksimal memegang 3 insiden aktif dalam waktu bersamaan. Kalau analis yang dipilih sedang penuh atau tidak sesuai syarat, sistem akan menolak dan memberikan rekomendasi analis lain yang tersedia.

* **Tindakan Penanganan & Log Riwayat (`BR-04`, `BR-05`, `BR-06`)**
  Analis yang bertugas bisa menjalankan tiga jenis tindakan (*Containment*, *Eradication*, dan *Recovery*) untuk menekan skor risiko insiden. Jika ditangani oleh analis spesialis, pengurangan skornya akan mendapat bonus tambahan. Begitu skornya turun ke batas aman, status insiden otomatis berubah menjadi `RESOLVED`, dan seluruh jejak aktivitasnya akan tersimpan rapi di log riwayat.

* **Generator Simulasi Insiden (`ScenarioGenerator`)**
  Bagi yang ingin menguji bagaimana aplikasi bekerja saat menerima banyak laporan sekaligus, tersedia fitur pembangkit insiden acak untuk mensimulasikan beban kerja harian di dalam SOC.

* **Dashboard & Penyimpanan Lokal (CSV)**
  Halaman dashboard menyajikan rangkuman kondisi terkini, mulai dari jumlah insiden aktif, insiden kritis, sebaran kategori ancaman, hingga tingkat keberhasilan penanganan. Seluruh data di dalam aplikasi langsung disimpan ke 5 berkas CSV lokal, lengkap dengan mekanisme *backup* otomatis apabila berkas lama terdeteksi rusak saat dibuka.

## Susunan Direktori

```
D11_IncidentResponse/
├── src/
│   ├── Main.java                 # Titik masuk utama untuk menjalankan GUI
│   ├── TestRunner.java           # Kumpulan skenario pengujian aturan bisnis
│   ├── exception/                # Penanganan error validasi dan penyimpanan CSV
│   ├── gui/                      # Komponen tampilan Java Swing untuk setiap peran
│   ├── model/                    # Kelas entitas, enum, serta logika aturan bisnis
│   ├── repository/               # Pengelolaan data di memori dan baca/tulis CSV
│   └── service/                  # Layanan utama aplikasi dan generator simulasi
└── README.md
```

## Cara Menjalankan Aplikasi

Sebelum memulai, pastikan **JDK 17** atau versi yang lebih baru sudah terpasang di perangkat Anda. Buka terminal di folder root `D11_IncidentResponse`, lalu jalankan perintah berikut secara berurutan:

**1. Kompilasi seluruh file Java**
```bash
javac -d out src/*.java src/exception/*.java src/model/*.java src/repository/*.java src/service/*.java src/gui/*.java
```

**2. Jalankan antarmuka aplikasi (GUI)**
```bash
java -cp out Main
```
Saat dijalankan pertama kali dalam kondisi folder data masih kosong, aplikasi akan otomatis membuatkan 5 profil analis dan 10 contoh insiden agar bisa langsung dicoba.

**3. Jalankan skenario pengujian (`TestRunner`)**
```bash
java -cp out TestRunner
```
Perintah ini digunakan untuk memastikan seluruh aturan bisnis (`BR-01` sampai `BR-06`), pengurutan antrean, hingga proses simpan-muat CSV berjalan sesuai harapan tanpa perlu membuka GUI.

## Pilihan Peran saat Login

Untuk mencoba alur kerja dari berbagai sudut pandang pengguna, halaman login menyediakan 4 peran yang bisa langsung dipilih:

* **Pelapor**: Membuat laporan insiden baru dan memantau daftar laporan yang sudah dikirim.
* **SOC Manager**: Melakukan triase awal, membagi atau mengalihkan tugas ke analis, mengatur daftar kategori ancaman, serta menutup insiden (`CLOSED`).
* **Security Analyst**: Menjalankan tindakan penanganan (*Containment*, *Eradication*, *Recovery*) pada insiden yang menjadi tanggung jawabnya.
* **Executive / Viewer**: Memantau ringkasan statistik dan kinerja tim lewat halaman Dashboard.