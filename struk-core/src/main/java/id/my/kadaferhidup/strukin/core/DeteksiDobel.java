package id.my.kadaferhidup.strukin.core;

import java.util.stream.Collectors;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

/**
 * Fitur "Deteksi struk dobel": mencegah struk yang sama tersimpan dua kali, misalnya karena
 * difoto ulang. Struk dianggap sama jika tokonya sama, totalnya sama, dan waktunya sama sampai menit.
 * Jika waktu tidak terbaca, daftar nama barangnya juga harus sama persis.
 */
public final class DeteksiDobel {
    private DeteksiDobel() {
    }

    public static Optional<CatatanStruk> cari(Struk baru, List<CatatanStruk> tersimpan) {
        for (CatatanStruk c : tersimpan) {
            Struk lama = c.struk();
            if (lama.toko() != baru.toko() || lama.totalDipakai() != baru.totalDipakai()) {
                continue;
            }
            // Dua tempat berbeda di luar Alfamart/Indomaret (laundry dan warung) bukan struk yang sama.
            if (baru.toko() == Toko.TIDAK_DIKENAL && bedaNama(lama.namaToko(), baru.namaToko())) {
                continue;
            }
            if (baru.waktu() != null && lama.waktu() != null) {
                if (baru.waktu().truncatedTo(ChronoUnit.MINUTES)
                        .equals(lama.waktu().truncatedTo(ChronoUnit.MINUTES))) {
                    return Optional.of(c);
                }
            } else if (namaBarang(lama).equals(namaBarang(baru)) && !baru.items().isEmpty()) {
                return Optional.of(c);
            }
        }
        return Optional.empty();
    }

    private static boolean bedaNama(String a, String b) {
        if (a == null || b == null || a.trim().isEmpty() || b.trim().isEmpty()) {
            return false;
        }
        return !a.trim().equalsIgnoreCase(b.trim());
    }

    private static List<String> namaBarang(Struk s) {
        return s.items().stream().map(i -> PantauHarga.kunci(i.nama())).collect(Collectors.toList());
    }
}
