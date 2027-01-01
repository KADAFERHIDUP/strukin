@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package id.my.kadaferhidup.strukin.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.my.kadaferhidup.strukin.core.ArusUang
import id.my.kadaferhidup.strukin.core.Rupiah
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset

/** Arah uang, dipakai sakelar di Beranda dan Riwayat. */
val ARUS = listOf("Pengeluaran", "Pemasukan")

/** Sakelar beberapa pilihan dengan lebar sama; tepat satu yang aktif. */
@Composable
fun SakelarPilihan(opsi: List<String>, aktif: Int, modifier: Modifier = Modifier, ubah: (Int) -> Unit) {
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Warna.Kartu).padding(4.dp).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        opsi.forEachIndexed { i, teks ->
            val pilih = i == aktif
            Box(
                Modifier.weight(1f).heightIn(min = 44.dp).clip(RoundedCornerShape(12.dp))
                    .background(if (pilih) Warna.Maroon else Color.Transparent)
                    .selectable(selected = pilih, role = Role.RadioButton) { ubah(i) },
                contentAlignment = Alignment.Center,
            ) {
                Text(teks, fontSize = 13.sp, maxLines = 1, color = if (pilih) Color.White else Warna.Teks,
                    fontWeight = if (pilih) FontWeight.SemiBold else FontWeight.Normal)
            }
        }
    }
}

/** Saringan yang bisa digeser ke samping, jadi pilihan terakhir tidak pernah terjepit di HP sempit. */
@Composable
fun <T> SaringanGeser(pilihan: List<T>, terpilih: T?, label: (T) -> String, ubah: (T?) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(selected = terpilih == null, onClick = { ubah(null) }, label = { Text("Semua", maxLines = 1) })
        pilihan.forEach { p ->
            FilterChip(
                selected = terpilih == p,
                onClick = { ubah(if (terpilih == p) null else p) },
                label = { Text(label(p), maxLines = 1, softWrap = false) },
            )
        }
    }
}

// ---------------- Tanggal & jam ----------------

/** Dua kotak, tanggal dan jam, yang membuka pemilih bawaan Android. [waktu] null berarti belum terbaca. */
@Composable
fun KolomWaktu(waktu: LocalDateTime?, modifier: Modifier = Modifier, ubah: (LocalDateTime) -> Unit) {
    var pilihTanggal by remember { mutableStateOf(false) }
    var pilihJam by remember { mutableStateOf(false) }
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        KotakIsian("Tanggal", waktu?.let { Format.hari(it.toLocalDate()) }, Modifier.weight(1.6f)) { pilihTanggal = true }
        KotakIsian("Jam", waktu?.let { Format.jam(it) }, Modifier.weight(1f)) { pilihJam = true }
    }
    val kini = waktu ?: LocalDateTime.now().withSecond(0).withNano(0)
    if (pilihTanggal) {
        DialogTanggal(kini.toLocalDate(), { pilihTanggal = false }) {
            pilihTanggal = false
            ubah(LocalDateTime.of(it, kini.toLocalTime()))
        }
    }
    if (pilihJam) {
        DialogJam(kini.toLocalTime(), { pilihJam = false }) {
            pilihJam = false
            ubah(LocalDateTime.of(kini.toLocalDate(), it))
        }
    }
}

@Composable
private fun KotakIsian(judul: String, nilai: String?, modifier: Modifier, onClick: () -> Unit) {
    val bentuk = RoundedCornerShape(12.dp)
    Column(
        modifier.clip(bentuk).border(1.dp, if (nilai == null) Warna.MaroonTeks else Warna.Garis, bentuk)
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 12.dp, vertical = 9.dp),
    ) {
        Text(judul, fontSize = 11.sp, color = Warna.Abu)
        Text(nilai ?: "Pilih", fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1,
            color = if (nilai == null) Warna.MaroonTeks else Warna.Teks)
    }
}

/** DatePicker memakai milidetik UTC; tanggal setelah hari ini tidak bisa dipilih. */
private object SampaiHariIni : SelectableDates {
    override fun isSelectableDate(utcTimeMillis: Long): Boolean = tanggalDari(utcTimeMillis) <= LocalDate.now()
    override fun isSelectableYear(year: Int): Boolean = year <= LocalDate.now().year
}

