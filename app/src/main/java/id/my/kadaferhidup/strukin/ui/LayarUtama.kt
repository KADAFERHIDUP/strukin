@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package id.my.kadaferhidup.strukin.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.my.kadaferhidup.strukin.core.ArusUang
import id.my.kadaferhidup.strukin.core.CatatanStruk
import id.my.kadaferhidup.strukin.core.JenisTempat
import id.my.kadaferhidup.strukin.core.PantauHarga
import id.my.kadaferhidup.strukin.core.PolaBelanja
import id.my.kadaferhidup.strukin.core.Pemasukan
import id.my.kadaferhidup.strukin.core.RingkasanBulan
import id.my.kadaferhidup.strukin.core.SisaUang
import id.my.kadaferhidup.strukin.core.Rupiah
import id.my.kadaferhidup.strukin.core.SumberPemasukan
import id.my.kadaferhidup.strukin.data.Pengaturan
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth

private val WARNA_KATEGORI: List<Color>
    @Composable @ReadOnlyComposable get() = listOf(Warna.Maroon, Warna.Teks, Warna.MaroonMuda, Color(0xFFE8B4B9), Color(0xFF8A8281))

// ---------------- Pembuka ----------------

@Composable
fun LayarPembuka(vm: AppViewModel) {
    var nama by remember { mutableStateOf("") }
    val fokus = androidx.compose.ui.platform.LocalFocusManager.current
    // Bisa digulir dan naik di atas keyboard: di HP layar kecil tombol Mulai tidak boleh terjepit.
    Column(
        Modifier.fillMaxSize().background(Warna.Hitam).imePadding()
            .verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Strukin", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Box(Modifier.fillMaxWidth().height(270.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.size(260.dp).clip(CircleShape).background(Warna.Maroon))
            Surface(shape = RoundedCornerShape(12.dp), color = Color.White, modifier = Modifier.size(190.dp, 200.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("MINIMARKET", fontFamily = FontFamily.Monospace, fontSize = 11.sp,
                        modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                    BarisStrukMini("AIR MINERAL", "7.000")
                    BarisStrukMini("MIE GORENG x5", "15.500")
                    BarisStrukMini("SUSU UHT", "6.500")
                    Garis()
                    BarisStrukMini("TOTAL", "29.000")
                }
            }
        }
        Text("Foto struk,\nlangsung tercatat", color = Color.White, fontSize = 28.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold)
        OutlinedTextField(
            value = nama,
            onValueChange = { nama = it.take(40) },
            label = { Text("Nama panggilan", color = Warna.AbuMuda) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            textStyle = androidx.compose.ui.text.TextStyle(color = Color.White),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                imeAction = androidx.compose.ui.text.input.ImeAction.Done,
            ),
            keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { fokus.clearFocus(); vm.selesaiPembuka(nama) }),
        )
        TombolUtama("Mulai", { fokus.clearFocus(); vm.selesaiPembuka(nama) }, Modifier.fillMaxWidth())
    }
}

@Composable
private fun BarisStrukMini(kiri: String, kanan: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(kiri, fontFamily = FontFamily.Monospace, fontSize = 10.sp, modifier = Modifier.weight(1f))
        Text(kanan, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
    }
}

// ---------------- Beranda ----------------

@Composable
fun LayarBeranda(vm: AppViewModel, semua: List<CatatanStruk>, setel: Pengaturan, masuk: List<Pemasukan>) {
    var bulan by rememberSaveable { mutableStateOf(YearMonth.now()) }
    var arah by rememberSaveable { mutableIntStateOf(0) }
    val sisa = remember(semua, masuk, bulan) { SisaUang.hitung(masuk, semua, bulan) }

    IsiGulir {
        Jarak(12)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(CircleShape).background(Warna.Maroon), contentAlignment = Alignment.Center) {
                Text(inisial(setel.nama), color = Color.White, fontWeight = FontWeight.SemiBold)
            }
            JarakLebar(12)
            Column(Modifier.weight(1f)) {
                Text(setel.nama.ifBlank { "Strukin" }, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Text(Format.hari(LocalDate.now()), fontSize = 12.sp, color = Warna.Abu)
            }
        }
        SakelarPilihan(ARUS, arah) { arah = it }
        PemilihBulan(bulan) { bulan = it }
        if (arah == 0) BerandaPengeluaran(vm, semua, setel, bulan) else BerandaPemasukan(vm, masuk, sisa, bulan)
        if (sisa.adaPemasukan()) KartuSisa(sisa) { vm.keTab(Layar.Statistik) }
    }
}

