package id.my.kadaferhidup.strukin.core;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.OptionalLong;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Mengubah teks hasil OCR sebuah struk menjadi {@link Struk}.
 *
 * <p>Struk Alfamart dan Indomaret dibaca paling rinci. Struk lain (laundry, ATM, SPBU, rumah makan,
 * apotek, tagihan, toko apa pun) dikenali jenisnya dari kata di dalamnya, lalu dibaca: nama tempat,
 * tanggal, barang jika ada, pajak dan biaya layanan, total, tunai, kembalian. Saldo rekening tidak
 * pernah dianggap total.
 *
 * <p>Pembaca ini sengaja tidak pernah melempar exception untuk teks yang aneh: struk yang
 * gagal terbaca tetap menghasilkan {@link Struk} dengan peringatan, supaya pengguna bisa
 * melengkapinya sendiri. Semua pola regex di sini linear (tanpa quantifier bersarang)
 * dan teks dibatasi panjangnya, jadi masukan sebesar apa pun tidak bisa membuatnya macet.
 */
public final class PembacaStruk {
    /** Struk terpanjang pun jauh di bawah ini. */
    public static final int MAKS_KARAKTER = 20_000;
    public static final int MAKS_BARIS = 400;

    /** Jenis struk, dikenali dari kata-kata di dalamnya. */
    enum Jenis { MINIMARKET, TARIK_TUNAI, TRANSFER, SETORAN, SPBU, LAUNDRY, APOTEK, RESTO, TAGIHAN, UMUM }

    private static final Pattern TANGGAL = Pattern.compile(
            "(?<![0-9])(\\d{1,2})[./-](\\d{1,2})[./-](\\d{4}|\\d{2})(?![0-9])"
                    + "(?:[^0-9]{1,12}(\\d{1,2})[:.](\\d{2})(?:[:.](\\d{2}))?)?");
    private static final Pattern TANGGAL_ISO = Pattern.compile(
            "(?<![0-9])(\\d{4})-(\\d{2})-(\\d{2})(?![0-9])(?:[T ](\\d{2}):(\\d{2})(?::(\\d{2}))?)?");
    private static final Pattern TANGGAL_NAMA = Pattern.compile(
            "(?<![0-9])(\\d{1,2})[ ./-]?(JAN|FEB|MAR|APR|MEI|MAY|JUN|JUL|AGU|AGS|AUG|SEP|OKT|OCT|NOV|DES|DEC)[A-Z]{0,7}"
                    + "[ ./-]?(\\d{4}|\\d{2})(?![0-9])(?:[^0-9]{1,12}(\\d{1,2})[:.](\\d{2})(?:[:.](\\d{2}))?)?");
    private static final Pattern POTONGAN = Pattern.compile(
            "(?<![A-Z])(DISC|DISK|DISKON|POTONGAN|POT|HEMAT|PROMO|VOUCHER)(?![A-Z])");
    private static final Pattern TOTAL = Pattern.compile("^TOTAL(?![A-Z])");
    private static final Pattern TAMBAHAN = Pattern.compile(
            "^(PAJAK|PB ?1|PPN|TAX|SERVICE|SERVIS|BIAYA LAYANAN|LAYANAN|ONGKIR|ONGKOS KIRIM|BIAYA KIRIM|"
                    + "ADMIN|BIAYA ADMIN|BIAYA ADM|ADM|PACKING|KEMASAN|BIAYA)(?![A-Z])");
    private static final Pattern POIN = Pattern.compile("^[A-Z]?-?POIN ANDA:? ?(\\d{1,3}(?:[.,]\\d{3})*|\\d{1,9})$");
    private static final Pattern HURUF = Pattern.compile("[A-Za-z]");
    private static final Pattern KATA_BIAYA = Pattern.compile("(?<![A-Z])(BIAYA|ADM|ADMIN|FEE)(?![A-Z])");
    private static final Pattern KATA_JUMLAH = Pattern.compile(
            "(?<![A-Z])(JUMLAH|NOMINAL|AMOUNT|TARIK TUNAI|PENARIKAN|TRANSFER|SETOR|SETORAN|TOTAL)(?![A-Z])");
    private static final Pattern BERPEMISAH = Pattern.compile("\\(?-?(RP\\.?)?\\d{1,3}([.,]\\d{3})+\\)?-?");
    private static final Pattern QTY_SATUAN = Pattern.compile("^(\\d{1,3}(?:[.,]\\d{1,2})?)([A-Za-z]{1,6})$");
    private static final Pattern ANGKA_QTY = Pattern.compile("^\\d{1,3}(?:[.,]\\d{1,2})?$");
    /** Ukuran kemasan yang huruf O-nya sebenarnya angka nol: "33OML", "20OML", "1O0G". */
    private static final Pattern UKURAN_SALAH_O = Pattern.compile(
            "^(\\d[\\dO]*)(ML|L|G|GR|KG|MG|CC|GM)$", Pattern.CASE_INSENSITIVE);
    /** Nominal dengan O untuk 0: "6,2O0", "1O.000". */
    private static final Pattern NOMINAL_SALAH_O = Pattern.compile("^-?\\d[\\dO]*[.,][\\dO]{3}([.,][\\dO]{3})*-?$");
    /** Nomor Bon Alfamart "W560-898-1811CHCZ": empat angka setelah tanda hubung kedua adalah tanggal dan bulan. */
    private static final Pattern BON_ALFAMART = Pattern.compile(
            "\\bBON\\b\\s*:?\\s*[A-Z0-9]{2,6}-\\d{2,4}-(\\d{2})(\\d{2})");
    private static final Pattern VOLUME = Pattern.compile("VOLUME[^0-9]{0,12}(\\d{1,3}(?:[.,]\\d{1,3})?)");
    private static final Set<String> SATUAN = new HashSet<>(Arrays.asList(
            "KG", "KILO", "PCS", "PC", "PCE", "LTR", "LITER", "L", "BKS", "BTL", "PSG", "SET", "PORSI", "PRS",
            "GLS", "GELAS", "BUAH", "BH", "LBR", "LEMBAR", "PAK", "PACK", "DUS", "BOX", "UNIT"));
    private static final List<String> BAYAR_NON_TUNAI = Arrays.asList(
            "QRIS", "DEBIT", "KREDIT", "CREDIT", "OVO", "GOPAY", "DANA", "SHOPEEPAY", "LINKAJA", "FLAZZ",
            "E-MONEY", "EMONEY", "BRIZZI", "I.SAKU", "ISAKU", "ASTRAPAY");
    private static final List<String> KEPALA = Arrays.asList(
            "NPWP", "TELP", "TLP", "KASIR", "STRUK", "BON", "MEMBER", "LAYANAN", "KONSUMEN", "SMS", "WA ",
            "PT.", "PT ", "TBK", "CABANG", "TERIMA KASIH", "KRITIK", "SARAN", "HARGA", "TGL", "JAM", "TANGGAL",
            "WAKTU", "NO.", "NO ", "NO:", "NOTA", "INVOICE", "ORDER", "MEJA", "PELANGGAN", "CUSTOMER", "KARTU",
            "REK", "SPBU", "SHIFT", "IDPEL", "TERMINAL", "REF");
    private static final String[][] BANK = {
            {"BANK SYARIAH INDONESIA", "BSI"}, {"BSI", "BSI"}, {"BANK RAKYAT INDONESIA", "BRI"}, {"BRI", "BRI"},
            {"BANK NEGARA INDONESIA", "BNI"}, {"BNI", "BNI"}, {"MANDIRI", "Mandiri"}, {"BCA", "BCA"},
            {"BANK ACEH", "Bank Aceh"}, {"BTN", "BTN"}, {"CIMB", "CIMB Niaga"}, {"DANAMON", "Danamon"},
            {"PERMATA", "Permata"}, {"SEABANK", "SeaBank"}};
    private static final String[] PRODUK_BBM = {
            "PERTAMAX TURBO", "PERTAMAX", "PERTALITE", "PERTAMINA DEX", "DEXLITE", "BIOSOLAR", "SOLAR",
            "SHELL SUPER", "SHELL V-POWER", "V-POWER", "REVVO"};

