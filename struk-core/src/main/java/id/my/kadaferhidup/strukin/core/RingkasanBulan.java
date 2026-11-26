package id.my.kadaferhidup.strukin.core;

import java.time.YearMonth;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Ringkasan satu bulan untuk Beranda dan Statistik: total, jumlah struk, per toko, per kategori,
 * dan total hemat dari potongan (fitur "Total hemat").
 */
public record RingkasanBulan(YearMonth bulan, long total, int jumlahStruk, Map<Toko, Long> perToko,
                             Map<Kategori, Long> perKategori, long totalHemat) {

    public RingkasanBulan {
        perToko = Salin.peta(perToko);
        perKategori = Salin.peta(perKategori);
    }

    public static RingkasanBulan hitung(List<CatatanStruk> semua, YearMonth bulan) {
        long total = 0;
        long hemat = 0;
        int jumlah = 0;
        Map<Toko, Long> perToko = new EnumMap<>(Toko.class);
        Map<Kategori, Long> perKategori = new EnumMap<>(Kategori.class);
        for (CatatanStruk c : semua) {
            if (!c.diBulan(bulan)) {
                continue;
            }
            Struk s = c.struk();
            long nilai = s.totalDipakai();
            total = Math.addExact(total, nilai);
            hemat = Math.addExact(hemat, s.totalPotongan());
            jumlah++;
            perToko.merge(s.toko(), nilai, Math::addExact);
            for (ItemStruk i : s.items()) {
                perKategori.merge(i.kategori(), i.bersih(), Math::addExact);
            }
        }
        return new RingkasanBulan(bulan, total, jumlah, perToko, perKategori, hemat);
    }

    /** Perubahan dalam persen dibanding bulan lain, dibulatkan ke bawah. Kosong jika bulan pembanding nol. */
    public java.util.OptionalInt persenBerubahDari(RingkasanBulan sebelumnya) {
        if (sebelumnya.total == 0) {
            return java.util.OptionalInt.empty();
        }
        return java.util.OptionalInt.of((int) Math.floorDiv((total - sebelumnya.total) * 100, sebelumnya.total));
    }
}