@Composable
private fun BerandaPengeluaran(vm: AppViewModel, semua: List<CatatanStruk>, setel: Pengaturan, bulan: YearMonth) {
    val r = remember(semua, bulan) { RingkasanBulan.hitung(semua, bulan) }
    val anggaranTotal = setel.anggaran.firstOrNull { it.kategori() == null }
    val terbaru = remember(semua, bulan) {
        semua.filter { it.diBulan(bulan) }.sortedByDescending { it.waktu() }.take(5)
    }
    Surface(shape = RoundedCornerShape(24.dp), color = Warna.Maroon) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row {
                Text("${r.jumlahStruk()} struk", color = Warna.MerahMuda, fontSize = 12.sp, modifier = Modifier.weight(1f))
                if (anggaranTotal != null) {
                    Text("dari ${Rupiah.format(anggaranTotal.batas())}", color = Warna.MerahMuda, fontSize = 12.sp)
                }
            }
            Text(Rupiah.format(r.total()), color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            if (anggaranTotal != null) {
                Batang(anggaranTotal.status(semua, bulan).persen(), Color.White, Warna.MaroonGelap)
            }
            val jenis = r.perJenis().entries.sortedByDescending { it.value }.take(3)
            if (jenis.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    jenis.forEach { (j, nilai) ->
                        Surface(shape = RoundedCornerShape(16.dp), color = Warna.MaroonGelap, modifier = Modifier.weight(1f)) {
                            Column(Modifier.padding(10.dp)) {
                                Text(j.label(), color = Warna.MerahMuda, fontSize = 11.sp, maxLines = 1,
                                    overflow = TextOverflow.Ellipsis)
                                Text(Rupiah.format(nilai), color = Color.White,
                                    fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
    if (r.perKategori().isNotEmpty()) {
        Kelompok {
            JudulTaut("Kategori", "Statistik") { vm.keTab(Layar.Statistik) }
            BagianKategori(r)
            Jarak(8)
        }
    }
    if (terbaru.isEmpty()) {
        Kelompok {
            Kosong("Belum ada struk")
            Row(Modifier.padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TombolUtama("Foto struk", { vm.buka(Layar.Pindai) }, Modifier.weight(1f))
                TombolGaris("Isi manual", { vm.manual() }, Modifier.weight(1f))
            }
        }
    } else {
        Kelompok {
            JudulTaut("Terbaru", "Riwayat") { vm.keTab(Layar.Riwayat) }
            terbaru.forEach { c -> BarisStruk(c, garisAtas = true) { vm.buka(Layar.Detail(c.id())) } }
        }
    }
}

@Composable
private fun BerandaPemasukan(vm: AppViewModel, masuk: List<Pemasukan>, sisa: SisaUang, bulan: YearMonth) {
    val daftar = remember(masuk, bulan) { masuk.filter { it.diBulan(bulan) }.sortedByDescending { it.waktu() } }
    Surface(shape = RoundedCornerShape(24.dp), color = Warna.KartuGelap) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("${daftar.size} pemasukan", color = Warna.AbuMuda, fontSize = 12.sp)
            Text(Rupiah.format(sisa.pemasukan()), color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
        }
    }
    TombolTambahPemasukan(vm)
    if (daftar.isNotEmpty()) DaftarPemasukan(vm, daftar.take(5))
}

/** Judul bagian dengan tautan ke tab lain di kanan. */
@Composable
private fun JudulTaut(judul: String, taut: String, onClick: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(judul, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        Text(taut, fontSize = 12.sp, color = Warna.MaroonTeks,
            modifier = Modifier.clickable(onClick = onClick).padding(vertical = 10.dp))
    }
}

@Composable
fun PemilihBulan(bulan: YearMonth, ubah: (YearMonth) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        TombolGeser("‹", "Bulan sebelumnya") { ubah(bulan.minusMonths(1)) }
        Text(Format.bulan(bulan), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f))
        TombolGeser("›", "Bulan berikutnya", bulan < YearMonth.now()) { ubah(bulan.plusMonths(1)) }
    }
}

@Composable
private fun BagianKategori(r: RingkasanBulan) = Pembagian(r.perKategori().map { it.key.label() to it.value })

/** Satu batang yang terbagi beserta rinciannya, dari yang terbesar; setelah empat besar digabung. */
@Composable
private fun Pembagian(bagian: List<Pair<String, Long>>) {
    val total = bagian.sumOf { it.second }.coerceAtLeast(1)
    val urut = bagian.filter { it.second > 0 }.sortedByDescending { it.second }
    val tampil = if (urut.size <= 5) urut else urut.take(4) + ("Sisanya" to urut.drop(4).sumOf { it.second })
    Row(Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(8.dp))) {
        tampil.forEachIndexed { i, (_, nilai) ->
            Box(Modifier.weight((nilai.toFloat() / total).coerceAtLeast(0.01f)).fillMaxSize().background(WARNA_KATEGORI[i]))
        }
    }
    Jarak(8)
    tampil.forEachIndexed { i, (nama, nilai) ->
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(WARNA_KATEGORI[i]))
            JarakLebar(8)
            Text(nama, fontSize = 12.sp, modifier = Modifier.weight(1f))
            Text("${nilai * 100 / total}% · ${Rupiah.format(nilai)}", fontSize = 12.sp, color = Warna.Abu)
        }
    }
}