    /** Membaca teks OCR. Tidak pernah null, tidak pernah melempar untuk masukan apa pun. */
    public Struk baca(String teks) {
        List<String> peringatan = new ArrayList<>();
        if (teks == null || teks.trim().isEmpty()) {
            peringatan.add("Tidak ada teks yang terbaca dari foto. Coba foto ulang dengan cahaya lebih terang.");
            return new Struk(Toko.TIDAK_DIKENAL, null, null, null, null, Collections.<ItemStruk>emptyList(), 0, null,
                    null, null, null, null, null, peringatan);
        }
        if (teks.length() > MAKS_KARAKTER) {
            teks = teks.substring(0, MAKS_KARAKTER);
            peringatan.add("Teks struk terlalu panjang; hanya bagian awal yang dibaca.");
        }
        List<String> baris = new ArrayList<>();
        for (String b : teks.split("\\R")) {
            String r = b.replace('\t', ' ').trim().replaceAll(" {2,}", " ");
            if (!r.isEmpty()) {
                baris.add(r);
            }
            if (baris.size() >= MAKS_BARIS) {
                peringatan.add("Struk terlalu banyak baris; sisanya diabaikan.");
                break;
            }
        }
        String semuaBesar = " " + String.join("\n", baris).toUpperCase(Locale.ROOT) + " ";

        List<String> barisAwal = baris.subList(0, Math.min(8, baris.size()));
        Toko toko = Toko.kenali(barisAwal);
        Jenis jenis = toko != Toko.TIDAK_DIKENAL ? Jenis.MINIMARKET : kenaliJenis(semuaBesar);
        String cabang = cariCabang(barisAwal, toko);
        String namaToko = toko == Toko.TIDAK_DIKENAL ? cariNamaToko(baris, jenis, semuaBesar) : null;
        String alamat = cariAlamat(baris);
        Waktu waktuDitemukan = cariWaktuDiSemua(baris);
        LocalDateTime waktu = waktuDitemukan == null ? null : waktuDitemukan.waktu;
        if (toko == Toko.ALFAMART && waktu != null) {
            waktu = cocokkanDenganBon(waktu, semuaBesar);
        }
        boolean jamTerbaca = waktuDitemukan != null && waktuDitemukan.adaJam;

        if (jenis == Jenis.TARIK_TUNAI || jenis == Jenis.TRANSFER || jenis == Jenis.SETORAN) {
            return bacaStrukBank(baris, jenis, namaToko, alamat, waktu, jamTerbaca, peringatan);
        }

        List<ItemStruk> items = new ArrayList<>();
        List<Tambahan> tambahan = new ArrayList<>();
        long potonganLain = 0;
        Long total = null;
        int prioritasTotal = 0; // 3: GRAND TOTAL/TOTAL BELANJA/TOTAL BAYAR, 2: TOTAL, 1: JUMLAH/TAGIHAN/NOMINAL
        Long jumlahKotor = null;
        Long totalDiscTertulis = null;
        Long tunai = null;
        Long kembali = null;
        Long poin = null;
        String metode = null;
        Integer jumlahItemTertulis = null;
        boolean ringkasan = false;
        boolean barisSebelumnyaItem = false;
        String namaTertunda = null;
        boolean tokoUmum = toko == Toko.TIDAK_DIKENAL;

        for (String asli : baris) {
            String b = asli.toUpperCase(Locale.ROOT);
            String[] tok = asli.split(" ");

            // Saldo rekening atau e-wallet bukan uang yang dibelanjakan.
            if (b.contains("SALDO") || b.startsWith("SISA ")) {
                barisSebelumnyaItem = false;
                continue;
            }

            // --- Bagian ringkasan di bawah daftar barang ---
            if (b.startsWith("TOTAL ITEM") || b.startsWith("TOTAL QTY") || b.startsWith("JUMLAH ITEM")) {
                ringkasan = true;
                int posisiJumlah = indeksAngkaBulatPertama(tok);
                if (posisiJumlah >= 0) {
                    long n = Long.parseLong(tok[posisiJumlah].replace(":", ""));
                    if (n <= 999) {
                        jumlahItemTertulis = (int) n;
                    }
                }
                // "Total Item 4 55,100": jumlah harga sebelum diskon, dipakai jika TOTAL tidak tercetak.
                int terakhir = tok.length - 1;
                if (terakhir > posisiJumlah && posisiJumlah >= 0) {
                    OptionalLong kotor = Angka.rupiah(tok[terakhir]);
                    if (kotor.isPresent() && kotor.getAsLong() >= 0) {
                        jumlahKotor = kotor.getAsLong();
                    }
                }
                barisSebelumnyaItem = false;
                continue;
            }
            if (TOTAL.matcher(b).find() && POTONGAN.matcher(b).find()) {
                ringkasan = true; // "Total Disc." / "TOTAL HEMAT": sudah dihitung dari barisnya
                OptionalLong n = nominalTerakhir(tok, false);
                if (n.isPresent()) {
                    totalDiscTertulis = Math.abs(n.getAsLong());
                }
                barisSebelumnyaItem = false;
                continue;
            }
            if (b.startsWith("HARGA JUAL") || b.startsWith("SUBTOTAL") || b.startsWith("SUB TOTAL")) {
                ringkasan = true;
                barisSebelumnyaItem = false;
                continue;
            }
            int prioritas = prioritasTotal(b);
            if (prioritas > 0) {
                OptionalLong n = nominalTerakhir(tok, false);
                if (n.isPresent() && n.getAsLong() >= 0) {
                    if (prioritas >= prioritasTotal) {
                        total = n.getAsLong();
                        prioritasTotal = prioritas;
                    }
                    ringkasan = true;
                    barisSebelumnyaItem = false;
                    continue;
                }
                if (prioritas >= 2) {
                    ringkasan = true;
                    barisSebelumnyaItem = false;
                    continue;
                }
            }
            if (b.startsWith("TUNAI") || b.startsWith("CASH") || b.startsWith("BAYAR") || b.startsWith("DIBAYAR")
                    || b.startsWith("UANG")) {
                ringkasan = true;
                OptionalLong n = nominalTerakhir(tok, false);
                if (n.isPresent()) {
                    tunai = Math.abs(n.getAsLong());
                }
                if (metode == null) {
                    metode = "Tunai";
                }
                continue;
            }
            if (b.startsWith("KEMBALI")) {
                ringkasan = true;
                OptionalLong n = nominalTerakhir(tok, false);
                if (n.isPresent()) {
                    kembali = Math.abs(n.getAsLong());
                }
                continue;
            }
            String nonTunai = cariNonTunai(b);
            if (nonTunai != null && (ringkasan || !items.isEmpty())) {
                ringkasan = true;
                metode = nonTunai;
                continue;
            }
            // Pajak, biaya layanan, ongkir, admin: hanya untuk struk selain minimarket (di sana PPN sudah termasuk).
            Matcher mt = TAMBAHAN.matcher(b);
            if (tokoUmum && mt.find()) {
                OptionalLong n = nominalTerakhir(tok, false);
                if (n.isPresent() && n.getAsLong() > 0 && buangPenghubung(tok).length <= 4) {
                    tambahan.add(new Tambahan(mt.group(1), n.getAsLong()));
                    barisSebelumnyaItem = false;
                    continue;
                }
            }
            if (ringkasan) {
                Matcher mp = POIN.matcher(b);
                if (mp.find() && poin == null) {
                    OptionalLong n = Angka.rupiah(mp.group(1));
                    if (n.isPresent()) {
                        poin = n.getAsLong();
                    }
                }
                continue; // PPN, DPP, info member, dan kaki struk lainnya
            }

            // --- Potongan di bawah satu barang ---
            if (POTONGAN.matcher(b).find()) {
                OptionalLong n = nominalTerakhir(tok, true);
                boolean negatif = n.isPresent() && n.getAsLong() < 0;
                boolean pendek = buangPenghubung(tok).length <= 3;
                if (n.isPresent() && n.getAsLong() != 0 && (negatif || pendek)) {
                    long pot = Math.abs(n.getAsLong());
                    if (barisSebelumnyaItem && !items.isEmpty()
                            && pot <= items.get(items.size() - 1).bersih()) {
                        int i = items.size() - 1;
                        items.set(i, items.get(i).denganPotongan(pot));
                    } else {
                        potonganLain += pot;
                    }
                    namaTertunda = null;
                    continue;
                }
            }

            // --- Baris batal: "KP BRANDING (M) -1 200 -200" ---
            if (batalkan(tok, items)) {
                barisSebelumnyaItem = false;
                namaTertunda = null;
                continue;
            }

            // --- Baris barang ---
            ItemStruk item = barisBarang(tok);
            if (item == null && namaTertunda != null) {
                item = barisAngkaSaja(namaTertunda, tok);
            }
            if (item != null) {
                items.add(item);
                barisSebelumnyaItem = true;
                namaTertunda = null;
                continue;
            }
            barisSebelumnyaItem = false;
            namaTertunda = bolehJadiNama(b) ? asli : null;
        }

        boolean totalDariKotor = false;
        if (prioritasTotal < 2 && jumlahKotor != null) {
            total = jumlahKotor - (totalDiscTertulis == null ? 0 : totalDiscTertulis);
            totalDariKotor = true;
        }

        Kategori kategoriJenis = kategoriUntuk(jenis);
        // Pajak dan biaya layanan dipakai hanya jika membuat jumlah barang pas dengan total.
        if (!tambahan.isEmpty() && total != null) {
            long hitung = jumlahHitung(items, potonganLain);
            List<Tambahan> dipakai = pilihTambahan(tambahan, total - hitung, items.isEmpty());
            for (Tambahan t : dipakai) {
                items.add(new ItemStruk(t.label(), 1, t.nilai, t.nilai, 0, t.kategori(kategoriJenis), false));
            }
        }
        // Rumah makan, SPBU, laundry, apotek, tagihan: semua barangnya ikut jenis tempatnya.
        if (kategoriJenis != null) {
            for (int i = 0; i < items.size(); i++) {
                ItemStruk it = items.get(i);
                if (it.kategori() == Kategori.BIAYA_BANK || it.kategori() == Kategori.JASA && jenis != Jenis.LAUNDRY) {
                    continue;
                }
                items.set(i, new ItemStruk(it.nama(), it.qty(), it.hargaSatuan(), it.subtotal(), it.potongan(),
                        kategoriJenis, it.perluCek()));
            }
        }
        // Struk tanpa rincian (SPBU, tagihan, toko kecil): dicatat sebagai satu pengeluaran.
        boolean disederhanakan = false;
        if (total != null && total > 0 && jenis != Jenis.MINIMARKET) {
            long sisa = total - jumlahHitung(items, potonganLain);
            boolean tanpaBarang = items.stream().noneMatch(it -> it.kategori() != Kategori.BIAYA_BANK
                    && !isTambahan(it, tambahan));
            if (tanpaBarang && sisa > 0) {
                items.add(0, new ItemStruk(namaPengeluaran(jenis, namaToko, semuaBesar), 1, sisa, sisa, 0,
                        kategoriJenis != null ? kategoriJenis : Kategori.LAINNYA, false));
                disederhanakan = true;
            }
        }

        if (toko == Toko.TIDAK_DIKENAL && namaToko == null) {
            peringatan.add("Nama tempat tidak terbaca. Isi nama tokonya secara manual.");
        }
        if (waktu == null) {
            peringatan.add("Tanggal transaksi tidak terbaca. Isi tanggalnya secara manual.");
        } else if (!jamTerbaca) {
            peringatan.add("Jam transaksi tidak terbaca.");
        }
        if (items.isEmpty()) {
            peringatan.add("Tidak ada barang yang terbaca. Foto ulang atau tambahkan barang secara manual.");
        }
        if (disederhanakan && jenis == Jenis.UMUM) {
            peringatan.add("Rincian barang tidak terbaca; struk dicatat sebagai satu pengeluaran.");
        }
        long perluCek = 0;
        for (ItemStruk i : items) {
            if (i.perluCek()) {
                perluCek++;
            }
        }
        if (perluCek > 0) {
            peringatan.add(perluCek + " barang angkanya tidak konsisten dan perlu dicek.");
        }

        Struk hasil = new Struk(toko, cabang, namaToko, alamat, waktu, items, potonganLain, total, tunai, kembali,
                metode, jumlahItemTertulis, poin, peringatan);
        List<String> akhir = new ArrayList<>(peringatan);
        if (total == null && !items.isEmpty()) {
            akhir.add("Total tidak terbaca; dipakai hasil hitung " + Rupiah.format(hasil.jumlahHitung()) + ".");
        } else if (total != null && !items.isEmpty() && !hasil.cocok()) {
            akhir.add("Jumlah barang " + Rupiah.format(hasil.jumlahHitung()) + " beda "
                    + Rupiah.format(Math.abs(total - hasil.jumlahHitung())) + " dari total struk "
                    + Rupiah.format(total) + ". Cek barang yang terlewat atau salah baca.");
        }
        if (jumlahItemTertulis != null && !items.isEmpty()) {
            long totalQty = 0;
            for (ItemStruk i : items) {
                totalQty += i.qty();
            }
            if (jumlahItemTertulis != items.size() && jumlahItemTertulis != totalQty) {
                akhir.add("Struk menulis " + jumlahItemTertulis + " item, tetapi terbaca " + items.size()
                        + " baris barang.");
            }
        }
        if (total != null && tunai != null && kembali != null && tunai - total != kembali) {
            akhir.add(totalDariKotor
                    ? "Total dihitung dari Total Item, tetapi tidak cocok dengan tunai dan kembalian. Cek totalnya."
                    : "Tunai dikurangi total tidak sama dengan kembalian. Cek angka pembayaran.");
        }
        return new Struk(toko, cabang, namaToko, alamat, waktu, items, potonganLain, total, tunai, kembali, metode,
                jumlahItemTertulis, poin, akhir);
    }

