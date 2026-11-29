package id.my.kadaferhidup.strukin.core;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/**
 * Fitur "Anggaran per kategori". {@code kategori == null} berarti anggaran total sebulan.
 *
 * @param kategori kategori yang dibatasi, atau null untuk semua belanja
 * @param batas    batas sebulan dalam rupiah, harus lebih dari 0
 */
public record Anggaran(Kategori kategori, long batas) {
    /** Peringatan dikirim saat pemakaian mencapai persen ini. */
    public static final int AMBANG_PERINGATAN = 80;

    public Anggaran {
        if (batas <= 0 || batas > Angka.BATAS) {
            throw new IllegalArgumentException("batas anggaran harus antara Rp1 dan Rp1 miliar");
        }
    }

    public enum Level { AMAN, HAMPIR_HABIS, LEWAT }

    public record Status(Anggaran anggaran, long terpakai, int persen, Level level) {
        public long sisa() {
            return anggaran.batas() - terpakai;
        }

        public String label() {
            return anggaran.kategori() == null ? "Semua belanja" : anggaran.kategori().label();
        }
    }

    public Status status(List<CatatanStruk> semua, YearMonth bulan) {
        long pakai = 0;
        for (CatatanStruk c : semua) {
            if (!c.diBulan(bulan)) {
                continue;
            }
            if (kategori == null) {
                pakai = Math.addExact(pakai, c.struk().pengeluaran());
            } else {
                for (ItemStruk i : c.struk().items()) {
                    if (i.kategori() == kategori) {
                        pakai = Math.addExact(pakai, i.bersih());
                    }
                }
            }
        }
        int persen = (int) Math.min(999, Math.floorDiv(Math.max(0, pakai) * 100, batas));
        Level level = pakai > batas ? Level.LEWAT
                : persen >= AMBANG_PERINGATAN ? Level.HAMPIR_HABIS : Level.AMAN;
        return new Status(this, pakai, persen, level);
    }

    /**
     * Anggaran yang levelnya naik karena perubahan data (misalnya struk baru disimpan): dari aman ke
     * hampir habis, atau ke lewat batas. Dipakai untuk notifikasi, supaya pengguna hanya dikabari
     * sekali per ambang dan tidak setiap kali menyimpan struk.
     */
    public static List<Status> ambangBaru(List<Anggaran> daftar, List<CatatanStruk> sebelum,
                                          List<CatatanStruk> sesudah, YearMonth bulan) {
        List<Status> naik = new ArrayList<>();
        for (Anggaran a : daftar) {
            Status lama = a.status(sebelum, bulan);
            Status baru = a.status(sesudah, bulan);
            if (baru.level().ordinal() > lama.level().ordinal()) {
                naik.add(baru);
            }
        }
        return naik;
    }

    /** Kalimat pendek untuk notifikasi atau pesan di layar. */
    public static String kalimat(Status s) {
        if (s.level() == Level.LEWAT) {
            return "Anggaran " + s.label() + " lewat " + Rupiah.format(-s.sisa()) + " dari batas "
                    + Rupiah.format(s.anggaran().batas()) + ".";
        }
        return "Anggaran " + s.label() + " terpakai " + s.persen() + "%. Sisa " + Rupiah.format(s.sisa()) + ".";
    }

    public static List<Status> semuaStatus(List<Anggaran> daftar, List<CatatanStruk> semua, YearMonth bulan) {
        List<Status> s = new ArrayList<>();
        for (Anggaran a : daftar) {
            s.add(a.status(semua, bulan));
        }
        return s;
    }
}
