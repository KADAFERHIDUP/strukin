@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package id.my.kadaferhidup.strukin.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import id.my.kadaferhidup.strukin.Notifikasi
import id.my.kadaferhidup.strukin.core.Anggaran
import id.my.kadaferhidup.strukin.core.BeliLagi
import id.my.kadaferhidup.strukin.core.CatatanStruk
import id.my.kadaferhidup.strukin.core.Kategori
import id.my.kadaferhidup.strukin.core.PantauHarga
import id.my.kadaferhidup.strukin.core.Patungan
import id.my.kadaferhidup.strukin.core.Rupiah
import id.my.kadaferhidup.strukin.core.Toko
import id.my.kadaferhidup.strukin.core.TokoKamu
import id.my.kadaferhidup.strukin.data.Pengaturan
import id.my.kadaferhidup.strukin.data.Tema
import java.time.LocalDate
import java.time.YearMonth

// ---------------- Lainnya ----------------

@Composable
fun LayarLainnya(vm: AppViewModel, semua: List<CatatanStruk>, setel: Pengaturan) {
    val lewat = remember(semua, setel.anggaran) {
        Anggaran.semuaStatus(setel.anggaran, semua, YearMonth.now()).count { it.level() == Anggaran.Level.LEWAT }
    }
    val saran = remember(semua) { BeliLagi.hitung(semua, LocalDate.now()).size }
    IsiGulir {
        Jarak(12)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(52.dp).clip(CircleShape).background(Warna.Maroon), contentAlignment = Alignment.Center) {
                Text(setel.nama.take(1).uppercase().ifEmpty { "S" }, color = Color.White, fontWeight = FontWeight.SemiBold)
            }
            JarakLebar(12)
            Column {
                Text(setel.nama.ifBlank { "Strukin" }, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text("${semua.size} struk tersimpan di HP ini", fontSize = 12.sp, color = Warna.Abu)
            }
        }
        JudulKecil("Uang")
        Kelompok {
            BarisMenu("Pemasukan & sisa uang", null) { vm.buka(Layar.HalPemasukan) }
            BarisMenu("Laporan bulanan (PDF)", "di Statistik", true) { vm.keTab(Layar.Statistik) }
        }
        JudulKecil("Fitur")
        Kelompok {
            BarisMenu("Pantau harga", "${PantauHarga.susun(semua).size} barang") { vm.buka(Layar.HalPantau) }
            BarisMenu("Anggaran", if (lewat > 0) "$lewat lewat batas" else "${setel.anggaran.size} aktif", true) {
                vm.buka(Layar.HalAnggaran)
            }
            BarisMenu("Daftar belanja", if (saran > 0) "$saran waktunya beli" else null, true) { vm.buka(Layar.HalDaftar) }
            BarisMenu("Toko kamu & peta", null, true) { vm.buka(Layar.HalToko) }
        }
        JudulKecil("Tampilan")
        Kelompok {
            Row(Modifier.padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Tema.values().forEach { t ->
                    FilterChip(selected = setel.tema == t, onClick = { vm.setTema(t) }, label = { Text(t.label) })
                }
            }
        }
        JudulKecil("Data & keamanan")
        Kelompok {
            BarisMenu("Kunci, cadangan & ekspor", if (setel.pinAktif) "PIN aktif" else "PIN mati") { vm.buka(Layar.Keamanan) }
        }
        Text(
            "Strukin tidak punya izin internet. Foto dan catatan belanjamu tidak pernah keluar dari HP ini, " +
                "kecuali lewat file cadangan yang kamu simpan sendiri.",
            fontSize = 11.sp, color = Warna.Abu,
        )
        Text("Patungan ada di halaman detail tiap struk.", fontSize = 11.sp, color = Warna.Abu)
    }
}

// ---------------- Pantau harga ----------------