    // ------------------------------------------------------------------ struk bank (ATM / teller)

    /** Struk tarik tunai, transfer, atau setoran: jumlah uang yang dipindah dan biaya adminnya. */
    private static Struk bacaStrukBank(List<String> baris, Jenis jenis, String namaToko, String alamat,
                                       LocalDateTime waktu, boolean jamTerbaca, List<String> peringatan) {
        Long jumlah = null;
        long biaya = 0;
        for (String asli : baris) {
            String b = asli.toUpperCase(Locale.ROOT);
            if (b.contains("SALDO") || b.startsWith("SISA") || b.contains("LIMIT")) {
                continue;
            }
            String[] tok = asli.split(" ");
            boolean kataBiaya = KATA_BIAYA.matcher(b).find();
            boolean kataJumlah = KATA_JUMLAH.matcher(b).find();
            if (!kataBiaya && !kataJumlah) {
                continue;
            }
            OptionalLong n = nominalTerakhir(tok, false);
            if (!n.isPresent() || n.getAsLong() < 0) {
                continue;
            }
            if (kataBiaya) {
                biaya += n.getAsLong();
            } else if (jumlah == null && !b.startsWith("TOTAL")) {
                jumlah = n.getAsLong();
            }
        }
        List<ItemStruk> items = new ArrayList<>();
        Kategori kat = jenis == Jenis.TARIK_TUNAI ? Kategori.TARIK_TUNAI
                : jenis == Jenis.TRANSFER ? Kategori.TRANSFER : Kategori.SETORAN;
        String namaItem = jenis == Jenis.TARIK_TUNAI ? "Tarik tunai" : jenis == Jenis.TRANSFER ? "Transfer" : "Setor tunai";
        if (jumlah != null && jumlah > 0) {
            items.add(new ItemStruk(namaItem, 1, jumlah, jumlah, 0, kat, false));
        }
        if (biaya > 0) {
            items.add(new ItemStruk("Biaya admin", 1, biaya, biaya, 0, Kategori.BIAYA_BANK, false));
        }
        Long total = items.isEmpty() ? null : (jumlah == null ? 0 : jumlah) + biaya;
        if (jumlah == null) {
            peringatan.add("Jumlah uang tidak terbaca. Isi jumlahnya secara manual.");
        }
        if (waktu == null) {
            peringatan.add("Tanggal transaksi tidak terbaca. Isi tanggalnya secara manual.");
        } else if (!jamTerbaca) {
            peringatan.add("Jam transaksi tidak terbaca.");
        }
        return new Struk(Toko.TIDAK_DIKENAL, null, namaToko, alamat, waktu, items, 0, total, null, null, null,
                null, null, peringatan);
    }

