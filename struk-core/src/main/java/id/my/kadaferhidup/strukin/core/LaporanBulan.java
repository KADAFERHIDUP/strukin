package id.my.kadaferhidup.strukin.core;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;

/**
 * Isi laporan bulanan (untuk PDF): ringkasan, pemasukan, kategori, tempat, anggaran, dan semua
 * struk bulan itu. Kelas ini hanya menyusun angka; aplikasi Android yang menggambarnya ke PDF.
 */
public record LaporanBulan(YearMonth bulan, RingkasanBulan ringkasan, SisaUang sisa, OptionalInt persenDariBulanLalu,
                           List<Baris> perKategori, List<Baris> perTempat, List<Anggaran.Status> anggaran,
                           List<CatatanStruk> struk, List<Pemasukan> pemasukan) {

    /** Satu baris "nama — nilai — persen dari total". */
    public record Baris(String nama, long nilai, int persen) {
    }

    public LaporanBulan {
        perKategori = Salin.daftar(perKategori);
        perTempat = Salin.daftar(perTempat);
        anggaran = Salin.daftar(anggaran);
        struk = Salin.daftar(struk);
        pemasukan = Salin.daftar(pemasukan);
    }

    public boolean kosong() {
        return struk.isEmpty() && pemasukan.isEmpty();
    }

    public static LaporanBulan susun(List<CatatanStruk> semua, List<Pemasukan> masuk, List<Anggaran> daftarAnggaran,
                                     YearMonth bulan) {
        RingkasanBulan r = RingkasanBulan.hitung(semua, bulan);
        RingkasanBulan lalu = RingkasanBulan.hitung(semua, bulan.minusMonths(1));
        SisaUang sisa = SisaUang.hitung(masuk, semua, bulan);

        long totalKategori = 0;
        for (long v : r.perKategori().values()) {
            totalKategori += v;
        }
        List<Baris> kategori = new ArrayList<>();
        for (Map.Entry<Kategori, Long> e : r.perKategori().entrySet()) {
            kategori.add(new Baris(e.getKey().label(), e.getValue(), persen(e.getValue(), totalKategori)));
        }
        kategori.sort(Comparator.comparingLong(Baris::nilai).reversed());

        Map<String, Long> tempat = new LinkedHashMap<>();
        List<CatatanStruk> bulanIni = new ArrayList<>();
        for (CatatanStruk c : semua) {
            if (!c.diBulan(bulan)) {
                continue;
            }
            bulanIni.add(c);
            long nilai = c.struk().pengeluaran();
            if (nilai > 0) {
                tempat.merge(c.struk().namaTampil(), nilai, Math::addExact);
            }
        }
        List<Baris> perTempat = new ArrayList<>();
        for (Map.Entry<String, Long> e : tempat.entrySet()) {
            perTempat.add(new Baris(e.getKey(), e.getValue(), persen(e.getValue(), r.total())));
        }
        perTempat.sort(Comparator.comparingLong(Baris::nilai).reversed());
        bulanIni.sort(Comparator.comparing(CatatanStruk::waktu));

        List<Pemasukan> masukBulanIni = new ArrayList<>();
        for (Pemasukan p : masuk) {
            if (p.diBulan(bulan)) {
                masukBulanIni.add(p);
            }
        }
        masukBulanIni.sort(Comparator.comparing(Pemasukan::tanggal));

        return new LaporanBulan(bulan, r, sisa, r.persenBerubahDari(lalu), kategori, perTempat,
                Anggaran.semuaStatus(daftarAnggaran, semua, bulan), bulanIni, masukBulanIni);
    }

    private static int persen(long bagian, long total) {
        return total <= 0 ? 0 : (int) Math.floorDiv(bagian * 100, total);
    }
}
