package id.my.kadaferhidup.strukin.core;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.Objects;

/**
 * Uang yang masuk: gaji, uang saku, hasil jualan. Dipakai untuk menghitung sisa uang sebulan.
 *
 * @param id      nomor unik dari aplikasi
 * @param tanggal tanggal uang diterima
 * @param jumlah  rupiah, 1 sampai 1 miliar
 * @param sumber  asal uang
 * @param catatan keterangan bebas, paling panjang {@value #CATATAN_MAKS} huruf (boleh kosong)
 * @param jam     jam diterima; null untuk catatan lama yang dibuat sebelum jam dicatat
 */
public record Pemasukan(long id, LocalDate tanggal, long jumlah, SumberPemasukan sumber, String catatan,
                        LocalTime jam) {
    public static final int CATATAN_MAKS = 60;

    public Pemasukan {
        Objects.requireNonNull(tanggal, "tanggal");
        Objects.requireNonNull(sumber, "sumber");
        if (jumlah <= 0 || jumlah > Angka.BATAS) {
            throw new IllegalArgumentException("Jumlah pemasukan harus antara Rp1 dan Rp1 miliar.");
        }
        catatan = catatan == null ? "" : catatan.trim();
        if (catatan.length() > CATATAN_MAKS) {
            catatan = catatan.substring(0, CATATAN_MAKS);
        }
    }

    /** Pemasukan tanpa jam. */
    public Pemasukan(long id, LocalDate tanggal, long jumlah, SumberPemasukan sumber, String catatan) {
        this(id, tanggal, jumlah, sumber, catatan, null);
    }

    /** Tanggal dan jam untuk mengurutkan; catatan tanpa jam dianggap awal hari. */
    public LocalDateTime waktu() {
        return tanggal.atTime(jam == null ? LocalTime.MIDNIGHT : jam);
    }

    public boolean diBulan(YearMonth bulan) {
        return YearMonth.from(tanggal).equals(bulan);
    }

    /** Nama yang ditampilkan: catatan jika ada, kalau tidak nama sumbernya. */
    public String judul() {
        return catatan.isEmpty() ? sumber.label() : catatan;
    }

    /** Pemasukan yang sama persis (misalnya dari cadangan yang dipulihkan dua kali). */
    public boolean samaIsi(Pemasukan lain) {
        return tanggal.equals(lain.tanggal) && jumlah == lain.jumlah && sumber == lain.sumber
                && catatan.equalsIgnoreCase(lain.catatan)
                && (jam == null || lain.jam == null || jam.equals(lain.jam));
    }
}