    // ------------------------------------------------------------------ jenis & nama tempat

    static Jenis kenaliJenis(String semuaBesar) {
        boolean bank = ada(semuaBesar, "ATM", "BANK", "REKENING", "NO REK", "NO. REK", "TELLER", "BSI", "BRI", "BNI",
                "MANDIRI", "BCA", "BTN", "CIMB");
        if (bank && ada(semuaBesar, "TARIK TUNAI", "PENARIKAN", "WITHDRAWAL")) {
            return Jenis.TARIK_TUNAI;
        }
        if (bank && ada(semuaBesar, "SETOR TUNAI", "SETORAN", "DEPOSIT")) {
            return Jenis.SETORAN;
        }
        if (bank && ada(semuaBesar, "TRANSFER", "TRF", "PEMINDAHBUKUAN") && !ada(semuaBesar, "PLN", "TAGIHAN")) {
            return Jenis.TRANSFER;
        }
        if (ada(semuaBesar, "SPBU", "PERTAMINA", "SHELL", "VIVO", "BP AKR", "BP-AKR", "PERTALITE", "PERTAMAX",
                "DEXLITE", "BIOSOLAR")) {
            return Jenis.SPBU;
        }
        if (ada(semuaBesar, "LAUNDRY", "LAUNDRI", "DRY CLEAN", "KILOAN")) {
            return Jenis.LAUNDRY;
        }
        if (ada(semuaBesar, "APOTEK", "APOTIK", "KIMIA FARMA", "K-24", "KLINIK", "GUARDIAN", "CENTURY")) {
            return Jenis.APOTEK;
        }
        if (ada(semuaBesar, "RESTO", "RESTORAN", "RESTAURANT", "RUMAH MAKAN", "RM", "CAFE", "KAFE", "KEDAI",
                "WARKOP", "WARUNG KOPI", "DINE IN", "TAKE AWAY", "TAKEAWAY", "MEJA", "SERVICE CHARGE", "PB1")) {
            return Jenis.RESTO;
        }
        if (ada(semuaBesar, "PLN", "TOKEN LISTRIK", "PDAM", "BPJS", "INDIHOME", "TAGIHAN")) {
            return Jenis.TAGIHAN;
        }
        return Jenis.UMUM;
    }

    private static boolean ada(String teks, String... kata) {
        for (String k : kata) {
            int dari = 0;
            while (true) {
                int p = teks.indexOf(k, dari);
                if (p < 0) {
                    break;
                }
                boolean awal = p == 0 || !Character.isLetterOrDigit(teks.charAt(p - 1));
                int e = p + k.length();
                boolean akhir = e >= teks.length() || !Character.isLetterOrDigit(teks.charAt(e));
                if (awal && akhir) {
                    return true;
                }
                dari = p + 1;
            }
        }
        return false;
    }

