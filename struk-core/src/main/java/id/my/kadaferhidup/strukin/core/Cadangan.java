package id.my.kadaferhidup.strukin.core;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Pengganti login dan sinkron cloud: file cadangan terenkripsi. Aplikasi tidak pernah mengunggah
 * apa pun; pengguna sendiri yang menyimpan file ini lewat pemilih file Android (ke Google Drive,
 * WhatsApp, flashdisk, dsb.) dan membukanya lagi di HP baru dengan sandi yang sama.
 *
 * <p>Format: {@code "STRUKIN1" | iterasi (int) | salt (16) | iv (12) | ciphertext+tag}.
 * Kunci diturunkan dengan PBKDF2-SHA256, isi dienkripsi AES-256-GCM, dan seluruh kepala ikut
 * diautentikasi sehingga file yang diubah sedikit pun akan ditolak.
 */
public final class Cadangan {
    static final byte[] MAGIC = "STRUKIN1".getBytes(StandardCharsets.US_ASCII);
    static final int ITERASI = 210_000;
    static final int ITERASI_MIN = 100_000;
    static final int ITERASI_MAKS = 2_000_000;
    public static final int SANDI_MIN = 8;
    /** Batas ukuran file cadangan yang mau dibuka, supaya file aneh tidak menghabiskan memori. */
    public static final int UKURAN_MAKS = 64 * 1024 * 1024;
    private static final int KEPALA = MAGIC.length + 4 + 16 + 12;

    private Cadangan() {
    }

    /** Sandi salah, atau file rusak/diubah. Sengaja tidak dibedakan. */
    public static final class GagalDibuka extends Exception {
        private static final long serialVersionUID = 1L;

        public GagalDibuka(String pesan) {
            super(pesan);
        }
    }

    public static byte[] kunci(byte[] isi, char[] sandi) {
        if (sandi == null || sandi.length < SANDI_MIN) {
            throw new IllegalArgumentException("Sandi cadangan minimal " + SANDI_MIN + " karakter.");
        }
        if (isi.length > UKURAN_MAKS - KEPALA - 16) {
            throw new IllegalArgumentException("Data terlalu besar untuk satu file cadangan.");
        }
        SecureRandom acak = new SecureRandom();
        byte[] salt = new byte[16];
        byte[] iv = new byte[12];
        acak.nextBytes(salt);
        acak.nextBytes(iv);
        ByteBuffer kepala = ByteBuffer.allocate(KEPALA).put(MAGIC).putInt(ITERASI).put(salt).put(iv);
        try {
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.ENCRYPT_MODE, kunciDari(sandi, salt, ITERASI), new GCMParameterSpec(128, iv));
            c.updateAAD(kepala.array());
            byte[] ct = c.doFinal(isi);
            return ByteBuffer.allocate(KEPALA + ct.length).put(kepala.array()).put(ct).array();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Enkripsi tidak tersedia", e);
        }
    }

    public static byte[] buka(byte[] berkas, char[] sandi) throws GagalDibuka {
        if (berkas == null || berkas.length < KEPALA + 16 || berkas.length > UKURAN_MAKS) {
            throw new GagalDibuka("Ini bukan file cadangan Strukin.");
        }
        if (!Arrays.equals(Arrays.copyOf(berkas, MAGIC.length), MAGIC)) {
            throw new GagalDibuka("Ini bukan file cadangan Strukin.");
        }
        ByteBuffer b = ByteBuffer.wrap(berkas);
        ((java.nio.Buffer) b).position(MAGIC.length); // cast: kompatibel Android lama
        int iterasi = b.getInt();
        if (iterasi < ITERASI_MIN || iterasi > ITERASI_MAKS) {
            throw new GagalDibuka("File cadangan rusak.");
        }
        byte[] salt = new byte[16];
        byte[] iv = new byte[12];
        b.get(salt).get(iv);
        if (sandi == null || sandi.length == 0) {
            throw new GagalDibuka("Sandi salah atau file cadangan rusak.");
        }
        try {
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.DECRYPT_MODE, kunciDari(sandi, salt, iterasi), new GCMParameterSpec(128, iv));
            c.updateAAD(berkas, 0, KEPALA);
            return c.doFinal(berkas, KEPALA, berkas.length - KEPALA);
        } catch (AEADBadTagException e) {
            throw new GagalDibuka("Sandi salah atau file cadangan rusak.");
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Dekripsi tidak tersedia", e);
        }
    }

    private static SecretKeySpec kunciDari(char[] sandi, byte[] salt, int iterasi)
            throws GeneralSecurityException {
        PBEKeySpec spec = new PBEKeySpec(sandi, salt, iterasi, 256);
        try {
            byte[] k = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            return new SecretKeySpec(k, "AES");
        } finally {
            spec.clearPassword();
        }
    }
}
