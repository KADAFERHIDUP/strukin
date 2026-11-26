package id.my.kadaferhidup.strukin.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.Test;

class AngkaTest {
    @Test
    void formatRibuanKomaDanTitik() {
        assertEquals(15_500L, Angka.rupiah("15,500").getAsLong());
        assertEquals(15_500L, Angka.rupiah("15.500").getAsLong());
        assertEquals(1_250_000L, Angka.rupiah("1.250.000").getAsLong());
        assertEquals(15_500L, Angka.rupiah("15500").getAsLong());
        assertEquals(15_500L, Angka.rupiah("Rp15.500").getAsLong());
        assertEquals(15_500L, Angka.rupiah("Rp.15.500").getAsLong());
        assertEquals(15_500L, Angka.rupiah("15.500,00").getAsLong());
    }

    @Test
    void negatifDariMinusAtauKurung() {
        assertEquals(-2_000L, Angka.rupiah("-2,000").getAsLong());
        assertEquals(-2_000L, Angka.rupiah("2,000-").getAsLong());
        assertEquals(-2_000L, Angka.rupiah("(2.000)").getAsLong());
    }

    @Test
    void hurufOcrDiperbaikiHanyaDiTokenAngka() {
        assertEquals(15_500L, Angka.rupiah("15.5O0").getAsLong());
        assertEquals(11_000L, Angka.rupiah("l1.000").getAsLong());
        assertEquals(5_000L, Angka.rupiah("S.000").getAsLong());
        assertFalse(Angka.rupiah("SOLO").isPresent());
        assertFalse(Angka.rupiah("OLI").isPresent());
    }

    @Test
    void bukanNominalDitolak() {
        for (String t : List.of("", "abc", "12.34.5", "1,23", "ABCD/101", "99999999999", "1.2345")) {
            assertFalse(Angka.rupiah(t).isPresent(), t);
        }
        assertFalse(Angka.rupiah(null).isPresent());
    }

    @Test
    void qtyTerbaca() {
        assertEquals(2L, Angka.qty("2").getAsLong());
        assertEquals(2L, Angka.qty("2x").getAsLong());
        assertEquals(2L, Angka.qty("x2").getAsLong());
        assertFalse(Angka.qty("0").isPresent());
        assertFalse(Angka.qty("1000").isPresent());
        assertFalse(Angka.qty("3,500").isPresent());
    }

    @Test
    void rupiahDiformatGayaIndonesia() {
        assertEquals("Rp0", Rupiah.format(0));
        assertEquals("Rp500", Rupiah.format(500));
        assertEquals("Rp58.400", Rupiah.format(58_400));
        assertEquals("Rp1.284.300", Rupiah.format(1_284_300));
        assertEquals("−Rp2.000", Rupiah.format(-2_000));
    }

    @Test
    void kategoriDitebakDariKataUtuh() {
        assertEquals(Kategori.MAKANAN_INSTAN, Kategori.tebak("INDOMIE GORENG"));
        assertEquals(Kategori.MINUMAN, Kategori.tebak("AQUA 600ML"));
        assertEquals(Kategori.SUSU_BAYI, Kategori.tebak("TEH SUSU KOTAK"));
        assertEquals(Kategori.ROKOK, Kategori.tebak("SAMPOERNA MILD 16"));
        assertEquals(Kategori.LAINNYA, Kategori.tebak("BATERAI AA"));
        assertEquals(Kategori.LAINNYA, Kategori.tebak("MIKA BOX"), "MI di dalam kata lain tidak dihitung");
        assertEquals(Kategori.LAINNYA, Kategori.tebak(""));
        assertEquals(Kategori.LAINNYA, Kategori.tebak(null));
    }

    @Test
    void itemMenolakNilaiTidakMasukAkal() {
        assertThrows(IllegalArgumentException.class,
                () -> new ItemStruk("X", 0, 1, 1, 0, Kategori.LAINNYA, false));
        assertThrows(IllegalArgumentException.class,
                () -> new ItemStruk("X", 1, -1, 1, 0, Kategori.LAINNYA, false));
    }
}
