package id.my.kadaferhidup.strukin.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class PembacaStrukTest {
    private final PembacaStruk pembaca = new PembacaStruk();

    private static String struk(String nama) throws IOException {
        try (InputStream in = PembacaStrukTest.class.getResourceAsStream("/struk/" + nama)) {
            if (in == null) {
                throw new IOException("fixture tidak ada: " + nama);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void indomaretTunaiTerbacaLengkapDanCocok() throws IOException {
        Struk s = pembaca.baca(struk("indomaret-tunai.txt"));

        assertEquals(Toko.INDOMARET, s.toko());
        assertEquals("JL. MERDEKA NO. 10 LHOKSEUMAWE", s.alamat());
        assertEquals(LocalDateTime.of(2026, 11, 24, 19, 24), s.waktu());
        assertEquals(6, s.items().size());
        assertEquals("AQUA 600ML", s.items().get(0).nama());
        assertEquals(2L, s.items().get(0).qty());
        assertEquals(3_500L, s.items().get(0).hargaSatuan());
        assertEquals(7_000L, s.items().get(0).subtotal());
        assertEquals(Kategori.MINUMAN, s.items().get(0).kategori());
        assertEquals(Kategori.MAKANAN_INSTAN, s.items().get(1).kategori());
        assertEquals(Kategori.SUSU_BAYI, s.items().get(2).kategori());
        assertEquals(Kategori.MAKANAN, s.items().get(3).kategori());
        assertEquals(1_000L, s.items().get(4).potongan(), "HEMAT menempel ke teh di atasnya");
        assertEquals(1_000L, s.items().get(5).potongan(), "DISKON menempel ke permen di atasnya");
        assertEquals(58_400L, s.total());
        assertEquals(58_400L, s.jumlahHitung());
        assertTrue(s.cocok());
        assertEquals(2_000L, s.totalPotongan());
        assertEquals(100_000L, s.tunai());
        assertEquals(41_600L, s.kembali());
        assertEquals("Tunai", s.metodeBayar());
        assertEquals(6, s.jumlahItemTertulis());
        assertTrue(s.peringatan().isEmpty(), "struk bersih tidak boleh berperingatan: " + s.peringatan());
    }

    @Test
    void alfamartQrisDenganNamaDanAngkaBedaBaris() throws IOException {
        Struk s = pembaca.baca(struk("alfamart-qris.txt"));

        assertEquals(Toko.ALFAMART, s.toko());
        assertEquals("JL. PASE NO. 5", s.alamat());
        assertEquals(LocalDateTime.of(2026, 11, 22, 8, 10, 43), s.waktu());
        assertEquals(3, s.items().size());
        assertEquals("CHITATO SAPI PGG 68G", s.items().get(0).nama());
        assertEquals(Kategori.CAMILAN, s.items().get(0).kategori());
        assertEquals("MIZONE LYCHEE 500ML", s.items().get(1).nama());
        assertEquals(2L, s.items().get(1).qty());
        assertEquals(1_800L, s.items().get(1).potongan());
        assertEquals(Kategori.KEBUTUHAN_RUMAH, s.items().get(2).kategori());
        assertEquals(31_700L, s.total());
        assertTrue(s.cocok());
        assertEquals("Qris", s.metodeBayar());
        assertNull(s.tunai());
        assertTrue(s.peringatan().isEmpty(), s.peringatan().toString());
    }

    @Test
    void hurufOcrYangTertukarDenganAngkaDiperbaiki() throws IOException {
        Struk s = pembaca.baca(struk("indomaret-ocr-kotor.txt"));

        assertEquals(Toko.INDOMARET, s.toko(), "lNDOMARET (huruf l) tetap dikenali");
        assertEquals(LocalDateTime.of(2026, 11, 20, 21, 2), s.waktu());
        assertEquals(2, s.items().size());
        assertEquals(4_500L, s.items().get(0).subtotal());
        assertEquals(9_300L, s.items().get(1).subtotal());
        assertEquals(13_800L, s.total());
        assertTrue(s.cocok());
    }

    @Test
    void selisihDanBarangTidakKonsistenDiberiPeringatan() throws IOException {
        Struk s = pembaca.baca(struk("alfamart-selisih.txt"));

        assertEquals(Toko.ALFAMART, s.toko());
        assertEquals(2, s.items().size());
        assertTrue(s.items().get(0).perluCek(), "2 × 10.500 bukan 20.000");
        assertFalse(s.items().get(1).perluCek());
        assertFalse(s.cocok());
        assertEquals(41_000L, s.totalDipakai(), "total tertulis tetap dipakai");
        assertEquals(15_000L, s.selisih().getAsLong());
        assertTrue(s.peringatan().stream().anyMatch(p -> p.contains("perlu dicek")), s.peringatan().toString());
        assertTrue(s.peringatan().stream().anyMatch(p -> p.contains("Rp15.000")), s.peringatan().toString());
    }

    @Test
    void teksKosongTidakMelemparDanMemintaFotoUlang() {
        for (String kosong : new String[] {null, "", "   \n\n  "}) {
            Struk s = pembaca.baca(kosong);
            assertEquals(Toko.TIDAK_DIKENAL, s.toko());
            assertTrue(s.items().isEmpty());
            assertEquals(1, s.peringatan().size());
            assertTrue(s.peringatan().get(0).contains("Coba foto ulang"));
        }
    }

    @Test
    void tokoLainTetapDibacaTetapiDitandai() {
        Struk s = pembaca.baca("WARUNG BERKAH\n01/11/2026 10:00\nGULA PASIR 1KG 1 18,000 18,000\nTOTAL 18,000");
        assertEquals(Toko.TIDAK_DIKENAL, s.toko());
        assertEquals(1, s.items().size());
        assertTrue(s.cocok());
        assertTrue(s.peringatan().stream().anyMatch(p -> p.contains("Toko tidak dikenali")));
    }

    @Test
    void totalTidakTerbacaMemakaiHasilHitung() {
        Struk s = pembaca.baca("INDOMARET\n05.11.26-07:30\nAQUA 600ML 1 3,500 3,500\nROTI 1 5,000 5,000");
        assertNull(s.total());
        assertEquals(8_500L, s.totalDipakai());
        assertTrue(s.peringatan().stream().anyMatch(p -> p.contains("Total tidak terbaca")));
    }

    @Test
    void potonganTanpaBarangDiatasnyaMasukPotonganUmum() {
        Struk s = pembaca.baca("ALFAMART\n01-11-2026 09:00\nVOUCHER -5,000\nBERAS 5KG 1 70,000 70,000\nTOTAL 65,000");
        assertEquals(5_000L, s.potonganLain());
        assertEquals(65_000L, s.jumlahHitung());
        assertTrue(s.cocok());
    }

    @Test
    void npwpDanKodeTidakDianggapTanggalAtauBarang() {
        Struk s = pembaca.baca("INDOMARET\nNPWP: 01.337.994.6-092.000\nKASIR 1234\n10.11.26-12:00\n"
                + "TELUR AYAM 1 28,000 28,000\nTOTAL 28,000");
        assertEquals(LocalDateTime.of(2026, 11, 10, 12, 0), s.waktu());
        assertEquals(1, s.items().size());
        assertEquals("TELUR AYAM", s.items().get(0).nama());
    }

    @Test
    void tunaiKembalianYangTidakCocokDiperingatkan() {
        Struk s = pembaca.baca("INDOMARET\n10.11.26-12:00\nTELUR 1 28,000 28,000\nTOTAL 28,000\n"
                + "TUNAI 50,000\nKEMBALI 12,000");
        assertTrue(s.peringatan().stream().anyMatch(p -> p.contains("kembalian")), s.peringatan().toString());
    }

    @Test
    void tanggalTidakValidDiabaikan() {
        Struk s = pembaca.baca("ALFAMART\n31-02-2026 10:00\nTEH 1 3,000 3,000\nTOTAL 3,000");
        assertNull(s.waktu());
        assertTrue(s.peringatan().stream().anyMatch(p -> p.contains("Tanggal transaksi tidak terbaca")));
    }

    @Test
    void masukanRaksasaDipotongDanCepat() {
        StringBuilder sb = new StringBuilder("INDOMARET\n");
        for (int i = 0; i < 5_000; i++) {
            sb.append("A".repeat(50)).append(" 1 1,000 1,000\n");
        }
        sb.append("9".repeat(100_000)).append(".,".repeat(20_000));
        long mulai = System.nanoTime();
        Struk s = pembaca.baca(sb.toString());
        long ms = (System.nanoTime() - mulai) / 1_000_000;
        assertTrue(ms < 2_000, "harus selesai cepat, butuh " + ms + " ms");
        assertTrue(s.items().size() < PembacaStruk.MAKS_BARIS);
        assertTrue(s.peringatan().stream().anyMatch(p -> p.contains("terlalu")));
    }

    @Test
    void nominalRaksasaDitolakBukanOverflow() {
        Struk s = pembaca.baca("INDOMARET\nBARANG ANEH 1 9,999,999,999 9,999,999,999\nTOTAL 1,000");
        assertTrue(s.items().isEmpty(), "nominal di atas Rp1 miliar dianggap salah baca");
    }
}
