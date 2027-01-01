package id.my.kadaferhidup.strukin.core;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Ringkasan satu bulan untuk Beranda dan Statistik: total pengeluaran, jumlah struk, per toko,
 * per jenis tempat, per kategori, total hemat dari potongan, dan uang yang hanya dipindah (tarik tunai, transfer,
 * setoran) yang sengaja tidak dihitung sebagai pengeluaran.
 */
public record RingkasanBulan(YearMonth bulan, long total, int jumlahStruk, Map<Toko, Long> perToko,
                             Map<Kategori, Long> perKategori, Map<JenisTempat, Long> perJenis, long totalHemat, long uangPindah) {

    public RingkasanBulan {
        perToko = Salin.peta(perToko);
        perKategori = Salin.peta(perKategori);
        perJenis = Salin.peta(perJenis);
    }

    public static RingkasanBulan hitung(List<CatatanStruk> semua, YearMonth bulan) {
        return hitung(semua, bulan.atDay(1), bulan.atEndOfMonth());
    }

    /** Ringkasan untuk rentang bebas (sehari, setahun); {@link #bulan()} berisi bulan pertama rentang. */
    public static RingkasanBulan hitung(List<CatatanStruk> semua, LocalDate dari, LocalDate sampai) {
        long total = 0;
        long hemat = 0;
        long pindah = 0;
        int jumlah = 0;
        Map<Toko, Long> perToko = new EnumMap<>(Toko.class);
        Map<Kategori, Long> perKategori = new EnumMap<>(Kategori.class);
        Map<JenisTempat, Long> perJenis = new EnumMap<>(JenisTempat.class);
        for (CatatanStruk c : semua) {
            if (!c.diRentang(dari, sampai)) {
                continue;
            }
            Struk s = c.struk();
            long nilai = s.pengeluaran();
            total = Math.addExact(total, nilai);
            hemat = Math.addExact(hemat, s.totalPotongan());
            pindah = Math.addExact(pindah, s.uangPindah());
            jumlah++;
            if (nilai > 0) {
                perToko.merge(s.toko(), nilai, Math::addExact);
                perJenis.merge(JenisTempat.dari(s), nilai, Math::addExact);
            }
            for (ItemStruk i : s.items()) {
                if (i.kategori().pengeluaran()) {
                    perKategori.merge(i.kategori(), i.bersih(), Math::addExact);
                }
            }
        }
        return new RingkasanBulan(YearMonth.from(dari), total, jumlah, perToko, perKategori, perJenis, hemat, pindah);
    }

    /** Perubahan dalam persen dibanding bulan lain, dibulatkan ke bawah. Kosong jika bulan pembanding nol. */
    public java.util.OptionalInt persenBerubahDari(RingkasanBulan sebelumnya) {
        if (sebelumnya.total == 0) {
            return java.util.OptionalInt.empty();
        }
        return java.util.OptionalInt.of((int) Math.floorDiv((total - sebelumnya.total) * 100, sebelumnya.total));
    }
}
