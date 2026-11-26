package id.my.kadaferhidup.strukin.core;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.OptionalLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Mengubah teks hasil OCR struk Alfamart atau Indomaret menjadi {@link Struk}.
 *
 * <p>Pembaca ini sengaja tidak pernah melempar exception untuk teks yang aneh: struk yang
 * gagal terbaca tetap menghasilkan {@link Struk} dengan peringatan, supaya pengguna bisa
 * melengkapinya sendiri. Semua pola regex di sini linear (tanpa quantifier bersarang)
 * dan teks dibatasi panjangnya, jadi masukan sebesar apa pun tidak bisa membuatnya macet.
 */
public final class PembacaStruk {
    /** Struk minimarket terpanjang pun jauh di bawah ini. */
    public static final int MAKS_KARAKTER = 20_000;
    public static final int MAKS_BARIS = 400;

    private static final Pattern TANGGAL = Pattern.compile(
            "(?<![0-9])(\\d{1,2})[./-](\\d{1,2})[./-](\\d{4}|\\d{2})(?![0-9])"
                    + "(?:[^0-9]{1,4}(\\d{1,2})[:.](\\d{2})(?:[:.](\\d{2}))?)?");
    private static final Pattern POTONGAN = Pattern.compile(
            "(?<![A-Z])(DISC|DISK|DISKON|POTONGAN|POT|HEMAT|PROMO|VOUCHER)(?![A-Z])");
    private static final Pattern TOTAL = Pattern.compile("^TOTAL(?![A-Z])");
    private static final Pattern POIN = Pattern.compile("^[A-Z]?-?POIN ANDA:? ?(\\d{1,3}(?:[.,]\\d{3})*|\\d{1,9})$");
    private static final Pattern HURUF = Pattern.compile("[A-Za-z]");
    private static final Pattern BERPEMISAH = Pattern.compile("\\(?-?(RP\\.?)?\\d{1,3}([.,]\\d{3})+\\)?-?");
    private static final List<String> BAYAR_NON_TUNAI = Arrays.asList(
            "QRIS", "DEBIT", "KREDIT", "CREDIT", "OVO", "GOPAY", "DANA", "SHOPEEPAY", "LINKAJA", "FLAZZ",
            "E-MONEY", "EMONEY", "BRIZZI", "I.SAKU", "ISAKU", "ASTRAPAY");
    private static final List<String> KEPALA = Arrays.asList(
            "NPWP", "TELP", "KASIR", "STRUK", "BON", "MEMBER", "LAYANAN", "KONSUMEN", "SMS", "WA ", "PT.",
            "PT ", "TBK", "CABANG", "TERIMA KASIH", "KRITIK", "SARAN", "HARGA", "TGL", "JAM");

