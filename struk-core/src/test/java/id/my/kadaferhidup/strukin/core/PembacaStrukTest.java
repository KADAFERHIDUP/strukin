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
        assertEquals("QRIS", s.metodeBayar());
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
        assertEquals("Warung Berkah", s.namaTampil());
        assertEquals(1, s.items().size());
        assertTrue(s.cocok());
        assertTrue(s.peringatan().isEmpty(), s.peringatan().toString());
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

    // ---------- Struk Alfamart asli (Batuphat, November 2026) ----------

    @Test
    void alfamartAsliDenganDiskonDanTotalBelanja() throws IOException {
        Struk s = pembaca.baca(struk("alfamart-asli-22nov.txt"));
        assertEquals(Toko.ALFAMART, s.toko());
        assertEquals("BATUPHAT LHOKS", s.cabang());
        assertEquals("Alfamart Batuphat Lhoks", s.namaTampil());
        assertEquals("JL. LINTAS MEDAN - BANDA ACEH MUARA SATU", s.alamat());
        assertEquals(LocalDateTime.of(2026, 11, 22, 23, 36, 3), s.waktu());
        assertEquals(4, s.items().size());
        assertEquals("BVITA GVA 1L", s.items().get(0).nama());
        assertEquals(Kategori.MINUMAN, s.items().get(0).kategori());
        assertEquals(1_800L, s.items().get(1).potongan(), "Disc. menempel ke kacang Garuda");
        assertEquals(Kategori.CAMILAN, s.items().get(1).kategori());
        assertEquals(3L, s.items().get(2).qty());
        assertEquals(Kategori.MAKANAN_INSTAN, s.items().get(2).kategori());
        assertEquals(Kategori.KEBUTUHAN_RUMAH, s.items().get(3).kategori());
        assertEquals(53_300L, s.total());
        assertTrue(s.cocok());
        assertEquals(100_000L, s.tunai());
        assertEquals(46_700L, s.kembali());
        assertEquals(4, s.jumlahItemTertulis());
        assertEquals(9_109L, s.poinMember());
        assertTrue(s.peringatan().isEmpty(), s.peringatan().toString());
    }

    @Test
    void alfamartAsliTanpaTotalBelanjaDanAdaBarisBatal() throws IOException {
        Struk s = pembaca.baca(struk("alfamart-asli-18nov.txt"));
        assertEquals(4, s.items().size(), "kantong yang dibatalkan (-1) hilang");
        assertEquals("SRBJADI TWR PTH", s.items().get(3).nama());
        assertEquals(Kategori.MAKANAN, s.items().get(3).kategori());
        assertEquals(Kategori.SUSU_BAYI, s.items().get(1).kategori());
        assertEquals(38_000L, s.total(), "diambil dari baris Total Item");
        assertTrue(s.cocok());
        assertEquals(0L, s.kembali());
        assertEquals(LocalDateTime.of(2026, 11, 18, 23, 17, 15), s.waktu());
        assertTrue(s.peringatan().isEmpty(), s.peringatan().toString());
    }

    @Test
    void alfamartAsliSederhana() throws IOException {
        Struk s = pembaca.baca(struk("alfamart-asli-12nov.txt"));
        assertEquals(3, s.items().size());
        assertEquals(16_900L, s.total());
        assertTrue(s.cocok());
        assertEquals(18_000L, s.tunai());
        assertEquals(1_100L, s.kembali());
        assertEquals(8_862L, s.poinMember());
        assertTrue(s.peringatan().isEmpty(), s.peringatan().toString());
    }

    @Test
    void alfamartAsliQrisDenganDuaDiskon() throws IOException {
        Struk s = pembaca.baca(struk("alfamart-asli-09nov-qris.txt"));
        assertEquals(7, s.items().size());
        assertEquals(600L, s.items().get(2).potongan());
        assertEquals(5_200L, s.items().get(4).potongan());
        assertEquals(Kategori.SUSU_BAYI, s.items().get(4).kategori(), "FF SKM = susu kental manis");
        assertEquals(51_300L, s.total());
        assertEquals(5_800L, s.totalPotongan());
        assertTrue(s.cocok());
        assertEquals("QRIS", s.metodeBayar());
        assertNull(s.tunai());
        assertTrue(s.peringatan().isEmpty(), s.peringatan().toString());
    }

    @Test
    void totalItemSajaTanpaKembalianYangCocokDiperingatkan() {
        Struk s = pembaca.baca("ALFAMART\n01-11-2026 10:00\nTEH 1 3,000 3,000\nTotal Item 1 3,000\n"
                + "Tunai 5,000\nKembalian 1,000");
        assertEquals(3_000L, s.total());
        assertTrue(s.peringatan().stream().anyMatch(p -> p.contains("Total Item")), s.peringatan().toString());
    }

    @Test
    void kolomOcrYangTerpisahDisusunUlangPerBaris() {
        java.util.List<SusunBaris.Potongan> p = java.util.Arrays.asList(
                // blok nama (kiri), terbaca duluan
                new SusunBaris.Potongan("INDOMIE CIJO85G", 20, 500, 300, 530),
                new SusunBaris.Potongan("TEBS COOL 330ML", 20, 540, 300, 570),
                // blok angka (kanan), sedikit miring
                new SusunBaris.Potongan("3", 360, 502, 375, 531),
                new SusunBaris.Potongan("3,400", 420, 501, 500, 529),
                new SusunBaris.Potongan("10,200", 540, 503, 620, 532),
                new SusunBaris.Potongan("1", 360, 543, 375, 572),
                new SusunBaris.Potongan("6,200", 420, 541, 500, 570),
                new SusunBaris.Potongan("6,200", 540, 542, 620, 571),
                new SusunBaris.Potongan("Total Item 2 16,400", 20, 600, 620, 630));
        String teks = SusunBaris.susun(p);
        assertEquals("INDOMIE CIJO85G 3 3,400 10,200\nTEBS COOL 330ML 1 6,200 6,200\nTotal Item 2 16,400\n", teks);
        Struk s = pembaca.baca("ALFAMART\n" + teks);
        assertEquals(2, s.items().size());
        assertEquals(16_400L, s.total());
        assertEquals("", SusunBaris.susun(java.util.Collections.emptyList()));
    }
}
