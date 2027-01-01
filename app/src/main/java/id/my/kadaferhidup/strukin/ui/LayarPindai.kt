@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package id.my.kadaferhidup.strukin.ui

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import id.my.kadaferhidup.strukin.core.ItemStruk
import id.my.kadaferhidup.strukin.core.Kategori
import id.my.kadaferhidup.strukin.core.Rupiah
import id.my.kadaferhidup.strukin.core.Toko
import java.io.File

// ---------------- Pindai ----------------

@Composable
fun LayarPindai(vm: AppViewModel) {
    val ctx = LocalContext.current
    var uriKamera by remember { mutableStateOf<Uri?>(null) }

    val kamera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { berhasil ->
        val u = uriKamera
        if (berhasil && u != null) vm.prosesFoto(u)
    }
    val galeri = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.prosesFoto(uri)
    }
    val galeriBanyak = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(MAKS_ANTREAN)) { uris ->
        vm.prosesBanyak(uris)
    }

    Column(Modifier.fillMaxSize().background(Warna.Hitam)) {
        Kepala("Pindai", { vm.kembali() }, Color.White)
        Column(
            Modifier.weight(1f).fillMaxWidth().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
        ) {
            BingkaiStruk(Modifier.align(Alignment.CenterHorizontally))
            Text("Terang, lurus, TOTAL terlihat", color = Warna.AbuMuda, fontSize = 14.sp,
                modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
        Column(
            Modifier.fillMaxWidth().background(Color(0xFF1E1A1A)).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TombolUtama("Kamera", {
                val u = uriFotoBaru(ctx)
                uriKamera = u
                vm.keluarSebentar()
                kamera.launch(u)
            }, Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.weight(1f)) {
                    TombolGarisTerang("Galeri") {
                        vm.keluarSebentar()
                        galeri.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                }
                Box(Modifier.weight(1f)) {
                    TombolGarisTerang("Banyak foto") {
                        vm.keluarSebentar()
                        galeriBanyak.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                }
            }
            TextButton(onClick = { vm.manual() }, modifier = Modifier.fillMaxWidth()) {
                Text("Isi manual", color = Color.White)
            }
        }
    }
}

/** Bingkai kamera dengan gambar struk, pengganti penjelasan panjang. */
@Composable
private fun BingkaiStruk(modifier: Modifier = Modifier) {
    val sudut = Warna.MaroonMuda
    Canvas(modifier.size(200.dp, 250.dp)) {
        val p = 34.dp.toPx()
        val t = 4.dp.toPx()
        for (kiri in listOf(true, false)) for (atas in listOf(true, false)) {
            val x = if (kiri) t / 2 else size.width - t / 2
            val y = if (atas) t / 2 else size.height - t / 2
            drawLine(sudut, Offset(x, y), Offset(if (kiri) x + p else x - p, y), t, StrokeCap.Round)
            drawLine(sudut, Offset(x, y), Offset(x, if (atas) y + p else y - p), t, StrokeCap.Round)
        }
        val kx = 44.dp.toPx()
        val ky = 26.dp.toPx()
        drawRoundRect(Color(0xFFE9E4E2), Offset(kx, ky), Size(size.width - 2 * kx, size.height - 2 * ky), CornerRadius(6.dp.toPx()))
        val lebar = size.width - 2 * kx - 32.dp.toPx()
        listOf(0.6f, 0.4f, 1f, 0.85f, 1f, 0.7f, 0.95f).forEachIndexed { i, l ->
            drawRoundRect(Color(0xFFB9B1B0), Offset(kx + 16.dp.toPx(), ky + (20 + i * 18).dp.toPx()),
                Size(lebar * l, 6.dp.toPx()), CornerRadius(3.dp.toPx()))
        }
        drawRoundRect(Warna.Maroon, Offset(kx + 16.dp.toPx(), ky + 160.dp.toPx()), Size(lebar, 10.dp.toPx()), CornerRadius(4.dp.toPx()))
    }
}

private fun uriFotoBaru(ctx: Context): Uri {
    val dir = File(ctx.cacheDir, "kamera").apply { mkdirs() }
    val f = File(dir, "foto.jpg")
    return FileProvider.getUriForFile(ctx, "${ctx.packageName}.foto", f)
}

@Composable
private fun TombolGarisTerang(teks: String, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp), color = Color.Transparent,
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF3A3434)),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    ) {
        Text(teks, color = Color.White, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(vertical = 16.dp).fillMaxWidth(),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

// ---------------- Periksa ----------------

@Composable
fun LayarPeriksa(vm: AppViewModel) {
    val d = vm.draf
    if (d == null) {
        Kepala("Periksa", { vm.kembali() })
        return
    }
    var editIndex by remember { mutableIntStateOf(-2) } // -2: tidak ada dialog, -1: barang baru
    // Kunci hanya sesi draf: kalau dikunci ke nilai total, isian akan melompat saat sedang diketik.
    var teksTotal by remember(vm.drafSesi) { mutableStateOf(d.total()?.let { Format.angka(it) } ?: "") }
    var teksNama by remember(vm.drafSesi) { mutableStateOf(d.namaToko() ?: "") }
    val fokus = LocalFocusManager.current

    Column(Modifier.fillMaxSize()) {
        Surface(color = Warna.Maroon, shape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        Kepala(
                            when {
                                vm.dalamAntrean -> "Struk ${vm.antreanKe} dari ${vm.antreanTotal}"
                                vm.drafId == null -> "Periksa"
                                else -> "Ubah struk"
                            },
                            { vm.kembali() }, Color.White,
                        )
                    }
                }
                Text("Total", color = Warna.MerahMuda, fontSize = 12.sp,
                    modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                Text(Rupiah.format(d.totalDipakai()), color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
        Column(
            Modifier.weight(1f).imePadding().verticalScrollAman().padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Kelompok {
                Column(Modifier.padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Dua jaringan minimarket cukup sekali ketuk; tempat lain ditulis namanya.
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (t in listOf(Toko.INDOMARET, Toko.ALFAMART)) {
                            FilterChip(
                                selected = d.toko() == t,
                                onClick = { vm.ubahDraf(Salin.toko(d, if (d.toko() == t) Toko.TIDAK_DIKENAL else t)) },
                                label = { Text(t.label()) },
                            )
                        }
                    }
                    if (d.toko() == Toko.TIDAK_DIKENAL) {
                        OutlinedTextField(
                            value = teksNama,
                            onValueChange = { v ->
                                teksNama = v.take(40)
                                vm.ubahNamaToko(teksNama)
                            },
                            label = { Text("Nama tempat") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    KolomWaktu(d.waktu()) { w ->
                        fokus.clearFocus()
                        vm.ubahDraf(d.denganIsi(d.toko(), w, d.items(), d.potonganLain(), d.total()))
                    }
                    OutlinedTextField(
                        value = teksTotal,
                        onValueChange = { v ->
                            teksTotal = v.take(14)
                            vm.ubahDraf(d.denganIsi(d.toko(), d.waktu(), d.items(), d.potonganLain(), Format.bacaAngka(v)))
                        },
                        label = { Text("Total struk") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { fokus.clearFocus() }),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            if (d.items().isNotEmpty() && d.total() != null) {
                val cocok = d.cocok()
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (cocok) Warna.HijauMuda else Warna.Sorot,
                ) {
                    Text(
                        if (cocok) "Cocok dengan total"
                        else "Selisih ${Rupiah.format(Math.abs(d.selisih().asLong))}",
                        color = if (cocok) Warna.Hijau else Warna.SorotTeks,
                        fontSize = 12.sp, fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
            d.peringatan().filter { !it.startsWith("Jumlah barang") }.forEach {
                Text(it, fontSize = 12.sp, color = Warna.SorotTeks)
            }

            Kelompok {
                if (d.items().isEmpty()) {
                    Kosong("Belum ada barang")
                }
                d.items().forEachIndexed { i, item ->
                    if (i > 0) Garis()
                    Row(
                        Modifier.fillMaxWidth().clickable { fokus.clearFocus(); editIndex = i }.padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(item.nama(), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                if (item.perluCek()) {
                                    JarakLebar(6)
                                    Lencana("Cek lagi")
                                }
                            }
                            Text("${item.qty()} × ${Format.angka(item.hargaSatuan())} · ${item.kategori().label()}",
                                fontSize = 11.sp, color = Warna.Abu)
                            if (item.potongan() > 0) {
                                Text("Potongan −${Format.angka(item.potongan())}", fontSize = 11.sp, color = Warna.MaroonTeks)
                            }
                        }
                        Text(Format.angka(item.bersih()), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Garis()
                TextButton(onClick = { fokus.clearFocus(); editIndex = -1 }, modifier = Modifier.fillMaxWidth()) {
                    Text("Tambah barang", color = Warna.MaroonTeks)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (vm.dalamAntrean) {
                    TombolGaris("Lewati", { vm.lewatiAntrean() }, Modifier.weight(1f))
                } else if (vm.drafId == null) {
                    TombolGaris(if (vm.tumpukan.getOrNull(vm.tumpukan.size - 2) is Layar.Pindai) "Foto ulang" else "Batal",
                        { vm.kembali() }, Modifier.weight(1f))
                }
                TombolUtama("Simpan struk", { fokus.clearFocus(); vm.simpanDraf() }, Modifier.weight(1f))
            }
            Jarak(12)
        }
    }

    if (editIndex >= -1) {
        DialogBarang(
            awal = d.items().getOrNull(editIndex),
            onBatal = { editIndex = -2 },
            onHapus = if (editIndex >= 0) ({ vm.ubahItem(editIndex, null); editIndex = -2 }) else null,
            onSimpan = { vm.ubahItem(editIndex, it); editIndex = -2 },
        )
    }
}

/** Fungsi bantu supaya pemanggilan record Java tetap rapi dari Compose. */
private object Salin {
    fun toko(s: id.my.kadaferhidup.strukin.core.Struk, t: Toko) =
        s.denganIsi(t, s.waktu(), s.items(), s.potonganLain(), s.total())
}

@Composable
private fun DialogBarang(awal: ItemStruk?, onBatal: () -> Unit, onHapus: (() -> Unit)?, onSimpan: (ItemStruk) -> Unit) {
    var nama by remember { mutableStateOf(awal?.nama() ?: "") }
    var qty by remember { mutableStateOf(awal?.qty()?.toString() ?: "1") }
    var harga by remember { mutableStateOf(awal?.hargaSatuan()?.let { Format.angka(it) } ?: "") }
    var potongan by remember { mutableStateOf(awal?.potongan()?.takeIf { it > 0 }?.let { Format.angka(it) } ?: "") }
    var kategori by remember { mutableStateOf(awal?.kategori() ?: Kategori.LAINNYA) }
    var menuKategori by remember { mutableStateOf(false) }
    var galat by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onBatal,
        title = { Text(if (awal == null) "Tambah barang" else "Ubah barang") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(nama, {
                    nama = it.take(60)
                    if (awal == null) kategori = Kategori.tebak(nama)
                }, label = { Text("Nama barang") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(qty, { qty = it.filter(Char::isDigit).take(3) }, label = { Text("Qty") },
                        singleLine = true, modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    OutlinedTextField(harga, { harga = it.take(14) }, label = { Text("Harga satuan") },
                        singleLine = true, modifier = Modifier.weight(2f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                }
                OutlinedTextField(potongan, { potongan = it.take(14) }, label = { Text("Potongan") },
                    singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                Box {
                    TextButton(onClick = { menuKategori = true }) { Text("Kategori: ${kategori.label()}") }
                    DropdownMenu(expanded = menuKategori, onDismissRequest = { menuKategori = false }) {
                        Kategori.values().forEach { k ->
                            DropdownMenuItem(text = { Text(k.label()) }, onClick = { kategori = k; menuKategori = false })
                        }
                    }
                }
                galat?.let { Text(it, color = Warna.MaroonTeks, fontSize = 12.sp) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val q = qty.toLongOrNull() ?: 0L
                val h = Format.bacaAngka(harga) ?: 0L
                val p = if (potongan.isBlank()) 0L else (Format.bacaAngka(potongan) ?: -1L)
                galat = when {
                    nama.isBlank() -> "Isi nama barang."
                    q < 1 -> "Qty minimal 1."
                    h <= 0 -> "Isi harga satuan."
                    p < 0 || p > q * h -> "Potongan melebihi harga."
                    else -> null
                }
                if (galat == null) {
                    onSimpan(ItemStruk(nama.trim(), q, h, q * h, p, kategori, false))
                }
            }) { Text("Simpan") }
        },
        dismissButton = {
            Row {
                if (onHapus != null) TextButton(onClick = onHapus) { Text("Hapus", color = Warna.MaroonTeks) }
                TextButton(onClick = onBatal) { Text("Batal") }
            }
        },
    )
}
