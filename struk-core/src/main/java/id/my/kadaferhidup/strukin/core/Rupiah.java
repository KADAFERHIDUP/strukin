package id.my.kadaferhidup.strukin.core;

/** Format rupiah gaya Indonesia: Rp58.400, −Rp2.000. */
public final class Rupiah {
    private Rupiah() {
    }

    public static String format(long nilai) {
        String angka = String.valueOf(Math.abs(nilai));
        StringBuilder sb = new StringBuilder();
        int awal = angka.length() % 3;
        if (awal > 0) {
            sb.append(angka, 0, awal);
        }
        for (int i = awal; i < angka.length(); i += 3) {
            if (sb.length() > 0) {
                sb.append('.');
            }
            sb.append(angka, i, i + 3);
        }
        return (nilai < 0 ? "−Rp" : "Rp") + sb;
    }
}
