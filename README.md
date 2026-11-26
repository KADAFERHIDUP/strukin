# Strukin

Aplikasi Android untuk mencatat belanja dari **struk Alfamart dan Indomaret**. Foto struknya,
lalu barang, harga, potongan, dan total masuk sendiri ke catatan belanja.

> Status: **versi 0.1 (uji coba).** Modul inti sudah teruji dengan struk Alfamart asli. Aplikasi Android
> dibangun otomatis oleh GitHub Actions; APK-nya bisa diunduh dari tab Actions.

## Fitur

Logika semua fitur ada di `struk-core` dan teruji; layarnya ada di modul `app`.

| Fitur | Isi |
|---|---|
| Pindai struk | OCR offline di HP (Google ML Kit), lalu dibaca `PembacaStruk` |
| Periksa hasil | Tanda pada angka yang tidak konsisten dan selisih terhadap total struk |
| Riwayat & statistik | Belanja per bulan, per toko, per kategori (`RingkasanBulan`) |
| Pantau harga | Riwayat harga tiap barang dan toko yang terakhir paling murah (`PantauHarga`) |
| Anggaran | Batas per kategori atau total, peringatan di 80% dan saat lewat (`Anggaran`) |
| Total hemat | Jumlah potongan HEMAT/DISKON per bulan |
| Deteksi struk dobel | Toko, total, dan menit yang sama ditolak sebelum tersimpan (`DeteksiDobel`) |
| Kunci aplikasi | PIN 6 angka (PBKDF2, salt acak, jeda makin lama jika salah) + sidik jari (`KunciPin`) |
| Daftar belanja | Barang rutin yang diperkirakan waktunya dibeli lagi (`BeliLagi`) |
| Pola belanja | Kalimat kebiasaan, hanya jika data cukup dan polanya jelas (`PolaBelanja`) |
| Patungan | Bagi satu struk ke beberapa orang, pas sampai rupiah terakhir (`Patungan`) |
| Ekspor | CSV untuk Excel/Sheets, aman dari formula injection (`EksporCsv`) |
| Cadangan | File terenkripsi AES-256-GCM dengan sandi pengguna (`Cadangan`) |
| Toko kamu | Toko yang pernah dikunjungi + tautan ke aplikasi peta (`TokoKamu`) |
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

1. Buka tab **Actions** di repo ini, pilih run CI terbaru yang hijau.
2. Unduh artefak **strukin-debug-apk**, ekstrak, lalu buka `app-debug.apk` di HP Android 8 atau lebih baru.
3. Izinkan "pasang dari sumber ini" jika diminta.

Atau build sendiri di Android Studio: buka folder repo, tunggu Gradle selesai, lalu Run `app`.

### Izin yang dipakai

Tidak ada izin berbahaya sama sekali. Kamera dibuka lewat aplikasi kamera bawaan HP dan foto dipilih
lewat pemilih foto Android, jadi Strukin tidak perlu izin kamera, penyimpanan, lokasi, maupun internet.
CI menolak build jika APK tiba-tiba meminta izin internet, lokasi, kamera, atau penyimpanan.

## Cara kerja pembaca struk

1. Kenali toko dari baris kepala (tahan salah OCR seperti `lNDOMARET`).
2. Cari tanggal dan jam dalam format `24.11.26-19:24`, `22-11-2026 08:10:43`, atau `20/11/2026 21:02`.
3. Baca baris barang `NAMA QTY HARGA SUBTOTAL`, termasuk yang nama dan angkanya terpisah dua baris.
4. Tempelkan baris `HEMAT` / `DISKON` / `Disc.` ke barang di atasnya.
5. Baca ringkasan: `TOTAL`, `Total Belanja`, `TUNAI`, `KEMBALI`, `QRIS`, `TOTAL ITEM`.
6. Baris batal (`KP BRANDING (M) -1 200 -200`) mengurangi barang yang sama di atasnya.
7. Struk tanpa `Total Belanja` memakai jumlah di baris `Total Item` dikurangi `Total Disc.`.
8. Cocokkan jumlah barang dengan total, serta tunai − total dengan kembalian. Jika beda, tulis
   peringatan berisi selisihnya supaya pengguna tahu harus mengecek apa.

## Menjalankan tes

```bash
./gradlew :struk-core:test
```

Ada 40 tes, termasuk 4 struk Alfamart asli (Batuphat, November 2026): diskon per barang, baris batal, struk tanpa Total Belanja, dan QRIS.

Struk tes ada di `struk-core/src/test/resources/struk/`. File `alfamart-asli-*` diketik ulang dari struk asli
(nama kasir disamarkan); sisanya struk buatan yang meniru tata letak Indomaret dan Alfamart.

## Lisensi

MIT © 2026 Ahmad Umraithi

Strukin tidak berafiliasi dengan PT Indomarco Prismatama (Indomaret) maupun
PT Sumber Alfaria Trijaya Tbk (Alfamart). Nama toko dipakai hanya untuk mengenali struk.
