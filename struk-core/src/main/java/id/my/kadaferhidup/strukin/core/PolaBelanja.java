package id.my.kadaferhidup.strukin.core;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Fitur "Pola belanja": kebiasaan yang terbaca dari struk, ditulis sebagai kalimat pendek.
 * Kalimat hanya dibuat jika datanya cukup (minimal {@link #MIN_STRUK} struk ber-jam) dan polanya
 * jelas (minimal 50%), supaya aplikasi tidak mengarang kesimpulan dari data yang sedikit.
 */
public final class PolaBelanja {
    public static final int MIN_STRUK = 5;

    private PolaBelanja() {
    }

    public enum Waktu {
        PAGI("pagi (04.00–10.00)"), SIANG("siang (10.00–15.00)"), SORE("sore (15.00–18.00)"),
        MALAM("malam (18.00–04.00)");

        private final String label;

        Waktu(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }

        static Waktu dari(LocalTime t) {
            int j = t.getHour();
            if (j >= 4 && j < 10) {
                return PAGI;
            }
            if (j >= 10 && j < 15) {
                return SIANG;
            }
            if (j >= 15 && j < 18) {
                return SORE;
            }
            return MALAM;
        }
    }

    public record Hasil(int strukDihitung, Map<Waktu, Long> belanjaPerWaktu, long belanjaAkhirPekan,
                        long belanjaTotal, Kategori kategoriTeratas, List<String> wawasan) {
        public Hasil {
            belanjaPerWaktu = Salin.peta(belanjaPerWaktu);
            wawasan = Salin.daftar(wawasan);
        }
    }

    public static Hasil hitung(List<CatatanStruk> semua) {
        Map<Waktu, Long> perWaktu = new EnumMap<>(Waktu.class);
        Map<Kategori, Long> perKategori = new EnumMap<>(Kategori.class);
        long akhirPekan = 0;
        long total = 0;
        int n = 0;
        for (CatatanStruk c : semua) {
            long v = c.struk().pengeluaran();
            if (c.waktu() == null || v <= 0) {
                continue;
            }
            n++;
            total += v;
            perWaktu.merge(Waktu.dari(c.waktu().toLocalTime()), v, Long::sum);
            DayOfWeek h = c.waktu().getDayOfWeek();
            if (h == DayOfWeek.SATURDAY || h == DayOfWeek.SUNDAY) {
                akhirPekan += v;
            }
            for (ItemStruk i : c.struk().items()) {
                if (i.kategori().pengeluaran()) {
                    perKategori.merge(i.kategori(), i.bersih(), Long::sum);
                }
            }
        }
        Kategori teratas = perKategori.entrySet().stream()
                .filter(e -> e.getKey() != Kategori.LAINNYA)
                .max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(null);

        List<String> wawasan = new ArrayList<>();
        if (n >= MIN_STRUK && total > 0) {
            for (Map.Entry<Waktu, Long> e : perWaktu.entrySet()) {
                long persen = e.getValue() * 100 / total;
                if (persen >= 50) {
                    wawasan.add(persen + "% belanjamu terjadi " + e.getKey().label() + ".");
                }
            }
            long persenAkhirPekan = akhirPekan * 100 / total;
            if (persenAkhirPekan >= 50) {
                wawasan.add(persenAkhirPekan + "% belanjamu di akhir pekan.");
            }
            if (teratas != null) {
                long persenKat = perKategori.get(teratas) * 100 / total;
                if (persenKat >= 30) {
                    wawasan.add(teratas.label() + " menyerap " + persenKat + "% belanjamu.");
                }
            }
        }
        return new Hasil(n, perWaktu, akhirPekan, total, teratas, wawasan);
    }
}