    private static Kategori kategoriUntuk(Jenis j) {
        switch (j) {
            case SPBU:
                return Kategori.BBM;
            case LAUNDRY:
                return Kategori.JASA;
            case APOTEK:
                return Kategori.KESEHATAN;
            case RESTO:
                return Kategori.MAKAN_LUAR;
            case TAGIHAN:
                return Kategori.TAGIHAN;
            default:
                return null;
        }
    }

    private static String cariNamaToko(List<String> baris, Jenis jenis, String semuaBesar) {
        if (jenis == Jenis.TARIK_TUNAI || jenis == Jenis.TRANSFER || jenis == Jenis.SETORAN) {
            int posisi = Integer.MAX_VALUE;
            String bank = null;
            for (String[] b : BANK) {
                int p = semuaBesar.indexOf(b[0]);
                if (p >= 0 && ada(semuaBesar, b[0]) && p < posisi) {
                    posisi = p;
                    bank = b[1];
                }
            }
            String awalan = ada(semuaBesar, "ATM") ? "ATM " : "Bank ";
            return bank == null ? awalan.trim() : (bank.startsWith("Bank") ? bank : awalan + bank);
        }
        for (int i = 0; i < Math.min(6, baris.size()); i++) {
            String asli = baris.get(i);
            int garis = asli.indexOf(" / ");
            if (garis > 0) {
                asli = asli.substring(0, garis);
            }
            String b = asli.toUpperCase(Locale.ROOT).trim();
            int huruf = 0;
            for (int k = 0; k < b.length(); k++) {
                if (Character.isLetter(b.charAt(k))) {
                    huruf++;
                }
            }
            if (huruf < 3 || b.length() > 40 || bolehJadiKepala(b) || cariWaktu(b) != null
                    || b.startsWith("JL") || b.startsWith("JALAN")) {
                continue;
            }
            return asli.trim().replaceAll("[*=#_~]+", "").trim();
        }
        return null;
    }

    private static String namaPengeluaran(Jenis jenis, String namaToko, String semuaBesar) {
        switch (jenis) {
            case SPBU: {
                String produk = "BBM";
                for (String p : PRODUK_BBM) {
                    if (ada(semuaBesar, p)) {
                        produk = Struk.judul(p);
                        break;
                    }
                }
                Matcher v = VOLUME.matcher(semuaBesar);
                return v.find() ? produk + " " + v.group(1) + " L" : produk;
            }
            case TAGIHAN:
                if (ada(semuaBesar, "PLN", "LISTRIK")) {
                    return ada(semuaBesar, "TOKEN") ? "Token listrik" : "Tagihan listrik";
                }
                if (ada(semuaBesar, "PDAM")) {
                    return "Tagihan air";
                }
                if (ada(semuaBesar, "BPJS")) {
                    return "Iuran BPJS";
                }
                if (ada(semuaBesar, "INDIHOME")) {
                    return "Tagihan internet";
                }
                return "Tagihan";
            case LAUNDRY:
                return "Laundry";
            case RESTO:
                return "Makan dan minum";
            case APOTEK:
                return "Obat";
            default:
                return namaToko == null ? "Belanja" : "Belanja di " + Struk.judul(namaToko);
        }
    }

    // ------------------------------------------------------------------ pajak, layanan, ongkir

    private static final class Tambahan {
        final String kata;
        final long nilai;

        Tambahan(String kata, long nilai) {
            this.kata = kata;
            this.nilai = nilai;
        }

        boolean pajak() {
            return kata.startsWith("PAJAK") || kata.startsWith("PB") || kata.equals("PPN") || kata.equals("TAX");
        }

        String label() {
            if (pajak()) {
                return "Pajak";
            }
            if (kata.startsWith("SERVI") || kata.contains("LAYANAN")) {
                return "Biaya layanan";
            }
            if (kata.contains("KIRIM") || kata.equals("ONGKIR")) {
                return "Ongkos kirim";
            }
            if (kata.equals("PACKING") || kata.equals("KEMASAN")) {
                return "Kemasan";
            }
            return "Biaya admin";
        }

        Kategori kategori(Kategori jenis) {
            String l = label();
            if (l.equals("Biaya admin")) {
                return Kategori.BIAYA_BANK;
            }
            if (l.equals("Ongkos kirim")) {
                return Kategori.JASA;
            }
            return jenis != null ? jenis : Kategori.LAINNYA;
        }
    }

    /** Memilih pajak/biaya yang membuat jumlah barang tepat sama dengan total. */
    private static List<Tambahan> pilihTambahan(List<Tambahan> semua, long selisih, boolean tanpaBarang) {
        if (tanpaBarang) {
            // Tanpa rincian barang, semua biaya yang tercetak dipisahkan dari pengeluaran utama.
            long jumlah = 0;
            for (Tambahan t : semua) {
                jumlah += t.nilai;
            }
            return jumlah < selisih ? semua : Collections.<Tambahan>emptyList();
        }
        if (selisih <= 0) {
            return Collections.emptyList();
        }
        long jumlah = 0;
        long jumlahBukanPpn = 0;
        List<Tambahan> bukanPpn = new ArrayList<>();
        for (Tambahan t : semua) {
            jumlah += t.nilai;
            if (!t.kata.equals("PPN")) {
                jumlahBukanPpn += t.nilai;
                bukanPpn.add(t);
            }
        }
        if (jumlah == selisih) {
            return semua;
        }
        if (jumlahBukanPpn == selisih) {
            return bukanPpn;
        }
        for (Tambahan t : semua) {
            if (t.nilai == selisih) {
                return Collections.singletonList(t);
            }
        }
        return Collections.emptyList();
    }

    private static boolean isTambahan(ItemStruk it, List<Tambahan> tambahan) {
        for (Tambahan t : tambahan) {
            if (t.label().equals(it.nama()) && t.nilai == it.subtotal()) {
                return true;
            }
        }
        return false;
    }

    private static long jumlahHitung(List<ItemStruk> items, long potonganLain) {
        long s = 0;
        for (ItemStruk i : items) {
            s += i.bersih();
        }
        return s - potonganLain;
    }

    /** 3: GRAND TOTAL/TOTAL BELANJA/TOTAL BAYAR, 2: TOTAL, 1: JUMLAH/TAGIHAN/NOMINAL, 0: bukan baris total. */
    private static int prioritasTotal(String b) {
        if (b.startsWith("GRAND TOTAL") || b.startsWith("TOTAL BELANJA") || b.startsWith("TOTAL BAYAR")
                || b.startsWith("TOTAL PEMBAYARAN") || b.startsWith("JUMLAH BAYAR") || b.startsWith("TOTAL TAGIHAN")) {
            return 3;
        }
        if (TOTAL.matcher(b).find()) {
            return 2;
        }
        if (b.startsWith("JUMLAH") || b.startsWith("NOMINAL") || b.startsWith("TAGIHAN") || b.startsWith("AMOUNT")
                || b.startsWith("RP TAG")) {
            return 1;
        }
        return 0;
    }

