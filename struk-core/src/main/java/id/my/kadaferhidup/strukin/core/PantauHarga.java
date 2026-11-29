package id.my.kadaferhidup.strukin.core;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Fitur "Pantau harga": riwayat harga satu barang dari struk-struk pengguna, dan di toko mana
 * barang itu terakhir paling murah. Barang dicocokkan dari namanya yang dinormalkan.
 */
public final class PantauHarga {
    private PantauHarga() {
    }

    public record Titik(LocalDateTime waktu, Toko toko, long harga, long strukId) {
    }

    public record RiwayatHarga(String kunci, String nama, List<Titik> titik) {
        public RiwayatHarga {
            titik = Salin.daftar(titik);
        }

        public long terendah() {
            return titik.stream().mapToLong(Titik::harga).min().orElse(0);
        }

        public long tertinggi() {
            return titik.stream().mapToLong(Titik::harga).max().orElse(0);
        }

        /** Harga terakhir yang tercatat di tiap jaringan toko. */
        public Map<Toko, Titik> terakhirPerToko() {
            Map<Toko, Titik> m = new EnumMap<>(Toko.class);
            for (Titik t : titik) {
                m.put(t.toko(), t); // titik sudah urut waktu, jadi yang terakhir menang
            }
            return m;
        }

        /** Toko dengan harga terakhir termurah; kosong jika barang baru tercatat di satu toko. */
        public Optional<Toko> termurahSekarang() {
            Map<Toko, Titik> m = terakhirPerToko();
            if (m.size() < 2) {
                return Optional.empty();
            }
            return m.values().stream().min(Comparator.comparingLong(Titik::harga)).map(Titik::toko);
        }
    }

    /** Nama barang yang dinormalkan: huruf besar, tanpa tanda baca, spasi tunggal. */
    public static String kunci(String nama) {
        return nama.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]+", " ").trim();
    }

    /** Semua barang yang pernah dibeli, diurutkan dari yang paling sering. */
    public static List<RiwayatHarga> susun(List<CatatanStruk> semua) {
        Map<String, List<Titik>> per = new LinkedHashMap<>();
        Map<String, String> nama = new LinkedHashMap<>();
        List<CatatanStruk> urut = new ArrayList<>(semua);
        urut.removeIf(c -> c.waktu() == null);
        urut.sort(Comparator.comparing(CatatanStruk::waktu));
        for (CatatanStruk c : urut) {
            for (ItemStruk i : c.struk().items()) {
                String k = kunci(i.nama());
                if (k.isEmpty() || !i.kategori().dipantau()) {
                    continue;
                }
                per.computeIfAbsent(k, x -> new ArrayList<>())
                        .add(new Titik(c.waktu(), c.struk().toko(), i.hargaSatuan(), c.id()));
                nama.putIfAbsent(k, i.nama());
            }
        }
        List<RiwayatHarga> hasil = new ArrayList<>();
        per.forEach((k, t) -> hasil.add(new RiwayatHarga(k, nama.get(k), t)));
        hasil.sort(Comparator.comparingInt((RiwayatHarga r) -> r.titik().size()).reversed()
                .thenComparing(RiwayatHarga::kunci));
        return hasil;
    }

    public static Optional<RiwayatHarga> untuk(List<CatatanStruk> semua, String namaBarang) {
        String k = kunci(namaBarang);
        return susun(semua).stream().filter(r -> r.kunci().equals(k)).findFirst();
    }
}
