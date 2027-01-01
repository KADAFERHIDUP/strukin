package id.my.kadaferhidup.strukin.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Grafik pemasukan-pengeluaran, jenis tempat, dan jam di pemasukan. */
class ArusUangTest {
    private static CatatanStruk struk(long id, Toko toko, String tempat, LocalDateTime w, long total, Kategori k) {
        List<ItemStruk> items = Collections.singletonList(new ItemStruk("Barang " + id, 1, total, total, 0, k, false));
        return new CatatanStruk(id, new Struk(toko, null, tempat, null, w, items, 0, total, null, null, null, null, null,
                Collections.<String>emptyList()));
    }

    private static CatatanStruk lain(long id, String tempat, LocalDateTime w, long total, Kategori k) {
        return struk(id, Toko.TIDAK_DIKENAL, tempat, w, total, k);
    }

    private static final List<Pemasukan> MASUK = Arrays.asList(
            new Pemasukan(1, LocalDate.of(2027, 1, 2), 3_000_000, SumberPemasukan.GAJI, "", LocalTime.of(9, 15)),
            new Pemasukan(2, LocalDate.of(2027, 1, 2), 50_000, SumberPemasukan.LAINNYA, "lama"),
            new Pemasukan(3, LocalDate.of(2026, 12, 31), 200_000, SumberPemasukan.USAHA, "", LocalTime.of(23, 59)));

    private static final List<CatatanStruk> KELUAR = Arrays.asList(
            struk(1, Toko.ALFAMART, null, LocalDateTime.of(2027, 1, 2, 9, 40), 20_000, Kategori.MINUMAN),
            lain(2, "Laundry Bersih", LocalDateTime.of(2027, 1, 2, 23, 59), 49_500, Kategori.JASA),
            lain(3, "ATM BSI", LocalDateTime.of(2027, 1, 2, 10, 0), 500_000, Kategori.TARIK_TUNAI),
            lain(4, "SPBU", LocalDateTime.of(2027, 1, 31, 0, 0), 30_000, Kategori.BBM),
            lain(5, "Tanpa tanggal", null, 999, Kategori.LAINNYA));

    @Test
    void perJamMemisahkanPemasukanTanpaJam() {
        ArusUang a = ArusUang.perJam(MASUK, KELUAR, LocalDate.of(2027, 1, 2));
        assertEquals(24, a.titik().size());
        assertEquals(new ArusUang.Titik(9, 3_000_000, 20_000), a.titik().get(9));
        assertEquals(0, a.titik().get(10).keluar(), "tarik tunai bukan pengeluaran");
        assertEquals(49_500, a.titik().get(23).keluar());
        assertEquals(0, a.titik().get(0).masuk(), "jam yang tidak diketahui tidak dikarang jadi 00.00");
        assertEquals(50_000, a.masukTanpaJam());
        assertEquals(3_050_000, a.masuk());
        assertEquals(69_500, a.keluar());
        assertEquals(2_980_500, a.selisih());
    }

    @Test
    void perTanggalDanPerBulanMencakupUjungRentang() {
        ArusUang jan = ArusUang.perTanggal(MASUK, KELUAR, YearMonth.of(2027, 1));
        assertEquals(31, jan.titik().size());
        assertEquals(30_000, jan.titik().get(30).keluar());
        assertEquals(3_050_000, jan.titik().get(1).masuk());
        assertEquals(0, jan.masukTanpaJam());
        assertEquals(99_500, jan.keluar());

        ArusUang th = ArusUang.perBulan(MASUK, KELUAR, 2026);
        assertEquals(12, th.titik().size());
        assertEquals(new ArusUang.Titik(12, 200_000, 0), th.titik().get(11));
        assertEquals(29, ArusUang.perTanggal(MASUK, KELUAR, YearMonth.of(2028, 2)).titik().size());
        assertTrue(ArusUang.perBulan(MASUK, KELUAR, 2020).kosong());
        assertFalse(th.kosong());
    }

    @Test
    void totalGrafikSamaDenganRingkasan() {
        YearMonth jan = YearMonth.of(2027, 1);
        RingkasanBulan r = RingkasanBulan.hitung(KELUAR, jan);
        assertEquals(r.total(), ArusUang.perTanggal(MASUK, KELUAR, jan).keluar());
        assertEquals(69_500, RingkasanBulan.hitung(KELUAR, LocalDate.of(2027, 1, 2), LocalDate.of(2027, 1, 2)).total());
        assertEquals(r.total(), r.perJenis().values().stream().mapToLong(Long::longValue).sum());
        assertEquals(49_500L, r.perJenis().get(JenisTempat.JASA));
    }

    @Test
    void semuaStrukPunyaJenisTempat() {
        LocalDateTime w = LocalDateTime.of(2027, 1, 2, 12, 0);
        assertEquals(JenisTempat.MINIMARKET, JenisTempat.dari(struk(1, Toko.INDOMARET, null, w, 1, Kategori.ROKOK).struk()));
        assertEquals(JenisTempat.MAKAN, JenisTempat.dari(lain(1, "Kedai", w, 1, Kategori.MAKAN_LUAR).struk()));
        assertEquals(JenisTempat.BENSIN, JenisTempat.dari(lain(1, "SPBU", w, 1, Kategori.BBM).struk()));
        assertEquals(JenisTempat.APOTEK, JenisTempat.dari(lain(1, "Apotek", w, 1, Kategori.KESEHATAN).struk()));
        assertEquals(JenisTempat.TAGIHAN, JenisTempat.dari(lain(1, "PLN", w, 1, Kategori.TAGIHAN).struk()));
        assertEquals(JenisTempat.BANK, JenisTempat.dari(lain(1, "ATM", w, 1, Kategori.TARIK_TUNAI).struk()));
        assertEquals(JenisTempat.LAINNYA, JenisTempat.dari(lain(1, "Toko Baju", w, 1, Kategori.LAINNYA).struk()));
    }

    @Test
    void pemasukanLamaTanpaJamTetapDianggapSamaSaatDipulihkan() {
        Pemasukan lama = new Pemasukan(1, LocalDate.of(2027, 1, 2), 10, SumberPemasukan.GAJI, "");
        Pemasukan jam9 = new Pemasukan(2, LocalDate.of(2027, 1, 2), 10, SumberPemasukan.GAJI, "", LocalTime.of(9, 0));
        Pemasukan jam10 = new Pemasukan(3, LocalDate.of(2027, 1, 2), 10, SumberPemasukan.GAJI, "", LocalTime.of(10, 0));
        assertTrue(lama.samaIsi(jam9));
        assertFalse(jam9.samaIsi(jam10));
        assertEquals(LocalDateTime.of(2027, 1, 2, 0, 0), lama.waktu());
    }
}