    // ------------------------------------------------------------------ baris barang

    /**
     * Baris pembatalan seperti "KP BRANDING (M) -1 200 -200": mengurangi barang yang sama di atasnya.
     * Jika tidak ada barang yang cocok, baris diabaikan.
     */
    private static boolean batalkan(String[] tok, List<ItemStruk> items) {
        String[] t = buangPenghubung(tok);
        int n = t.length;
        if (n < 3 || !t[n - 1].startsWith("-")) {
            return false;
        }
        OptionalLong h = Angka.rupiah(t[n - 2]);
        OptionalLong s = Angka.rupiah(t[n - 1]);
        if (!h.isPresent() || !s.isPresent() || h.getAsLong() <= 0 || s.getAsLong() >= 0) {
            return false;
        }
        long qty;
        String nama;
        String tq = n >= 4 ? t[n - 3] : "";
        OptionalLong q = Angka.qty(tq.startsWith("-") ? tq.substring(1) : tq);
        if (q.isPresent()) {
            // "-1 200 -200", atau OCR menghilangkan minus di qty: "1 200 -200"
            qty = q.getAsLong();
            nama = gabung(t, 0, n - 3);
        } else {
            // OCR menghilangkan "-1": "KP BRANDING (M) 200 -200"
            long sub = -s.getAsLong();
            if (sub % h.getAsLong() != 0) {
                return false;
            }
            qty = sub / h.getAsLong();
            nama = gabung(t, 0, n - 2);
        }
        if (qty < 1 || !namaWajar(nama)) {
            return false;
        }
        String kunci = PantauHarga.kunci(nama);
        for (int i = items.size() - 1; i >= 0; i--) {
            ItemStruk lama = items.get(i);
            if (PantauHarga.kunci(lama.nama()).equals(kunci) && lama.hargaSatuan() == h.getAsLong()) {
                if (lama.qty() <= qty) {
                    items.remove(i);
                } else {
                    long sisa = lama.qty() - qty;
                    items.set(i, new ItemStruk(lama.nama(), sisa, lama.hargaSatuan(), sisa * lama.hargaSatuan(),
                            Math.min(lama.potongan(), sisa * lama.hargaSatuan()), lama.kategori(), lama.perluCek()));
                }
                return true;
            }
        }
        return false;
    }

    /** "NAMA BARANG QTY HARGA SUBTOTAL" dalam satu baris. Null jika bukan baris barang. */
    private static ItemStruk barisBarang(String[] tok) {
        String[] t = buangPenghubung(tok);
        ItemStruk satuan = barisDenganSatuan(t);
        if (satuan != null) {
            return satuan;
        }
        if (t.length >= 4) {
            OptionalLong q = Angka.qty(t[t.length - 3]);
            OptionalLong h = Angka.rupiah(t[t.length - 2]);
            OptionalLong s = Angka.rupiah(t[t.length - 1]);
            String nama = gabung(t, 0, t.length - 3);
            if (q.isPresent() && h.isPresent() && s.isPresent() && h.getAsLong() > 0 && s.getAsLong() > 0
                    && namaWajar(nama)) {
                long qty = q.getAsLong();
                long harga = h.getAsLong();
                long sub = s.getAsLong();
                boolean konsisten = qty * harga == sub;
                if (konsisten || sub >= harga) {
                    return new ItemStruk(nama, qty, harga, sub, 0, Kategori.tebak(nama), !konsisten);
                }
            }
        }
        // "NAMA HARGA SUBTOTAL" yang angka qty-nya hilang dibaca OCR: "TEBS COOL 330ML 6,200 6,200".
        ItemStruk tanpaQty = barisTanpaQty(t);
        if (tanpaQty != null) {
            return tanpaQty;
        }
        // "NAMA BARANG 16,900" atau "2 Nasi Goreng 50.000": nominal harus berpemisah ribuan seperti di struk.
        if (t.length >= 2) {
            String terakhir = t[t.length - 1];
            String nama = gabung(t, 0, t.length - 1);
            if (BERPEMISAH.matcher(terakhir.toUpperCase(Locale.ROOT)).matches() && namaWajar(nama)
                    && !bolehJadiKepala(nama)) {
                OptionalLong s = Angka.rupiah(terakhir);
                if (s.isPresent() && s.getAsLong() > 0) {
                    long v = s.getAsLong();
                    if (t.length >= 3 && t[0].matches("\\d{1,2}[xX]?")) {
                        long q = Long.parseLong(t[0].replaceAll("[xX]", ""));
                        String sisaNama = gabung(t, 1, t.length - 1);
                        if (q >= 1 && v % q == 0 && namaWajar(sisaNama)) {
                            return new ItemStruk(sisaNama, q, v / q, v, 0, Kategori.tebak(sisaNama), false);
                        }
                    }
                    return new ItemStruk(nama, 1, v, v, 0, Kategori.tebak(nama), false);
                }
            }
        }
        return null;
    }

    /**
     * Dua nominal di ujung baris tanpa qty di antaranya. Qty dihitung dari subtotal ÷ harga. Nominal polos
     * tanpa pemisah ribuan ("KP BRANDING (L) 500 500") hanya diterima jika keduanya sama.
     */
    private static ItemStruk barisTanpaQty(String[] t) {
        int n = t.length;
        if (n < 3) {
            return null;
        }
        String th = t[n - 2];
        String ts = t[n - 1];
        boolean berpemisah = BERPEMISAH.matcher(th.toUpperCase(Locale.ROOT)).matches()
                && BERPEMISAH.matcher(ts.toUpperCase(Locale.ROOT)).matches();
        boolean polosSama = th.matches("\\d{3,6}") && th.equals(ts);
        if (!berpemisah && !polosSama) {
            return null;
        }
        OptionalLong h = Angka.rupiah(th);
        OptionalLong s = Angka.rupiah(ts);
        String nama = gabung(t, 0, n - 2);
        if (!h.isPresent() || !s.isPresent() || h.getAsLong() <= 0 || s.getAsLong() <= 0 || !namaWajar(nama)
                || bolehJadiKepala(nama) || Angka.qty(t[n - 3]).isPresent()) {
            return null;
        }
        long harga = h.getAsLong();
        long sub = s.getAsLong();
        if (sub % harga == 0 && sub / harga <= 999) {
            return new ItemStruk(nama, sub / harga, harga, sub, 0, Kategori.tebak(nama), false);
        }
        // Harga dan subtotal tidak berkelipatan: subtotal yang dipakai, pengguna diminta mengecek.
        return new ItemStruk(nama, 1, sub, sub, 0, Kategori.tebak(nama), true);
    }

