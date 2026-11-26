package id.my.kadaferhidup.strukin.core;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.OptionalLong;

/**
 * Hasil membaca satu struk. Field yang tidak terbaca bernilai null atau kosong,
 * dan alasannya masuk ke {@link #peringatan()} supaya layar periksa bisa menandainya.
 *
 * @param toko           jaringan minimarket
 * @param cabang         nama cabang dari kepala struk, misalnya "BATUPHAT LHOKS", jika terbaca
 * @param alamat         baris alamat toko jika terbaca
 * @param waktu          tanggal dan jam transaksi
 * @param items          barang yang terbaca
 * @param potonganLain   potongan yang tidak menempel ke satu barang (positif)
 * @param total          total yang tertulis di struk, jika terbaca
 * @param tunai          uang yang dibayarkan, jika terbaca
 * @param kembali        kembalian, jika terbaca
 * @param metodeBayar    "Tunai", "QRIS", "Debit", dsb.
 * @param jumlahItemTertulis "TOTAL ITEM" di struk, jika ada
 * @param poinMember     saldo poin member (A-POIN Alfagift) yang tercetak, jika ada
 * @param peringatan     hal yang perlu dicek pengguna, dalam bahasa Indonesia
 */
public record Struk(Toko toko, String cabang, String alamat, LocalDateTime waktu, List<ItemStruk> items,
                    long potonganLain, Long total, Long tunai, Long kembali, String metodeBayar,
                    Integer jumlahItemTertulis, Long poinMember, List<String> peringatan) {

    public Struk {
        Objects.requireNonNull(toko, "toko");
        items = Salin.daftar(items);
        peringatan = Salin.daftar(peringatan);
    }

    /** Jumlah semua baris barang setelah potongan, dikurangi potongan umum. */
    public long jumlahHitung() {
        long s = 0;
        for (ItemStruk i : items) {
            s = Math.addExact(s, i.bersih());
        }
        return s - potonganLain;
    }

    /** Total potongan yang dinikmati pembeli. */
    public long totalPotongan() {
        long s = potonganLain;
        for (ItemStruk i : items) {
            s += i.potongan();
        }
        return s;
    }

    /** True jika total tertulis ada dan sama persis dengan hasil hitung barang. */
    public boolean cocok() {
        return total != null && total == jumlahHitung();
    }

    /** Total yang dipakai aplikasi: yang tertulis di struk, atau hasil hitung jika total tidak terbaca. */
    public long totalDipakai() {
        return total != null ? total : jumlahHitung();
    }

    /** Nama yang ditampilkan, misalnya "Alfamart Batuphat Lhoks". */
    public String namaTampil() {
        if (cabang == null || cabang.isEmpty()) {
            return toko.label();
        }
        StringBuilder sb = new StringBuilder(toko.label());
        for (String kata : cabang.toLowerCase(java.util.Locale.ROOT).split(" ")) {
            if (!kata.isEmpty()) {
                sb.append(' ').append(Character.toUpperCase(kata.charAt(0))).append(kata.substring(1));
            }
        }
        return sb.toString();
    }

    /** Salinan dengan barang dan potongan yang sudah diperbaiki pengguna di layar periksa. */
    public Struk denganIsi(Toko tokoBaru, LocalDateTime waktuBaru, List<ItemStruk> itemsBaru, long potonganLainBaru,
                           Long totalBaru) {
        return new Struk(tokoBaru, cabang, alamat, waktuBaru, itemsBaru, potonganLainBaru, totalBaru, tunai, kembali,
                metodeBayar, jumlahItemTertulis, poinMember, peringatan);
    }

    public OptionalLong selisih() {
        return total == null ? OptionalLong.empty() : OptionalLong.of(total - jumlahHitung());
    }
}
