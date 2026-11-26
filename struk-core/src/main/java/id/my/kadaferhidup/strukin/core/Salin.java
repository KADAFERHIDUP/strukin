package id.my.kadaferhidup.strukin.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Salinan tak-bisa-diubah. Dipakai sebagai pengganti {@code List.copyOf} dan {@code Map.copyOf},
 * yang belum tersedia di Android versi lama (minSdk aplikasi 26).
 */
final class Salin {
    private Salin() {
    }

    static <T> List<T> daftar(List<? extends T> asal) {
        return Collections.unmodifiableList(new ArrayList<>(asal));
    }

    static <K, V> Map<K, V> peta(Map<? extends K, ? extends V> asal) {
        return Collections.unmodifiableMap(new LinkedHashMap<>(asal));
    }
}
