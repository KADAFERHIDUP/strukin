package id.my.kadaferhidup.strukin.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth

object Format {
    private val BULAN = arrayOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember",
    )
    private val BULAN_PENDEK = arrayOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")
    private val HARI = arrayOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")

    fun bulan(b: YearMonth): String = "${BULAN[b.monthValue - 1]} ${b.year}"
    fun bulanPendek(b: YearMonth): String = BULAN_PENDEK[b.monthValue - 1]
    fun tanggal(w: LocalDateTime): String = "${w.dayOfMonth} ${BULAN_PENDEK[w.monthValue - 1]}"
    fun jam(w: LocalDateTime): String = "%02d.%02d".format(w.hour, w.minute)
    fun tanggalJam(w: LocalDateTime): String = "${w.dayOfMonth} ${BULAN_PENDEK[w.monthValue - 1]} ${w.year} · ${jam(w)}"

    /** "Sab, 2 Jan 2027" */
    fun hari(t: LocalDate): String =
        "${HARI[t.dayOfWeek.value - 1]}, ${t.dayOfMonth} ${BULAN_PENDEK[t.monthValue - 1]} ${t.year}"

    /** Angka sumbu grafik: "1,2 jt", "350 rb". */
    fun ringkas(v: Long): String = when {
        v >= 1_000_000 -> (v / 100_000).let { if (it % 10 == 0L) "${it / 10} jt" else "${it / 10},${it % 10} jt" }
        v >= 1_000 -> "${v / 1_000} rb"
        else -> "$v"
    }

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

/** Baris pilihan yang bisa digeser ke samping di layar sempit. */
@Composable
fun Modifier.horizontalGeser(): Modifier = this.horizontalScroll(rememberScrollState())