    /** Membaca teks OCR. Tidak pernah null, tidak pernah melempar untuk masukan apa pun. */
    public Struk baca(String teks) {
        List<String> peringatan = new ArrayList<>();
        if (teks == null || teks.trim().isEmpty()) {
            peringatan.add("Tidak ada teks yang terbaca dari foto. Coba foto ulang dengan cahaya lebih terang.");
            return new Struk(Toko.TIDAK_DIKENAL, null, null, null, Collections.<ItemStruk>emptyList(), 0, null, null,
                    null, null, null, null, peringatan);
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

        List<String> barisAwal = baris.subList(0, Math.min(8, baris.size()));
        Toko toko = Toko.kenali(barisAwal);
        String cabang = cariCabang(barisAwal, toko);
        String alamat = cariAlamat(baris);
        LocalDateTime waktu = null;
        boolean jamTerbaca = false;
        for (String b : baris) {
            Waktu w = cariWaktu(b);
            if (w != null) {
                waktu = w.waktu;
                jamTerbaca = w.adaJam;
                break;
            }
        }

        List<ItemStruk> items = new ArrayList<>();
        long potonganLain = 0;
        Long total = null;
        boolean totalDariBelanja = false;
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

        for (String asli : baris) {
            String b = asli.toUpperCase(Locale.ROOT);
            String[] tok = asli.split(" ");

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
            if (b.startsWith("TOTAL BELANJA") || b.startsWith("TOTAL BAYAR")
                    || (TOTAL.matcher(b).find() && !totalDariBelanja)) {
                ringkasan = true;
                OptionalLong n = nominalTerakhir(tok, false);
                if (n.isPresent() && n.getAsLong() >= 0) {
                    total = n.getAsLong();
                    totalDariBelanja = b.startsWith("TOTAL BELANJA") || b.startsWith("TOTAL BAYAR");
                }
                barisSebelumnyaItem = false;
                continue;
            }
            if (b.startsWith("TUNAI") || b.startsWith("CASH")) {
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
                if (n.isPresent() && n.getAsLong() != 0) {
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
        if (total == null && jumlahKotor != null) {
            total = jumlahKotor - (totalDiscTertulis == null ? 0 : totalDiscTertulis);
            totalDariKotor = true;
        }

        if (toko == Toko.TIDAK_DIKENAL) {
            peringatan.add("Toko tidak dikenali. Pilih Alfamart atau Indomaret secara manual.");
        }
        if (waktu == null) {
            peringatan.add("Tanggal transaksi tidak terbaca. Isi tanggalnya secara manual.");
        } else if (!jamTerbaca) {
            peringatan.add("Jam transaksi tidak terbaca.");
        }
        if (items.isEmpty()) {
            peringatan.add("Tidak ada barang yang terbaca. Foto ulang atau tambahkan barang secara manual.");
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

        Struk hasil = new Struk(toko, cabang, alamat, waktu, items, potonganLain, total, tunai, kembali, metode,
                jumlahItemTertulis, poin, peringatan);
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
        return new Struk(toko, cabang, alamat, waktu, items, potonganLain, total, tunai, kembali, metode,
                jumlahItemTertulis, poin, akhir);
    }

    /**
     * Baris pembatalan seperti "KP BRANDING (M) -1 200 -200": mengurangi barang yang sama di atasnya.
     * Jika tidak ada barang yang cocok, nilainya dicatat sebagai potongan umum.
     */
    private static boolean batalkan(String[] tok, List<ItemStruk> items) {
        String[] t = buangPenghubung(tok);
        if (t.length < 4 || !t[t.length - 3].startsWith("-")) {
            return false;
        }
        OptionalLong q = Angka.qty(t[t.length - 3].substring(1));
        OptionalLong h = Angka.rupiah(t[t.length - 2]);
        OptionalLong s = Angka.rupiah(t[t.length - 1]);
        String nama = gabung(t, 0, t.length - 3);
        if (!q.isPresent() || !h.isPresent() || !s.isPresent() || s.getAsLong() >= 0 || !namaWajar(nama)) {
            return false;
        }
        long qty = q.getAsLong();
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
        // "NAMA BARANG 16,900": satu barang, hanya jika nominalnya berpemisah ribuan seperti di struk.
        if (t.length >= 2) {
            String terakhir = t[t.length - 1];
            String nama = gabung(t, 0, t.length - 1);
            if (BERPEMISAH.matcher(terakhir.toUpperCase(Locale.ROOT)).matches() && namaWajar(nama)
                    && !bolehJadiKepala(nama)) {
                OptionalLong s = Angka.rupiah(terakhir);
                if (s.isPresent() && s.getAsLong() > 0) {
                    long v = s.getAsLong();
                    return new ItemStruk(nama, 1, v, v, 0, Kategori.tebak(nama), false);
                }
            }
        }
        return null;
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

    private static String[] buangPenghubung(String[] tok) {
        List<String> hasil = new ArrayList<>();
        for (String x : tok) {
            if (!x.isEmpty() && !x.equalsIgnoreCase("x") && !x.equals("@") && !x.equals(":")) {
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

    /** Nominal paling kanan di baris, misalnya "TOTAL : 58,400". */
    private static OptionalLong nominalTerakhir(String[] tok, boolean bolehPolos) {
        for (int i = tok.length - 1; i >= 0; i--) {
            String x = tok[i];
            if (x.isEmpty() || x.equals(":") || x.equals("=")) {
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

    private static final class Waktu {
        final LocalDateTime waktu;
        final boolean adaJam;

        Waktu(LocalDateTime waktu, boolean adaJam) {
            this.waktu = waktu;
            this.adaJam = adaJam;
        }
    }

    private static Waktu cariWaktu(String baris) {
        Matcher m = TANGGAL.matcher(baris);
        while (m.find()) {
            try {
                int hari = Integer.parseInt(m.group(1));
                int bulan = Integer.parseInt(m.group(2));
                int tahun = Integer.parseInt(m.group(3));
                if (tahun < 100) {
                    tahun += 2000;
                }
                if (tahun < 2000 || tahun > 2100) {
                    continue;
                }
                LocalDate tgl = LocalDate.of(tahun, bulan, hari);
                if (m.group(4) != null) {
                    LocalTime jam = LocalTime.of(Integer.parseInt(m.group(4)), Integer.parseInt(m.group(5)),
                            m.group(6) != null ? Integer.parseInt(m.group(6)) : 0);
                    return new Waktu(LocalDateTime.of(tgl, jam), true);
                }
                return new Waktu(tgl.atStartOfDay(), false);
            } catch (DateTimeException | NumberFormatException e) {
                // bukan tanggal yang valid, misalnya potongan NPWP; cari kecocokan berikutnya
            }
        }
        return null;
    }
}
