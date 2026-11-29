package id.my.kadaferhidup.strukin.core;

/** Asal uang masuk. Urutan ini juga urutan pilihan di layar. */
public enum SumberPemasukan {
    GAJI("Gaji"),
    UANG_SAKU("Uang saku"),
    USAHA("Usaha / jualan"),
    KIRIMAN("Kiriman keluarga"),
    BONUS("Bonus / THR"),
    LAINNYA("Lainnya");

    private final String label;

    SumberPemasukan(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
