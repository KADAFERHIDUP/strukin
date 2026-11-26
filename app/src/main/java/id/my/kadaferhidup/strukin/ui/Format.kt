package id.my.kadaferhidup.strukin.ui

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter

object Format {
    private val BULAN = arrayOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember",
    )
    private val BULAN_PENDEK = arrayOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")
    val ISIAN: DateTimeFormatter = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm")

    fun bulan(b: YearMonth): String = "${BULAN[b.monthValue - 1]} ${b.year}"
    fun bulanPendek(b: YearMonth): String = BULAN_PENDEK[b.monthValue - 1]
    fun tanggal(w: LocalDateTime): String = "${w.dayOfMonth} ${BULAN_PENDEK[w.monthValue - 1]}"
    fun jam(w: LocalDateTime): String = "%02d.%02d".format(w.hour, w.minute)
    fun tanggalJam(w: LocalDateTime): String = "${w.dayOfMonth} ${BULAN_PENDEK[w.monthValue - 1]} ${w.year} · ${jam(w)}"

    /** "15.500" tanpa awalan Rp, untuk kolom angka. */
    fun angka(v: Long): String = id.my.kadaferhidup.strukin.core.Rupiah.format(v).removePrefix("Rp").replace("−Rp", "−")

    /** Membaca angka yang diketik pengguna: "15.500", "15500", "Rp15.500". */
    fun bacaAngka(teks: String): Long? {
        val d = teks.filter { it.isDigit() }
        if (d.isEmpty() || d.length > 10) return null
        return d.toLongOrNull()
    }
}

@Composable
fun Modifier.verticalScrollAman(): Modifier = this.verticalScroll(rememberScrollState())
