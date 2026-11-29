package id.my.kadaferhidup.strukin

import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import id.my.kadaferhidup.strukin.core.Anggaran
import id.my.kadaferhidup.strukin.core.CatatanStruk
import id.my.kadaferhidup.strukin.core.ItemStruk
import id.my.kadaferhidup.strukin.core.Kategori
import id.my.kadaferhidup.strukin.core.LaporanBulan
import id.my.kadaferhidup.strukin.core.Pemasukan
import id.my.kadaferhidup.strukin.core.Struk
import id.my.kadaferhidup.strukin.core.SumberPemasukan
import id.my.kadaferhidup.strukin.core.Toko
import id.my.kadaferhidup.strukin.ui.LaporanPdf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth

/** Laporan bulanan benar-benar menjadi PDF yang bisa dibuka, dan berpindah halaman saat struknya banyak. */
@RunWith(AndroidJUnit4::class)
class LaporanPdfTest {
    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext
    private val bulan = YearMonth.of(2026, 11)

    private fun struk(id: Long, hari: Int, total: Long, nama: String) = CatatanStruk(
        id,
        Struk(
            Toko.TIDAK_DIKENAL, null, nama, null, LocalDateTime.of(2026, 11, hari, 12, 0),
            listOf(ItemStruk("Barang $id", 1, total, total, 0, Kategori.MAKANAN, false)), 0, total,
            null, null, null, null, null, emptyList(),
        ),
    )

    private fun tulis(l: LaporanBulan): Pair<File, Int> {
        val f = File(ctx.cacheDir, "laporan-uji.pdf")
        val halaman = f.outputStream().use { LaporanPdf.tulis(l, "Ahmad Umraithi", it) }
        return f to halaman
    }

    private fun halamanDibaca(f: File): Int =
        PdfRenderer(ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY)).use { it.pageCount }

    @Test
    fun laporanSatuHalaman() {
        val l = LaporanBulan.susun(
            listOf(struk(1, 3, 49_500, "Laundry Bersih"), struk(2, 5, 120_000, "Warung Bu Ani")),
            listOf(Pemasukan(1, LocalDate.of(2026, 11, 1), 3_000_000, SumberPemasukan.GAJI, "Gaji")),
            listOf(Anggaran(null, 1_000_000)), bulan,
        )
        val (f, halaman) = tulis(l)
        assertTrue(f.readBytes().copyOfRange(0, 5).toString(Charsets.US_ASCII) == "%PDF-")
        assertEquals(1, halaman)
        assertEquals(1, halamanDibaca(f))
    }

    @Test
    fun banyakStrukBerpindahHalaman() {
        val semua = (1..120L).map { struk(it, (it % 28 + 1).toInt(), 10_000 + it, "Toko dengan nama yang cukup panjang nomor $it") }
        val (f, halaman) = tulis(LaporanBulan.susun(semua, emptyList(), emptyList(), bulan))
        assertTrue("120 struk tidak muat satu halaman, dapat $halaman", halaman >= 3)
        assertEquals(halaman, halamanDibaca(f))
    }

    @Test
    fun bulanKosongTetapJadiPdf() {
        val (f, halaman) = tulis(LaporanBulan.susun(emptyList(), emptyList(), emptyList(), bulan))
        assertEquals(1, halaman)
        assertEquals(1, halamanDibaca(f))
    }
}
