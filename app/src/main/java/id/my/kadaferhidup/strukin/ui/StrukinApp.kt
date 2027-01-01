package id.my.kadaferhidup.strukin.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.my.kadaferhidup.strukin.core.Rupiah

@Composable
fun StrukinApp(vm: AppViewModel, onKeluar: () -> Unit) {
    val setelTema by vm.setel.collectAsStateWithLifecycle()
    TemaStrukin(pakaiGelap(setelTema.tema)) {
        val semua by vm.struk.collectAsStateWithLifecycle()
        val setel by vm.setel.collectAsStateWithLifecycle()
        val masuk by vm.pemasukan.collectAsStateWithLifecycle()
        val snack = remember { SnackbarHostState() }
        // Saringan, sakelar, dan posisi gulir tiap tab diingat saat kembali dari layar detail.
        val ingatan = rememberSaveableStateHolder()

        // Pesan milik layar tempat ia muncul. Begitu pengguna pindah layar, pesan ditutup: kalau tidak,
        // pesan di bagian bawah menutupi tombol layar berikutnya (misalnya "Isi manual tanpa foto") dan
        // ketukan pertama pengguna mengenai pesan, bukan tombolnya (ditemukan di tes emulator).
        var layarPesan by remember { mutableStateOf<Layar?>(null) }
        LaunchedEffect(vm.pesan) {
            vm.pesan?.let {
                layarPesan = vm.layar
                snack.showSnackbar(it)
                vm.pesan = null
            }
        }
        LaunchedEffect(vm.layar) {
            if (layarPesan != null && layarPesan != vm.layar) snack.currentSnackbarData?.dismiss()
        }
        LaunchedEffect(vm.mintaPindai, vm.siap, vm.terkunci) {
            if (vm.mintaPindai && vm.siap && !vm.terkunci) {
                vm.mintaPindai = false
                vm.buka(Layar.Pindai)
            }
        }
        LaunchedEffect(vm.mintaAnggaran, vm.siap, vm.terkunci) {
            if (vm.mintaAnggaran && vm.siap && !vm.terkunci) {
                vm.mintaAnggaran = false
                vm.keTab(Layar.Lainnya)
                vm.buka(Layar.HalAnggaran)
            }
        }
        BackHandler(enabled = !vm.terkunci) {
            if (!vm.kembali()) onKeluar()
        }

        if (!vm.siap) {
            Box(Modifier.fillMaxSize().background(Warna.Latar))
            return@TemaStrukin
        }
        if (vm.terkunci) {
            LayarKunci(vm, setel)
            return@TemaStrukin
        }

        val layar = vm.layar ?: Layar.Beranda
        val pakaiNavigasi = layar is Layar.Beranda || layar is Layar.Riwayat ||
            layar is Layar.Statistik || layar is Layar.Lainnya

        Scaffold(
            containerColor = Warna.Latar,
            snackbarHost = { SnackbarHost(snack) },
            bottomBar = { if (pakaiNavigasi) NavigasiBawah(vm, layar) },
        ) { padding ->
            // Jarak bilah sistem sudah dipakai di sini, jadi imePadding di dalam layar tidak menghitungnya lagi.
            Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
                when (layar) {
                    Layar.Pembuka -> LayarPembuka(vm)
                    Layar.Beranda -> ingatan.SaveableStateProvider("Beranda") { LayarBeranda(vm, semua, setel, masuk) }
                    Layar.Riwayat -> ingatan.SaveableStateProvider("Riwayat") { LayarRiwayat(vm, semua, masuk) }
                    Layar.Statistik -> ingatan.SaveableStateProvider("Statistik") { LayarStatistik(vm, semua, masuk) }
                    Layar.Lainnya -> ingatan.SaveableStateProvider("Lainnya") { LayarLainnya(vm, semua, setel) }
                    Layar.Pindai -> LayarPindai(vm)
                    Layar.Periksa -> LayarPeriksa(vm)
                    is Layar.Detail -> LayarDetail(vm, semua, layar.id)
                    Layar.HalPantau -> LayarPantauHarga(vm, semua)
                    Layar.HalAnggaran -> LayarAnggaran(vm, semua, setel)
                    Layar.HalDaftar -> LayarDaftarBelanja(vm, semua, setel)
                    is Layar.HalPatungan -> LayarPatungan(vm, semua, layar.id)
                    Layar.HalToko -> LayarTokoKamu(vm, semua)
                    Layar.Keamanan -> LayarKeamanan(vm, setel)
                    Layar.AturPin -> LayarAturPin(vm)
                    Layar.HalPemasukan -> LayarPemasukan(vm, semua, masuk)
                }
                vm.sibuk?.let { teks ->
                    Box(
                        Modifier.fillMaxSize().background(Color(0x99141414)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(shape = RoundedCornerShape(20.dp), color = Warna.Kartu) {
                            Row(
                                Modifier.padding(20.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                CircularProgressIndicator(color = Warna.Maroon, modifier = Modifier.size(28.dp))
                                Text(teks)
                            }
                        }
                    }
                }
            }
        }

        vm.dobel?.let { lama ->
            val s = lama.struk()
            AlertDialog(
                onDismissRequest = { vm.dobel = null },
                title = { Text("Struk sudah ada") },
                text = {
                    Text(
                        listOfNotNull(s.namaTampil(), s.waktu()?.let { Format.tanggalJam(it) }, Rupiah.format(s.totalDipakai()))
                            .joinToString(" · ")
                    )
                },
                confirmButton = { TextButton(onClick = { vm.simpanDraf(paksa = true) }) { Text("Tetap simpan") } },
                dismissButton = {
                    // Saat memindai banyak struk, struk yang sudah ada langsung dilewati ke struk berikutnya.
                    if (vm.dalamAntrean) TextButton(onClick = { vm.lewatiAntrean() }) { Text("Lewati") }
                    else TextButton(onClick = { vm.dobel = null }) { Text("Batal") }
                },
            )
        }
    }
}

@Composable
private fun NavigasiBawah(vm: AppViewModel, layar: Layar) {
    Surface(color = Warna.Kartu, shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)) {
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().height(76.dp).padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ItemNav("Beranda", Icons.Filled.Home, layar is Layar.Beranda) { vm.keTab(Layar.Beranda) }
            ItemNav("Riwayat", Icons.AutoMirrored.Filled.List, layar is Layar.Riwayat) { vm.keTab(Layar.Riwayat) }
            IconButton(
                onClick = { vm.buka(Layar.Pindai) },
                modifier = Modifier.size(58.dp).clip(CircleShape).background(Warna.Maroon),
            ) { Icon(Icons.Filled.Add, contentDescription = "Pindai struk", tint = Color.White) }
            ItemNav("Statistik", Icons.Filled.Star, layar is Layar.Statistik) { vm.keTab(Layar.Statistik) }
            ItemNav("Lainnya", Icons.Filled.Menu, layar is Layar.Lainnya) { vm.keTab(Layar.Lainnya) }
        }
    }
}

@Composable
private fun ItemNav(label: String, ikon: ImageVector, aktif: Boolean, onClick: () -> Unit) {
    if (aktif) {
        Row(
            Modifier.clip(RoundedCornerShape(20.dp)).background(Warna.Pil).padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(ikon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    } else {
        IconButton(onClick = onClick) { Icon(ikon, contentDescription = label, tint = Warna.Teks) }
    }
}

/** Isi layar yang bisa digulir, dengan jarak bawah supaya tidak tertutup tombol. */
@Composable
fun IsiGulir(isi: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().imePadding().verticalScrollAman().padding(horizontal = 20.dp).padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = isi,
    )
}
