# Strukin

**[Unduh APK 0.4.0](https://github.com/KADAFERHIDUP/strukin/releases/tag/v0.4.0)** ·
[Coba prototype di Figma](https://www.figma.com/proto/6x3Hw5bXjoX5dZMMY3lqeA/Strukin?node-id=2-41&starting-point-node-id=2%3A41&scaling=scale-down)

*An Android app that reads receipts offline and tracks income and expenses. Built with Kotlin, Jetpack Compose, and ML Kit.*

![Empat layar Strukin: Beranda, Pindai, Riwayat, dan Statistik mode gelap](docs/tampilan.png)

Aplikasi Android untuk mencatat uang masuk dan keluar dari **struk apa saja**: Alfamart, Indomaret, warung, rumah makan,
laundry, SPBU, apotek, tagihan listrik/air, toko baju, sampai struk ATM. Foto struknya, lalu barang, harga,
potongan, pajak, dan total masuk sendiri ke catatan.

> Status: **versi 0.4.0.** Modul inti teruji dengan struk Alfamart asli dan 9 jenis struk lain. Setiap push,
> GitHub Actions membangun APK lalu menjalankannya di emulator Android 14 dan Android 11: OCR sungguhan pada foto struk asli,
> penyimpanan data, dan alur layar utama. APK-nya ada di halaman Releases.

## Struk yang dikenali

| Jenis | Contoh | Yang dicatat |
|---|---|---|
| Minimarket | Alfamart, Indomaret | Barang per baris, HEMAT/DISKON, baris batal, QRIS |
| Rumah makan & kafe | Kedai, warung makan | Menu, plus pajak/PB1 dan service yang dicocokkan dengan total |
| Laundry | Kiloan, satuan | `Cuci Setrika 3 KG`, kategori Jasa |
| SPBU | Pertamina, Shell | Liter dan jenis BBM, kategori BBM |
| Apotek | Obat, vitamin | Kategori Kesehatan |
| Tagihan | Token PLN, PDAM, BPJS | Nominal tagihan dan biaya admin |
| Toko lain | Baju, bangunan, warung | Barang jika ada, atau cukup total dan nama tempat |
| ATM & bank | Tarik tunai, transfer, setor | Nominal dan biaya admin |

**Uang pindah tidak dihitung belanja.** Tarik tunai, transfer, dan setoran tetap tersimpan di riwayat, tapi
tidak masuk total pengeluaran, anggaran, atau statistik kategori: uang tunai yang ditarik baru menjadi
pengeluaran saat dibelanjakan (struk belanjanya dicatat sendiri). Biaya admin bank tetap dihitung pengeluaran.
Saldo di struk ATM tidak pernah dibaca.

## Fitur

Logika semua fitur ada di `struk-core` dan teruji; layarnya ada di modul `app`.

| Fitur | Isi |
|---|---|
| Pindai struk | OCR offline di HP (Google ML Kit), lalu dibaca `PembacaStruk` |
| Pindai beberapa sekaligus | Pilih sampai 10 foto dari galeri, diperiksa satu per satu (simpan atau lewati) |
| Pemasukan & sisa uang | Gaji, uang saku, jualan; sisa = pemasukan − belanja bulan itu (`Pemasukan`, `SisaUang`) |
| Laporan bulanan PDF | Ringkasan, pemasukan, kategori, tempat, anggaran, dan semua struk (`LaporanBulan`) |
| Notifikasi anggaran | Kabar saat anggaran terpakai 80% dan saat lewat batas, sekali per ambang (`Anggaran.ambangBaru`) |
| Mode gelap | Ikuti HP, terang, atau gelap |
| Periksa hasil | Tanda pada angka yang tidak konsisten dan selisih terhadap total struk |
| Sakelar pengeluaran/pemasukan | Di Beranda dan Riwayat, satu ketukan |
| Grafik arus uang | Pemasukan dan pengeluaran per jam, per tanggal, atau per bulan (`ArusUang`) |
| Riwayat | Dikelompokkan per tanggal; saringan per jenis tempat: minimarket, makan, bensin, laundry & jasa, apotek, tagihan, ATM & bank (`JenisTempat`) |
| Tanggal & jam | Dipilih dari kalender dan jam, juga untuk pemasukan |
| Statistik | Per hari, bulan, atau tahun: per jenis tempat dan kategori (`RingkasanBulan`) |
| Pantau harga | Riwayat harga tiap barang dan toko yang terakhir paling murah (`PantauHarga`) |
| Anggaran | Batas per kategori atau total, peringatan di 80% dan saat lewat (`Anggaran`) |
| Total hemat | Jumlah potongan HEMAT/DISKON per bulan |
| Deteksi struk dobel | Toko, total, dan menit yang sama ditolak sebelum tersimpan (`DeteksiDobel`) |
| Kunci aplikasi | PIN 6 angka (PBKDF2, salt acak, jeda makin lama jika salah) + sidik jari (`KunciPin`) |
| Daftar belanja | Barang rutin yang diperkirakan waktunya dibeli lagi (`BeliLagi`) |
| Pola belanja | Kalimat kebiasaan, hanya jika data cukup dan polanya jelas (`PolaBelanja`) |
| Patungan | Bagi satu struk ke beberapa orang, pas sampai rupiah terakhir (`Patungan`) |
| Ekspor | CSV untuk Excel/Sheets, aman dari formula injection (`EksporCsv`) |
| Cadangan | File terenkripsi AES-256-GCM dengan sandi pengguna, termasuk pemasukan (`Cadangan`) |
| Toko kamu | Toko yang pernah dikunjungi + cari terdekat (SPBU, ATM, apotek, laundry, ...) di aplikasi peta (`TokoKamu`) |
| Widget | Belanja bulan ini, sisa anggaran, tombol pindai |

## Keamanan dan privasi

Struk belanja memuat kebiasaan dan lokasi belanja seseorang, jadi Strukin dirancang tanpa server:

- **Tanpa izin internet dan tanpa akun.** Foto dan teks struk diproses di HP. Tidak ada server yang bisa bocor.
- **Peta tanpa izin lokasi.** "Indomaret terdekat" membuka tautan `geo:` di aplikasi Google Maps;
  lokasi dibaca Maps, bukan Strukin.
- **Pengganti login/cloud: cadangan terenkripsi.** Pengguna membuat file cadangan dengan sandinya sendiri
  (PBKDF2-SHA256 210.000 iterasi + AES-256-GCM, kepala file ikut diautentikasi), lalu menyimpannya sendiri
  lewat pemilih file Android ke Google Drive, WhatsApp, atau flashdisk. Aplikasi tidak pernah mengunggah apa pun.
- **Cadangan otomatis Android hanya untuk pindah HP langsung,** tidak ke cloud
  (`dataExtractionRules`: cloud-backup dikecualikan, device-transfer diizinkan).
- **Kunci aplikasi:** PIN tidak disimpan, hanya hash-nya; 5 kali salah terkunci 30 detik, berlipat sampai 1 jam.
  Opsi `FLAG_SECURE` supaya layar tidak bisa di-screenshot atau tampil di daftar aplikasi terakhir.
- **Masukan dibatasi:** teks OCR maksimal 20.000 karakter dan 400 baris, nominal di atas Rp1 miliar dianggap
  salah baca, file cadangan maksimal 64 MB dengan iterasi PBKDF2 dibatasi, dan semua regex linear.
- **Uang selalu `long` rupiah,** tidak pernah `double`, dengan `Math.addExact` untuk mencegah overflow diam-diam.
- **Kompatibel Android 8+ (minSdk 26):** `struk-core` sengaja tidak memakai API Java yang belum ada di Android lama
  (`List.of`, `Stream.toList`, `String.isBlank`, `URLEncoder.encode(…, Charset)`); CI memeriksanya.

## Struktur

```
struk-core/   Inti aplikasi, Java 17 murni tanpa dependensi Android
  PembacaStruk   teks OCR → Struk (toko, waktu, barang, total, peringatan)
  Kategori       tebakan kategori dari nama barang
  Angka, Rupiah  membaca dan menulis nominal rupiah
  (dan lainnya)  satu kelas per fitur, lihat tabel Fitur
  SusunBaris     menyusun potongan OCR menjadi baris struk berdasarkan posisinya
app/          Aplikasi Android (Kotlin, Jetpack Compose, minSdk 26)
  ocr/           ML Kit Text Recognition (model ikut di APK, offline)
  data/          penyimpanan JSON dengan AtomicFile di memori internal aplikasi
  ui/            semua layar
  widget/        widget layar utama
```

## Memasang di HP

1. Buka [halaman rilis 0.4.0](https://github.com/KADAFERHIDUP/strukin/releases/tag/v0.4.0) di HP Android 8 atau lebih baru.
2. Unduh `Strukin-0.4.0.apk`, lalu buka.
3. Izinkan "pasang dari sumber ini" jika diminta.

Untuk merilis versi baru: naikkan `versionName`, tulis catatannya di `docs/rilis/<versi>.md`, lalu gabungkan ke `main`.
`.github/workflows/rilis.yml` yang membangun APK dan membuat halaman rilisnya.

Atau build sendiri di Android Studio: buka folder repo, tunggu Gradle selesai, lalu Run `app`.

### Izin yang dipakai

Satu-satunya izin yang ditanyakan adalah **notifikasi** (Android 13+), dan itu pun hanya saat pengguna
menyalakan "Notifikasi" di halaman Anggaran. Di layar kunci, notifikasi hanya bertuliskan
"Kabar anggaran"; nominalnya baru terlihat setelah HP dibuka.

Kamera dibuka lewat aplikasi kamera bawaan HP, foto dipilih lewat pemilih foto Android, dan laporan PDF
disimpan lewat pemilih file, jadi Strukin tidak perlu izin kamera, penyimpanan, lokasi, maupun internet.
CI menolak build jika APK tiba-tiba meminta izin internet, lokasi, kamera, atau penyimpanan.

## Cara kerja pembaca struk

1. Kenali toko dari baris kepala (tahan salah OCR seperti `lNDOMARET`) dan jenis struknya (ATM, SPBU,
   laundry, apotek, rumah makan, tagihan, atau umum). Untuk toko lain, nama tempat diambil dari baris atas.
2. Cari tanggal dan jam dalam format `24.11.26-19:24`, `22-11-2026 08:10:43`, `20/11/2026 21:02`,
   `2026-11-21`, atau `21 Nov 2026`.
3. Baca baris barang `NAMA QTY HARGA SUBTOTAL`, termasuk yang nama dan angkanya terpisah dua baris.
4. Tempelkan baris `HEMAT` / `DISKON` / `Disc.` ke barang di atasnya.
5. Baca ringkasan: `TOTAL`, `Total Belanja`, `TUNAI`, `KEMBALI`, `QRIS`, `TOTAL ITEM`.
6. Baris batal (`KP BRANDING (M) -1 200 -200`) mengurangi barang yang sama di atasnya.
7. Struk tanpa `Total Belanja` memakai jumlah di baris `Total Item` dikurangi `Total Disc.`.
8. Cocokkan jumlah barang dengan total, serta tunai − total dengan kembalian. Jika beda, tulis
   peringatan berisi selisihnya supaya pengguna tahu harus mengecek apa.

## Menjalankan tes

```bash
./gradlew :struk-core:test                 # 69 tes logika, tanpa Android
./gradlew :app:connectedDebugAndroidTest   # di HP atau emulator yang tersambung
```

`struk-core` punya 69 tes, termasuk 4 struk Alfamart asli (Batuphat, November 2026) dan 9 jenis struk lain
(ATM BSI, transfer BRI, laundry, SPBU, rumah makan dengan PB1, apotek, token PLN, toko baju, warung).
`OcrNyataTest` memakai teks persis keluaran ML Kit dari foto struk asli, lengkap dengan salah bacanya
(qty hilang, `33OML`, bulan `||`), supaya pembaca tahan terhadap OCR sungguhan.

Tes di HP/emulator (`app/src/androidTest`):

- `OcrStrukAsliTest`: ML Kit membaca 4 foto struk Alfamart asli, lalu total, jumlah barang, dan tanggalnya dicek.
- `DataTest`: simpan dan muat ulang struk, pemasukan, dan pengaturan; file data yang rusak disalin, tidak ditimpa.
- `LaporanPdfTest`: laporan benar-benar menjadi PDF yang bisa dibuka, dan berpindah halaman saat struknya banyak.
- `AlurAplikasiTest`: pembuka, isi manual, simpan, deteksi struk dobel, struk kosong ditolak, semua tab dan
  menu Lainnya, pembuatan PIN (PIN lemah ditolak), pemasukan dan sisa uang, mode gelap, pindai dua foto
  sekaligus, notifikasi saat anggaran lewat batas, pemilih tanggal dan jam, serta cuplikan semua layar
  utama berisi data contoh (artefak `cuplikan/` di CI).

Struk tes ada di `struk-core/src/test/resources/struk/`. File `alfamart-asli-*` diketik ulang dari struk asli
(nama kasir disamarkan); sisanya struk buatan yang meniru tata letak Indomaret dan Alfamart.

## Lisensi

MIT © 2026 Ahmad Umraithi

Strukin tidak berafiliasi dengan PT Indomarco Prismatama (Indomaret) maupun
PT Sumber Alfaria Trijaya Tbk (Alfamart). Nama toko dipakai hanya untuk mengenali struk.
