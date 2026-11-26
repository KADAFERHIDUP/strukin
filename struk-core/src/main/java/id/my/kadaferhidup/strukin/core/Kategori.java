package id.my.kadaferhidup.strukin.core;

import java.util.stream.Collectors;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Kategori belanja, ditebak dari kata di nama barang. Tebakan ini boleh salah:
 * pengguna bisa mengubahnya di layar periksa, dan aplikasi menyimpan pilihan itu.
 */
public enum Kategori {
    ROKOK("Rokok", Arrays.asList("SAMPOERNA", "GUDANG GARAM", "DJARUM", "SURYA", "MARLBORO", "DUNHILL", "LA BOLD",
            "ROKOK", "U MILD", "A MILD", "MAGNUM")),
    SUSU_BAYI("Susu & bayi", Arrays.asList("SUSU", "MILK", "ULTRA", "DANCOW", "FRISIAN", "BEAR BRAND", "SGM",
            "BEBELAC", "LACTOGEN", "CIMORY", "SKM", "FF", "FRISIAN FLAG", "INDOMILK", "HILO", "POPOK", "PAMPERS", "MAMYPOKO", "SWEETY", "MERRIES", "YAKULT", "YOGURT")),
    MAKANAN_INSTAN("Makanan instan", Arrays.asList("INDOMIE", "MIE", "MI", "SEDAAP", "SARIMI", "SUPERMI", "POP MIE",
            "SAMYANG", "BIHUN", "KWETIAU")),
    MINUMAN("Minuman", Arrays.asList("AQUA", "AIR", "MINERAL", "LE MINERALE", "CLUB", "TEH", "TEA", "KOPI", "COFFEE",
            "KOPIKO", "NESCAFE", "GOOD DAY", "COCA COLA", "COCA-COLA", "SPRITE", "FANTA", "POCARI", "MIZONE",
            "YOU C", "FRESTEA", "SOSRO", "PUCUK", "JUICE", "JUS", "NU GREEN", "ISOTONIK", "TEBS", "GOLDA", "COF",
            "BVITA", "BUAVITA", "ICHITAN", "FLORIDINA", "MOGU", "SPRITE", "TEAJUS")),
    KEBUTUHAN_RUMAH("Kebutuhan rumah", Arrays.asList("SABUN", "RINSO", "SO KLIN", "SOKLIN", "DETERJEN", "DETERGEN",
            "MOLTO", "SUNLIGHT", "MAMA LEMON", "PEMBERSIH", "WIPOL", "SUPERPELL", "BAYGON", "TISU", "TISSUE",
            "PASTA GIGI", "PEPSODENT", "CIPTADENT", "SIKAT GIGI", "SAMPO", "SHAMPO", "SHAMPOO", "LIFEBUOY",
            "LUX", "BIORE", "PEMBALUT", "CHARM", "LAURIER", "KANTONG", "PLASTIK", "KP")),
    CAMILAN("Camilan", Arrays.asList("CHITATO", "QTELA", "TAO KAE", "TARO", "BISKUIT", "BISCUIT", "ROMA", "OREO",
            "PERMEN", "COKLAT", "CHOCO", "SILVERQUEEN", "KACANG", "WAFER", "TANGO", "BENG BENG", "TOP",
            "GERY", "NABATI", "ES KRIM", "WALLS", "CORNETTO", "KRIPIK", "KERIPIK", "GARUDA", "DUAKELINCI",
            "POTABEE", "LAYS", "PRINGLES")),
    MAKANAN("Makanan & dapur", Arrays.asList("ROTI", "SARI ROTI", "NUGGET", "SOSIS", "TELUR", "BERAS", "MINYAK",
            "BIMOLI", "FILMA", "SANIA", "GULA", "GARAM", "KECAP", "SAUS", "SAMBAL", "TEPUNG", "SARDEN",
            "KORNET", "MENTEGA", "MARGARIN", "SELAI", "ONIGIRI", "NASI", "SRBJADI", "TERIGU",
            "SEGITIGA BIRU", "SASA", "ROYCO", "MASAKO")),
    LAINNYA("Lainnya", Collections.emptyList());

    private final String label;
    private final List<Pattern> pola;

    Kategori(String label, List<String> kataKunci) {
        this.label = label;
        this.pola = kataKunci.stream()
                .map(k -> Pattern.compile("(?<![A-Z0-9])" + Pattern.quote(k) + "(?![A-Z0-9])"))
                .collect(Collectors.toList());
    }

    public String label() {
        return label;
    }

    /** Menebak kategori dari nama barang di struk. Urutan enum menentukan prioritas. */
    public static Kategori tebak(String namaBarang) {
        if (namaBarang == null || namaBarang.trim().isEmpty()) {
            return LAINNYA;
        }
        String n = namaBarang.toUpperCase(Locale.ROOT);
        for (Kategori k : values()) {
            for (Pattern p : k.pola) {
                if (p.matcher(n).find()) {
                    return k;
                }
            }
        }
        return LAINNYA;
    }
}
