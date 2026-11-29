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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.my.kadaferhidup.strukin.core.CatatanStruk
import id.my.kadaferhidup.strukin.core.PantauHarga
import id.my.kadaferhidup.strukin.core.PolaBelanja
import id.my.kadaferhidup.strukin.core.Pemasukan
import id.my.kadaferhidup.strukin.core.RingkasanBulan
import id.my.kadaferhidup.strukin.core.SisaUang
import id.my.kadaferhidup.strukin.core.Rupiah
import id.my.kadaferhidup.strukin.core.Toko
import id.my.kadaferhidup.strukin.data.Pengaturan
import java.time.LocalDateTime
import java.time.YearMonth

private val WARNA_KATEGORI: List<Color>
    @Composable @ReadOnlyComposable get() = listOf(Warna.Maroon, Warna.Teks, Warna.MaroonMuda, Color(0xFFE8B4B9), Warna.AbuMuda)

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
        Text("Foto struknya,\nbelanjaan tercatat", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text(
            "Pindai struk apa saja: Alfamart, Indomaret, laundry, SPBU, rumah makan, sampai struk ATM. " +
                "Barang, harga, dan total masuk sendiri ke catatan pengeluaranmu.",
            color = Warna.AbuMuda, fontSize = 14.sp,
        )
        OutlinedTextField(
            value = nama,
            onValueChange = { nama = it.take(40) },
            label = { Text("Nama panggilan (boleh kosong)", color = Warna.AbuMuda) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            textStyle = androidx.compose.ui.text.TextStyle(color = Color.White),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                imeAction = androidx.compose.ui.text.input.ImeAction.Done,
            ),
            keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { fokus.clearFocus(); vm.selesaiPembuka(nama) }),
        )
        TombolUtama("Mulai", { fokus.clearFocus(); vm.selesaiPembuka(nama) }, Modifier.fillMaxWidth())
        Text("Tanpa akun dan tanpa internet. Semua data tersimpan di HP-mu.", color = Warna.AbuMuda, fontSize = 11.sp)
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
    var bulan by remember { mutableStateOf(YearMonth.now()) }
    val r = remember(semua, bulan) { RingkasanBulan.hitung(semua, bulan) }
    val sisa = remember(semua, masuk, bulan) { SisaUang.hitung(masuk, semua, bulan) }
    val anggaranTotal = setel.anggaran.firstOrNull { it.kategori() == null }
    val terbaru = remember(semua) { semua.sortedByDescending { it.waktu() ?: LocalDateTime.MIN }.take(5) }

    IsiGulir {
        Jarak(12)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(CircleShape).background(Warna.Maroon), contentAlignment = Alignment.Center) {
                Text(inisial(setel.nama), color = Color.White, fontWeight = FontWeight.SemiBold)
            }
            JarakLebar(12)
            Column(Modifier.weight(1f)) {
                Text("Halo,", fontSize = 12.sp, color = Warna.Abu)
                Text(setel.nama.ifBlank { "selamat datang" }, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        PemilihBulan(bulan) { bulan = it }

        Surface(shape = RoundedCornerShape(24.dp), color = Warna.Maroon) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Belanja ${Format.bulan(bulan)}", color = Warna.MerahMuda, fontSize = 12.sp)
                Text(Rupiah.format(r.total()), color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                val ket = buildString {
                    append("dari ${r.jumlahStruk()} struk")
                    if (anggaranTotal != null) append(" · anggaran ${Rupiah.format(anggaranTotal.batas())}")
                }
                Text(ket, color = Warna.MerahMuda, fontSize = 12.sp)
                if (anggaranTotal != null) {
                    Batang(anggaranTotal.status(semua, bulan).persen(), Color.White, Warna.MaroonGelap)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (t in Toko.values()) {
                        Surface(shape = RoundedCornerShape(16.dp), color = Warna.MaroonGelap, modifier = Modifier.weight(1f)) {
                            Column(Modifier.padding(10.dp)) {
                                val n = semua.count { it.diBulan(bulan) && it.struk().toko() == t }
                                Text("${t.label()} · $n", color = Warna.MerahMuda, fontSize = 11.sp, maxLines = 1)
                                Text(Rupiah.format(r.perToko()[t] ?: 0L), color = Color.White,
                                    fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                        }
                    }
                }
                if (r.uangPindah() > 0) {
                    Text("Tarik tunai & transfer ${Rupiah.format(r.uangPindah())} tidak dihitung sebagai belanja.",
                        color = Warna.MerahMuda, fontSize = 11.sp)
                }
            }
        }

        if (sisa.adaPemasukan()) {
            KartuSisa(sisa) { vm.buka(Layar.HalPemasukan) }
        } else if (masuk.isEmpty()) {
            Kelompok {
                Row(Modifier.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Catat pemasukan supaya sisa uangmu bulan ini kelihatan.", fontSize = 13.sp,
                        modifier = Modifier.weight(1f))
                    JarakLebar(8)
                    Text("Catat", fontSize = 13.sp, color = Warna.MaroonTeks, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable { vm.buka(Layar.HalPemasukan) }.padding(8.dp))
                }
            }
        }

        if (r.totalHemat() > 0) {
            Text("Kamu hemat ${Rupiah.format(r.totalHemat())} dari potongan bulan ini.", fontSize = 13.sp)
        }

        if (r.perKategori().isNotEmpty()) {
            Kelompok {
                Row(Modifier.padding(vertical = 8.dp)) {
                    Text("Kategori", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Text("Lihat semua", fontSize = 12.sp, color = Warna.MaroonTeks,
                        modifier = Modifier.clickable { vm.keTab(Layar.Statistik) })
                }
                BagianKategori(r)
                Jarak(8)
            }
        }

        Row {
            Text("Struk terbaru", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            if (semua.isNotEmpty()) Text("Riwayat", fontSize = 12.sp, color = Warna.MaroonTeks,
                modifier = Modifier.clickable { vm.keTab(Layar.Riwayat) })
        }
        if (terbaru.isEmpty()) {
            Kelompok {
                Text(
                    "Belum ada struk. Ketuk tombol + di bawah untuk memindai struk pertamamu, " +
                        "atau tambahkan manual.",
                    fontSize = 13.sp, modifier = Modifier.padding(vertical = 10.dp),
                )
                TombolGaris("Tambah manual", { vm.manual() }, Modifier.fillMaxWidth().padding(bottom = 8.dp))
            }
        } else {
            Kelompok { terbaru.forEachIndexed { i, c -> BarisStruk(c, garisAtas = i > 0) { vm.buka(Layar.Detail(c.id())) } } }
        }
    }
}

@Composable
fun PemilihBulan(bulan: YearMonth, ubah: (YearMonth) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = { ubah(bulan.minusMonths(1)) }) { Text("‹", fontSize = 20.sp, color = Warna.Teks) }
        Text(Format.bulan(bulan), fontSize = 13.sp, fontWeight = FontWeight.Medium)
        TextButton(
            onClick = { ubah(bulan.plusMonths(1)) },
            enabled = bulan < YearMonth.now(),
        ) { Text("›", fontSize = 20.sp) }
    }
}