private fun tanggalDari(ms: Long): LocalDate = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()

@Composable
private fun DialogTanggal(awal: LocalDate, onBatal: () -> Unit, onPilih: (LocalDate) -> Unit) {
    val keadaan = rememberDatePickerState(
        initialSelectedDateMillis = awal.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        selectableDates = SampaiHariIni,
    )
    DatePickerDialog(
        onDismissRequest = onBatal,
        confirmButton = {
            TextButton(onClick = { keadaan.selectedDateMillis?.let { onPilih(tanggalDari(it)) } ?: onBatal() }) { Text("Pilih") }
        },
        dismissButton = { TextButton(onClick = onBatal) { Text("Batal") } },
    ) { DatePicker(keadaan, showModeToggle = false) }
}

@Composable
private fun DialogJam(awal: LocalTime, onBatal: () -> Unit, onPilih: (LocalTime) -> Unit) {
    val keadaan = rememberTimePickerState(initialHour = awal.hour, initialMinute = awal.minute, is24Hour = true)
    AlertDialog(
        onDismissRequest = onBatal,
        confirmButton = { TextButton(onClick = { onPilih(LocalTime.of(keadaan.hour, keadaan.minute)) }) { Text("Pilih") } },
        dismissButton = { TextButton(onClick = onBatal) { Text("Batal") } },
        text = { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { TimePicker(keadaan) } },
    )
}

// ---------------- Grafik ----------------

/** Ikon tiga batang untuk tab Statistik (tidak ada di kumpulan ikon bawaan Compose). */
val IkonGrafik: ImageVector = ImageVector.Builder("Grafik", 24.dp, 24.dp, 24f, 24f).apply {
    path(fill = SolidColor(Color.Black)) {
        for ((x, atas) in listOf(4f to 12f, 10f to 5f, 16f to 9f)) {
            moveTo(x, atas)
            horizontalLineToRelative(4f)
            verticalLineTo(20f)
            horizontalLineToRelative(-4f)
            close()
        }
    }
}.build()

/**
 * Grafik batang pemasukan dan pengeluaran. Kotak angka di atasnya sekaligus sakelar: ketuk untuk
 * menampilkan atau menyembunyikan batangnya. Ketuk batang untuk melihat angka jam/tanggal/bulan itu.
 *
 * @param label  nama satu titik, misalnya "09.00", "2 Jan", "Jan"
 * @param sumbu  tulisan pendek di bawah grafik, atau null jika titik itu tidak diberi tulisan
 */
@Composable
fun GrafikArus(arus: ArusUang, label: (Int) -> String, sumbu: (Int) -> String?) {
    var masuk by remember { mutableStateOf(true) }
    var keluar by remember { mutableStateOf(true) }
    var pilih by remember(arus) { mutableStateOf<Int?>(null) }
    val titik = arus.titik()
    val terpilih = pilih?.let { titik.getOrNull(it) }

    Kelompok {
        Column(Modifier.padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // Selalu sisakan satu yang tampil, supaya grafik tidak kosong tanpa sebab.
                SakelarArus("Pemasukan", terpilih?.masuk() ?: arus.masuk(), Warna.Masuk, masuk, Modifier.weight(1f)) {
                    masuk = it
                    if (!it) keluar = true
                }
                SakelarArus("Pengeluaran", terpilih?.keluar() ?: arus.keluar(), Warna.Keluar, keluar, Modifier.weight(1f)) {
                    keluar = it
                    if (!it) masuk = true
                }
            }
            val selisih = terpilih?.let { it.masuk() - it.keluar() } ?: arus.selisih()
            Row {
                Text(terpilih?.let { label(it.nomor()) } ?: "Selisih", fontSize = 12.sp, color = Warna.Abu,
                    modifier = Modifier.weight(1f))
                Text((if (selisih > 0) "+" else "") + Rupiah.format(selisih), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
            BatangArus(titik, masuk, keluar, pilih, sumbu) { pilih = if (pilih == it) null else it }
            if (arus.masukTanpaJam() > 0) {
                Text("Tanpa jam: ${Rupiah.format(arus.masukTanpaJam())}", fontSize = 11.sp, color = Warna.Abu)
            }
        }
    }
}

@Composable
private fun SakelarArus(judul: String, nilai: Long, warna: Color, aktif: Boolean, modifier: Modifier, ubah: (Boolean) -> Unit) {
    val bentuk = RoundedCornerShape(14.dp)
    Column(
        modifier.clip(bentuk).background(if (aktif) Warna.Latar else Color.Transparent)
            .border(1.dp, if (aktif) warna else Warna.Garis, bentuk)
            .toggleable(value = aktif, role = Role.Switch, onValueChange = ubah)
            .padding(horizontal = 12.dp, vertical = 9.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(if (aktif) warna else Warna.Garis))
            JarakLebar(6)
            Text(judul, fontSize = 11.sp, color = Warna.Abu, maxLines = 1)
        }
        Text(Rupiah.format(nilai), fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1,
            color = if (aktif) Warna.Teks else Warna.Abu)
    }
}

