package id.my.kadaferhidup.strukin.core;

import java.util.OptionalLong;
import java.util.regex.Pattern;

/**
 * Membaca nominal rupiah dari token hasil OCR. Struk minimarket tidak memakai sen,
 * jadi semua nominal disimpan sebagai long rupiah utuh, tidak pernah double.
 */
final class Angka {
    /** Batas wajar satu nominal di struk minimarket: Rp1 miliar. Di atas itu hampir pasti salah baca. */
    static final long BATAS = 1_000_000_000L;

    private static final Pattern RIBUAN = Pattern.compile("\\d{1,3}([.,]\\d{3})+");
    private static final Pattern RIBUAN_DESIMAL = Pattern.compile("\\d{1,3}([.,]\\d{3})*[.,]\\d{2}");
    private static final Pattern POLOS = Pattern.compile("\\d{1,10}");

    private Angka() {
    }

    /**
     * Mengubah token seperti "15,500", "15.500", "Rp15.500", "-2,000", "(2.000)", "15.5O0" (huruf O dari OCR)
     * menjadi rupiah. Mengembalikan kosong jika token bukan nominal.
     */
    static OptionalLong rupiah(String token) {
        if (token == null) {
            return OptionalLong.empty();
        }
        String t = token.trim();
        if (t.isEmpty() || t.length() > 20) {
            return OptionalLong.empty();
        }
        boolean negatif = false;
        if (t.startsWith("(") && t.endsWith(")")) {
            negatif = true;
            t = t.substring(1, t.length() - 1);
        }
        if (t.startsWith("-")) {
            negatif = true;
            t = t.substring(1);
        } else if (t.endsWith("-")) {
            negatif = true;
            t = t.substring(0, t.length() - 1);
        }
        if (t.regionMatches(true, 0, "RP", 0, 2)) {
            t = t.substring(2);
            if (t.startsWith(".")) {
                t = t.substring(1);
            }
        }
        t = perbaikiOcr(t.trim());
        if (t.isEmpty()) {
            return OptionalLong.empty();
        }

        String digit;
        if (RIBUAN.matcher(t).matches()) {
            digit = t.replace(".", "").replace(",", "");
        } else if (RIBUAN_DESIMAL.matcher(t).matches() && t.length() > 4 && (t.endsWith(",00") || t.endsWith(".00"))) {
            digit = t.substring(0, t.length() - 3).replace(".", "").replace(",", "");
        } else if (POLOS.matcher(t).matches()) {
            digit = t;
        } else {
            return OptionalLong.empty();
        }
        long nilai;
        try {
            nilai = Long.parseLong(digit);
        } catch (NumberFormatException e) {
            return OptionalLong.empty();
        }
        if (nilai > BATAS) {
            return OptionalLong.empty();
        }
        return OptionalLong.of(negatif ? -nilai : nilai);
    }

    /** Huruf yang sering tertukar dengan angka oleh OCR, hanya jika token selain itu memang angka. */
    private static String perbaikiOcr(String t) {
        boolean adaDigit = false;
        for (int i = 0; i < t.length(); i++) {
            char c = t.charAt(i);
            if (Character.isDigit(c)) {
                adaDigit = true;
            } else if ("OoDlI|Ss.,".indexOf(c) < 0) {
                return t;
            }
        }
        if (!adaDigit) {
            return t;
        }
        StringBuilder sb = new StringBuilder(t.length());
        for (int i = 0; i < t.length(); i++) {
            char c = t.charAt(i);
            switch (c) {
                case 'O', 'o', 'D' -> sb.append('0');
                case 'l', 'I', '|' -> sb.append('1');
                case 'S', 's' -> sb.append('5');
                default -> sb.append(c);
            }
        }
        return sb.toString();
    }

    /** Jumlah barang: 1 sampai 999, boleh ditulis "2", "2x", "x2". */
    static OptionalLong qty(String token) {
        if (token == null) {
            return OptionalLong.empty();
        }
        String t = token.trim().toLowerCase(java.util.Locale.ROOT);
        if (t.endsWith("x")) {
            t = t.substring(0, t.length() - 1);
        } else if (t.startsWith("x")) {
            t = t.substring(1);
        }
        if (!t.matches("\\d{1,3}")) {
            return OptionalLong.empty();
        }
        long q = Long.parseLong(t);
        return q >= 1 ? OptionalLong.of(q) : OptionalLong.empty();
    }
}
