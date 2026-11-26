package id.my.kadaferhidup.strukin.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import id.my.kadaferhidup.strukin.MainActivity
import id.my.kadaferhidup.strukin.R
import id.my.kadaferhidup.strukin.core.Anggaran
import id.my.kadaferhidup.strukin.core.RingkasanBulan
import id.my.kadaferhidup.strukin.core.Rupiah
import id.my.kadaferhidup.strukin.data.Gudang
import java.time.YearMonth

/** Widget layar utama: belanja bulan ini, sisa anggaran total, dan tombol pindai. */
class StrukinWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        gambar(context, manager, ids)
    }

    companion object {
        const val AKSI_PINDAI = "id.my.kadaferhidup.strukin.PINDAI"

        fun perbarui(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, StrukinWidget::class.java))
            if (ids.isNotEmpty()) gambar(context, manager, ids)
        }

        private fun gambar(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val gudang = Gudang(context)
            val bulan = YearMonth.now()
            val semua = gudang.muatStruk()
            val setel = gudang.muatPengaturan()
            val ringkas = RingkasanBulan.hitung(semua, bulan)
            val total = setel.anggaran.firstOrNull { it.kategori() == null }

            val views = RemoteViews(context.packageName, R.layout.widget_strukin)
            if (setel.pinAktif) {
                // Saat aplikasi dikunci PIN, nominal tidak ditampilkan di layar utama.
                views.setTextViewText(R.id.widget_total, "Terkunci")
                views.setTextViewText(R.id.widget_sisa, "Buka Strukin untuk melihat")
                views.setProgressBar(R.id.widget_bar, 100, 0, false)
            } else {
                views.setTextViewText(R.id.widget_total, Rupiah.format(ringkas.total()))
                if (total != null) {
                    val st = total.status(semua, bulan)
                    views.setProgressBar(R.id.widget_bar, 100, minOf(100, st.persen()), false)
                    views.setTextViewText(
                        R.id.widget_sisa,
                        if (st.level() == Anggaran.Level.LEWAT) "Lewat ${Rupiah.format(-st.sisa())} dari anggaran"
                        else "Sisa anggaran ${Rupiah.format(st.sisa())}"
                    )
                } else {
                    views.setProgressBar(R.id.widget_bar, 100, 0, false)
                    views.setTextViewText(R.id.widget_sisa, "${ringkas.jumlahStruk()} struk bulan ini")
                }
            }

            val buka = PendingIntent.getActivity(
                context, 0, Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val pindai = PendingIntent.getActivity(
                context, 1,
                Intent(context, MainActivity::class.java).setAction(AKSI_PINDAI),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            views.setOnClickPendingIntent(R.id.widget_akar, buka)
            views.setOnClickPendingIntent(R.id.widget_pindai, pindai)
            manager.updateAppWidget(ids, views)
        }
    }
}