    /** "Cuci Setrika 3,5 Kg 7.000 24.500", "Bed Cover 1 pcs 25.000 25.000", "Kain 2kg 7.000 14.000". */
    private static ItemStruk barisDenganSatuan(String[] t) {
        if (t.length < 4) {
            return null;
        }
        int iq = t.length - 3;
        String angka = null;
        String satuan = null;
        int akhirNama = -1;
        Matcher m = QTY_SATUAN.matcher(t[iq]);
        if (m.matches() && SATUAN.contains(m.group(2).toUpperCase(Locale.ROOT))) {
            angka = m.group(1);
            satuan = m.group(2);
            akhirNama = iq;
        } else if (t.length >= 5 && SATUAN.contains(t[iq].toUpperCase(Locale.ROOT))
                && ANGKA_QTY.matcher(t[iq - 1]).matches()) {
            angka = t[iq - 1];
            satuan = t[iq];
            akhirNama = iq - 1;
        }
        if (angka == null) {
            return null;
        }
        OptionalLong h = Angka.rupiah(t[t.length - 2]);
        OptionalLong s = Angka.rupiah(t[t.length - 1]);
        String nama = gabung(t, 0, akhirNama);
        if (!h.isPresent() || !s.isPresent() || h.getAsLong() <= 0 || s.getAsLong() <= 0 || !namaWajar(nama)
                || bolehJadiKepala(nama)) {
            return null;
        }
        long harga = h.getAsLong();
        long sub = s.getAsLong();
        if (angka.matches("\\d{1,3}")) {
            long q = Long.parseLong(angka);
            if (q < 1) {
                return null;
            }
            boolean konsisten = q * harga == sub;
            return new ItemStruk(nama, q, harga, sub, 0, Kategori.tebak(nama), !konsisten);
        }
        // Jumlah pecahan (3,5 kg): disimpan sebagai satu baris dengan beratnya di nama.
        double d = Double.parseDouble(angka.replace(',', '.'));
        boolean konsisten = Math.abs(d * harga - sub) <= Math.max(1, harga / 100.0);
        String namaLengkap = nama + " " + angka + " " + satuan.toLowerCase(Locale.ROOT);
        return new ItemStruk(namaLengkap, 1, sub, sub, 0, Kategori.tebak(nama), !konsisten);
    }

    /** Baris lanjutan "2 x 3,500 7,000" yang namanya ada di baris sebelumnya. */
    private static ItemStruk barisAngkaSaja(String nama, String[] tok) {
        String[] t = buangPenghubung(tok);
        if (t.length != 3) {
            return null;
        }
        OptionalLong q = Angka.qty(t[0]);
        OptionalLong h = Angka.rupiah(t[1]);
        OptionalLong s = Angka.rupiah(t[2]);
        if (!q.isPresent() || !h.isPresent() || !s.isPresent() || h.getAsLong() <= 0 || s.getAsLong() <= 0) {
            return null;
        }
        long qty = q.getAsLong();
        boolean konsisten = qty * h.getAsLong() == s.getAsLong();
        if (!konsisten && s.getAsLong() < h.getAsLong()) {
            return null;
        }
        return new ItemStruk(nama, qty, h.getAsLong(), s.getAsLong(), 0, Kategori.tebak(nama), !konsisten);
    }

    /** Huruf O yang terbaca di tempat angka 0 pada ukuran kemasan dan nominal. "Kopi O" tidak diubah. */
    static String perbaikiNol(String x) {
        Matcher m = UKURAN_SALAH_O.matcher(x);
        if (m.matches() && m.group(1).indexOf('O') >= 0) {
            return m.group(1).replace('O', '0') + m.group(2);
        }
        if (x.indexOf('O') >= 0 && NOMINAL_SALAH_O.matcher(x).matches()) {
            return x.replace('O', '0');
        }
        return x;
    }

    /** Tanggal dan bulan dari nomor Bon Alfamart dipakai untuk membetulkan salah satu yang salah dibaca OCR. */
    private static LocalDateTime cocokkanDenganBon(LocalDateTime w, String semuaBesar) {
        Matcher m = BON_ALFAMART.matcher(semuaBesar);
        if (!m.find()) {
            return w;
        }
        int hari = Integer.parseInt(m.group(1));
        int bulan = Integer.parseInt(m.group(2));
        if (hari < 1 || hari > 31 || bulan < 1 || bulan > 12) {
            return w;
        }
        try {
            if (w.getDayOfMonth() == hari && w.getMonthValue() != bulan) {
                return w.withMonth(bulan);
            }
            if (w.getMonthValue() == bulan && w.getDayOfMonth() != hari) {
                return w.withDayOfMonth(hari);
            }
        } catch (java.time.DateTimeException e) {
            return w;
        }
        return w;
    }

    private static String[] buangPenghubung(String[] tok) {
        List<String> hasil = new ArrayList<>();
        for (String raw : tok) {
            String x = perbaikiNol(raw);
            String u = x.toUpperCase(Locale.ROOT);
            if (!x.isEmpty() && !u.equals("X") && !x.equals("@") && !x.equals(":") && !x.equals("=")
                    && !u.equals("RP") && !u.equals("RP.") && !u.equals("IDR")) {
                hasil.add(x);
            }
        }
        return hasil.toArray(new String[0]);
    }

    private static String gabung(String[] t, int dari, int sampai) {
        return String.join(" ", Arrays.copyOfRange(t, dari, sampai)).trim();
    }

    private static boolean namaWajar(String nama) {
        if (nama.isEmpty() || nama.length() > 60) {
            return false;
        }
        int huruf = 0;
        for (int i = 0; i < nama.length(); i++) {
            if (Character.isLetter(nama.charAt(i))) {
                huruf++;
            }
        }
        return huruf >= 2;
    }

    private static boolean bolehJadiKepala(String nama) {
        String n = nama.toUpperCase(Locale.ROOT);
        if (n.startsWith("JL") || n.startsWith("JALAN") || n.contains(":")) {
            return true;
        }
        for (String k : KEPALA) {
            if (n.startsWith(k) || n.contains(" " + k)) {
                return true;
            }
        }
        return false;
    }

    private static boolean bolehJadiNama(String b) {
        return HURUF.matcher(b).find() && b.length() <= 60 && !bolehJadiKepala(b)
                && Toko.kenali(Collections.singletonList(b)) == Toko.TIDAK_DIKENAL && cariWaktu(b) == null;
    }

    /** Nominal paling kanan di baris, misalnya "TOTAL : 58,400" atau "Total Rp 53.200". */
    private static OptionalLong nominalTerakhir(String[] tok, boolean bolehPolos) {
        for (int i = tok.length - 1; i >= 0; i--) {
            String x = tok[i];
            String u = x.toUpperCase(Locale.ROOT);
            if (x.isEmpty() || x.equals(":") || x.equals("=") || u.equals("RP") || u.equals("RP.") || u.equals("IDR")) {
                continue;
            }
            if (x.startsWith(":")) {
                x = x.substring(1);
            }
            OptionalLong v = Angka.rupiah(x);
            if (v.isPresent()) {
                return v;
            }
            if (!bolehPolos) {
                return OptionalLong.empty();
            }
        }
        return OptionalLong.empty();
    }

