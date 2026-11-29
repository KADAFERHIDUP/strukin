@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package id.my.kadaferhidup.strukin.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.my.kadaferhidup.strukin.core.CatatanStruk
import id.my.kadaferhidup.strukin.core.Pemasukan
import id.my.kadaferhidup.strukin.core.Rupiah
import id.my.kadaferhidup.strukin.core.SisaUang
import id.my.kadaferhidup.strukin.core.SumberPemasukan
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

private val TGL_ISIAN: DateTimeFormatter = DateTimeFormatter.ofPattern("dd-MM-yyyy")

// ---------------- Pemasukan & sisa uang ----------------

@Composable
fun LayarPemasukan(vm: AppViewModel, semua: List<CatatanStruk>, masuk: List<Pemasukan>) {
    var bulan by remember { mutableStateOf(YearMonth.now()) }
    val sisa = remember(semua, masuk, bulan) { SisaUang.hitung(masuk, semua, bulan) }
    val daftar = remember(masuk, bulan) { masuk.filter { it.diBulan(bulan) }.sortedByDescending { it.tanggal() } }
    var tambah by remember { mutableStateOf(false) }
    var hapus by remember { mutableStateOf<Pemasukan?>(null) }

    Column(Modifier.fillMaxSize()) {
        Kepala("Pemasukan", { vm.kembali() })
        IsiGulir {
            PemilihBulan(bulan) { bulan = it }
            KartuSisa(sisa)
            TombolUtama("Catat pemasukan", { tambah = true }, Modifier.fillMaxWidth())
            if (daftar.isEmpty()) {
                Text(
                    "Belum ada pemasukan di ${Format.bulan(bulan)}. Catat gaji, uang saku, atau hasil jualan " +
                        "supaya kelihatan berapa yang masih bisa dibelanjakan.",
                    fontSize = 13.sp, color = Warna.Abu,
                )
            } else {
                Kelompok {
                    daftar.forEachIndexed { i, p ->
                        if (i > 0) Garis()
                        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(p.judul(), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                Text("${p.tanggal().dayOfMonth} ${Format.bulanPendek(YearMonth.from(p.tanggal()))} · ${p.sumber().label()}",
                                    fontSize = 11.sp, color = Warna.Abu)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("+" + Rupiah.format(p.jumlah()), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Warna.Hijau)
                                Text("Hapus", fontSize = 11.sp, color = Warna.MaroonTeks, modifier = Modifier.clickable { hapus = p })
                            }
                        }
                    }
                }
            }
            if (sisa.perSumber().size > 1) {
                JudulKecil("Dari mana saja")
                Kelompok {
                    sisa.perSumber().entries.sortedByDescending { it.value }.forEachIndexed { i, e ->
                        if (i > 0) Garis()
                        Row(Modifier.padding(vertical = 10.dp)) {
                            Text(e.key.label(), fontSize = 13.sp, modifier = Modifier.weight(1f))
                            Text(Rupiah.format(e.value), fontSize = 13.sp, color = Warna.Abu)
                        }
                    }
                }
            }
            Text("Tarik tunai dan transfer tidak mengurangi sisa uang: yang dihitung hanya belanja dari struk.",
                fontSize = 11.sp, color = Warna.Abu)
        }
    }
    if (tambah) {
        DialogPemasukan(onBatal = { tambah = false }) { tgl, jml, sumber, cat ->
            val galat = vm.tambahPemasukan(tgl, jml, sumber, cat)
            if (galat == null) tambah = false
            galat
        }
    }
    hapus?.let { p ->
        AlertDialog(
            onDismissRequest = { hapus = null },
            title = { Text("Hapus pemasukan?") },
            text = { Text("${p.judul()} ${Rupiah.format(p.jumlah())} pada ${p.tanggal().format(TGL_ISIAN)}.") },
            confirmButton = { TextButton(onClick = { hapus = null; vm.hapusPemasukan(p.id()) }) { Text("Hapus") } },
            dismissButton = { TextButton(onClick = { hapus = null }) { Text("Batal") } },
        )
    }
}