@Composable
private fun BagianKategori(r: RingkasanBulan) {
    val total = r.perKategori().values.sum().coerceAtLeast(1)
    val urut = r.perKategori().entries.sortedByDescending { it.value }
    Row(Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(8.dp))) {
        urut.forEachIndexed { i, e ->
            val bobot = (e.value.toFloat() / total).coerceAtLeast(0.01f)
            Box(Modifier.weight(bobot).fillMaxSize().background(WARNA_KATEGORI[minOf(i, WARNA_KATEGORI.lastIndex)]))
        }
    }
    Jarak(8)
    urut.take(5).forEachIndexed { i, e ->
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(WARNA_KATEGORI[minOf(i, WARNA_KATEGORI.lastIndex)]))
            JarakLebar(8)
            Text(e.key.label(), fontSize = 12.sp, modifier = Modifier.weight(1f))
            Text("${e.value * 100 / total}% · ${Rupiah.format(e.value)}", fontSize = 12.sp, color = Warna.Abu)
        }
    }
}

@Composable
fun BarisStruk(c: CatatanStruk, garisAtas: Boolean, onClick: () -> Unit) {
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
                Text(s.namaTampil(), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                val w = s.waktu()
                val ket = if (s.pengeluaran() == 0L && s.uangPindah() > 0) "tidak dihitung belanja"
                else "${s.items().size} baris"
                Text(
                    (if (w != null) "${Format.tanggal(w)} · ${Format.jam(w)} · " else "") + ket,
                    fontSize = 11.sp, color = Warna.Abu,
                )
            }
            Text(Rupiah.format(s.totalDipakai()), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

private fun inisial(nama: String): String {
    val k = nama.trim().split(" ").filter { it.isNotEmpty() }
    return when {
        k.isEmpty() -> "S"
        k.size == 1 -> k[0].take(1).uppercase()
        else -> (k[0].take(1) + k[1].take(1)).uppercase()
    }
}

// ---------------- Riwayat ----------------

@Composable
fun LayarRiwayat(vm: AppViewModel, semua: List<CatatanStruk>) {
    var cari by remember { mutableStateOf("") }
    var saring by remember { mutableStateOf<Toko?>(null) }
    val hasil = remember(semua, cari, saring) {
        val q = PantauHarga.kunci(cari)
        semua.filter { c ->
            val s = c.struk()
            (saring == null || s.toko() == saring) && (q.isEmpty() ||
                PantauHarga.kunci(s.namaTampil()).contains(q) ||
                s.items().any { PantauHarga.kunci(it.nama()).contains(q) })
        }.sortedByDescending { it.waktu() ?: LocalDateTime.MIN }
    }
    val perBulan = remember(hasil) { hasil.groupBy { c -> c.waktu()?.let { YearMonth.from(it) } } }

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Jarak(12)
        Text("Riwayat struk", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Jarak(12)
        OutlinedTextField(
            value = cari, onValueChange = { cari = it.take(40) }, singleLine = true,
            placeholder = { Text("Cari tempat atau barang, mis. susu") },
            modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
            FilterChip(selected = saring == null, onClick = { saring = null }, label = { Text("Semua") })
            FilterChip(selected = saring == Toko.INDOMARET, onClick = { saring = Toko.INDOMARET }, label = { Text("Indomaret") })
            FilterChip(selected = saring == Toko.ALFAMART, onClick = { saring = Toko.ALFAMART }, label = { Text("Alfamart") })
            FilterChip(selected = saring == Toko.TIDAK_DIKENAL, onClick = { saring = Toko.TIDAK_DIKENAL }, label = { Text("Lainnya") })
        }
        if (hasil.isEmpty()) {
            Text(
                if (semua.isEmpty()) "Belum ada struk tersimpan." else "Tidak ada struk yang cocok dengan pencarian.",
                color = Warna.Abu, fontSize = 13.sp, modifier = Modifier.padding(top = 16.dp),
            )
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            perBulan.forEach { (b, daftar) ->
                item(key = "judul-$b") {
                    Row(Modifier.padding(top = 8.dp)) {
                        Text(b?.let { Format.bulan(it) } ?: "Tanpa tanggal", fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Text("${daftar.size} struk · ${Rupiah.format(daftar.sumOf { it.struk().totalDipakai() })}",
                            fontSize = 12.sp, color = Warna.Abu)
                    }
                }
                item(key = "isi-$b") {
                    Kelompok {
                        daftar.forEachIndexed { i, c -> BarisStruk(c, i > 0) { vm.buka(Layar.Detail(c.id())) } }
                    }
                }
            }
            item { Jarak(24) }
        }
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
                        Lencana("${Rupiah.format(s.uangPindah())} tarik tunai/transfer, tidak dihitung belanja",
                            Warna.Latar, Warna.Abu)
                    }
                    if (!s.cocok() && s.total() != null && s.items().isNotEmpty()) {
                        Jarak(6)
                        Lencana("Jumlah barang beda ${Rupiah.format(Math.abs(s.selisih().asLong))} dari total struk")
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                InfoKecil("Hemat", Rupiah.format(s.totalPotongan()), Modifier.weight(1f))
                val kat = s.items().groupBy { it.kategori() }.mapValues { e -> e.value.sumOf { it.bersih() } }
                    .maxByOrNull { it.value }
                InfoKecil("Kategori terbesar", kat?.key?.label() ?: "-", Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TombolPutih("Ubah", Modifier.weight(1f)) { vm.ubah(id) }
                TombolPutih("Patungan", Modifier.weight(1f)) { vm.buka(Layar.HalPatungan(id)) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (foto != null) TombolPutih("Lihat foto struk", Modifier.weight(1f)) { lihatFoto = true }
                TombolPutih("Hapus", Modifier.weight(1f)) { tanyaHapus = true }
            }
        }
    }

    if (tanyaHapus) {
        AlertDialog(
            onDismissRequest = { tanyaHapus = false },
            title = { Text("Hapus struk ini?") },
            text = { Text("${s.namaTampil()}, ${Rupiah.format(s.totalDipakai())}. Catatan dan fotonya dihapus dari HP ini dan tidak bisa dikembalikan, kecuali dari file cadangan.") },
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

@Composable
fun LayarStatistik(vm: AppViewModel, semua: List<CatatanStruk>) {
    var bulan by remember { mutableStateOf(YearMonth.now()) }
    val r = remember(semua, bulan) { RingkasanBulan.hitung(semua, bulan) }
    val sebelum = remember(semua, bulan) { RingkasanBulan.hitung(semua, bulan.minusMonths(1)) }
    val enamBulan = remember(semua, bulan) { (5 downTo 0).map { bulan.minusMonths(it.toLong()) }.map { it to RingkasanBulan.hitung(semua, it).total() } }
    val pola = remember(semua) { PolaBelanja.hitung(semua) }
    val murah = remember(semua) {
        PantauHarga.susun(semua).firstOrNull { it.termurahSekarang().isPresent }
    }

    IsiGulir {
        Jarak(12)
        Text("Statistik", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        PemilihBulan(bulan) { bulan = it }
        Kelompok {
            Column(Modifier.padding(vertical = 10.dp)) {
                Text(Format.bulan(bulan), fontSize = 12.sp, color = Warna.Abu)
                Text(Rupiah.format(r.total()), fontSize = 24.sp, fontWeight = FontWeight.Bold)
                r.persenBerubahDari(sebelum).let {
                    if (it.isPresent) {
                        val p = it.asInt
                        Text(
                            if (p >= 0) "Naik $p% dari ${Format.bulan(bulan.minusMonths(1))}"
                            else "Turun ${-p}% dari ${Format.bulan(bulan.minusMonths(1))}",
                            fontSize = 12.sp, color = Warna.MaroonTeks, fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                Jarak(14)
                val maks = enamBulan.maxOf { it.second }.coerceAtLeast(1)
                Row(Modifier.fillMaxWidth().height(140.dp), horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Bottom) {
                    enamBulan.forEach { (b, v) ->
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                Modifier.fillMaxWidth().height((110 * v / maks).toInt().coerceAtLeast(4).dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (b == bulan) Warna.Maroon else Warna.Chip)
                            )
                            Text(Format.bulanPendek(b), fontSize = 11.sp, color = Warna.Abu)
                        }
                    }
                }
            }
        }
        Kelompok {
            Column(Modifier.padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Belanja per tempat", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                val warnaToko = mapOf(Toko.INDOMARET to Warna.Teks, Toko.ALFAMART to Warna.Maroon,
                    Toko.TIDAK_DIKENAL to Warna.MaroonMuda)
                val jml = r.perToko().values.sum().coerceAtLeast(1)
                Row(Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(8.dp))) {
                    Toko.values().forEach { t ->
                        val v = r.perToko()[t] ?: 0L
                        if (v > 0) Box(Modifier.weight(v.toFloat() / jml).fillMaxSize().background(warnaToko.getValue(t)))
                    }
                }
                Toko.values().forEach { t ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(warnaToko.getValue(t)))
                        JarakLebar(8)
                        Text(t.label(), fontSize = 12.sp, modifier = Modifier.weight(1f))
                        Text(Rupiah.format(r.perToko()[t] ?: 0L), fontSize = 12.sp, color = Warna.Abu)
                    }
                }
                if (r.uangPindah() > 0) {
                    Text("Tarik tunai, transfer & setoran ${Rupiah.format(r.uangPindah())} tidak dihitung, " +
                        "supaya uang yang nanti dibelanjakan tidak tercatat dua kali.", fontSize = 11.sp, color = Warna.Abu)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(shape = RoundedCornerShape(20.dp), color = Warna.KartuGelap, modifier = Modifier.weight(1f)) {
                Column(Modifier.padding(14.dp)) {
                    Text("Hemat dari promo", color = Warna.AbuMuda, fontSize = 11.sp)
                    Text(Rupiah.format(r.totalHemat()), color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                }
            }
            Surface(
                shape = RoundedCornerShape(20.dp), color = Warna.Kartu,
                modifier = Modifier.weight(1f).clickable { vm.buka(Layar.HalPantau) },
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text("Pantau harga", color = Warna.Abu, fontSize = 11.sp)
                    val m = murah
                    Text(
                        if (m == null) "Belum ada barang yang bisa dibandingkan"
                        else "${m.nama()} termurah di ${m.termurahSekarang().get().label()}",
                        fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
        Kelompok {
            Column(Modifier.padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Pola belanja", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                if (pola.wawasan().isEmpty()) {
                    Text(
                        if (pola.strukDihitung() < PolaBelanja.MIN_STRUK)
                            "Pola baru muncul setelah ada minimal ${PolaBelanja.MIN_STRUK} struk berjam. Sekarang ${pola.strukDihitung()}."
                        else "Belum ada pola yang menonjol dari belanjamu.",
                        fontSize = 13.sp, color = Warna.Abu,
                    )
                } else {
                    pola.wawasan().forEach { Text(it, fontSize = 13.sp) }
                }
            }
        }
        if (r.perKategori().isNotEmpty()) {
            Kelompok {
                Column(Modifier.padding(vertical = 10.dp)) {
                    Text("Per kategori", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Jarak(8)
                    BagianKategori(r)
                }
            }
        }
        TombolLaporan(vm, bulan)
    }
}

