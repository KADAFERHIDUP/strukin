package id.my.kadaferhidup.strukin.core;

import java.util.EnumMap;
import java.util.Map;

/**
 * Jenis tempat asal struk, untuk saringan di Riwayat dan ringkasan di Statistik. Struk apa pun punya
 * jenis, bukan hanya Alfamart dan Indomaret. Jenis dihitung dari isi struk (tidak disimpan), jadi
 * struk lama langsung ikut terkelompok dan berubah sendiri saat kategori barangnya diubah.
 */
public enum JenisTempat {
    MINIMARKET("Minimarket"),
    MAKAN("Makan"),
    BENSIN("Bensin"),
    JASA("Laundry & jasa"),
    APOTEK("Apotek"),
    TAGIHAN("Tagihan"),
    BANK("ATM & bank"),
    LAINNYA("Lainnya");

    private final String label;

    JenisTempat(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    /** Jenis tempat dari satu struk: jaringan minimarket, uang pindah, lalu jenis dengan nilai terbesar. */
    public static JenisTempat dari(Struk s) {
        if (s.toko() != Toko.TIDAK_DIKENAL) {
            return MINIMARKET;
        }
        if (s.uangPindah() > 0) {
            return BANK;
        }
        if (s.items().isEmpty()) {
            return dariKategori(Kategori.tebak(s.namaToko()));
        }
        Map<JenisTempat, Long> nilai = new EnumMap<>(JenisTempat.class);
        for (ItemStruk i : s.items()) {
            nilai.merge(dariKategori(i.kategori()), i.bersih(), Math::addExact);
        }
        return nilai.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(LAINNYA);
    }

    private static JenisTempat dariKategori(Kategori k) {
        switch (k) {
            case MAKAN_LUAR:
                return MAKAN;
            case BBM:
                return BENSIN;
            case JASA:
                return JASA;
            case KESEHATAN:
                return APOTEK;
            case TAGIHAN:
                return TAGIHAN;
            case BIAYA_BANK:
            case TARIK_TUNAI:
            case TRANSFER:
            case SETORAN:
                return BANK;
            default:
                return LAINNYA;
        }
    }
}
