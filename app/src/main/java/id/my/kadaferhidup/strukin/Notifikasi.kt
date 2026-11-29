package id.my.kadaferhidup.strukin

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import id.my.kadaferhidup.strukin.core.Anggaran

/**
 * Notifikasi anggaran. Dibuat di HP saat struk disimpan, tanpa server dan tanpa internet.
 * Di layar kunci hanya tampil "Kabar anggaran", nominalnya baru terlihat setelah HP dibuka.
 */
object Notifikasi {
    private const val SALURAN = "anggaran"
    const val AKSI_ANGGARAN = "id.my.kadaferhidup.strukin.BUKA_ANGGARAN"

    /** Android 13+ butuh izin; di bawahnya cukup notifikasi tidak dimatikan pengguna. */
    fun perluIzin(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    fun diizinkan(ctx: Context): Boolean {
        val izin = !perluIzin() ||
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        return izin && NotificationManagerCompat.from(ctx).areNotificationsEnabled()
    }

    private fun siapkanSaluran(ctx: Context) {
        val s = NotificationChannel(SALURAN, "Anggaran", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "Kabar saat anggaran terpakai ${Anggaran.AMBANG_PERINGATAN}% dan saat lewat batas"
        }
        ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(s)
    }

    fun kirimAnggaran(ctx: Context, status: List<Anggaran.Status>) {
        if (status.isEmpty() || !diizinkan(ctx)) return
        siapkanSaluran(ctx)
        val buka = Intent(ctx, MainActivity::class.java).setAction(AKSI_ANGGARAN)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pi = PendingIntent.getActivity(ctx, 0, buka, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val nm = NotificationManagerCompat.from(ctx)
        for (s in status) {
            val judul = if (s.level() == Anggaran.Level.LEWAT) "Anggaran lewat batas" else "Anggaran hampir habis"
            val teks = Anggaran.kalimat(s)
            val publik = NotificationCompat.Builder(ctx, SALURAN)
                .setSmallIcon(R.drawable.ic_notif)
                .setContentTitle("Kabar anggaran")
                .setContentText("Buka Strukin untuk melihat rinciannya.")
                .build()
            val n = NotificationCompat.Builder(ctx, SALURAN)
                .setSmallIcon(R.drawable.ic_notif)
                .setColor(0xFF7A1016.toInt())
                .setContentTitle(judul)
                .setContentText(teks)
                .setStyle(NotificationCompat.BigTextStyle().bigText(teks))
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setPublicVersion(publik)
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build()
            // Satu notifikasi per anggaran: kabar "lewat" menggantikan kabar "hampir habis".
            val id = 1000 + (s.anggaran().kategori()?.ordinal ?: -1)
            try {
                nm.notify(id, n)
            } catch (e: SecurityException) {
                return // izin dicabut di tengah jalan
            }
        }
    }
}
