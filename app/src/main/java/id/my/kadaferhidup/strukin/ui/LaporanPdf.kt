package id.my.kadaferhidup.strukin.ui

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import id.my.kadaferhidup.strukin.core.Anggaran
import id.my.kadaferhidup.strukin.core.LaporanBulan
import id.my.kadaferhidup.strukin.core.Rupiah
import java.io.OutputStream
import java.time.LocalDate

/**
 * Menggambar [LaporanBulan] ke PDF ukuran A4 dengan PdfDocument bawaan Android: tanpa library
 * tambahan dan tanpa internet. Teks yang terlalu panjang dipotong dengan "…" supaya kolom angka
 * tetap rata kanan.
 */
object LaporanPdf {
    private const val LEBAR = 595
    private const val TINGGI = 842
    private const val TEPI = 40f
    private const val BAWAH = TINGGI - 56f

    private val MAROON = Color.rgb(0x7A, 0x10, 0x16)
    private val HITAM = Color.rgb(0x14, 0x14, 0x14)
    private val ABU = Color.rgb(0x5C, 0x56, 0x56)
    private val GARIS = Color.rgb(0xE4, 0xDE, 0xDD)
    private val LATAR = Color.rgb(0xF6, 0xF3, 0xF2)

    /** @return jumlah halaman yang ditulis. */
    fun tulis(l: LaporanBulan, nama: String, out: OutputStream): Int {
        val doc = PdfDocument()
        try {
            val p = Penulis(doc, l)
            p.kepala(nama)
            p.ringkasan()
            p.pemasukan()
            p.daftar("Pengeluaran per kategori", l.perKategori(), batang = true)
            p.daftar("Pengeluaran per tempat", l.perTempat().take(15), batang = false)
            p.anggaran()
            p.struk()
            p.selesai()
            doc.writeTo(out)
            return p.halaman
        } finally {
            doc.close()
        }
    }

    private class Penulis(private val doc: PdfDocument, private val l: LaporanBulan) {
        var halaman = 0
        private var page: PdfDocument.Page? = null
        private lateinit var c: Canvas
        private var y = 0f

        private fun cat(ukuran: Float, warna: Int = HITAM, tebal: Boolean = false) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = ukuran
            color = warna
            typeface = Typeface.create(Typeface.SANS_SERIF, if (tebal) Typeface.BOLD else Typeface.NORMAL)
        }

        private val teks = cat(9.5f)
        private val teksAbu = cat(8.5f, ABU)
        private val teksTebal = cat(9.5f, tebal = true)
        private val judulBagian = cat(12f, MAROON, tebal = true)

        init {
            halamanBaru()
        }

        private fun halamanBaru() {
            page?.let { kaki(it); doc.finishPage(it) }
            halaman++
            val pg = doc.startPage(PdfDocument.PageInfo.Builder(LEBAR, TINGGI, halaman).create())
            page = pg
            c = pg.canvas
            y = TEPI
        }

        private fun kaki(pg: PdfDocument.Page) {
            val k = cat(7.5f, ABU)
            pg.canvas.drawText("Strukin · Laporan ${Format.bulan(l.bulan())}", TEPI, TINGGI - 28f, k)
            val h = "Halaman $halaman"
            pg.canvas.drawText(h, LEBAR - TEPI - k.measureText(h), TINGGI - 28f, k)
        }

        fun selesai() {
            page?.let { kaki(it); doc.finishPage(it) }
            page = null
        }

        private fun butuh(tinggi: Float) {
            if (y + tinggi > BAWAH) halamanBaru()
        }

        private fun potong(s: String, p: Paint, lebar: Float): String {
            if (p.measureText(s) <= lebar) return s
            var t = s
            while (t.isNotEmpty() && p.measureText("$t…") > lebar) t = t.dropLast(1)
            return "$t…"
        }

        private fun kanan(s: String, xKanan: Float, p: Paint) {
            c.drawText(s, xKanan - p.measureText(s), y, p)
        }

        fun kepala(nama: String) {
            c.drawRect(0f, 0f, LEBAR.toFloat(), 8f, Paint().apply { color = MAROON })
            y = TEPI + 14f
            c.drawText("Laporan belanja", TEPI, y, cat(20f, HITAM, tebal = true))
            y += 20f
            c.drawText(Format.bulan(l.bulan()), TEPI, y, cat(13f, MAROON, tebal = true))
            y += 16f
            val hari = LocalDate.now()
            val oleh = if (nama.isBlank()) "" else "$nama · "
            c.drawText("${oleh}dibuat ${hari.dayOfMonth} ${Format.bulan(java.time.YearMonth.from(hari))} di Strukin", TEPI, y, teksAbu)
            y += 22f
        }

