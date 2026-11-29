package id.my.kadaferhidup.strukin.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Struk selain Alfamart/Indomaret: bank, SPBU, laundry, rumah makan, apotek, tagihan, toko umum. */
class SemuaStrukTest {
    private final PembacaStruk pembaca = new PembacaStruk();

    private Struk baca(String nama) throws IOException {
        try (InputStream in = SemuaStrukTest.class.getResourceAsStream("/struk/" + nama)) {
            if (in == null) {
                throw new IOException("fixture tidak ada: " + nama);
            }
            return pembaca.baca(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
    }

    @Test
    void tarikTunaiAtmTidakDihitungBelanjaDanSaldoDiabaikan() throws IOException {
        Struk s = baca("atm-bsi-tarik.txt");
        assertEquals("ATM BSI", s.namaTampil());
        assertEquals(LocalDateTime.of(2026, 11, 29, 14, 2), s.waktu());
        assertEquals(1, s.items().size(), "biaya admin Rp0 tidak dicatat");
        assertEquals(Kategori.TARIK_TUNAI, s.items().get(0).kategori());
        assertEquals(500_000L, s.total(), "saldo 1.234.567 bukan total");
        assertEquals(0L, s.pengeluaran());
        assertEquals(500_000L, s.uangPindah());
        assertTrue(s.peringatan().isEmpty(), s.peringatan().toString());
    }

    @Test
    void transferHanyaBiayaAdminYangJadiPengeluaran() throws IOException {
        Struk s = baca("atm-bri-transfer.txt");
        assertEquals("ATM BRI", s.namaTampil(), "bank pertama di struk, bukan bank tujuan");
        assertEquals(2, s.items().size());
        assertEquals("Transfer", s.items().get(0).nama());
        assertEquals(Kategori.TRANSFER, s.items().get(0).kategori());
        assertEquals(Kategori.BIAYA_BANK, s.items().get(1).kategori());
        assertEquals(256_500L, s.total());
        assertEquals(6_500L, s.pengeluaran());
        assertTrue(s.cocok());
    }

    @Test
    void laundryDenganBeratPecahanDanSatuan() throws IOException {
        Struk s = baca("laundry.txt");
        assertEquals("Laundry Bersih Wangi", s.namaTampil());
        assertEquals(2, s.items().size());
        assertEquals("Cuci Setrika 3,5 kg", s.items().get(0).nama());
        assertEquals(24_500L, s.items().get(0).subtotal());
        assertFalse(s.items().get(0).perluCek(), "3,5 × 7.000 = 24.500");
        assertEquals("Bed Cover", s.items().get(1).nama());
        assertEquals(Kategori.JASA, s.items().get(0).kategori());
        assertEquals(Kategori.JASA, s.items().get(1).kategori());
        assertEquals(49_500L, s.total());
        assertTrue(s.cocok());
        assertEquals(50_000L, s.tunai());
        assertEquals(500L, s.kembali());
        assertEquals(LocalDateTime.of(2026, 11, 25, 9, 15), s.waktu(), "tanggal masuk, bukan tanggal ambil");
        assertTrue(s.peringatan().isEmpty(), s.peringatan().toString());
    }

    @Test
    void spbuTanpaRincianJadiSatuBarisBbm() throws IOException {
        Struk s = baca("spbu-pertamina.txt");
        assertEquals("Pertamina", s.namaTampil());
        assertEquals(1, s.items().size(), "nomor SPBU 14.243.123 bukan barang");
        assertEquals("Pertalite 3,50 L", s.items().get(0).nama());
        assertEquals(Kategori.BBM, s.items().get(0).kategori());
        assertEquals(35_000L, s.total());
        assertEquals(35_000L, s.pengeluaran());
        assertEquals(50_000L, s.tunai());
        assertEquals(LocalDateTime.of(2026, 11, 28, 7, 45, 10), s.waktu());
        assertTrue(s.peringatan().isEmpty(), s.peringatan().toString());
    }

    @Test
    void rumahMakanDenganPajakDanServiceCocokDenganTotal() throws IOException {
        Struk s = baca("resto-kedai.txt");
        assertEquals("Kedai Kopi Saree", s.namaTampil());
        assertEquals(5, s.items().size(), "3 menu + pajak + biaya layanan");
        assertEquals("Pajak", s.items().get(3).nama());
        assertEquals(6_700L, s.items().get(3).subtotal());
        assertEquals("Biaya layanan", s.items().get(4).nama());
        for (ItemStruk i : s.items()) {
            assertEquals(Kategori.MAKAN_LUAR, i.kategori(), i.nama());
        }
        assertEquals(77_050L, s.total());
        assertTrue(s.cocok());
        assertTrue(s.peringatan().isEmpty(), s.peringatan().toString());
    }

    @Test
    void apotekMasukKesehatan() throws IOException {
        Struk s = baca("apotek.txt");
        assertEquals("Apotek Sehat Sentosa", s.namaTampil());
        assertEquals(2, s.items().size());
        assertEquals(Kategori.KESEHATAN, s.items().get(0).kategori());
        assertEquals(Kategori.KESEHATAN, s.items().get(1).kategori());
        assertEquals(17_500L, s.total());
        assertTrue(s.cocok());
        assertEquals(20_000L, s.tunai());
        assertTrue(s.peringatan().isEmpty(), s.peringatan().toString());
    }

    @Test
    void tagihanListrikDipisahDariBiayaAdmin() throws IOException {
        Struk s = baca("tagihan-pln.txt");
        assertEquals("PLN Pascabayar", s.namaTampil());
        assertEquals(154_800L, s.total(), "TOTAL BAYAR menang dari RP TAG");
        assertEquals(2, s.items().size());
        assertEquals("Tagihan listrik", s.items().get(0).nama());
        assertEquals(152_300L, s.items().get(0).subtotal());
        assertEquals(Kategori.TAGIHAN, s.items().get(0).kategori());
        assertEquals(Kategori.BIAYA_BANK, s.items().get(1).kategori());
        assertTrue(s.cocok());
        assertEquals(LocalDateTime.of(2026, 11, 29, 9, 0), s.waktu());
    }

    @Test
    void tokoUmumDenganTanggalNamaBulanDanGrandTotal() throws IOException {
        Struk s = baca("toko-baju.txt");
        assertEquals("Toko Baju Makmur", s.namaTampil());
        assertEquals(LocalDateTime.of(2026, 11, 26, 13, 30), s.waktu());
        assertEquals(1, s.items().size());
        assertEquals(2L, s.items().get(0).qty());
        assertEquals(90_000L, s.total());
        assertTrue(s.cocok());
    }

    @Test
    void strukTanpaRincianTetapTercatatDenganTanggalIso() throws IOException {
        Struk s = baca("warung-total-saja.txt");
        assertEquals("Warung Nasi Bu Ani", s.namaTampil());
        assertEquals(LocalDateTime.of(2026, 11, 27, 12, 30), s.waktu());
        assertEquals(1, s.items().size());
        assertEquals("Belanja di Warung Nasi Bu Ani", s.items().get(0).nama());
        assertEquals(23_000L, s.total());
        assertTrue(s.cocok());
        assertTrue(s.peringatan().stream().anyMatch(p -> p.contains("satu pengeluaran")));
    }

    @Test
    void ringkasanTidakMenghitungTarikTunaiTapiMenghitungBiayanya() throws IOException {
        List<CatatanStruk> semua = Arrays.asList(
                new CatatanStruk(1, baca("atm-bsi-tarik.txt")),
                new CatatanStruk(2, baca("atm-bri-transfer.txt")),
                new CatatanStruk(3, baca("laundry.txt")),
                new CatatanStruk(4, baca("spbu-pertamina.txt")));
        RingkasanBulan r = RingkasanBulan.hitung(semua, YearMonth.of(2026, 11));
        assertEquals(6_500L + 49_500L + 35_000L, r.total());
        assertEquals(750_000L, r.uangPindah());
        assertNull(r.perKategori().get(Kategori.TARIK_TUNAI));
        assertEquals(35_000L, r.perKategori().get(Kategori.BBM));
        assertEquals(6_500L, r.perKategori().get(Kategori.BIAYA_BANK));
        assertEquals(91_000L, new Anggaran(null, 100_000).status(semua, YearMonth.of(2026, 11)).terpakai());
        assertTrue(PantauHarga.untuk(semua, "Tarik tunai").isEmpty(), "tarik tunai bukan barang yang dipantau");
        assertTrue(BeliLagi.hitung(semua, LocalDate.of(2026, 11, 30)).isEmpty());
    }

    @Test
    void kategoriBaruDitebakDariNamaBarang() {
        assertEquals(Kategori.BBM, Kategori.tebak("PERTAMAX 92"));
        assertEquals(Kategori.TAGIHAN, Kategori.tebak("TOKEN PLN 50RB"));
        assertEquals(Kategori.TAGIHAN, Kategori.tebak("PULSA TELKOMSEL 25K"));
        assertEquals(Kategori.KESEHATAN, Kategori.tebak("PANADOL MERAH"));
        assertEquals(Kategori.TRANSFER, Kategori.tebak("TOPUP OVO"));
        assertEquals(Kategori.BIAYA_BANK, Kategori.tebak("BIAYA ADMIN"));
        assertEquals(Kategori.KEBUTUHAN_RUMAH, Kategori.tebak("SABUN CUCI PIRING"), "bukan laundry");
        assertEquals(Kategori.JASA, Kategori.tebak("CUCI KERING 2KG"));
        assertFalse(Kategori.TARIK_TUNAI.pengeluaran());
        assertTrue(Kategori.BIAYA_BANK.pengeluaran());
    }

    @Test
    void voucherSebagaiBarangBukanPotongan() {
        Struk s = pembaca.baca("ALFAMART\n01-11-2026 09:00\nVOUCHER GAME 1 50,000 50,000\nTotal Belanja 50,000");
        assertEquals(1, s.items().size());
        assertEquals(0L, s.potonganLain());
        assertTrue(s.cocok());
    }

    @Test
    void qtyDiDepanNamaMenu() {
        Struk s = pembaca.baca("RM SELERA\n27/11/2026 19:00\n2 Nasi Goreng 50.000\n1x Es Teh 5.000\nTOTAL 55.000");
        assertEquals(2, s.items().size());
        assertEquals("Nasi Goreng", s.items().get(0).nama());
        assertEquals(2L, s.items().get(0).qty());
        assertEquals(25_000L, s.items().get(0).hargaSatuan());
        assertEquals(Kategori.MAKAN_LUAR, s.items().get(1).kategori());
        assertTrue(s.cocok());
    }
}