@Composable
fun BarisStruk(c: CatatanStruk, garisAtas: Boolean, tampilTanggal: Boolean = true, onClick: () -> Unit) {
    val s = c.struk()
    Column {
        if (garisAtas) Garis()
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LambangToko(s.toko(), nama = s.namaTampil())
            JarakLebar(12)
            Column(Modifier.weight(1f)) {
                Text(s.namaTampil(), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
                    overflow = TextOverflow.Ellipsis)
                val w = s.waktu()
                Text(
                    listOfNotNull(
                        w?.takeIf { tampilTanggal }?.let { Format.tanggal(it) },
                        w?.let { Format.jam(it) },
                        JenisTempat.dari(s).label(),
                    ).joinToString(" · "),
                    fontSize = 11.sp, color = Warna.Abu,
                )
            }
            // Uang yang hanya dipindah (tarik tunai, transfer) abu-abu: tidak ikut total pengeluaran.
            Text(Rupiah.format(s.totalDipakai()), fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                color = if (s.uangPindah() > 0) Warna.Abu else Warna.Teks)
        }
    }
}

fun inisial(nama: String): String {
    val k = nama.trim().split(" ").filter { it.isNotEmpty() }
    return when {
        k.isEmpty() -> "S"
        k.size == 1 -> k[0].take(1).uppercase()
        else -> (k[0].take(1) + k[1].take(1)).uppercase()
    }
}

// ---------------- Riwayat ----------------

@Composable
fun LayarRiwayat(vm: AppViewModel, semua: List<CatatanStruk>, masuk: List<Pemasukan>) {
    var arah by rememberSaveable { mutableIntStateOf(0) }
    var cari by rememberSaveable { mutableStateOf("") }

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Jarak(12)
        Text("Riwayat", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Jarak(12)
        SakelarPilihan(ARUS, arah) { arah = it }
        Jarak(8)
        OutlinedTextField(
            value = cari, onValueChange = { cari = it.take(40) }, singleLine = true,
            placeholder = { Text("Cari") },
            modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
        )
        if (arah == 0) RiwayatPengeluaran(vm, semua, cari) else RiwayatPemasukan(vm, masuk, cari)
    }
}

