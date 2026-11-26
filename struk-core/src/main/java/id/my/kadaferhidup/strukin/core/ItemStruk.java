package id.my.kadaferhidup.strukin.core;

import java.util.Objects;

/**
 * Satu baris barang di struk. Nominal dalam rupiah utuh.
 *
 * @param nama        nama barang seperti tertulis di struk
 * @param qty         jumlah barang
 * @param hargaSatuan harga per barang
 * @param subtotal    nilai baris sebelum potongan (qty × harga)
 * @param potongan    potongan khusus baris ini, bernilai positif (0 jika tidak ada)
 * @param kategori    tebakan kategori
 * @param perluCek    true jika angka baris ini tidak konsisten dan sebaiknya diperiksa pengguna
 */
public record ItemStruk(String nama, long qty, long hargaSatuan, long subtotal, long potongan,
                        Kategori kategori, boolean perluCek) {

    public ItemStruk {
        Objects.requireNonNull(nama, "nama");
        Objects.requireNonNull(kategori, "kategori");
        if (qty < 1) {
            throw new IllegalArgumentException("qty harus minimal 1");
        }
        if (hargaSatuan < 0 || subtotal < 0 || potongan < 0) {
            throw new IllegalArgumentException("nominal tidak boleh negatif");
        }
    }

    /** Nilai yang benar-benar dibayar untuk baris ini. */
    public long bersih() {
        return subtotal - potongan;
    }

    ItemStruk denganPotongan(long tambahan) {
        return new ItemStruk(nama, qty, hargaSatuan, subtotal, potongan + tambahan, kategori, perluCek);
    }
}
