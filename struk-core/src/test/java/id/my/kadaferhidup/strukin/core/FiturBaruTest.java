package id.my.kadaferhidup.strukin.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Pemasukan & sisa uang, laporan bulanan, dan ambang notifikasi anggaran. */
class FiturBaruTest {
    private static final YearMonth NOV = YearMonth.of(2026, 11);

    private static CatatanStruk struk(long id, String tempat, LocalDateTime w, long total, Kategori k) {
        List<ItemStruk> items = new ArrayList<>();
        items.add(new ItemStruk("Barang " + id, 1, total, total, 0, k, false));
        return new CatatanStruk(id, new Struk(Toko.TIDAK_DIKENAL, null, tempat, null, w, items, 0, total,
                null, null, null, null, null, new ArrayList<>()));
    }

    @Test
    void pemasukanDivalidasi() {
        assertThrows(IllegalArgumentException.class,
                () -> new Pemasukan(1, LocalDate.of(2026, 11, 1), 0, SumberPemasukan.GAJI, ""));
        assertThrows(IllegalArgumentException.class,
                () -> new Pemasukan(1, LocalDate.of(2026, 11, 1), 2_000_000_000L, SumberPemasukan.GAJI, ""));
        Pemasukan p = new Pemasukan(1, LocalDate.of(2026, 11, 1), 3_000_000, SumberPemasukan.GAJI,
                "  " + "x".repeat(100));
        assertEquals(Pemasukan.CATATAN_MAKS, p.catatan().length());
        assertEquals("Gaji", new Pemasukan(2, LocalDate.of(2026, 11, 1), 5, SumberPemasukan.GAJI, null).judul());
    }

    @Test
    void sisaUangTidakTerpotongTarikTunai() {
        List<Pemasukan> masuk = Arrays.asList(
                new Pemasukan(1, LocalDate.of(2026, 11, 1), 3_000_000, SumberPemasukan.GAJI, ""),
                new Pemasukan(2, LocalDate.of(2026, 11, 15), 500_000, SumberPemasukan.USAHA, "Jualan kue"),
                new Pemasukan(3, LocalDate.of(2026, 10, 30), 9_000_000, SumberPemasukan.GAJI, "bulan lalu"));
        List<CatatanStruk> keluar = Arrays.asList(
                struk(1, "Warung", LocalDateTime.of(2026, 11, 3, 12, 0), 700_000, Kategori.MAKANAN),
                struk(2, "ATM BSI", LocalDateTime.of(2026, 11, 4, 9, 0), 1_000_000, Kategori.TARIK_TUNAI));
        SisaUang s = SisaUang.hitung(masuk, keluar, NOV);
        assertEquals(3_500_000L, s.pemasukan());
        assertEquals(700_000L, s.pengeluaran(), "tarik tunai bukan pengeluaran");
        assertEquals(2_800_000L, s.sisa());
        assertEquals(20, s.persenTerpakai());
        assertEquals(500_000L, s.perSumber().get(SumberPemasukan.USAHA));
        assertFalse(SisaUang.hitung(Collections.emptyList(), keluar, NOV).adaPemasukan());
        assertEquals(0, SisaUang.hitung(Collections.emptyList(), keluar, NOV).persenTerpakai());
    }

    @Test
    void laporanBulanMenyusunTempatKategoriDanUrutan() {
        List<CatatanStruk> semua = Arrays.asList(
                struk(1, "Laundry Bersih", LocalDateTime.of(2026, 11, 20, 8, 0), 50_000, Kategori.JASA),
                struk(2, "Warung Bu Ani", LocalDateTime.of(2026, 11, 2, 12, 0), 150_000, Kategori.MAKANAN),
                struk(3, "Warung Bu Ani", LocalDateTime.of(2026, 11, 9, 12, 0), 50_000, Kategori.MAKANAN),
                struk(4, "Warung Bu Ani", LocalDateTime.of(2026, 10, 9, 12, 0), 100_000, Kategori.MAKANAN));
        List<Pemasukan> masuk = Collections.singletonList(
                new Pemasukan(1, LocalDate.of(2026, 11, 1), 1_000_000, SumberPemasukan.UANG_SAKU, ""));
        List<Anggaran> ang = Collections.singletonList(new Anggaran(null, 300_000));
        LaporanBulan l = LaporanBulan.susun(semua, masuk, ang, NOV);

        assertEquals(250_000L, l.ringkasan().total());
        assertEquals(3, l.struk().size());
        assertEquals(2L, l.struk().get(0).id(), "struk urut dari tanggal paling awal");
        assertEquals("Warung Bu Ani", l.perTempat().get(0).nama());
        assertEquals(200_000L, l.perTempat().get(0).nilai());
        assertEquals(80, l.perTempat().get(0).persen());
        assertEquals("Makanan", l.perKategori().get(0).nama().substring(0, 7));
        assertEquals(750_000L, l.sisa().sisa());
        assertEquals(150, l.persenDariBulanLalu().getAsInt(), "Rp250.000 dibanding Rp100.000 bulan lalu");
        assertEquals(Anggaran.Level.HAMPIR_HABIS, l.anggaran().get(0).level());
        assertFalse(l.kosong());
        assertTrue(LaporanBulan.susun(semua, masuk, ang, YearMonth.of(2025, 1)).kosong());
    }

    @Test
    void ambangAnggaranHanyaDikabariSaatNaik() {
        List<Anggaran> ang = Arrays.asList(new Anggaran(null, 100_000), new Anggaran(Kategori.JASA, 1_000_000));
        List<CatatanStruk> awal = new ArrayList<>();
        awal.add(struk(1, "Warung", LocalDateTime.of(2026, 11, 2, 12, 0), 50_000, Kategori.MAKANAN));

        List<CatatanStruk> hampir = new ArrayList<>(awal);
        hampir.add(struk(2, "Warung", LocalDateTime.of(2026, 11, 3, 12, 0), 35_000, Kategori.MAKANAN));
        List<Anggaran.Status> n1 = Anggaran.ambangBaru(ang, awal, hampir, NOV);
        assertEquals(1, n1.size());
        assertEquals(Anggaran.Level.HAMPIR_HABIS, n1.get(0).level());
        assertEquals("Anggaran Semua belanja terpakai 85%. Sisa Rp15.000.", Anggaran.kalimat(n1.get(0)));

        List<CatatanStruk> masihHampir = new ArrayList<>(hampir);
        masihHampir.add(struk(3, "Warung", LocalDateTime.of(2026, 11, 4, 12, 0), 5_000, Kategori.MAKANAN));
        assertTrue(Anggaran.ambangBaru(ang, hampir, masihHampir, NOV).isEmpty(), "tidak dikabari dua kali");

        List<CatatanStruk> lewat = new ArrayList<>(masihHampir);
        lewat.add(struk(4, "Warung", LocalDateTime.of(2026, 11, 5, 12, 0), 20_000, Kategori.MAKANAN));
        List<Anggaran.Status> n2 = Anggaran.ambangBaru(ang, masihHampir, lewat, NOV);
        assertEquals(Anggaran.Level.LEWAT, n2.get(0).level());
        assertEquals("Anggaran Semua belanja lewat Rp10.000 dari batas Rp100.000.", Anggaran.kalimat(n2.get(0)));
    }
}