@Composable
private fun RiwayatPengeluaran(vm: AppViewModel, semua: List<CatatanStruk>, cari: String) {
    var saring by rememberSaveable { mutableStateOf<JenisTempat?>(null) }
    val hasil = remember(semua, cari, saring) {
        val q = PantauHarga.kunci(cari)
        semua.filter { c ->
            val s = c.struk()
            (saring == null || JenisTempat.dari(s) == saring) && (q.isEmpty() ||
                PantauHarga.kunci(s.namaTampil()).contains(q) ||
                s.items().any { PantauHarga.kunci(it.nama()).contains(q) })
        }.sortedByDescending { it.waktu() ?: LocalDateTime.MIN }
    }
    val perHari = remember(hasil) { hasil.groupBy { it.waktu()?.toLocalDate() } }

    SaringanGeser(JenisTempat.values().toList(), saring, { it.label() }) { saring = it }
    if (hasil.isEmpty()) Kosong(if (semua.isEmpty()) "Belum ada struk" else "Tidak ditemukan")
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        perHari.forEach { (hari, daftar) ->
            item(key = "judul-$hari") { JudulHari(hari, daftar.sumOf { it.struk().pengeluaran() }) }
            item(key = "isi-$hari") {
                Kelompok {
                    daftar.forEachIndexed { i, c ->
                        BarisStruk(c, i > 0, tampilTanggal = false) { vm.buka(Layar.Detail(c.id())) }
                    }
                }
            }
        }
        item { Jarak(24) }
    }
}

@Composable
private fun RiwayatPemasukan(vm: AppViewModel, masuk: List<Pemasukan>, cari: String) {
    var saring by rememberSaveable { mutableStateOf<SumberPemasukan?>(null) }
    val hasil = remember(masuk, cari, saring) {
        val q = cari.trim()
        masuk.filter {
            (saring == null || it.sumber() == saring) &&
                (q.isEmpty() || it.catatan().contains(q, ignoreCase = true) || it.sumber().label().contains(q, ignoreCase = true))
        }.sortedByDescending { it.waktu() }
    }
    val perHari = remember(hasil) { hasil.groupBy { it.tanggal() } }

    SaringanGeser(SumberPemasukan.values().toList(), saring, { it.label() }) { saring = it }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item(key = "tambah") { TombolTambahPemasukan(vm) }
        if (hasil.isEmpty()) item { Kosong(if (masuk.isEmpty()) "Belum ada pemasukan" else "Tidak ditemukan") }
        perHari.forEach { (hari, daftar) ->
            item(key = "judul-$hari") { JudulHari(hari, daftar.sumOf { it.jumlah() }) }
            item(key = "isi-$hari") { DaftarPemasukan(vm, daftar, tampilTanggal = false) }
        }
        item { Jarak(24) }
    }
}

@Composable
private fun JudulHari(hari: LocalDate?, jumlah: Long) {
    Row(Modifier.padding(top = 8.dp)) {
        Text(hari?.let { Format.hari(it) } ?: "Tanpa tanggal", fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f))
        Text(Rupiah.format(jumlah), fontSize = 12.sp, color = Warna.Abu)
    }
}

// ---------------- Detail ----------------