/** Kartu "sisa uang": dipakai di halaman pemasukan dan Beranda. */
@Composable
fun KartuSisa(sisa: SisaUang, onClick: (() -> Unit)? = null) {
    Surface(
        shape = RoundedCornerShape(24.dp), color = Warna.KartuGelap,
        modifier = Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Sisa uang ${Format.bulan(sisa.bulan())}", color = Warna.AbuMuda, fontSize = 12.sp)
            Text(Rupiah.format(sisa.sisa()), color = if (sisa.sisa() < 0) Color(0xFFF0939B) else Color.White,
                fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Batang(sisa.persenTerpakai(), if (sisa.persenTerpakai() > 100) Color(0xFFF0939B) else Color.White,
                Color(0xFF3A3434), 10)
            Text(
                "Pemasukan ${Rupiah.format(sisa.pemasukan())} · belanja ${Rupiah.format(sisa.pengeluaran())}" +
                    if (sisa.adaPemasukan()) " · ${sisa.persenTerpakai()}% terpakai" else "",
                color = Warna.AbuMuda, fontSize = 12.sp,
            )
            if (sisa.sisa() < 0) {
                Text("Belanja sudah melebihi pemasukan bulan ini.", color = Color(0xFFF0939B), fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun DialogPemasukan(onBatal: () -> Unit, onSimpan: (LocalDate, Long, SumberPemasukan, String) -> String?) {
    var jumlah by remember { mutableStateOf("") }
    var sumber by remember { mutableStateOf(SumberPemasukan.GAJI) }
    var tanggal by remember { mutableStateOf(LocalDate.now().format(TGL_ISIAN)) }
    var catatan by remember { mutableStateOf("") }
    var menu by remember { mutableStateOf(false) }
    var galat by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onBatal,
        title = { Text("Catat pemasukan") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    jumlah, { jumlah = it.take(14) }, label = { Text("Jumlah (Rp)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                Box {
                    TextButton(onClick = { menu = true }) { Text("Dari: ${sumber.label()}") }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        SumberPemasukan.values().forEach { s ->
                            DropdownMenuItem(text = { Text(s.label()) }, onClick = { sumber = s; menu = false })
                        }
                    }
                }
                OutlinedTextField(
                    tanggal, { tanggal = it.take(10) }, label = { Text("Tanggal (dd-MM-yyyy)") }, singleLine = true,
                )
                OutlinedTextField(
                    catatan, { catatan = it.take(Pemasukan.CATATAN_MAKS) }, label = { Text("Catatan (boleh kosong)") },
                    singleLine = true,
                )
                galat?.let { Text(it, color = Warna.MaroonTeks, fontSize = 12.sp) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val j = Format.bacaAngka(jumlah)
                val t = runCatching { LocalDate.parse(tanggal.trim(), TGL_ISIAN) }.getOrNull()
                galat = when {
                    j == null || j <= 0 -> "Isi jumlah pemasukan."
                    t == null -> "Tulis tanggal seperti 25-11-2026."
                    t.isAfter(LocalDate.now()) -> "Tanggal tidak boleh di masa depan."
                    else -> onSimpan(t, j, sumber, catatan)
                }
            }) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onBatal) { Text("Batal") } },
    )
}

// ---------------- Laporan bulanan PDF ----------------

/**
 * Tombol "Laporan PDF": memilih tempat simpan lewat pemilih file Android (tanpa izin penyimpanan),
 * lalu laporan bulan [bulan] ditulis ke sana.
 */
@Composable
fun TombolLaporan(vm: AppViewModel, bulan: YearMonth, modifier: Modifier = Modifier) {
    val simpan = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) vm.buatLaporan(uri, bulan)
    }
    TombolGaris("Unduh laporan ${Format.bulan(bulan)} (PDF)", {
        vm.keluarSebentar()
        simpan.launch("strukin-laporan-${bulan}.pdf")
    }, modifier.fillMaxWidth())
}