@Composable
fun LayarPantauHarga(vm: AppViewModel, semua: List<CatatanStruk>) {
    var cari by remember { mutableStateOf("") }
    var pilih by remember { mutableStateOf<String?>(null) }
    val susun = remember(semua) { PantauHarga.susun(semua) }
    val hasil = remember(susun, cari) {
        val q = PantauHarga.kunci(cari)
        if (q.isEmpty()) susun else susun.filter { it.kunci().contains(q) }
    }
    Column(Modifier.fillMaxSize()) {
        Kepala("Pantau harga", { vm.kembali() })
        IsiGulir {
            OutlinedTextField(
                cari, { cari = it.take(40) }, singleLine = true, placeholder = { Text("Cari barang") },
                modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
            )
            if (hasil.isEmpty()) Text("Belum ada barang. Harga tercatat otomatis dari struk yang kamu simpan.",
                fontSize = 13.sp, color = Warna.Abu)
            hasil.take(60).forEach { r ->
                val terbuka = pilih == r.kunci()
                Kelompok {
                    Row(
                        Modifier.fillMaxWidth().clickable { pilih = if (terbuka) null else r.kunci() }.padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(r.nama(), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Text("Dibeli ${r.titik().size} kali", fontSize = 11.sp, color = Warna.Abu)
                        }
                        Text(
                            if (r.terendah() == r.tertinggi()) Rupiah.format(r.terendah())
                            else "${Rupiah.format(r.terendah())}–${Rupiah.format(r.tertinggi())}",
                            fontSize = 12.sp, color = Warna.Abu,
                        )
                    }
                    if (terbuka) {
                        val perToko = r.terakhirPerToko()
                        val murah = r.termurahSekarang().orElse(null)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(bottom = 10.dp)) {
                            perToko.forEach { (toko, titik) ->
                                val ini = toko == murah
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (ini) Warna.Maroon else Warna.Latar,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Column(Modifier.padding(12.dp)) {
                                        Text("${toko.label()} · ${Format.tanggal(titik.waktu())}", fontSize = 11.sp,
                                            color = if (ini) Warna.MerahMuda else Warna.Abu)
                                        Text(Rupiah.format(titik.harga()), fontSize = 17.sp, fontWeight = FontWeight.Bold,
                                            color = if (ini) Color.White else Warna.Teks)
                                        if (ini) Text("Termurah", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                        if (murah != null) {
                            val mahal = perToko.values.maxOf { it.harga() }
                            val hemat = mahal - perToko.getValue(murah).harga()
                            Text("Beli di ${murah.label()}: hemat ${Rupiah.format(hemat)} per barang.",
                                fontSize = 12.sp, modifier = Modifier.padding(bottom = 10.dp))
                        } else {
                            Text("Baru tercatat di satu toko. Perbandingan muncul setelah kamu membelinya di toko lain.",
                                fontSize = 12.sp, color = Warna.Abu, modifier = Modifier.padding(bottom = 10.dp))
                        }
                    }
                }
            }
        }
    }
}

// ---------------- Anggaran ----------------

@Composable
fun LayarAnggaran(vm: AppViewModel, semua: List<CatatanStruk>, setel: Pengaturan) {
    val bulan = YearMonth.now()
    val status = remember(semua, setel.anggaran) { Anggaran.semuaStatus(setel.anggaran, semua, bulan) }
    var tambah by remember { mutableStateOf(false) }
    val sisaHari = bulan.lengthOfMonth() - LocalDate.now().dayOfMonth
    val ctx = LocalContext.current
    // Dibaca ulang setiap kali layar tampil, karena izin bisa dicabut dari Pengaturan HP.
    var bolehNotif by remember { mutableStateOf(Notifikasi.diizinkan(ctx)) }
    LifecycleResumeEffect(Unit) {
        bolehNotif = Notifikasi.diizinkan(ctx)
        onPauseOrDispose { }
    }
    val mintaIzin = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        bolehNotif = Notifikasi.diizinkan(ctx)
        if (ok) vm.setNotifAnggaran(true)
        else vm.pesan = "Izin notifikasi ditolak. Bisa dinyalakan lagi di Pengaturan HP, bagian Aplikasi > Strukin."
    }

    Column(Modifier.fillMaxSize()) {
        Kepala("Anggaran", { vm.kembali() }) { Text(Format.bulan(bulan), fontSize = 12.sp, color = Warna.Abu) }
        IsiGulir {
            val total = status.firstOrNull { it.anggaran().kategori() == null }
            if (total != null) {
                Surface(shape = RoundedCornerShape(24.dp), color = Warna.KartuGelap) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row {
                            Text("Semua belanja", color = Warna.AbuMuda, fontSize = 12.sp, modifier = Modifier.weight(1f))
                            Text("Batas ${Rupiah.format(total.anggaran().batas())}", color = Warna.AbuMuda, fontSize = 12.sp)
                        }
                        Text(Rupiah.format(total.terpakai()), color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                        Batang(total.persen(), Color.White, Color(0xFF3A3434), 10)
                        Text(
                            if (total.level() == Anggaran.Level.LEWAT) "Lewat ${Rupiah.format(-total.sisa())}"
                            else "${total.persen()}% terpakai · sisa ${Rupiah.format(total.sisa())} untuk $sisaHari hari lagi",
                            color = Warna.AbuMuda, fontSize = 12.sp,
                        )
                    }
                }
            }
            val perKategori = status.filter { it.anggaran().kategori() != null }
            if (perKategori.isNotEmpty()) {
                JudulKecil("Per kategori")
                Kelompok {
                    perKategori.forEachIndexed { i, st ->
                        if (i > 0) Garis()
                        Column(Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row {
                                Text(st.label(), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                Text(
                                    if (st.level() == Anggaran.Level.LEWAT) "Lewat ${Rupiah.format(-st.sisa())}"
                                    else "Sisa ${Rupiah.format(st.sisa())}",
                                    fontSize = 13.sp,
                                    color = if (st.level() == Anggaran.Level.LEWAT) Warna.MaroonTeks else Warna.Abu,
                                    fontWeight = if (st.level() == Anggaran.Level.LEWAT) FontWeight.SemiBold else FontWeight.Normal,
                                )
                            }
                            Batang(st.persen(), if (st.level() == Anggaran.Level.AMAN) Warna.Teks else Warna.Maroon)
                            Row {
                                Text("${Rupiah.format(st.terpakai())} dari ${Rupiah.format(st.anggaran().batas())} · ${st.persen()}%",
                                    fontSize = 11.sp, color = Warna.Abu, modifier = Modifier.weight(1f))
                                Text("Hapus", fontSize = 11.sp, color = Warna.MaroonTeks,
                                    modifier = Modifier.clickable { vm.hapusAnggaran(st.anggaran()) })
                            }
                        }
                    }
                }
            }
            if (status.isEmpty()) {
                Text("Belum ada anggaran. Tambahkan batas belanja sebulan, untuk semua belanja atau per kategori.",
                    fontSize = 13.sp, color = Warna.Abu)
            }
            TombolGaris("Tambah anggaran", { tambah = true }, Modifier.fillMaxWidth())
            Kelompok {
                BarisSakelar(
                    "Kabari lewat notifikasi",
                    "Saat anggaran terpakai ${Anggaran.AMBANG_PERINGATAN}% dan saat lewat batas. Sekali per ambang, " +
                        "dihitung di HP. Di layar kunci nominalnya disembunyikan.",
                    setel.notifAnggaran && bolehNotif,
                ) { aktif ->
                    when {
                        !aktif -> vm.setNotifAnggaran(false)
                        Notifikasi.diizinkan(ctx) -> vm.setNotifAnggaran(true)
                        Notifikasi.perluIzin() -> mintaIzin.launch(Manifest.permission.POST_NOTIFICATIONS)
                        else -> vm.pesan = "Notifikasi Strukin dimatikan di Pengaturan HP. Nyalakan dulu di sana."
                    }
                }
            }
            if (setel.notifAnggaran && !bolehNotif) {
                Text("Izin notifikasi dicabut di Pengaturan HP, jadi kabar anggaran tidak bisa dikirim.",
                    fontSize = 11.sp, color = Warna.MaroonTeks)
            }
        }
    }
    if (tambah) DialogAnggaran(onBatal = { tambah = false }) { k, b ->
        val galat = vm.tambahAnggaran(k, b)
        if (galat == null) tambah = false
        galat
    }
}

@Composable
private fun DialogAnggaran(onBatal: () -> Unit, onSimpan: (Kategori?, Long) -> String?) {
    var kategori by remember { mutableStateOf<Kategori?>(null) }
    var batas by remember { mutableStateOf("") }
    var menu by remember { mutableStateOf(false) }
    var galat by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onBatal,
        title = { Text("Tambah anggaran") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box {
                    TextButton(onClick = { menu = true }) { Text("Untuk: ${kategori?.label() ?: "Semua belanja"}") }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text("Semua belanja") }, onClick = { kategori = null; menu = false })
                        Kategori.values().forEach { k ->
                            DropdownMenuItem(text = { Text(k.label()) }, onClick = { kategori = k; menu = false })
                        }
                    }
                }
                OutlinedTextField(
                    batas, { batas = it.take(14) }, label = { Text("Batas sebulan (Rp)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                galat?.let { Text(it, color = Warna.MaroonTeks, fontSize = 12.sp) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val b = Format.bacaAngka(batas)
                galat = if (b == null) "Isi batas anggaran." else onSimpan(kategori, b)
            }) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onBatal) { Text("Batal") } },
    )
}

