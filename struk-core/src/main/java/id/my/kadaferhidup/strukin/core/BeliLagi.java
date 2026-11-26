package id.my.kadaferhidup.strukin.core;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.TreeSet;

/**
 * Fitur "Daftar belanja dari riwayat": barang yang rutin dibeli dan diperkirakan sebentar lagi
 * habis. Perkiraan memakai rata-rata jarak antar-hari pembelian, minimal dari 3 hari pembelian.
 */
public final class BeliLagi {
    public static final int MIN_PEMBELIAN = 3;
    /** Saran muncul jika perkiraan beli berikutnya paling lambat sekian hari lagi. */
    public static final int HARI_KE_DEPAN = 3;

    private BeliLagi() {
    }

    public record Saran(String nama, int jumlahHari, long jarakRataRataHari, LocalDate terakhir,
                        LocalDate perkiraanBerikutnya, long hargaTerakhir) {
    }

    public static List<Saran> hitung(List<CatatanStruk> semua, LocalDate hariIni) {
        List<Saran> hasil = new ArrayList<>();
        for (PantauHarga.RiwayatHarga r : PantauHarga.susun(semua)) {
            TreeSet<LocalDate> hari = new TreeSet<>();
            r.titik().forEach(t -> hari.add(t.waktu().toLocalDate()));
            if (hari.size() < MIN_PEMBELIAN) {
                continue;
            }
            long rentang = ChronoUnit.DAYS.between(hari.first(), hari.last());
            long jarak = Math.max(1, Math.round((double) rentang / (hari.size() - 1)));
            LocalDate berikut = hari.last().plusDays(jarak);
            if (!berikut.isAfter(hariIni.plusDays(HARI_KE_DEPAN))) {
                long hargaTerakhir = r.titik().get(r.titik().size() - 1).harga();
                hasil.add(new Saran(r.nama(), hari.size(), jarak, hari.last(), berikut, hargaTerakhir));
            }
        }
        hasil.sort(Comparator.comparing(Saran::perkiraanBerikutnya).thenComparing(Saran::nama));
        return hasil;
    }
}