@Composable
private fun BatangArus(
    titik: List<ArusUang.Titik>,
    masuk: Boolean,
    keluar: Boolean,
    pilih: Int?,
    sumbu: (Int) -> String?,
    onPilih: (Int) -> Unit,
) {
    val maks = titik.maxOf { maxOf(if (masuk) it.masuk() else 0L, if (keluar) it.keluar() else 0L) }
    val ukur = rememberTextMeasurer()
    val gaya = TextStyle(fontSize = 10.sp, color = Warna.Abu)
    val warnaMasuk = Warna.Masuk
    val warnaKeluar = Warna.Keluar
    val garis = Warna.Garis
    val sorot = Warna.Chip
    Canvas(
        Modifier.fillMaxWidth().height(170.dp)
            .semantics { contentDescription = "Grafik pemasukan dan pengeluaran" }
            .pointerInput(titik) {
                detectTapGestures { o -> onPilih((o.x / size.width * titik.size).toInt().coerceIn(0, titik.lastIndex)) }
            },
    ) {
        val atas = 16.dp.toPx()
        val dasar = size.height - 18.dp.toPx()
        val tinggi = dasar - atas
        val slot = size.width / titik.size
        val seri = (if (masuk) 1 else 0) + (if (keluar) 1 else 0)
        val sela = if (seri > 1) minOf(2.dp.toPx(), slot * 0.1f) else 0f
        val lebar = minOf(14.dp.toPx(), (slot * 0.74f - sela) / seri)
        val sudut = CornerRadius(minOf(4.dp.toPx(), lebar / 2))

        pilih?.let { drawRoundRect(sorot, Offset(it * slot, atas), Size(slot, tinggi), CornerRadius(4.dp.toPx())) }
        drawLine(garis, Offset(0f, atas), Offset(size.width, atas), 1.dp.toPx())
        drawLine(garis, Offset(0f, atas + tinggi / 2), Offset(size.width, atas + tinggi / 2), 1.dp.toPx())
        drawLine(garis, Offset(0f, dasar), Offset(size.width, dasar), 1.dp.toPx())
        if (maks > 0) drawText(ukur, Format.ringkas(maks), Offset(0f, 0f), gaya)

        titik.forEachIndexed { i, t ->
            var x = i * slot + (slot - lebar * seri - sela * (seri - 1)) / 2
            fun batang(nilai: Long, warna: Color) {
                if (nilai > 0 && maks > 0) {
                    // Nilai kecil tetap kelihatan sebagai garis tipis.
                    val h = (tinggi * (nilai.toDouble() / maks).toFloat()).coerceAtLeast(2.dp.toPx())
                    drawRoundRect(warna, Offset(x, dasar - h), Size(lebar, h), sudut)
                }
                x += lebar + sela
            }
            if (masuk) batang(t.masuk(), warnaMasuk)
            if (keluar) batang(t.keluar(), warnaKeluar)
            sumbu(t.nomor())?.let { teks ->
                val u = ukur.measure(teks, gaya)
                val kiri = (i * slot + slot / 2 - u.size.width / 2f).coerceIn(0f, size.width - u.size.width)
                drawText(u, topLeft = Offset(kiri, dasar + 3.dp.toPx()))
            }
        }
    }
}
