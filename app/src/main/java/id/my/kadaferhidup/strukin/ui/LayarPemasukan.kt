@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package id.my.kadaferhidup.strukin.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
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
import java.time.LocalDateTime
import java.time.YearMonth

// ---------------- Pemasukan & sisa uang ----------------

@Composable
fun LayarPemasukan(vm: AppViewModel, semua: List<CatatanStruk>, masuk: List<Pemasukan>) {
    var bulan by remember { mutableStateOf(YearMonth.now()) }
    val sisa = remember(semua, masuk, bulan) { SisaUang.hitung(masuk, semua, bulan) }
    val daftar = remember(masuk, bulan) { masuk.filter { it.diBulan(bulan) }.sortedByDescending { it.waktu() } }

    Column(Modifier.fillMaxSize()) {
        Kepala("Pemasukan", { vm.kembali() })
        IsiGulir {
            PemilihBulan(bulan) { bulan = it }
            KartuSisa(sisa)
            TombolTambahPemasukan(vm)
            if (daftar.isEmpty()) Kosong("Belum ada pemasukan") else DaftarPemasukan(vm, daftar)
            SumberPemasukanBulan(sisa)
        }
    }
}

/** Pemasukan per sumber; hanya tampil kalau sumbernya lebih dari satu. */
@Composable
fun SumberPemasukanBulan(sisa: SisaUang) {
    if (sisa.perSumber().size < 2) return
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

/** Daftar pemasukan dengan tombol hapus; dipakai di Beranda, Riwayat, dan halaman Pemasukan. */
@Composable
fun DaftarPemasukan(vm: AppViewModel, daftar: List<Pemasukan>, tampilTanggal: Boolean = true) {
    var hapus by remember { mutableStateOf<Pemasukan?>(null) }
    Kelompok {
        daftar.forEachIndexed { i, p ->
            if (i > 0) Garis()
            Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(p.judul(), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    Text(
                        listOfNotNull(
                            if (tampilTanggal) Format.tanggal(p.waktu()) else null,
                            p.jam()?.let { Format.jam(p.waktu()) },
                            p.sumber().label().takeIf { it != p.judul() },
                        ).joinToString(" · "),
                        fontSize = 11.sp, color = Warna.Abu,
                    )
                }
                Text("+" + Rupiah.format(p.jumlah()), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Warna.Hijau)
                TextButton(onClick = { hapus = p }) { Text("Hapus", fontSize = 12.sp, color = Warna.MaroonTeks) }
            }
        }
    }
    hapus?.let { p ->
        AlertDialog(
            onDismissRequest = { hapus = null },
            title = { Text("Hapus pemasukan?") },
            text = { Text("${p.judul()} · ${Rupiah.format(p.jumlah())}") },
            confirmButton = { TextButton(onClick = { hapus = null; vm.hapusPemasukan(p.id()) }) { Text("Hapus") } },
            dismissButton = { TextButton(onClick = { hapus = null }) { Text("Batal") } },
        )
    }
}

@Composable
fun TombolTambahPemasukan(vm: AppViewModel) {
    var tambah by remember { mutableStateOf(false) }
    TombolUtama("Tambah pemasukan", { tambah = true }, Modifier.fillMaxWidth())
    if (tambah) {
        DialogPemasukan(onBatal = { tambah = false }) { waktu, jml, sumber, cat ->
            val galat = vm.tambahPemasukan(waktu, jml, sumber, cat)
            if (galat == null) tambah = false
            galat
        }
    }
}

/** Kartu "sisa": dipakai di halaman pemasukan dan Beranda. */
@Composable
fun KartuSisa(sisa: SisaUang, onClick: (() -> Unit)? = null) {
    Surface(
        shape = RoundedCornerShape(24.dp), color = Warna.KartuGelap,
        modifier = Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val minus = sisa.sisa() < 0
            Text("Sisa uang", color = Warna.AbuMuda, fontSize = 12.sp)
            Text(Rupiah.format(sisa.sisa()), color = if (minus) Color(0xFFF0939B) else Color.White,
                fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Batang(sisa.persenTerpakai(), if (sisa.persenTerpakai() > 100) Color(0xFFF0939B) else Color.White,
                Color(0xFF3A3434), 10)
            Row {
                Text("Masuk ${Rupiah.format(sisa.pemasukan())}", color = Warna.AbuMuda, fontSize = 12.sp,
                    modifier = Modifier.weight(1f))
                Text("Keluar ${Rupiah.format(sisa.pengeluaran())}", color = Warna.AbuMuda, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun DialogPemasukan(onBatal: () -> Unit, onSimpan: (LocalDateTime, Long, SumberPemasukan, String) -> String?) {
    var jumlah by remember { mutableStateOf("") }
    var sumber by remember { mutableStateOf(SumberPemasukan.GAJI) }
    var waktu by remember { mutableStateOf(LocalDateTime.now().withSecond(0).withNano(0)) }
    var catatan by remember { mutableStateOf("") }
    var galat by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onBatal,
        title = { Text("Pemasukan") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    jumlah, { jumlah = it.take(14) }, label = { Text("Jumlah (Rp)") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                Row(Modifier.horizontalGeser(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SumberPemasukan.values().forEach { s ->
                        FilterChip(selected = sumber == s, onClick = { sumber = s }, label = { Text(s.label(), maxLines = 1) })
                    }
                }
                KolomWaktu(waktu) { waktu = it }
                OutlinedTextField(
                    catatan, { catatan = it.take(Pemasukan.CATATAN_MAKS) }, label = { Text("Catatan") },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                )
                galat?.let { Text(it, color = Warna.MaroonTeks, fontSize = 12.sp) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val j = Format.bacaAngka(jumlah)
                galat = when {
                    j == null || j <= 0 -> "Isi jumlah."
                    waktu.isAfter(LocalDateTime.now()) -> "Waktunya belum lewat."
                    else -> onSimpan(waktu, j, sumber, catatan)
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
    TombolGaris("Laporan PDF", {
        vm.keluarSebentar()
        simpan.launch("strukin-laporan-${bulan}.pdf")
    }, modifier.fillMaxWidth())
}
