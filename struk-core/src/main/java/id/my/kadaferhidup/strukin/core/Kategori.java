package id.my.kadaferhidup.strukin.core;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Kategori pengeluaran, ditebak dari kata di nama barang. Tebakan ini boleh salah:
 * pengguna bisa mengubahnya di layar periksa, dan aplikasi menyimpan pilihan itu.
 *
 * <p>Tidak semua uang keluar adalah belanja. Tarik tunai, transfer/top up, dan setoran hanya
 * memindahkan uang, jadi tidak dihitung sebagai pengeluaran ({@link #pengeluaran()} false);
 * jika dihitung, uang tunai yang nanti dibelanjakan akan tercatat dua kali.
 */
public enum Kategori {
    BIAYA_BANK("Biaya bank & admin", true, false, "BIAYA ADMIN", "BIAYA ADM", "ADMIN BANK", "BIAYA TRANSAKSI",
            "BIAYA LAYANAN", "ADM BANK"),
    TARIK_TUNAI("Tarik tunai", false, false, "TARIK TUNAI", "PENARIKAN TUNAI", "PENARIKAN"),
    TRANSFER("Transfer & top up", false, false, "TRANSFER", "TRF", "TOP UP", "TOPUP", "ISI SALDO"),
    SETORAN("Setor tunai", false, false, "SETOR TUNAI", "SETORAN"),
    ROKOK("Rokok", true, true, "SAMPOERNA", "GUDANG GARAM", "DJARUM", "SURYA", "MARLBORO", "DUNHILL", "LA BOLD",
            "ROKOK", "U MILD", "A MILD"),
    KESEHATAN("Kesehatan", true, true, "OBAT", "APOTEK", "APOTIK", "PARACETAMOL", "PANADOL", "BODREX", "PROMAG",
            "MYLANTA", "TOLAK ANGIN", "ANTANGIN", "OSKADON", "MIXAGRIP", "VITAMIN", "MASKER", "BETADINE",
            "HANSAPLAST", "PLESTER", "MINYAK KAYU PUTIH", "KLINIK", "DOKTER"),
    TAGIHAN("Tagihan & pulsa", true, false, "PLN", "TOKEN", "LISTRIK", "PDAM", "BPJS", "PULSA", "PAKET DATA",
            "KUOTA", "INDIHOME", "WIFI"),
    BBM("Bensin & kendaraan", true, true, "PERTALITE", "PERTAMAX", "PERTAMAX TURBO", "DEXLITE", "PERTAMINA DEX",
            "BIOSOLAR", "SOLAR", "BENSIN", "V-POWER", "SHELL SUPER", "REVVO", "OLI", "PARKIR"),
    SUSU_BAYI("Susu & bayi", true, true, "SUSU", "MILK", "ULTRA", "DANCOW", "FRISIAN", "BEAR BRAND", "SGM",
            "BEBELAC", "LACTOGEN", "CIMORY", "SKM", "FF", "FRISIAN FLAG", "INDOMILK", "HILO", "POPOK", "PAMPERS",
            "MAMYPOKO", "SWEETY", "MERRIES", "YAKULT", "YOGURT"),
    MAKANAN_INSTAN("Makanan instan", true, true, "INDOMIE", "MIE", "MI", "SEDAAP", "SARIMI", "SUPERMI", "POP MIE",
            "SAMYANG", "BIHUN", "KWETIAU"),
    MINUMAN("Minuman", true, true, "AQUA", "AIR", "MINERAL", "LE MINERALE", "CLUB", "TEH", "TEA", "KOPI",
            "COFFEE", "KOPIKO", "NESCAFE", "GOOD DAY", "COCA COLA", "COCA-COLA", "SPRITE", "FANTA", "POCARI",
            "MIZONE", "YOU C", "FRESTEA", "SOSRO", "PUCUK", "JUICE", "JUS", "NU GREEN", "ISOTONIK", "TEBS",
            "GOLDA", "COF", "BVITA", "BUAVITA", "ICHITAN", "FLORIDINA", "MOGU", "TEAJUS"),
    KEBUTUHAN_RUMAH("Kebutuhan rumah", true, true, "SABUN", "RINSO", "SO KLIN", "SOKLIN", "DETERJEN", "DETERGEN",
            "MOLTO", "SUNLIGHT", "MAMA LEMON", "PEMBERSIH", "WIPOL", "SUPERPELL", "BAYGON", "TISU", "TISSUE",
            "PASTA GIGI", "PEPSODENT", "CIPTADENT", "SIKAT GIGI", "SAMPO", "SHAMPO", "SHAMPOO", "LIFEBUOY",
            "LUX", "BIORE", "PEMBALUT", "CHARM", "LAURIER", "KANTONG", "PLASTIK", "KP"),
    JASA("Laundry & jasa", true, false, "LAUNDRY", "LAUNDRI", "CUCI KERING", "CUCI SETRIKA", "CUCI BASAH",
            "CUCI LIPAT", "SETRIKA", "DRY CLEAN", "KILOAN", "BED COVER", "SELIMUT", "POTONG RAMBUT", "CUKUR",
            "ONGKIR", "ONGKOS KIRIM", "SERVIS", "SERVICE"),
    CAMILAN("Camilan", true, true, "CHITATO", "QTELA", "TAO KAE", "TARO", "BISKUIT", "BISCUIT", "ROMA", "OREO",
            "PERMEN", "COKLAT", "CHOCO", "SILVERQUEEN", "KACANG", "WAFER", "TANGO", "BENG BENG", "TOP",
            "GERY", "NABATI", "ES KRIM", "WALLS", "CORNETTO", "KRIPIK", "KERIPIK", "GARUDA", "DUAKELINCI",
            "POTABEE", "LAYS", "PRINGLES"),
    MAKANAN("Makanan & dapur", true, true, "ROTI", "SARI ROTI", "NUGGET", "SOSIS", "TELUR", "BERAS", "MINYAK",
            "BIMOLI", "FILMA", "SANIA", "GULA", "GARAM", "KECAP", "SAUS", "SAMBAL", "TEPUNG", "SARDEN",
            "KORNET", "MENTEGA", "MARGARIN", "SELAI", "ONIGIRI", "NASI", "SRBJADI", "TERIGU",
            "SEGITIGA BIRU", "SASA", "ROYCO", "MASAKO"),
    /** Diberikan ke semua barang di struk rumah makan, kafe, atau warung kopi. */
    MAKAN_LUAR("Makan di luar", true, true),
    LAINNYA("Lainnya", true, true);

    private final String label;
    private final boolean pengeluaran;
    private final boolean dipantau;
    private final List<Pattern> pola;

    Kategori(String label, boolean pengeluaran, boolean dipantau, String... kataKunci) {
        this.label = label;
        this.pengeluaran = pengeluaran;
        this.dipantau = dipantau;
        this.pola = kataKunci.length == 0 ? Collections.<Pattern>emptyList() : Arrays.stream(kataKunci)
                .map(k -> Pattern.compile("(?<![A-Z0-9])" + Pattern.quote(k) + "(?![A-Z0-9])"))
                .collect(Collectors.toList());
    }

    public String label() {
        return label;
    }

    /** False untuk perpindahan uang (tarik tunai, transfer, setoran): tidak dihitung belanja. */
    public boolean pengeluaran() {
        return pengeluaran;
    }

    /** True untuk barang yang harganya masuk akal dipantau dan dibeli ulang. */
    public boolean dipantau() {
        return dipantau;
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