    private static int indeksAngkaBulatPertama(String[] tok) {
        for (int i = 0; i < tok.length; i++) {
            if (tok[i].replace(":", "").matches("\\d{1,3}")) {
                return i;
            }
        }
        return -1;
    }

    private static String cariNonTunai(String b) {
        String tanpaSpasi = b.replace(" ", "");
        for (String k : BAYAR_NON_TUNAI) {
            if (tanpaSpasi.startsWith(k)) {
                switch (k) {
                    case "KREDIT":
                    case "CREDIT":
                        return "Kartu kredit";
                    case "DEBIT":
                        return "Debit";
                    case "I.SAKU":
                    case "ISAKU":
                        return "i.saku";
                    case "E-MONEY":
                    case "EMONEY":
                        return "e-money";
                    case "GOPAY":
                        return "GoPay";
                    case "SHOPEEPAY":
                        return "ShopeePay";
                    case "LINKAJA":
                        return "LinkAja";
                    case "ASTRAPAY":
                        return "AstraPay";
                    case "BRIZZI":
                        return "BRIZZI";
                    case "FLAZZ":
                        return "Flazz";
                    default:
                        return k; // QRIS, OVO, DANA
                }
            }
        }
        return null;
    }

    /** "ALFAMART BATUPHAT LHOKS / 0812..." menjadi "BATUPHAT LHOKS". */
    private static String cariCabang(List<String> barisAwal, Toko toko) {
        if (toko == Toko.TIDAK_DIKENAL) {
            return null;
        }
        for (String asli : barisAwal) {
            String b = asli.toUpperCase(Locale.ROOT);
            int posisi = -1;
            int panjang = 0;
            for (String k : new String[] {"ALFAMART", "ALFAMIDI", "INDOMARET"}) {
                int p = b.indexOf(k);
                if (p >= 0) {
                    posisi = p;
                    panjang = k.length();
                    break;
                }
            }
            if (posisi < 0) {
                continue;
            }
            String sisa = b.substring(posisi + panjang);
            int garis = sisa.indexOf('/');
            if (garis >= 0) {
                sisa = sisa.substring(0, garis);
            }
            sisa = sisa.replaceAll("[^A-Z0-9 .()-]", " ").trim().replaceAll(" {2,}", " ");
            if (sisa.startsWith("JL") || sisa.length() < 3 || sisa.length() > 40 || !HURUF.matcher(sisa).find()) {
                return null;
            }
            return sisa;
        }
        return null;
    }

    private static String cariAlamat(List<String> baris) {
        for (int i = 0; i < Math.min(10, baris.size()); i++) {
            String b = baris.get(i).toUpperCase(Locale.ROOT);
            if (b.startsWith("JL") || b.startsWith("JALAN")) {
                return baris.get(i);
            }
            int jl = b.indexOf(" JL.");
            if (jl > 0 && Toko.kenali(Collections.singletonList(b)) != Toko.TIDAK_DIKENAL) {
                return baris.get(i).substring(jl + 1); // "ALFAMART JL. BANDA SAKTI"
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ tanggal

    private static final class Waktu {
        final LocalDateTime waktu;
        final boolean adaJam;

        Waktu(LocalDateTime waktu, boolean adaJam) {
            this.waktu = waktu;
            this.adaJam = adaJam;
        }
    }

    /** Tanggal angka dicari dulu di semua baris; nama bulan ("26 Nov 2026") hanya jika tidak ada. */
    private static Waktu cariWaktuDiSemua(List<String> baris) {
        for (String b : baris) {
            Waktu w = cariWaktu(b);
            if (w != null) {
                return w;
            }
        }
        for (String b : baris) {
            Waktu w = cariWaktuNamaBulan(b.toUpperCase(Locale.ROOT));
            if (w != null) {
                return w;
            }
        }
        return null;
    }

    /** "09-||-2026" dan "09-Il-2026": garis tegak, I, dan l di antara angka tanggal adalah angka 1. */
    private static String rapikanTanggal(String baris) {
        String r = baris.replace('|', '1');
        for (int i = 0; i < 2; i++) {
            r = r.replaceAll("(?<=[0-9./:-])[Il](?=[0-9Il./:-])", "1")
                    .replaceAll("(?<=[0-9./:-])O(?=[0-9O./:-])", "0");
        }
        return r;
    }

    private static Waktu cariWaktu(String asli) {
        String baris = rapikanTanggal(asli);
        Matcher iso = TANGGAL_ISO.matcher(baris);
        while (iso.find()) {
            Waktu w = buatWaktu(Integer.parseInt(iso.group(3)), Integer.parseInt(iso.group(2)),
                    Integer.parseInt(iso.group(1)), iso.group(4), iso.group(5), iso.group(6));
            if (w != null) {
                return w;
            }
        }
        Matcher m = TANGGAL.matcher(baris);
        while (m.find()) {
            Waktu w = buatWaktu(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)),
                    Integer.parseInt(m.group(3)), m.group(4), m.group(5), m.group(6));
            if (w != null) {
                return w;
            }
        }
        return null;
    }

    private static Waktu cariWaktuNamaBulan(String besar) {
        Matcher m = TANGGAL_NAMA.matcher(besar);
        while (m.find()) {
            Waktu w = buatWaktu(Integer.parseInt(m.group(1)), bulanDariNama(m.group(2)),
                    Integer.parseInt(m.group(3)), m.group(4), m.group(5), m.group(6));
            if (w != null) {
                return w;
            }
        }
        return null;
    }

    private static int bulanDariNama(String n) {
        switch (n) {
            case "JAN": return 1;
            case "FEB": return 2;
            case "MAR": return 3;
            case "APR": return 4;
            case "MEI":
            case "MAY": return 5;
            case "JUN": return 6;
            case "JUL": return 7;
            case "AGU":
            case "AGS":
            case "AUG": return 8;
            case "SEP": return 9;
            case "OKT":
            case "OCT": return 10;
            case "NOV": return 11;
            default: return 12;
        }
    }

    private static Waktu buatWaktu(int hari, int bulan, int tahun, String jam, String menit, String detik) {
        try {
            if (tahun < 100) {
                tahun += 2000;
            }
            if (tahun < 2000 || tahun > 2100) {
                return null;
            }
            LocalDate tgl = LocalDate.of(tahun, bulan, hari);
            if (jam != null) {
                LocalTime t = LocalTime.of(Integer.parseInt(jam), Integer.parseInt(menit),
                        detik != null ? Integer.parseInt(detik) : 0);
                return new Waktu(LocalDateTime.of(tgl, t), true);
            }
            return new Waktu(tgl.atStartOfDay(), false);
        } catch (DateTimeException | NumberFormatException e) {
            return null; // bukan tanggal yang valid, misalnya potongan NPWP
        }
    }
}
