package id.my.kadaferhidup.strukin.core;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Jaringan minimarket yang dikenali dari kepala struk. */
public enum Toko {
    // "NDOMARET" dan "LFAMART" ikut dicari karena OCR sering salah membaca huruf pertama (I → l, A → 4).
    INDOMARET("Indomaret", Arrays.asList("INDOMARET", "INDOMARCO", "NDOMARET", "NDOMARCO")),
    ALFAMART("Alfamart", Arrays.asList("ALFAMART", "ALFAMIDI", "ALFARIA", "LFAMART", "LFAMIDI")),
    TIDAK_DIKENAL("Toko lain", Collections.emptyList());

    private final String label;
    private final List<String> kataKunci;

    Toko(String label, List<String> kataKunci) {
        this.label = label;
        this.kataKunci = kataKunci;
    }

    public String label() {
        return label;
    }

    /** Mencari jaringan toko dari baris-baris awal struk. */
    static Toko kenali(List<String> barisAwal) {
        for (String baris : barisAwal) {
            String b = baris.toUpperCase(Locale.ROOT).replace(" ", "");
            for (Toko t : values()) {
                for (String k : t.kataKunci) {
                    if (b.contains(k.replace(" ", ""))) {
                        return t;
                    }
                }
            }
        }
        return TIDAK_DIKENAL;
    }
}
