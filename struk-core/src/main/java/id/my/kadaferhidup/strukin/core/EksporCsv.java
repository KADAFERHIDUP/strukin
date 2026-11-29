package id.my.kadaferhidup.strukin.core;

import java.util.stream.Collectors;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;

/**
 * Fitur "Ekspor": semua barang dari struk-struk menjadi CSV yang bisa dibuka di Excel atau
 * Google Sheets. Teks yang diawali {@code = + - @}, tab, atau enter diberi tanda kutip tunggal di
 * depan supaya tidak dijalankan sebagai rumus oleh spreadsheet (CSV formula injection).
 */
public final class EksporCsv {
    private static final DateTimeFormatter TGL = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private EksporCsv() {
    }

    public static String buat(List<CatatanStruk> semua) {
        StringBuilder sb = new StringBuilder();
        sb.append("Tanggal,Toko,Alamat,Barang,Kategori,Qty,Harga satuan,Subtotal,Potongan,Dibayar,Dihitung belanja\r\n");
        List<CatatanStruk> urut = semua.stream()
                .sorted(Comparator.comparing(CatatanStruk::waktu, Comparator.nullsLast(Comparator.naturalOrder())))
                .collect(Collectors.toList());
        for (CatatanStruk c : urut) {
            Struk s = c.struk();
            String tgl = s.waktu() == null ? "" : TGL.format(s.waktu());
            for (ItemStruk i : s.items()) {
                sb.append(sel(tgl)).append(',')
                        .append(sel(s.namaTampil())).append(',')
                        .append(sel(s.alamat() == null ? "" : s.alamat())).append(',')
                        .append(sel(i.nama())).append(',')
                        .append(sel(i.kategori().label())).append(',')
                        .append(i.qty()).append(',')
                        .append(i.hargaSatuan()).append(',')
                        .append(i.subtotal()).append(',')
                        .append(i.potongan()).append(',')
                        .append(i.bersih()).append(',')
                        .append(i.kategori().pengeluaran() ? "Ya" : "Tidak").append("\r\n");
            }
            if (s.potonganLain() != 0) {
                sb.append(sel(tgl)).append(',').append(sel(s.namaTampil())).append(',')
                        .append(sel(s.alamat() == null ? "" : s.alamat())).append(',')
                        .append(sel("Potongan struk")).append(",,,,,")
                        .append(s.potonganLain()).append(',').append(-s.potonganLain()).append(",Ya\r\n");
            }
        }
        return sb.toString();
    }

    /** Satu sel teks CSV yang aman. */
    static String sel(String teks) {
        String t = teks == null ? "" : teks;
        if (!t.isEmpty() && "=+-@\t\r".indexOf(t.charAt(0)) >= 0) {
            t = "'" + t;
        }
        if (t.indexOf(',') >= 0 || t.indexOf('"') >= 0 || t.indexOf('\n') >= 0 || t.indexOf('\r') >= 0
                || t.indexOf('\'') == 0) {
            t = "\"" + t.replace("\"", "\"\"") + "\"";
        }
        return t;
    }
}
