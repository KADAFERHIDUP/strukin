package id.my.kadaferhidup.strukin

import android.net.Uri
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import id.my.kadaferhidup.strukin.core.PembacaStruk
import id.my.kadaferhidup.strukin.core.Toko
import id.my.kadaferhidup.strukin.ocr.Ocr
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate

/**
 * OCR sungguhan (ML Kit di HP/emulator) atas foto struk Alfamart asli, lalu dibaca PembacaStruk.
 * Ini menguji seluruh jalur pindai, bukan hanya teks yang sudah diketik ulang.
 */
@RunWith(AndroidJUnit4::class)
class OcrStrukAsliTest {
    private val target = InstrumentationRegistry.getInstrumentation().targetContext
    private val aset = InstrumentationRegistry.getInstrumentation().context.assets

    private fun pindai(nama: String): Pair<String, id.my.kadaferhidup.strukin.core.Struk> {
        val f = File(target.cacheDir, nama)
        aset.open("struk/$nama").use { masuk -> f.outputStream().use { masuk.copyTo(it) } }
        val teks = runBlocking { Ocr.bacaTeks(target, Uri.fromFile(f)) }
        Log.i("StrukinOcr", "=== $nama ===\n$teks")
        return teks to PembacaStruk().baca(teks)
    }

    private fun cek(nama: String, total: Long, barang: Int, tanggal: LocalDate) {
        val (teks, s) = pindai(nama)
        val info = "$nama\nPeringatan: ${s.peringatan()}\nBarang: ${s.items().map { "${it.nama()}=${it.bersih()}" }}\nTeks OCR:\n$teks"
        assertEquals(info, Toko.ALFAMART, s.toko())
        assertEquals(info, total, s.total())
        assertEquals(info, barang, s.items().size)
        assertTrue(info, s.cocok())
        assertEquals(info, tanggal, s.waktu()?.toLocalDate())
    }

    @Test
    fun struk22NovDenganDiskon() = cek("alfamart-asli-22nov.png", 53_300, 4, LocalDate.of(2026, 11, 22))

    @Test
    fun struk18NovTanpaTotalBelanjaDenganBarisBatal() = cek("alfamart-asli-18nov.png", 38_000, 4, LocalDate.of(2026, 11, 18))

    @Test
    fun struk12NovSederhana() = cek("alfamart-asli-12nov.png", 16_900, 3, LocalDate.of(2026, 11, 12))

    @Test
    fun struk09NovQrisDuaDiskon() = cek("alfamart-asli-09nov-qris.png", 51_300, 7, LocalDate.of(2026, 11, 9))
}
