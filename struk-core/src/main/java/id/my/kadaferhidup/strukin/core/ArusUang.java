package id.my.kadaferhidup.strukin.core;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;
import java.time.LocalDateTime;

/**
 * Pemasukan dan pengeluaran per jam, per tanggal, atau per bulan, untuk grafik di Statistik.
 * Tarik tunai dan transfer tidak dihitung pengeluaran, sama seperti {@link RingkasanBulan}.
 *
 * @param titik         satu titik per jam (0–23), tanggal (1–31), atau bulan (1–12), termasuk yang kosong
 * @param masuk         total pemasukan di rentang ini
 * @param keluar        total pengeluaran di rentang ini
 * @param masukTanpaJam pemasukan lama yang jamnya tidak dicatat: ikut total, tidak ikut grafik per jam
 */
public record ArusUang(List<Titik> titik, long masuk, long keluar, long masukTanpaJam) {

    /** @param nomor jam, tanggal, atau nomor bulan */
    public record Titik(int nomor, long masuk, long keluar) {
    }

    public ArusUang {
        titik = Salin.daftar(titik);
    }

    public long selisih() {
        return masuk - keluar;
    }

    public boolean kosong() {
        return masuk == 0 && keluar == 0;
    }

    public static ArusUang perJam(List<Pemasukan> masuk, List<CatatanStruk> struk, LocalDate hari) {
        return susun(masuk, struk, hari, hari, 0, 23, LocalDateTime::getHour, true);
    }

    public static ArusUang perTanggal(List<Pemasukan> masuk, List<CatatanStruk> struk, YearMonth bulan) {
        return susun(masuk, struk, bulan.atDay(1), bulan.atEndOfMonth(), 1, bulan.lengthOfMonth(),
                LocalDateTime::getDayOfMonth, false);
    }

    public static ArusUang perBulan(List<Pemasukan> masuk, List<CatatanStruk> struk, int tahun) {
        return susun(masuk, struk, LocalDate.of(tahun, 1, 1), LocalDate.of(tahun, 12, 31), 1, 12,
                LocalDateTime::getMonthValue, false);
    }

    private static ArusUang susun(List<Pemasukan> masuk, List<CatatanStruk> struk, LocalDate dari, LocalDate sampai,
                                  int awal, int akhir, ToIntFunction<LocalDateTime> nomor, boolean perluJam) {
        long[] m = new long[akhir - awal + 1];
        long[] k = new long[akhir - awal + 1];
        long totalMasuk = 0;
        long totalKeluar = 0;
        long tanpaJam = 0;
        for (Pemasukan p : masuk) {
            if (p.tanggal().isBefore(dari) || p.tanggal().isAfter(sampai)) {
                continue;
            }
            totalMasuk = Math.addExact(totalMasuk, p.jumlah());
            if (perluJam && p.jam() == null) {
                tanpaJam = Math.addExact(tanpaJam, p.jumlah());
                continue;
            }
            int i = nomor.applyAsInt(p.waktu()) - awal;
            m[i] = Math.addExact(m[i], p.jumlah());
        }
        for (CatatanStruk c : struk) {
            if (!c.diRentang(dari, sampai)) {
                continue;
            }
            long v = c.struk().pengeluaran();
            totalKeluar = Math.addExact(totalKeluar, v);
            int i = nomor.applyAsInt(c.waktu()) - awal;
            k[i] = Math.addExact(k[i], v);
        }
        List<Titik> titik = new ArrayList<>();
        for (int i = 0; i < m.length; i++) {
            titik.add(new Titik(awal + i, m[i], k[i]));
        }
        return new ArusUang(titik, totalMasuk, totalKeluar, tanpaJam);
    }
}
