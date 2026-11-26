package id.my.kadaferhidup.strukin.core;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Objects;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Fitur "Kunci aplikasi" dengan PIN 6 angka. PIN tidak pernah disimpan, hanya hash PBKDF2-SHA256
 * dengan salt acak. Percobaan salah berturut-turut membuat aplikasi terkunci makin lama.
 * Sidik jari ditangani di aplikasi Android dan memakai PIN ini sebagai cadangan.
 */
public final class KunciPin {
    public static final int PANJANG = 6;
    static final int ITERASI = 120_000;
    public static final int GAGAL_SEBELUM_JEDA = 5;
    static final Duration JEDA_AWAL = Duration.ofSeconds(30);
    static final Duration JEDA_MAKS = Duration.ofHours(1);

    private KunciPin() {
    }

    /** Yang disimpan di HP. Tidak berisi PIN. */
    public record HashPin(byte[] salt, int iterasi, byte[] hash) {
        public HashPin {
            salt = salt.clone();
            hash = hash.clone();
        }

        @Override
        public byte[] salt() {
            return salt.clone();
        }

        @Override
        public byte[] hash() {
            return hash.clone();
        }
    }

    /** Alasan PIN ditolak, atau null jika PIN boleh dipakai. */
    public static String alasanDitolak(char[] pin) {
        if (pin == null || pin.length != PANJANG) {
            return "PIN harus " + PANJANG + " angka.";
        }
        for (char c : pin) {
            if (c < '0' || c > '9') {
                return "PIN hanya boleh berisi angka.";
            }
        }
        boolean sama = true;
        boolean naik = true;
        boolean turun = true;
        for (int i = 1; i < pin.length; i++) {
            sama &= pin[i] == pin[0];
            naik &= pin[i] == pin[i - 1] + 1;
            turun &= pin[i] == pin[i - 1] - 1;
        }
        if (sama || naik || turun) {
            return "PIN terlalu mudah ditebak. Hindari angka sama atau berurutan.";
        }
        return null;
    }

    public static HashPin buat(char[] pin) {
        String alasan = alasanDitolak(pin);
        if (alasan != null) {
            throw new IllegalArgumentException(alasan);
        }
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        return new HashPin(salt, ITERASI, turunkan(pin, salt, ITERASI));
    }

    public static boolean cocok(char[] pin, HashPin tersimpan) {
        Objects.requireNonNull(tersimpan, "tersimpan");
        if (pin == null || pin.length != PANJANG) {
            return false;
        }
        byte[] h = turunkan(pin, tersimpan.salt(), tersimpan.iterasi());
        return MessageDigest.isEqual(h, tersimpan.hash());
    }

    static byte[] turunkan(char[] pin, byte[] salt, int iterasi) {
        PBEKeySpec spec = new PBEKeySpec(pin, salt, iterasi, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("PBKDF2 tidak tersedia", e);
        } finally {
            spec.clearPassword();
        }
    }

    /**
     * Penjaga percobaan PIN. Setelah 5 kali salah, aplikasi terkunci 30 detik, lalu jedanya
     * berlipat dua setiap salah lagi sampai paling lama 1 jam. Status ini disimpan aplikasi
     * supaya tidak hilang saat aplikasi ditutup paksa.
     */
    public static final class Penjaga {
        private final Clock jam;
        private int gagal;
        private Instant terkunciSampai = Instant.EPOCH;

        public Penjaga(Clock jam, int gagalTersimpan, Instant terkunciSampaiTersimpan) {
            this.jam = Objects.requireNonNull(jam);
            this.gagal = Math.max(0, gagalTersimpan);
            this.terkunciSampai = terkunciSampaiTersimpan == null ? Instant.EPOCH : terkunciSampaiTersimpan;
        }

        public boolean terkunci() {
            return jam.instant().isBefore(terkunciSampai);
        }

        public Duration sisaJeda() {
            Duration d = Duration.between(jam.instant(), terkunciSampai);
            return d.isNegative() ? Duration.ZERO : d;
        }

        /** Mencoba PIN. Selama terkunci, PIN tidak diperiksa sama sekali. */
        public boolean coba(char[] pin, HashPin tersimpan) {
            if (terkunci()) {
                return false;
            }
            if (cocok(pin, tersimpan)) {
                gagal = 0;
                terkunciSampai = Instant.EPOCH;
                return true;
            }
            gagal++;
            if (gagal >= GAGAL_SEBELUM_JEDA) {
                int pangkat = Math.min(gagal - GAGAL_SEBELUM_JEDA, 10);
                Duration jeda = JEDA_AWAL.multipliedBy(1L << pangkat);
                if (jeda.compareTo(JEDA_MAKS) > 0) {
                    jeda = JEDA_MAKS;
                }
                terkunciSampai = jam.instant().plus(jeda);
            }
            return false;
        }

        public int gagal() {
            return gagal;
        }

        public Instant terkunciSampai() {
            return terkunciSampai;
        }
    }

    /** Menghapus isi array PIN dari memori setelah dipakai. */
    public static void hapus(char[] pin) {
        if (pin != null) {
            Arrays.fill(pin, '\0');
        }
    }
}
