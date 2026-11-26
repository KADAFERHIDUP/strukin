package id.my.kadaferhidup.strukin.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Fitur "Patungan": membagi satu struk ke beberapa orang. Tiap barang bisa ditandai milik satu
 * orang atau dibagi beberapa orang; barang tanpa tanda dibagi rata ke semua. Potongan umum dibagi
 * sebanding dengan bagian masing-masing. Hasilnya selalu pas sampai rupiah terakhir: jumlah semua
 * bagian sama dengan jumlah barang di struk, sisa pembagian diberikan berurutan ke orang pertama.
 */
public final class Patungan {
    private Patungan() {
    }

    /**
     * @param struk   struk yang dibagi
     * @param orang   nama semua orang, berurutan dan unik
     * @param pemilik untuk tiap indeks barang, siapa saja yang ikut menanggung; indeks yang tidak ada
     *                atau set kosong berarti ditanggung semua orang
     * @return bagian tiap orang dalam rupiah, urutan sama dengan {@code orang}
     */
    public static Map<String, Long> bagi(Struk struk, List<String> orang, Map<Integer, Set<String>> pemilik) {
        Set<String> unik = new LinkedHashSet<>(orang);
        if (unik.isEmpty() || unik.size() != orang.size()) {
            throw new IllegalArgumentException("Daftar orang harus berisi nama unik dan tidak kosong.");
        }
        Map<String, Long> bagian = new LinkedHashMap<>();
        for (String o : orang) {
            bagian.put(o, 0L);
        }
        for (int i = 0; i < struk.items().size(); i++) {
            Set<String> p = pemilik.get(i);
            List<String> penanggung = new ArrayList<>();
            if (p == null || p.isEmpty()) {
                penanggung.addAll(orang);
            } else {
                for (String o : orang) {
                    if (p.contains(o)) {
                        penanggung.add(o);
                    }
                }
                if (penanggung.size() != p.size()) {
                    throw new IllegalArgumentException("Barang ke-" + (i + 1) + " ditandai ke orang yang tidak ada.");
                }
            }
            bagiRata(bagian, penanggung, struk.items().get(i).bersih());
        }
        if (struk.potonganLain() != 0) {
            kurangiSebanding(bagian, struk.potonganLain());
        }
        return bagian;
    }

    private static void bagiRata(Map<String, Long> bagian, List<String> penanggung, long nilai) {
        long dasar = nilai / penanggung.size();
        long sisa = nilai % penanggung.size();
        for (int k = 0; k < penanggung.size(); k++) {
            long tambah = dasar + (k < sisa ? 1 : 0);
            bagian.merge(penanggung.get(k), tambah, Math::addExact);
        }
    }

    /** Metode sisa terbesar: potongan dibagi sebanding, totalnya tetap pas. */
    private static void kurangiSebanding(Map<String, Long> bagian, long potongan) {
        long total = bagian.values().stream().mapToLong(Long::longValue).sum();
        if (total <= 0) {
            return;
        }
        List<String> nama = new ArrayList<>(bagian.keySet());
        long[] jatah = new long[nama.size()];
        long[] sisa = new long[nama.size()];
        long terbagi = 0;
        for (int k = 0; k < nama.size(); k++) {
            long kali = Math.multiplyExact(potongan, bagian.get(nama.get(k)));
            jatah[k] = kali / total;
            sisa[k] = kali % total;
            terbagi += jatah[k];
        }
        long kurang = potongan - terbagi;
        while (kurang > 0) {
            int terbesar = 0;
            for (int k = 1; k < nama.size(); k++) {
                if (sisa[k] > sisa[terbesar]) {
                    terbesar = k;
                }
            }
            jatah[terbesar]++;
            sisa[terbesar] = -1;
            kurang--;
        }
        for (int k = 0; k < nama.size(); k++) {
            bagian.put(nama.get(k), bagian.get(nama.get(k)) - jatah[k]);
        }
    }
}