@Composable
fun LayarDetail(vm: AppViewModel, semua: List<CatatanStruk>, id: Long) {
    val c = semua.firstOrNull { it.id() == id }
    if (c == null) {
        Kepala("Detail struk", { vm.kembali() })
        return
    }
    val s = c.struk()
    var tanyaHapus by remember { mutableStateOf(false) }
    var lihatFoto by remember { mutableStateOf(false) }
    val foto = remember(id) { vm.fotoStruk(id) }

    Column(Modifier.fillMaxSize().background(Warna.Maroon)) {
        Kepala("Detail struk", { vm.kembali() }, Color.White)
        IsiGulir {
            Surface(shape = RoundedCornerShape(20.dp, 20.dp, 6.dp, 6.dp), color = Warna.Kartu) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(s.namaTampil(), fontWeight = FontWeight.Bold, fontSize = 16.sp,
                        modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                    Text(
                        listOfNotNull(s.waktu()?.let { Format.tanggalJam(it) }, s.metodeBayar()).joinToString(" · "),
                        color = Warna.Abu, fontSize = 12.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
                    )
                    s.alamat()?.let {
                        Text(it, color = Warna.Abu, fontSize = 11.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                    }
                    Jarak(10)
                    Garis()
                    Jarak(6)
                    for (i in s.items()) {
                        BarisMono("${i.nama()} ${i.qty()}×${Format.angka(i.hargaSatuan())}", Format.angka(i.subtotal()))
                        if (i.potongan() > 0) BarisMono("  Potongan", "−" + Format.angka(i.potongan()), Warna.MaroonTeks)
                    }
                    if (s.potonganLain() != 0L) BarisMono("Potongan struk", "−" + Format.angka(s.potonganLain()), Warna.MaroonTeks)
                    Jarak(6)
                    Garis()
                    Jarak(6)
                    Row {
                        Text("Total", fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                        Text(Rupiah.format(s.totalDipakai()), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                    s.tunai()?.let { BarisMono("Tunai", Format.angka(it), Warna.Abu) }
                    s.kembali()?.let { BarisMono("Kembali", Format.angka(it), Warna.Abu) }
                    s.poinMember()?.let { BarisMono("Poin member", Format.angka(it), Warna.Abu) }
                    if (s.uangPindah() > 0) {
                        Jarak(6)
                        Lencana("Uang pindah ${Rupiah.format(s.uangPindah())}", Warna.Latar, Warna.Abu)
                    }
                    if (!s.cocok() && s.total() != null && s.items().isNotEmpty()) {
                        Jarak(6)
                        Lencana("Selisih ${Rupiah.format(Math.abs(s.selisih().asLong))}")
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                InfoKecil("Hemat", Rupiah.format(s.totalPotongan()), Modifier.weight(1f))
                val kat = s.items().groupBy { it.kategori() }.mapValues { e -> e.value.sumOf { it.bersih() } }
                    .maxByOrNull { it.value }
                InfoKecil("Terbesar", kat?.key?.label() ?: "-", Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TombolPutih("Ubah", Modifier.weight(1f)) { vm.ubah(id) }
                TombolPutih("Patungan", Modifier.weight(1f)) { vm.buka(Layar.HalPatungan(id)) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (foto != null) TombolPutih("Foto", Modifier.weight(1f)) { lihatFoto = true }
                TombolPutih("Hapus", Modifier.weight(1f)) { tanyaHapus = true }
            }
        }
    }

    if (tanyaHapus) {
        AlertDialog(
            onDismissRequest = { tanyaHapus = false },
            title = { Text("Hapus struk ini?") },
            text = { Text("${s.namaTampil()} · ${Rupiah.format(s.totalDipakai())}\nTidak bisa dikembalikan.") },
            confirmButton = { TextButton(onClick = { tanyaHapus = false; vm.hapus(id) }) { Text("Hapus") } },
            dismissButton = { TextButton(onClick = { tanyaHapus = false }) { Text("Batal") } },
        )
    }
    if (lihatFoto && foto != null) {
        val bmp = remember(foto) { BitmapFactory.decodeFile(foto.path)?.asImageBitmap() }
        AlertDialog(
            onDismissRequest = { lihatFoto = false },
            confirmButton = { TextButton(onClick = { lihatFoto = false }) { Text("Tutup") } },
            text = {
                if (bmp != null) Image(bmp, contentDescription = "Foto struk", contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth())
                else Text("Foto tidak bisa dibuka.")
            },
        )
    }
}

@Composable
private fun BarisMono(kiri: String, kanan: String, warna: Color = Warna.Teks) {
    Row(Modifier.fillMaxWidth()) {
        Text(kiri, fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = warna, modifier = Modifier.weight(1f))
        Text(kanan, fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = warna)
    }
}

@Composable
private fun InfoKecil(judul: String, nilai: String, modifier: Modifier) {
    Surface(shape = RoundedCornerShape(16.dp), color = Warna.MaroonGelap, modifier = modifier) {
        Column(Modifier.padding(12.dp)) {
            Text(judul, color = Warna.MerahMuda, fontSize = 11.sp)
            Text(nilai, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun TombolPutih(teks: String, modifier: Modifier, onClick: () -> Unit) {
    Surface(shape = RoundedCornerShape(16.dp), color = Warna.Kartu, modifier = modifier.clickable(onClick = onClick)) {
        Text(teks, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 16.dp))
    }
}

// ---------------- Statistik ----------------

private val BULAN_HURUF = listOf("J", "F", "M", "A", "M", "J", "J", "A", "S", "O", "N", "D")

@Composable
fun LayarStatistik(vm: AppViewModel, semua: List<CatatanStruk>, masuk: List<Pemasukan>) {
    var rentang by rememberSaveable { mutableIntStateOf(1) } // 0 hari (per jam), 1 bulan (per tanggal), 2 tahun (per bulan)
    var hari by rememberSaveable { mutableStateOf(LocalDate.now()) }
    val bulan = YearMonth.from(hari)
    val dari = when (rentang) { 0 -> hari; 1 -> bulan.atDay(1); else -> LocalDate.of(hari.year, 1, 1) }
    val sampai = when (rentang) { 0 -> hari; 1 -> bulan.atEndOfMonth(); else -> LocalDate.of(hari.year, 12, 31) }
    val arus = remember(semua, masuk, rentang, dari) {
        when (rentang) {
            0 -> ArusUang.perJam(masuk, semua, dari)
            1 -> ArusUang.perTanggal(masuk, semua, YearMonth.from(dari))
            else -> ArusUang.perBulan(masuk, semua, dari.year)
        }
    }
    val r = remember(semua, dari, sampai) { RingkasanBulan.hitung(semua, dari, sampai) }
    val pola = remember(semua) { PolaBelanja.hitung(semua).wawasan() }
    fun geser(n: Long) {
        val baru = when (rentang) { 0 -> hari.plusDays(n); 1 -> hari.plusMonths(n); else -> hari.plusYears(n) }
        hari = minOf(baru, LocalDate.now())
    }

    IsiGulir {
        Jarak(12)
        Text("Statistik", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        SakelarPilihan(listOf("Hari", "Bulan", "Tahun"), rentang) { rentang = it }
        Row(verticalAlignment = Alignment.CenterVertically) {
            TombolGeser("‹", "Sebelumnya") { geser(-1) }
            Text(
                when (rentang) { 0 -> Format.hari(hari); 1 -> Format.bulan(bulan); else -> "${hari.year}" },
                fontSize = 14.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.weight(1f),
            )
            TombolGeser("›", "Berikutnya", sampai < LocalDate.now()) { geser(1) }
        }
        // Nilai saat penyusunan, bukan state: grafik digambar ulang sebelum datanya ikut berganti.
        val mode = rentang
        GrafikArus(
            arus,
            label = { n ->
                when (mode) {
                    0 -> "%02d.00–%02d.59".format(n, n)
                    1 -> Format.hari(dari.withDayOfMonth(n))
                    else -> Format.bulan(YearMonth.of(dari.year, n))
                }
            },
            sumbu = { n ->
                when (mode) {
                    0 -> if (n % 6 == 0 || n == 23) "%02d".format(n) else null
                    1 -> if (n % 7 == 1) "$n" else null
                    else -> BULAN_HURUF[n - 1]
                }
            },
        )
        if (r.perJenis().isNotEmpty()) {
            Kelompok {
                Column(Modifier.padding(vertical = 10.dp)) {
                    Text("Tempat", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Jarak(8)
                    Pembagian(r.perJenis().map { it.key.label() to it.value })
                }
            }
        }
        if (r.perKategori().isNotEmpty()) {
            Kelompok {
                Column(Modifier.padding(vertical = 10.dp)) {
                    Text("Kategori", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Jarak(8)
                    BagianKategori(r)
                }
            }
        }
        Kelompok {
            BarisAngka("Hemat", Rupiah.format(r.totalHemat()))
            if (r.uangPindah() > 0) {
                Garis()
                BarisAngka("Uang pindah", Rupiah.format(r.uangPindah()))
            }
            BarisMenu("Pantau harga", "›", garisAtas = true) { vm.buka(Layar.HalPantau) }
        }
        if (pola.isNotEmpty()) {
            Kelompok {
                Column(Modifier.padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Pola belanja", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    pola.forEach { Text(it, fontSize = 13.sp) }
                }
            }
        }
        if (rentang == 1) TombolLaporan(vm, bulan)
    }
}

@Composable
private fun TombolGeser(tanda: String, nama: String, aktif: Boolean = true, onClick: () -> Unit) {
    TextButton(onClick = onClick, enabled = aktif, modifier = Modifier.semantics { contentDescription = nama }) {
        Text(tanda, fontSize = 22.sp, color = if (aktif) Warna.Teks else Warna.Garis)
    }
}

@Composable
private fun BarisAngka(judul: String, nilai: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        Text(judul, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text(nilai, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}