// ---------------- Daftar belanja ----------------

@Composable
fun LayarDaftarBelanja(vm: AppViewModel, semua: List<CatatanStruk>, setel: Pengaturan) {
    val saran = remember(semua, setel.daftarBelanja) {
        val ada = setel.daftarBelanja.filter { !it.centang }.map { PantauHarga.kunci(it.nama) }.toSet()
        BeliLagi.hitung(semua, LocalDate.now()).filter { PantauHarga.kunci(it.nama()) !in ada }
    }
    val harga = remember(semua) { PantauHarga.susun(semua).associate { it.kunci() to it.titik().last().harga() } }
    var baru by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize()) {
        Kepala("Daftar belanja", { vm.kembali() })
        IsiGulir {
            if (saran.isNotEmpty()) {
                Surface(shape = RoundedCornerShape(20.dp), color = Warna.Maroon) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Waktunya beli lagi", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        saran.take(5).forEach { s ->
                            Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(s.nama(), color = Color.White, fontSize = 13.sp)
                                    Text("Biasanya tiap ${s.jarakRataRataHari()} hari · terakhir ${s.terakhir().dayOfMonth}/${s.terakhir().monthValue}",
                                        color = Warna.MerahMuda, fontSize = 11.sp)
                                }
                                Surface(shape = RoundedCornerShape(12.dp), color = Color.White,
                                    modifier = Modifier.clickable { vm.tambahDaftar(s.nama()) }) {
                                    Text("Tambah", color = Warna.Maroon, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp))
                                }
                            }
                        }
                    }
                }
            }
            val perkiraan = setel.daftarBelanja.sumOf { harga[PantauHarga.kunci(it.nama)] ?: 0L }
            Row {
                Text("Daftarku", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                if (perkiraan > 0) Text("Perkiraan ${Rupiah.format(perkiraan)}", fontSize = 12.sp, color = Warna.Abu)
            }
            Kelompok {
                if (setel.daftarBelanja.isEmpty()) {
                    Text("Daftar masih kosong.", fontSize = 13.sp, color = Warna.Abu, modifier = Modifier.padding(vertical = 12.dp))
                }
                setel.daftarBelanja.forEachIndexed { i, b ->
                    if (i > 0) Garis()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = b.centang, onCheckedChange = { vm.centangDaftar(i) },
                            colors = CheckboxDefaults.colors(checkedColor = Warna.Maroon),
                        )
                        Text(b.nama, fontSize = 13.sp, modifier = Modifier.weight(1f),
                            color = if (b.centang) Warna.Abu else Warna.Teks)
                        val h = harga[PantauHarga.kunci(b.nama)]
                        Text(if (h != null) Rupiah.format(h) else "belum ada harga", fontSize = 12.sp, color = Warna.Abu)
                        TextButton(onClick = { vm.hapusDaftar(i) }) { Text("×", color = Warna.Abu) }
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    baru, { baru = it.take(60) }, singleLine = true, placeholder = { Text("Tambah barang, mis. beras 5 kg") },
                    modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp),
                )
                JarakLebar(8)
                TombolUtama("Tambah", { vm.tambahDaftar(baru); baru = "" })
            }
            if (setel.daftarBelanja.any { it.centang }) {
                TextButton(onClick = { vm.bersihkanTercentang() }) { Text("Hapus yang sudah dicentang", color = Warna.MaroonTeks) }
            }
            Text("Harga perkiraan diambil dari struk terakhirmu.", fontSize = 11.sp, color = Warna.Abu)
        }
    }
}

