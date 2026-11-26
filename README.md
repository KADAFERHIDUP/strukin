# Strukin

Aplikasi Android untuk mencatat belanja dari **struk Alfamart dan Indomaret**. Foto struknya,
lalu barang, harga, potongan, dan total masuk sendiri ke catatan belanja.

> Status: **tahap awal.** Modul pembaca struk (`struk-core`) sudah jadi dan teruji.
> Aplikasi Android (kamera, OCR, penyimpanan, layar) sedang dibangun.

## Fitur yang direncanakan

- Pindai struk dengan kamera, langsung di HP (OCR offline dengan Google ML Kit)
- Baca otomatis: toko, tanggal dan jam, barang, jumlah, harga, potongan, total, tunai, kembalian, metode bayar
- Layar periksa sebelum menyimpan, dengan tanda pada angka yang tidak konsisten
- Riwayat struk per bulan, pencarian per toko atau nama barang
- Statistik: belanja per bulan, per toko, per kategori, dan barang yang paling sering dibeli
- Anggaran bulanan dan ekspor CSV

## Keamanan dan privasi

Struk belanja memuat kebiasaan dan lokasi belanja seseorang, jadi Strukin dirancang tanpa server:

- **Tanpa akun dan tanpa internet.** Foto dan teks struk diproses di HP dan tidak pernah dikirim ke mana pun.
- Data disimpan di penyimpanan internal aplikasi, tidak bisa dibaca aplikasi lain.
- Pembaca struk menolak masukan yang tidak wajar: teks dibatasi 20.000 karakter dan 400 baris,
  nominal di atas Rp1 miliar dianggap salah baca, dan semua pola regex linear sehingga tidak bisa dibuat macet.
- Uang selalu disimpan sebagai bilangan bulat rupiah (`long`), tidak pernah `double`.

## Struktur

```
struk-core/   Pembaca teks struk, Java 17 murni tanpa dependensi Android
  PembacaStruk   teks OCR → Struk (toko, waktu, barang, total, peringatan)
  Kategori       tebakan kategori dari nama barang
  Angka, Rupiah  membaca dan menulis nominal rupiah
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

Struk yang dipakai tes ada di `struk-core/src/test/resources/struk/`. Semuanya **buatan** yang meniru
tata letak umum struk Alfamart dan Indomaret, bukan struk asli.

## Lisensi

MIT © 2026 Ahmad Umraithi

Strukin tidak berafiliasi dengan PT Indomarco Prismatama (Indomaret) maupun
PT Sumber Alfaria Trijaya Tbk (Alfamart). Nama toko dipakai hanya untuk mengenali struk.
