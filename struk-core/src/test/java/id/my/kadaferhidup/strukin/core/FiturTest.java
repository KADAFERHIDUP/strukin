package id.my.kadaferhidup.strukin.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class FiturTest {

    private static ItemStruk item(String nama, long qty, long harga) {
        return new ItemStruk(nama, qty, harga, qty * harga, 0, Kategori.tebak(nama), false);
    }

    private static CatatanStruk catat(long id, Toko toko, String alamat, LocalDateTime waktu, ItemStruk... items) {
        List<ItemStruk> daftar = Arrays.asList(items);
        long total = daftar.stream().mapToLong(ItemStruk::bersih).sum();
        Struk s = new Struk(toko, null, null, alamat, waktu, daftar, 0, total, null, null, "Tunai", null, null,
                Collections.emptyList());
        return new CatatanStruk(id, s);
    }

    private static LocalDateTime t(int bulan, int hari, int jam) {
        return LocalDateTime.of(2026, bulan, hari, jam, 0);
    }

    // ---------- Ringkasan & total hemat ----------

    @Test
    void ringkasanBulanMenjumlahPerTokoKategoriDanHemat() {
        ItemStruk teh = new ItemStruk("TEH PUCUK", 2, 3_500, 7_000, 1_000, Kategori.MINUMAN, false);
        Struk s1 = new Struk(Toko.INDOMARET, null, null, null, t(11, 3, 19), Arrays.asList(teh, item("INDOMIE GORENG", 2, 3_100)),
                500, null, null, null, null, null, null, Collections.emptyList());
        List<CatatanStruk> semua = Arrays.asList(
                new CatatanStruk(1, s1),
                catat(2, Toko.ALFAMART, null, t(11, 10, 8), item("AQUA 600ML", 1, 3_500)),
                catat(3, Toko.ALFAMART, null, t(10, 30, 8), item("AQUA 600ML", 1, 3_400)));

        RingkasanBulan nov = RingkasanBulan.hitung(semua, YearMonth.of(2026, 11));
        assertEquals(2, nov.jumlahStruk());
        assertEquals(6_000 + 6_200 - 500 + 3_500L, nov.total());
        assertEquals(11_700L, nov.perToko().get(Toko.INDOMARET));
        assertEquals(3_500L, nov.perToko().get(Toko.ALFAMART));
        assertEquals(9_500L, nov.perKategori().get(Kategori.MINUMAN));
        assertEquals(1_500L, nov.totalHemat(), "1.000 dari teh + 500 potongan struk");

        RingkasanBulan okt = RingkasanBulan.hitung(semua, YearMonth.of(2026, 10));
        assertEquals(347, nov.persenBerubahDari(okt).getAsInt());
        assertFalse(okt.persenBerubahDari(RingkasanBulan.hitung(semua, YearMonth.of(2026, 1))).isPresent());
    }

    // ---------- Pantau harga ----------

    @Test
    void pantauHargaMenemukanTokoTermurahTerakhir() {
        List<CatatanStruk> semua = Arrays.asList(
                catat(1, Toko.INDOMARET, null, t(11, 1, 9), item("Ultra Milk Cklt 250", 1, 6_500)),
                catat(2, Toko.ALFAMART, null, t(11, 5, 9), item("ULTRA MILK CKLT 250", 1, 6_200)),
                catat(3, Toko.INDOMARET, null, t(11, 9, 9), item("ULTRA  MILK CKLT-250", 2, 6_700)),
                catat(4, Toko.ALFAMART, null, t(11, 9, 9), item("ROTI TAWAR", 1, 16_900)));

        PantauHarga.RiwayatHarga r = PantauHarga.untuk(semua, "ultra milk cklt 250").get();
        assertEquals(3, r.titik().size(), "nama beda huruf besar/tanda baca tetap dianggap barang sama");
        assertEquals(6_200L, r.terendah());
        assertEquals(6_700L, r.tertinggi());
        assertEquals(6_700L, r.terakhirPerToko().get(Toko.INDOMARET).harga());
        assertEquals(Toko.ALFAMART, r.termurahSekarang().get());
        assertEquals("ULTRA MILK CKLT 250", PantauHarga.susun(semua).get(0).kunci(), "paling sering di atas");
        assertFalse(PantauHarga.untuk(semua, "ROTI TAWAR").get().termurahSekarang().isPresent(),
                "baru di satu toko, belum bisa dibandingkan");
    }

    // ---------- Anggaran ----------

    @Test
    void anggaranKategoriBerstatusAmanHampirLewat() {
        List<CatatanStruk> semua = Arrays.asList(
                catat(1, Toko.INDOMARET, null, t(11, 2, 20), item("CHITATO SAPI", 2, 11_000)),
                catat(2, Toko.ALFAMART, null, t(11, 4, 20), item("OREO", 1, 9_000), item("AQUA", 1, 3_500)));
        YearMonth nov = YearMonth.of(2026, 11);

        Anggaran.Status camilan = new Anggaran(Kategori.CAMILAN, 35_000).status(semua, nov);
        assertEquals(31_000L, camilan.terpakai());
        assertEquals(88, camilan.persen());
        assertEquals(Anggaran.Level.HAMPIR_HABIS, camilan.level());
        assertEquals(4_000L, camilan.sisa());

        assertEquals(Anggaran.Level.LEWAT, new Anggaran(Kategori.CAMILAN, 30_000).status(semua, nov).level());
        assertEquals(Anggaran.Level.AMAN, new Anggaran(null, 100_000).status(semua, nov).level());
        assertEquals("Semua belanja", new Anggaran(null, 100_000).status(semua, nov).label());
        assertThrows(IllegalArgumentException.class, () -> new Anggaran(Kategori.CAMILAN, 0));
    }

    // ---------- Deteksi dobel ----------

    @Test
    void strukSamaTerdeteksiDobel() {
        CatatanStruk lama = catat(7, Toko.INDOMARET, null, LocalDateTime.of(2026, 11, 24, 19, 24, 5),
                item("AQUA", 2, 3_500));
        Struk fotoUlang = catat(0, Toko.INDOMARET, null, LocalDateTime.of(2026, 11, 24, 19, 24, 40),
                item("AQUA", 2, 3_500)).struk();
        Struk lain = catat(0, Toko.INDOMARET, null, LocalDateTime.of(2026, 11, 24, 19, 30),
                item("AQUA", 2, 3_500)).struk();
        assertEquals(7L, DeteksiDobel.cari(fotoUlang, Collections.singletonList(lama)).get().id());
        assertFalse(DeteksiDobel.cari(lain, Collections.singletonList(lama)).isPresent());

        CatatanStruk tanpaJam = catat(8, Toko.ALFAMART, null, null, item("TEH", 1, 3_000));
        Struk tanpaJamUlang = catat(0, Toko.ALFAMART, null, null, item("teh", 1, 3_000)).struk();
        assertTrue(DeteksiDobel.cari(tanpaJamUlang, Collections.singletonList(tanpaJam)).isPresent());
    }

    // ---------- Kunci PIN ----------

    @Test
    void pinLemahDitolakDanHashTidakMenyimpanPin() {
        for (String lemah : new String[] {"000000", "123456", "654321", "12345", "12a456"}) {
            assertTrue(KunciPin.alasanDitolak(lemah.toCharArray()) != null, lemah);
        }
        KunciPin.HashPin h = KunciPin.buat("207319".toCharArray());
        assertTrue(KunciPin.cocok("207319".toCharArray(), h));
        assertFalse(KunciPin.cocok("207318".toCharArray(), h));
        assertFalse(new String(h.hash(), StandardCharsets.ISO_8859_1).contains("207319"));
        KunciPin.HashPin h2 = KunciPin.buat("207319".toCharArray());
        assertFalse(Arrays.equals(h.hash(), h2.hash()), "salt acak membuat hash selalu beda");
    }

    @Test
    void salahBerulangMembuatTerkunciMakinLama() {
        Instant[] sekarang = {Instant.parse("2026-11-26T12:00:00Z")};
        Clock jam = new Clock() {
            @Override
            public java.time.ZoneId getZone() {
                return ZoneOffset.UTC;
            }

            @Override
            public Clock withZone(java.time.ZoneId z) {
                return this;
            }

            @Override
            public Instant instant() {
                return sekarang[0];
            }
        };
        KunciPin.HashPin h = KunciPin.buat("207319".toCharArray());
        KunciPin.Penjaga p = new KunciPin.Penjaga(jam, 0, null);
        for (int i = 0; i < 4; i++) {
            assertFalse(p.coba("111222".toCharArray(), h));
            assertFalse(p.terkunci());
        }
        assertFalse(p.coba("111222".toCharArray(), h));
        assertTrue(p.terkunci());
        assertEquals(Duration.ofSeconds(30), p.sisaJeda());
        assertFalse(p.coba("207319".toCharArray(), h), "PIN benar pun ditolak saat terkunci");

        sekarang[0] = sekarang[0].plusSeconds(31);
        assertFalse(p.coba("111222".toCharArray(), h));
        assertEquals(Duration.ofSeconds(60), p.sisaJeda(), "jeda berlipat dua");

        sekarang[0] = sekarang[0].plus(Duration.ofDays(1));
        for (int i = 0; i < 20; i++) {
            sekarang[0] = sekarang[0].plus(Duration.ofHours(2));
            p.coba("111222".toCharArray(), h);
        }
        assertEquals(Duration.ofHours(1), p.sisaJeda(), "paling lama satu jam");

        sekarang[0] = sekarang[0].plus(Duration.ofHours(2));
        assertTrue(p.coba("207319".toCharArray(), h));
        assertEquals(0, p.gagal());
    }

    // ---------- Cadangan terenkripsi ----------

    @Test
    void cadanganBisaDibukaHanyaDenganSandiYangSama() throws Exception {
        byte[] isi = "{\"struk\":[1,2,3]}".getBytes(StandardCharsets.UTF_8);
        byte[] berkas = Cadangan.kunci(isi, "sandi-rahasia".toCharArray());
        assertFalse(new String(berkas, StandardCharsets.ISO_8859_1).contains("struk"), "isi tidak terbaca polos");
        assertTrue(Arrays.equals(isi, Cadangan.buka(berkas, "sandi-rahasia".toCharArray())));

        assertThrows(Cadangan.GagalDibuka.class, () -> Cadangan.buka(berkas, "sandi-salah!".toCharArray()));
        byte[] diubah = berkas.clone();
        diubah[diubah.length - 5] ^= 1;
        assertThrows(Cadangan.GagalDibuka.class, () -> Cadangan.buka(diubah, "sandi-rahasia".toCharArray()));
        byte[] kepalaDiubah = berkas.clone();
        kepalaDiubah[15] ^= 1; // byte salt
        assertThrows(Cadangan.GagalDibuka.class, () -> Cadangan.buka(kepalaDiubah, "sandi-rahasia".toCharArray()));
        assertThrows(Cadangan.GagalDibuka.class, () -> Cadangan.buka("bukan cadangan".getBytes(
                StandardCharsets.UTF_8), "sandi-rahasia".toCharArray()));
        assertThrows(IllegalArgumentException.class, () -> Cadangan.kunci(isi, "pendek".toCharArray()));
        assertFalse(Arrays.equals(berkas, Cadangan.kunci(isi, "sandi-rahasia".toCharArray())),
                "salt dan IV acak");
    }

    @Test
    void cadanganDenganIterasiAnehDitolakSebelumDihitung() {
        byte[] berkas = Cadangan.kunci(new byte[] {1, 2, 3}, "sandi-rahasia".toCharArray());
        berkas[8] = 0x7F; // iterasi jadi ~2 miliar: bisa membuat HP hang jika diterima
        assertThrows(Cadangan.GagalDibuka.class, () -> Cadangan.buka(berkas, "sandi-rahasia".toCharArray()));
    }

    // ---------- Ekspor CSV ----------

    @Test
    void eksporCsvAmanDariRumus() {
        CatatanStruk c = catat(1, Toko.ALFAMART, "JL. PASE, NO 5", t(11, 22, 8),
                item("=HYPERLINK(\"http://x\")", 1, 1_000), item("ROTI \"SPESIAL\"", 2, 5_000));
        String csv = EksporCsv.buat(Collections.singletonList(c));
        String[] baris = csv.split("\r\n");
        assertEquals(3, baris.length);
        assertTrue(baris[0].startsWith("Tanggal,Toko"));
        assertTrue(baris[1].contains("\"'=HYPERLINK(\"\"http://x\"\")\""), baris[1]);
        assertTrue(baris[1].contains("\"JL. PASE, NO 5\""), baris[1]);
        assertTrue(baris[2].contains("\"ROTI \"\"SPESIAL\"\"\",Makanan & dapur,2,5000,10000,0,10000"), baris[2]);
        assertEquals("'+62", EksporCsv.sel("+62").replace("\"", ""));
        assertEquals("'@x", EksporCsv.sel("@x").replace("\"", ""));
    }

    // ---------- Patungan ----------

    @Test
    void patunganPasSampaiRupiahTerakhir() {
        ItemStruk a = item("AQUA", 1, 3_500);        // milik Ahmad
        ItemStruk b = item("INDOMIE", 3, 3_100);      // dibagi Ahmad & Budi: 9.300
        ItemStruk c = item("GALON", 1, 20_000);       // semua
        Struk s = new Struk(Toko.INDOMARET, null, null, null, t(11, 1, 20), Arrays.asList(a, b, c), 1_000, null, null, null,
                null, null, null, Collections.emptyList());
        List<String> orang = Arrays.asList("Ahmad", "Budi", "Citra");
        Map<Integer, Set<String>> pemilik = new HashMap<>();
        pemilik.put(0, new HashSet<>(Collections.singletonList("Ahmad")));
        pemilik.put(1, new HashSet<>(Arrays.asList("Ahmad", "Budi")));

        Map<String, Long> hasil = Patungan.bagi(s, orang, pemilik);
        long jumlah = hasil.values().stream().mapToLong(Long::longValue).sum();
        assertEquals(s.jumlahHitung(), jumlah, "tidak ada rupiah yang hilang atau lebih");
        assertEquals(new ArrayList<>(orang), new ArrayList<>(hasil.keySet()));
        // Sebelum potongan: Ahmad 3.500 + 4.650 + 6.667 = 14.817; Budi 4.650 + 6.667 = 11.317; Citra 6.666
        assertEquals(14_817L - 452, hasil.get("Ahmad"));
        assertEquals(11_317L - 345, hasil.get("Budi"));
        assertEquals(6_666L - 203, hasil.get("Citra"));

        assertThrows(IllegalArgumentException.class, () -> Patungan.bagi(s, Arrays.asList("A", "A"), pemilik));
        Map<Integer, Set<String>> salah = new HashMap<>();
        salah.put(0, new HashSet<>(Collections.singletonList("Dodi")));
        assertThrows(IllegalArgumentException.class, () -> Patungan.bagi(s, orang, salah));
    }

    // ---------- Pola belanja ----------

    @Test
    void polaBelanjaHanyaBicaraJikaDataCukupDanJelas() {
        List<CatatanStruk> sedikit = Arrays.asList(
                catat(1, Toko.INDOMARET, null, t(11, 1, 21), item("CHITATO", 1, 11_000)),
                catat(2, Toko.INDOMARET, null, t(11, 2, 21), item("CHITATO", 1, 11_000)));
        assertTrue(PolaBelanja.hitung(sedikit).wawasan().isEmpty());

        List<CatatanStruk> cukup = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            cukup.add(catat(i, Toko.INDOMARET, null, LocalDateTime.of(2026, 11, 21 + i % 2, 21, 0),
                    item("CHITATO", 1, 11_000)));
        }
        cukup.add(catat(9, Toko.ALFAMART, null, LocalDateTime.of(2026, 11, 18, 9, 0), item("AQUA", 1, 3_000)));
        PolaBelanja.Hasil h = PolaBelanja.hitung(cukup);
        assertEquals(7, h.strukDihitung());
        assertEquals(Kategori.CAMILAN, h.kategoriTeratas());
        assertTrue(h.wawasan().contains("95% belanjamu terjadi malam (18.00–04.00)."), h.wawasan().toString());
        assertTrue(h.wawasan().contains("95% belanjamu di akhir pekan."), h.wawasan().toString());
        assertTrue(h.wawasan().contains("Camilan menyerap 95% belanjamu."), h.wawasan().toString());
    }

    // ---------- Beli lagi ----------

    @Test
    void beliLagiMemperkirakanBarangRutin() {
        List<CatatanStruk> semua = Arrays.asList(
                catat(1, Toko.INDOMARET, null, t(11, 1, 9), item("GALON AQUA", 1, 20_000)),
                catat(2, Toko.INDOMARET, null, t(11, 8, 9), item("GALON AQUA", 1, 20_000)),
                catat(3, Toko.ALFAMART, null, t(11, 15, 9), item("GALON AQUA", 1, 21_000)),
                catat(4, Toko.ALFAMART, null, t(11, 15, 9), item("SABUN MANDI", 1, 4_000)));
        List<BeliLagi.Saran> saran = BeliLagi.hitung(semua, LocalDate.of(2026, 11, 20));
        assertEquals(1, saran.size());
        assertEquals("GALON AQUA", saran.get(0).nama());
        assertEquals(7L, saran.get(0).jarakRataRataHari());
        assertEquals(LocalDate.of(2026, 11, 22), saran.get(0).perkiraanBerikutnya());
        assertEquals(21_000L, saran.get(0).hargaTerakhir());
        assertTrue(BeliLagi.hitung(semua, LocalDate.of(2026, 11, 16)).isEmpty(), "belum waktunya");
    }

    // ---------- Toko kamu & tautan peta ----------

    @Test
    void tokoDikunjungiDanTautanPetaTanpaInternet() {
        List<CatatanStruk> semua = Arrays.asList(
                catat(1, Toko.INDOMARET, "JL. MERDEKA NO. 10", t(11, 1, 9), item("AQUA", 1, 3_500)),
                catat(2, Toko.INDOMARET, "jl. merdeka  no. 10", t(11, 9, 9), item("AQUA", 1, 3_500)),
                catat(3, Toko.ALFAMART, "JL. PASE NO. 5", t(11, 3, 9), item("AQUA", 1, 3_500)),
                catat(4, Toko.ALFAMART, null, t(11, 4, 9), item("AQUA", 1, 3_500)));
        List<TokoKamu.Kunjungan> d = TokoKamu.daftar(semua);
        assertEquals(2, d.size());
        assertEquals(2, d.get(0).jumlah());
        assertEquals(t(11, 9, 9), d.get(0).terakhir());
        assertEquals("geo:0,0?q=Indomaret%20JL.%20MERDEKA%20NO.%2010", d.get(0).tautanPeta());
        assertEquals("geo:0,0?q=Alfamart", TokoKamu.terdekat(Toko.ALFAMART));
        assertEquals("geo:0,0?q=a%26b%20c", TokoKamu.cari("a&b\nc"), "karakter kontrol dan & aman");
        assertThrows(IllegalArgumentException.class, () -> TokoKamu.terdekat(Toko.TIDAK_DIKENAL));
        assertTrue(TokoKamu.daftar(Collections.emptyList()).isEmpty());
    }
}
