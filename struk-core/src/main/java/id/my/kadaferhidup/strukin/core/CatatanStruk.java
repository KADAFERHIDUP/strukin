package id.my.kadaferhidup.strukin.core;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.Objects;

/**
 * Struk yang sudah disimpan pengguna. Semua analisis (statistik, anggaran, pantau harga, ...)
 * bekerja di atas daftar catatan ini.
 *
 * @param id    nomor unik dari database aplikasi
 * @param struk isi struk setelah diperiksa pengguna
 */
public record CatatanStruk(long id, Struk struk) {
    public CatatanStruk {
        Objects.requireNonNull(struk, "struk");
    }

    public LocalDateTime waktu() {
        return struk.waktu();
    }

    public boolean diBulan(YearMonth bulan) {
        return struk.waktu() != null && YearMonth.from(struk.waktu()).equals(bulan);
    }

    /** Waktu struk di antara dua tanggal, keduanya ikut dihitung. */
    public boolean diRentang(LocalDate dari, LocalDate sampai) {
        if (struk.waktu() == null) {
            return false;
        }
        LocalDate t = struk.waktu().toLocalDate();
        return !t.isBefore(dari) && !t.isAfter(sampai);
    }
}
