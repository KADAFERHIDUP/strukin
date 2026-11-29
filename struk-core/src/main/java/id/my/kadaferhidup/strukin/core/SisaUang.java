package id.my.kadaferhidup.strukin.core;

import java.time.YearMonth;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Pemasukan dikurangi pengeluaran dalam satu bulan. Tarik tunai dan transfer tidak dihitung
 * pengeluaran (sama seperti {@link RingkasanBulan}), jadi uang yang hanya dipindah tidak
 * mengurangi sisa.
 */
public record SisaUang(YearMonth bulan, long pemasukan, long pengeluaran, Map<SumberPemasukan, Long> perSumber) {

    public SisaUang {
        perSumber = Salin.peta(perSumber);
    }

    public long sisa() {
        return pemasukan - pengeluaran;
    }

    public boolean adaPemasukan() {
        return pemasukan > 0;
    }

    /** Bagian pemasukan yang sudah dibelanjakan, 0–999 persen. 0 jika belum ada pemasukan. */
    public int persenTerpakai() {
        if (pemasukan <= 0) {
            return 0;
        }
        return (int) Math.min(999, Math.floorDiv(Math.max(0, pengeluaran) * 100, pemasukan));
    }

    public static SisaUang hitung(List<Pemasukan> masuk, List<CatatanStruk> struk, YearMonth bulan) {
        long total = 0;
        Map<SumberPemasukan, Long> per = new EnumMap<>(SumberPemasukan.class);
        for (Pemasukan p : masuk) {
            if (p.diBulan(bulan)) {
                total = Math.addExact(total, p.jumlah());
                per.merge(p.sumber(), p.jumlah(), Math::addExact);
            }
        }
        long keluar = 0;
        for (CatatanStruk c : struk) {
            if (c.diBulan(bulan)) {
                keluar = Math.addExact(keluar, c.struk().pengeluaran());
            }
        }
        return new SisaUang(bulan, total, keluar, per);
    }
}