// ---------------- Patungan ----------------

@Composable
fun LayarPatungan(vm: AppViewModel, semua: List<CatatanStruk>, id: Long) {
    val c = semua.firstOrNull { it.id() == id }
    if (c == null) {
        Kepala("Patungan", { vm.kembali() })
        return
    }
    val s = c.struk()
    val ctx = LocalContext.current
    val orang = remember { mutableStateListOf("Aku") }
    val pemilik = remember { mutableStateMapOf<Int, Set<String>>() }
    var namaBaru by remember { mutableStateOf("") }
    val hasil = runCatching {
        Patungan.bagi(s, orang.toList(), pemilik.mapValues { (_, v) -> v.filter { it in orang }.toSet() })
    }.getOrNull()

    Column(Modifier.fillMaxSize()) {
        Kepala("Patungan", { vm.kembali() })
        IsiGulir {
            Text("${s.namaTampil()} · ${Rupiah.format(s.jumlahHitung())}", fontSize = 12.sp, color = Warna.Abu)
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    namaBaru, { namaBaru = it.take(20) }, singleLine = true, placeholder = { Text("Nama teman") },
                    modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp),
                )
                JarakLebar(8)
                TombolUtama("Tambah", {
                    val n = namaBaru.trim()
                    if (n.isNotEmpty() && n !in orang && orang.size < 10) orang.add(n)
                    namaBaru = ""
                })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                orang.forEach { o ->
                    Surface(shape = RoundedCornerShape(16.dp), color = Warna.KartuGelap,
                        modifier = Modifier.clickable { if (orang.size > 1) orang.remove(o) }) {
                        Text(if (orang.size > 1) "$o  ×" else o, color = Color.White, fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                    }
                }
            }
            Text("Ketuk nama di tiap barang untuk memilih siapa yang menanggung. Barang tanpa pilihan dibagi rata.",
                fontSize = 11.sp, color = Warna.Abu)
            Kelompok {
                s.items().forEachIndexed { i, item ->
                    if (i > 0) Garis()
                    Column(Modifier.padding(vertical = 10.dp)) {
                        Row {
                            Text(item.nama(), fontSize = 13.sp, modifier = Modifier.weight(1f))
                            Text(Format.angka(item.bersih()), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) {
                            orang.forEach { o ->
                                val terpilih = pemilik[i]?.contains(o) == true
                                FilterChip(
                                    selected = terpilih,
                                    onClick = {
                                        val kini = pemilik[i] ?: emptySet()
                                        pemilik[i] = if (terpilih) kini - o else kini + o
                                    },
                                    label = { Text(o, fontSize = 11.sp) },
                                )
                            }
                        }
                    }
                }
            }
            if (hasil != null) {
                Surface(shape = RoundedCornerShape(20.dp), color = Warna.KartuGelap) {
                    Column(Modifier.padding(16.dp)) {
                        hasil.forEach { (o, v) ->
                            Row(Modifier.padding(vertical = 5.dp)) {
                                Text(o, color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f))
                                Text(Rupiah.format(v), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Text("Pas ${Rupiah.format(s.jumlahHitung())}, tanpa selisih satu rupiah pun.",
                            color = Warna.AbuMuda, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
                    }
                }
                TombolUtama("Bagikan rincian", {
                    val teks = buildString {
                        appendLine("Patungan ${s.namaTampil()}")
                        hasil.forEach { (o, v) -> appendLine("$o: ${Rupiah.format(v)}") }
                        append("Total ${Rupiah.format(s.jumlahHitung())}")
                    }
                    vm.keluarSebentar()
                    bagikan(ctx, teks)
                }, Modifier.fillMaxWidth())
            }
        }
    }
}

private fun bagikan(ctx: Context, teks: String) {
    val kirim = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, teks)
    ctx.startActivity(Intent.createChooser(kirim, "Bagikan rincian"))
}

// ---------------- Toko kamu & peta ----------------

@Composable
fun LayarTokoKamu(vm: AppViewModel, semua: List<CatatanStruk>) {
    val ctx = LocalContext.current
    val daftar = remember(semua) { TokoKamu.daftar(semua) }
    Column(Modifier.fillMaxSize()) {
        Kepala("Toko kamu", { vm.kembali() })
        IsiGulir {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (t in listOf(Toko.INDOMARET, Toko.ALFAMART)) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (t == Toko.INDOMARET) Warna.LambangHitam else Warna.Maroon,
                        modifier = Modifier.weight(1f).height(96.dp).clickable {
                            vm.keluarSebentar()
                            bukaPeta(ctx, TokoKamu.terdekat(t), t.label())
                        },
                    ) {
                        Box(Modifier.padding(14.dp), contentAlignment = Alignment.BottomStart) {
                            Text("${t.label()} terdekat", color = Color.White, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
            Text(
                "Dibuka di aplikasi peta (Google Maps). Strukin tidak meminta izin lokasi dan tidak memakai internet.",
                fontSize = 11.sp, color = Warna.Abu,
            )
            Row {
                Text("Pernah kamu kunjungi", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text("dari alamat di struk", fontSize = 11.sp, color = Warna.Abu)
            }
            if (daftar.isEmpty()) {
                Text("Belum ada. Tempat belanja muncul di sini setelah struknya tersimpan.", fontSize = 13.sp, color = Warna.Abu)
            } else {
                Kelompok {
                    daftar.forEachIndexed { i, k ->
                        if (i > 0) Garis()
                        Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            LambangToko(k.toko(), nama = k.nama())
                            JarakLebar(12)
                            Column(Modifier.weight(1f)) {
                                Text(k.nama(), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                k.alamat()?.let { Text(it, fontSize = 11.sp, color = Warna.Abu, maxLines = 1) }
                                Text(
                                    "${k.jumlah()} kali · ${Rupiah.format(k.totalBelanja())}" +
                                        (k.terakhir()?.let { " · terakhir ${Format.tanggal(it)}" } ?: ""),
                                    fontSize = 11.sp, color = Warna.Abu,
                                )
                            }
                            TextButton(onClick = {
                                vm.keluarSebentar()
                                bukaPeta(ctx, k.tautanPeta(), listOfNotNull(k.nama(), k.alamat()).joinToString(" "))
                            }) { Text("Peta", color = Warna.MaroonTeks) }
                        }
                    }
                }
            }
        }
    }
}

/** Membuka aplikasi peta lewat tautan geo:. Jika tidak ada, membuka Google Maps di browser. */
private fun bukaPeta(ctx: Context, geo: String, kueri: String) {
    try {
        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(geo)))
    } catch (e: ActivityNotFoundException) {
        try {
            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/search/?api=1&query=" + Uri.encode(kueri))))
        } catch (e2: ActivityNotFoundException) {
            // Tidak ada aplikasi peta maupun browser; tidak ada yang bisa dilakukan.
        }
    }
}
