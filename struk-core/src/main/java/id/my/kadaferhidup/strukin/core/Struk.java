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
 * @param namaToko       nama tempat untuk struk selain Alfamart/Indomaret, misalnya "LAUNDRY BERSIH" atau "ATM BSI"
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
public record Struk(Toko toko, String cabang, String namaToko, String alamat, LocalDateTime waktu, List<ItemStruk> items,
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

    /** Nama yang ditampilkan, misalnya "Alfamart Batuphat Lhoks" atau "Laundry Bersih". */
    public String namaTampil() {
        if (toko == Toko.TIDAK_DIKENAL) {
            return namaToko == null || namaToko.trim().isEmpty() ? "Toko lain" : judul(namaToko);
        }
        if (cabang == null || cabang.isEmpty()) {
            return toko.label();
        }
        return toko.label() + " " + judul(cabang);
    }

    private static final java.util.Set<String> SINGKATAN = new java.util.HashSet<>(java.util.Arrays.asList(
            "ATM", "BSI", "BRI", "BNI", "BCA", "BTN", "PLN", "PDAM", "BPJS", "SPBU", "RM", "PT", "CV", "UD", "KFC",
            "QRIS", "UHT", "IPI"));

    /** "LAUNDRY BERSIH" menjadi "Laundry Bersih"; singkatan seperti BSI, ATM, dan PLN tetap kapital. */
    static String judul(String teks) {
        StringBuilder sb = new StringBuilder();
        for (String kata : teks.trim().split(" +")) {
            if (kata.isEmpty()) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(' ');
            }
            String besar = kata.toUpperCase(java.util.Locale.ROOT);
            boolean tanpaVokal = kata.length() <= 4 && kata.equals(besar) && kata.chars().allMatch(Character::isLetter)
                    && besar.chars().noneMatch(c -> "AIUEO".indexOf(c) >= 0);
            boolean singkatan = SINGKATAN.contains(besar) && kata.equals(besar) || tanpaVokal;
            if (singkatan) {
                sb.append(kata);
            } else {
                String k = kata.toLowerCase(java.util.Locale.ROOT);
                sb.append(Character.toUpperCase(k.charAt(0))).append(k.substring(1));
            }
        }
        return sb.toString();
    }

    /**
     * Uang yang benar-benar dibelanjakan: total struk dikurangi tarik tunai, transfer, dan setoran.
     * Struk tarik tunai Rp500.000 dengan biaya admin Rp2.500 menghasilkan Rp2.500.
     */
    public long pengeluaran() {
        long bukan = 0;
        for (ItemStruk i : items) {
            if (!i.kategori().pengeluaran()) {
                bukan = Math.addExact(bukan, i.bersih());
            }
        }
        return Math.max(0, totalDipakai() - bukan);
    }

    /** Kebalikan {@link #pengeluaran()}: tarik tunai, transfer, dan setoran di struk ini. */
    public long uangPindah() {
        return totalDipakai() - pengeluaran();
    }

    /** Salinan dengan nama tempat baru (untuk struk selain Alfamart/Indomaret). */
    public Struk denganNamaToko(String nama) {
        String n = nama == null ? null : nama.trim();
        if (n != null && n.length() > 40) {
            n = n.substring(0, 40);
        }
        return new Struk(toko, cabang, n == null || n.isEmpty() ? null : n, alamat, waktu, items, potonganLain, total,
                tunai, kembali, metodeBayar, jumlahItemTertulis, poinMember, peringatan);
    }

    /** Salinan dengan barang dan potongan yang sudah diperbaiki pengguna di layar periksa. */
    public Struk denganIsi(Toko tokoBaru, LocalDateTime waktuBaru, List<ItemStruk> itemsBaru, long potonganLainBaru,
                           Long totalBaru) {
        return new Struk(tokoBaru, cabang, namaToko, alamat, waktuBaru, itemsBaru, potonganLainBaru, totalBaru, tunai, kembali,
                metodeBayar, jumlahItemTertulis, poinMember, peringatan);
    }

    /**
     * Struk yang hanya berisi total (diisi manual untuk warung, laundry, parkir) diberi satu baris pengganti
     * "Belanja di ...", supaya ikut terhitung di statistik kategori dan tidak dianggap selisih dengan total.
     */
    public Struk denganBarangPengganti() {
        if (!items.isEmpty() || total == null || total <= 0) {
            return this;
        }
        String tempat = namaTampil();
        long nilai = Math.addExact(total, potonganLain);
        ItemStruk pengganti = new ItemStruk("Belanja di " + tempat, 1, nilai, nilai, 0, Kategori.tebak(tempat), false);
        return denganIsi(toko, waktu, java.util.Collections.singletonList(pengganti), potonganLain, total);
    }

    public OptionalLong selisih() {
        return total == null ? OptionalLong.empty() : OptionalLong.of(total - jumlahHitung());
    }
}
