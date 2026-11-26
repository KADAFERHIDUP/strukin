# Strukin

Aplikasi Android untuk mencatat belanja dari **struk Alfamart dan Indomaret**. Foto struknya,
lalu barang, harga, potongan, dan total masuk sendiri ke catatan belanja.

> Status: **tahap awal.** Modul inti (`struk-core`), yaitu pembaca struk dan logika semua fitur, sudah jadi dan teruji.
> Aplikasi Android (kamera, OCR, penyimpanan, layar) sedang dibangun.

## Fitur

Logika semua fitur di bawah sudah ada di `struk-core` dan teruji. Layar Android-nya menyusul.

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
app/          Aplikasi Android (Kotlin, Jetpack Compose) — menyusul
```

## Cara kerja pembaca struk

1. Kenali toko dari baris kepala (tahan salah OCR seperti `lNDOMARET`).
2. Cari tanggal dan jam dalam format `24.11.26-19:24`, `22-11-2026 08:10:43`, atau `20/11/2026 21:02`.
3. Baca baris barang `NAMA QTY HARGA SUBTOTAL`, termasuk yang nama dan angkanya terpisah dua baris.
4. Tempelkan baris `HEMAT` / `DISKON` / `Disc.` ke barang di atasnya.
5. Baca ringkasan: `TOTAL`, `Total Belanja`, `TUNAI`, `KEMBALI`, `QRIS`, `TOTAL ITEM`.
6. Cocokkan jumlah barang dengan total. Jika beda, tulis peringatan berisi selisihnya
   supaya pengguna tahu harus mengecek apa.

## Menjalankan tes

```bash
./gradlew :struk-core:test
```

Ada 34 tes: pembaca struk (format Indomaret dan Alfamart, salah baca OCR, selisih, masukan raksasa) dan semua fitur.

Struk yang dipakai tes ada di `struk-core/src/test/resources/struk/`. Semuanya **buatan** yang meniru
tata letak umum struk Alfamart dan Indomaret, bukan struk asli.

## Lisensi

MIT © 2026 Ahmad Umraithi

Strukin tidak berafiliasi dengan PT Indomarco Prismatama (Indomaret) maupun
PT Sumber Alfaria Trijaya Tbk (Alfamart). Nama toko dipakai hanya untuk mengenali struk.
