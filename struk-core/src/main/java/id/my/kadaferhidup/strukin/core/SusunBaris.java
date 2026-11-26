package id.my.kadaferhidup.strukin.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Menyusun ulang potongan teks OCR menjadi baris struk.
 *
 * <p>OCR sering memisahkan kolom struk: nama barang terbaca sebagai satu blok, angka di kanan
 * sebagai blok lain, sehingga urutan teksnya tidak lagi per baris. Kelas ini memakai posisi
 * tiap potongan di foto: potongan yang tingginya bertumpuk dianggap satu baris, lalu diurutkan
 * dari kiri ke kanan.
 */
public final class SusunBaris {
    public static final int MAKS_POTONGAN = 5_000;

    private SusunBaris() {
    }

    /** Satu potongan teks beserta kotaknya di foto (piksel). */
    public static final class Potongan {
        final String teks;
        final int kiri;
        final int atas;
        final int kanan;
        final int bawah;

        public Potongan(String teks, int kiri, int atas, int kanan, int bawah) {
            this.teks = teks == null ? "" : teks.trim();
            this.kiri = kiri;
            this.atas = Math.min(atas, bawah);
            this.kanan = kanan;
            this.bawah = Math.max(atas, bawah);
        }

        double tengah() {
            return (atas + bawah) / 2.0;
        }

        int tinggi() {
            return Math.max(1, bawah - atas);
        }
    }

    public static String susun(List<Potongan> semua) {
        List<Potongan> p = new ArrayList<>();
        for (Potongan x : semua) {
            if (!x.teks.isEmpty()) {
                p.add(x);
            }
            if (p.size() >= MAKS_POTONGAN) {
                break;
            }
        }
        if (p.isEmpty()) {
            return "";
        }
        p.sort(Comparator.comparingDouble(Potongan::tengah));

        List<Integer> tinggi = new ArrayList<>();
        for (Potongan x : p) {
            tinggi.add(x.tinggi());
        }
        Collections.sort(tinggi);
        double ambang = tinggi.get(tinggi.size() / 2) * 0.5;

        List<List<Potongan>> baris = new ArrayList<>();
        List<Potongan> kini = new ArrayList<>();
        double tengahKini = 0;
        for (Potongan x : p) {
            if (!kini.isEmpty() && Math.abs(x.tengah() - tengahKini) > ambang) {
                baris.add(kini);
                kini = new ArrayList<>();
            }
            kini.add(x);
            double jumlah = 0;
            for (Potongan y : kini) {
                jumlah += y.tengah();
            }
            tengahKini = jumlah / kini.size();
        }
        baris.add(kini);

        StringBuilder sb = new StringBuilder();
        for (List<Potongan> b : baris) {
            b.sort(Comparator.comparingInt(x -> x.kiri));
            for (int i = 0; i < b.size(); i++) {
                if (i > 0) {
                    sb.append(' ');
                }
                sb.append(b.get(i).teks);
            }
            sb.append('\n');
        }
        return sb.toString();
    }
}
