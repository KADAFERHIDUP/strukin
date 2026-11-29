package id.my.kadaferhidup.strukin.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Teks persis seperti yang dikeluarkan ML Kit dari foto struk asli di emulator Android 14, lengkap dengan
 * salah bacanya: qty "1" hilang, "330ML" terbaca "33OML", "-1" pada baris batal hilang, dan bulan
 * "11" terbaca "||" atau "1".
 */
class OcrNyataTest {
    private final PembacaStruk pembaca = new PembacaStruk();

    private Struk baca(String nama) throws IOException {
        try (InputStream in = OcrNyataTest.class.getResourceAsStream("/struk/" + nama)) {
            if (in == null) {
                throw new IOException("fixture tidak ada: " + nama);
            }
            return pembaca.baca(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
    }

    private static List<String> nama(Struk s) {
        List<String> n = new ArrayList<>();
        for (ItemStruk it : s.items()) {
            n.add(it.nama() + " x" + it.qty() + " = " + it.bersih());
        }
        return n;
    }

    @Test
    void qtyHilangDanBarangKantongTetapTerbaca22Nov() throws IOException {
        Struk s = baca("ocr-alfamart-22nov.txt");
        assertEquals(Toko.ALFAMART, s.toko());
        assertEquals(53_300L, s.total());
        assertEquals(4, s.items().size(), nama(s).toString());
        assertEquals("KP BRANDING (L)", s.items().get(3).nama());
        assertEquals(500L, s.items().get(3).bersih());
        assertEquals(33_200L, s.items().get(0).hargaSatuan(), "harga tidak boleh ikut masuk nama");
        assertTrue(s.cocok(), s.peringatan().toString());
        assertEquals(LocalDateTime.of(2026, 11, 22, 23, 36, 3), s.waktu());
        assertTrue(s.peringatan().isEmpty(), s.peringatan().toString());
    }

    @Test
    void barisBatalTanpaMinusSatuDanBulanTerpotong18Nov() throws IOException {
        Struk s = baca("ocr-alfamart-18nov.txt");
        assertEquals(38_000L, s.total());
        assertEquals(4, s.items().size(), nama(s).toString());
        assertEquals("TEBS COOL 330ML", s.items().get(0).nama(), "O di antara angka dibaca 0");
        assertEquals("GOLDA COF 200ML", s.items().get(2).nama());
        assertTrue(s.cocok(), s.peringatan().toString());
        // OCR membaca "18-1-2026"; nomor Bon W560-898-1811... menunjukkan tanggal 18 bulan 11.
        assertEquals(LocalDateTime.of(2026, 11, 18, 23, 17, 15), s.waktu());
    }

    @Test
    void bulanTerbacaGarisTegakDanQtyHilang09Nov() throws IOException {
        Struk s = baca("ocr-alfamart-09nov-qris.txt");
        assertEquals(51_300L, s.total());
        assertEquals(7, s.items().size(), nama(s).toString());
        assertEquals("CIMORY NSS240ML", s.items().get(2).nama());
        assertEquals(7_900L, s.items().get(2).bersih());
        assertEquals(14_500L, s.items().get(4).bersih());
        assertTrue(s.cocok(), s.peringatan().toString());
        assertEquals("QRIS", s.metodeBayar());
        assertEquals(LocalDateTime.of(2026, 11, 9, 22, 6, 37), s.waktu());
        assertTrue(s.peringatan().isEmpty(), s.peringatan().toString());
    }

    @Test
    void namaWarungDenganAngkaTidakDirusak() {
        Struk s = pembaca.baca("WARUNG BU ANI\nTgl 21/11/2026\nTeh Obeng 2 5.000 10.000\nKopi O 1 4.000 4.000\nTOTAL 14.000");
        assertEquals("Teh Obeng", s.items().get(0).nama());
        assertEquals("Kopi O", s.items().get(1).nama(), "huruf O yang berdiri sendiri bukan angka");
        assertTrue(s.cocok());
    }

    @Test
    void duaAngkaBedaTanpaQtyTidakDitebak() {
        // "PPN DPP 49,369 5,430" bukan barang; dua angka yang tidak berkelipatan tidak dijadikan qty.
        Struk s = pembaca.baca("TOKO MAJU\nTgl 21/11/2026\nSabun Mandi 3,500 7,000\nGula 1kg 15,000 14,000\nTOTAL 21,000");
        assertEquals(2, s.items().size(), nama(s).toString());
        assertEquals(2L, s.items().get(0).qty(), "7,000 / 3,500 = 2 meski angka qty hilang");
        assertTrue(s.items().get(1).perluCek());
    }

    @Test
    void strukManualHanyaTotalIkutStatistikKategori() {
        Struk manual = new Struk(Toko.TIDAK_DIKENAL, null, "Laundry Bersih", null, LocalDateTime.of(2026, 11, 21, 19, 30),
                new ArrayList<>(), 0, 49_500L, null, null, null, null, null, new ArrayList<>());
        Struk s = manual.denganBarangPengganti();
        assertEquals(1, s.items().size());
        assertEquals("Belanja di Laundry Bersih", s.items().get(0).nama());
        assertEquals(Kategori.JASA, s.items().get(0).kategori());
        assertTrue(s.cocok());
        assertEquals(49_500L, s.pengeluaran());
        assertTrue(s.denganBarangPengganti() == s, "struk yang sudah berisi barang tidak diubah");
    }

    @Test
    void dobelUntukTempatLainMembandingkanNamaTempat() {
        LocalDateTime w = LocalDateTime.of(2026, 11, 21, 19, 30);
        Struk laundry = new Struk(Toko.TIDAK_DIKENAL, null, "Laundry Bersih", null, w, new ArrayList<>(), 0, 20_000L,
                null, null, null, null, null, new ArrayList<>()).denganBarangPengganti();
        Struk warung = new Struk(Toko.TIDAK_DIKENAL, null, "Warung Bu Ani", null, w, new ArrayList<>(), 0, 20_000L,
                null, null, null, null, null, new ArrayList<>()).denganBarangPengganti();
        Struk laundryLagi = new Struk(Toko.TIDAK_DIKENAL, null, "laundry bersih ", null, w, new ArrayList<>(), 0, 20_000L,
                null, null, null, null, null, new ArrayList<>()).denganBarangPengganti();
        List<CatatanStruk> ada = new ArrayList<>();
        ada.add(new CatatanStruk(1, laundry));
        assertTrue(DeteksiDobel.cari(warung, ada).isEmpty(), "tempat beda bukan dobel");
        assertTrue(DeteksiDobel.cari(laundryLagi, ada).isPresent(), "tempat sama, total dan waktu sama: dobel");
    }
}