        fun ringkasan() {
            val r = l.ringkasan()
            val s = l.sisa()
            val kotak = mutableListOf("Pengeluaran" to Rupiah.format(r.total()), "Jumlah struk" to "${r.jumlahStruk()}")
            if (s.adaPemasukan()) {
                kotak.add(0, "Pemasukan" to Rupiah.format(s.pemasukan()))
                kotak.add(2, "Sisa uang" to Rupiah.format(s.sisa()))
            }
            val lebarKotak = (LEBAR - 2 * TEPI - (kotak.size - 1) * 8f) / kotak.size
            butuh(60f)
            var x = TEPI
            for ((judul, nilai) in kotak) {
                c.drawRoundRect(RectF(x, y, x + lebarKotak, y + 48f), 8f, 8f, Paint().apply { color = LATAR })
                c.drawText(judul, x + 10f, y + 17f, teksAbu)
                val warna = if (judul == "Sisa uang" && s.sisa() < 0) MAROON else HITAM
                c.drawText(potong(nilai, cat(13f, warna, true), lebarKotak - 20f), x + 10f, y + 37f, cat(13f, warna, true))
                x += lebarKotak + 8f
            }
            y += 64f
            val catatan = buildList {
                l.persenDariBulanLalu().let { if (it.isPresent) add(perbandingan(it.asInt)) }
                if (r.totalHemat() > 0) add("Hemat ${Rupiah.format(r.totalHemat())} dari potongan harga.")
                if (r.uangPindah() > 0) add("Tarik tunai & transfer ${Rupiah.format(r.uangPindah())} tidak dihitung sebagai belanja.")
                if (s.adaPemasukan()) add("${s.persenTerpakai()}% pemasukan bulan ini sudah dibelanjakan.")
            }
            for (k in catatan) {
                butuh(14f)
                c.drawText(k, TEPI, y, teks)
                y += 14f
            }
            y += 8f
        }

        private fun perbandingan(p: Int): String = when {
            p > 0 -> "Belanja naik $p% dibanding bulan lalu."
            p < 0 -> "Belanja turun ${-p}% dibanding bulan lalu."
            else -> "Belanja sama dengan bulan lalu."
        }

        private fun judul(teks: String) {
            butuh(40f)
            y += 10f
            c.drawText(teks, TEPI, y, judulBagian)
            y += 6f
            c.drawLine(TEPI, y, LEBAR - TEPI, y, Paint().apply { color = GARIS; strokeWidth = 0.8f })
            y += 14f
        }

        fun pemasukan() {
            if (l.pemasukan().isEmpty()) return
            judul("Pemasukan")
            for (m in l.pemasukan()) {
                butuh(14f)
                c.drawText("${m.tanggal().dayOfMonth} ${Format.bulanPendek(java.time.YearMonth.from(m.tanggal()))}", TEPI, y, teksAbu)
                c.drawText(potong(m.judul(), teks, 260f), TEPI + 50f, y, teks)
                c.drawText(potong(m.sumber().label(), teksAbu, 110f), TEPI + 320f, y, teksAbu)
                kanan(Rupiah.format(m.jumlah()), LEBAR - TEPI, teks)
                y += 14f
            }
        }

        fun daftar(namaBagian: String, baris: List<LaporanBulan.Baris>, batang: Boolean) {
            if (baris.isEmpty()) return
            judul(namaBagian)
            val kiriAngka = LEBAR - TEPI - 150f
            for (b in baris) {
                butuh(16f)
                c.drawText(potong(b.nama(), teks, kiriAngka - TEPI - 10f - if (batang) 90f else 0f), TEPI, y, teks)
                if (batang) {
                    val x0 = kiriAngka - 90f
                    c.drawRoundRect(RectF(x0, y - 7f, x0 + 80f, y - 1f), 3f, 3f, Paint().apply { color = LATAR })
                    c.drawRoundRect(RectF(x0, y - 7f, x0 + 80f * b.persen().coerceIn(0, 100) / 100f, y - 1f), 3f, 3f,
                        Paint().apply { color = MAROON })
                }
                kanan("${b.persen()}%", kiriAngka + 40f, teksAbu)
                kanan(Rupiah.format(b.nilai()), LEBAR - TEPI, teks)
                y += 16f
            }
        }

        fun anggaran() {
            if (l.anggaran().isEmpty()) return
            judul("Anggaran")
            for (s in l.anggaran()) {
                butuh(16f)
                c.drawText(potong(s.label(), teks, 200f), TEPI, y, teks)
                c.drawText("${Rupiah.format(s.terpakai())} dari ${Rupiah.format(s.anggaran().batas())}", TEPI + 210f, y, teksAbu)
                val status = when (s.level()) {
                    Anggaran.Level.LEWAT -> "Lewat ${Rupiah.format(-s.sisa())}"
                    Anggaran.Level.HAMPIR_HABIS -> "${s.persen()}% · hampir habis"
                    Anggaran.Level.AMAN -> "${s.persen()}% · aman"
                }
                kanan(status, LEBAR - TEPI, if (s.level() == Anggaran.Level.AMAN) teks else cat(9.5f, MAROON, true))
                y += 16f
            }
        }

        fun struk() {
            if (l.struk().isEmpty()) {
                judul("Struk")
                c.drawText("Tidak ada struk bulan ini.", TEPI, y, teksAbu)
                y += 14f
                return
            }
            judul("Semua struk (${l.struk().size})")
            for (cs in l.struk()) {
                val s = cs.struk()
                butuh(14f)
                val w = s.waktu()
                c.drawText(if (w == null) "-" else "${Format.tanggal(w)} ${Format.jam(w)}", TEPI, y, teksAbu)
                c.drawText(potong(s.namaTampil(), teks, 230f), TEPI + 80f, y, teks)
                c.drawText(potong("${s.items().size} barang", teksAbu, 90f), TEPI + 320f, y, teksAbu)
                val dihitung = s.pengeluaran() > 0
                kanan(Rupiah.format(if (dihitung) s.pengeluaran() else s.uangPindah()), LEBAR - TEPI,
                    if (dihitung) teksTebal else teksAbu)
                y += 14f
            }
            butuh(20f)
            y += 6f
            c.drawText("Nominal abu-abu: tarik tunai/transfer, tidak dihitung sebagai belanja.", TEPI, y, cat(7.5f, ABU))
        }
    }
}
