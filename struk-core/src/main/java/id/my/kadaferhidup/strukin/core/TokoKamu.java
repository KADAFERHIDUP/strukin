package id.my.kadaferhidup.strukin.core;

import java.net.URLEncoder;
import java.io.UnsupportedEncodingException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Pengganti peta toko terdekat tanpa izin internet dan lokasi. Aplikasi hanya membuat tautan
 * {@code geo:} lalu Android membukanya di aplikasi Google Maps (atau peta lain yang terpasang).
 * Lokasi pengguna dibaca oleh aplikasi peta, bukan oleh Strukin.
 */
public final class TokoKamu {
    private TokoKamu() {
    }

    public record Kunjungan(Toko toko, String alamat, int jumlah, long totalBelanja, LocalDateTime terakhir) {
        public String tautanPeta() {
            return cari(toko.label() + (alamat == null ? "" : " " + alamat));
        }
    }

    /** Toko yang pernah dikunjungi menurut alamat di struk, dari yang paling sering. */
    public static List<Kunjungan> daftar(List<CatatanStruk> semua) {
        Map<String, Kunjungan> m = new LinkedHashMap<>();
        for (CatatanStruk c : semua) {
            Struk s = c.struk();
            if (s.toko() == Toko.TIDAK_DIKENAL || s.alamat() == null) {
                continue;
            }
            String k = s.toko() + "|" + s.alamat().toUpperCase(Locale.ROOT).replaceAll("\\s+", " ");
            Kunjungan lama = m.get(k);
            LocalDateTime w = c.waktu();
            if (lama == null) {
                m.put(k, new Kunjungan(s.toko(), s.alamat(), 1, s.totalDipakai(), w));
            } else {
                LocalDateTime terakhir = lama.terakhir() == null || (w != null && w.isAfter(lama.terakhir()))
                        ? w : lama.terakhir();
                m.put(k, new Kunjungan(s.toko(), lama.alamat(), lama.jumlah() + 1,
                        lama.totalBelanja() + s.totalDipakai(), terakhir));
            }
        }
        List<Kunjungan> hasil = new ArrayList<>(m.values());
        hasil.sort(Comparator.comparingInt(Kunjungan::jumlah).reversed()
                .thenComparing(Kunjungan::alamat));
        return hasil;
    }

    /** Tautan untuk mencari cabang terdekat sebuah jaringan toko di aplikasi peta. */
    public static String terdekat(Toko toko) {
        if (toko == Toko.TIDAK_DIKENAL) {
            throw new IllegalArgumentException("Pilih Alfamart atau Indomaret.");
        }
        return cari(toko.label());
    }

    static String cari(String kueri) {
        String bersih = kueri.replaceAll("[\\p{Cntrl}]", " ").trim();
        if (bersih.length() > 120) {
            bersih = bersih.substring(0, 120);
        }
        try {
            // encode(String, Charset) baru ada di Android 13, jadi pakai nama charset.
            return "geo:0,0?q=" + URLEncoder.encode(bersih, "UTF-8").replace("+", "%20");
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException("UTF-8 selalu tersedia", e);
        }
    }
}
