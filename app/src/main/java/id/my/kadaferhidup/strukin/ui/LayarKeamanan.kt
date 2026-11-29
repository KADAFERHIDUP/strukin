package id.my.kadaferhidup.strukin.ui

import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import id.my.kadaferhidup.strukin.core.Cadangan
import id.my.kadaferhidup.strukin.core.KunciPin
import id.my.kadaferhidup.strukin.data.Pengaturan
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

// ---------------- Data & keamanan ----------------

@Composable
fun LayarKeamanan(vm: AppViewModel, setel: Pengaturan) {
    val ctx = LocalContext.current
    val adaBiometrik = remember { bisaBiometrik(ctx) }
    var mintaSandiCadangan by remember { mutableStateOf(false) }
    var sandiTertunda by remember { mutableStateOf<CharArray?>(null) }
    var uriPulihkan by remember { mutableStateOf<android.net.Uri?>(null) }
    var tanyaMatikanPin by remember { mutableStateOf(false) }

    val simpanCadangan = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val s = sandiTertunda
        sandiTertunda = null
        if (uri != null && s != null) vm.buatCadangan(uri, s) else s?.let { KunciPin.hapus(it) }
    }
    val bukaCadangan = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) uriPulihkan = uri
    }
    val simpanCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) vm.eksporCsv(uri)
    }

    Column(Modifier.fillMaxSize()) {
        Kepala("Data & keamanan", { vm.kembali() })
        IsiGulir {
            Surface(shape = RoundedCornerShape(20.dp), color = Warna.KartuGelap) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Data kamu tetap di HP ini", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text("✓  Tanpa izin internet: foto dan teks struk diproses di HP.", color = Warna.AbuMuda, fontSize = 12.sp)
                    Text("✓  Tanpa akun, jadi tidak ada server yang bisa bocor.", color = Warna.AbuMuda, fontSize = 12.sp)
                    Text("✓  Data hanya keluar lewat file cadangan yang kamu simpan sendiri.", color = Warna.AbuMuda, fontSize = 12.sp)
                }
            }

            JudulKecil("Kunci aplikasi")
            Kelompok {
                BarisSakelar(
                    "PIN 6 angka", "Terkunci sementara setelah ${KunciPin.GAGAL_SEBELUM_JEDA} kali salah",
                    setel.pinAktif,
                ) { aktif ->
                    if (aktif) {
                        vm.buka(Layar.AturPin)
                    } else {
                        tanyaMatikanPin = true
                    }
                }
                if (setel.pinAktif) {
                    Garis()
                    BarisSakelar(
                        "Buka dengan sidik jari",
                        if (adaBiometrik) null else "Belum ada sidik jari terdaftar di HP ini",
                        setel.biometrik && adaBiometrik, aktif = adaBiometrik,
                    ) { vm.setBiometrik(it) }
                    Garis()
                    BarisMenu("Ganti PIN") { vm.buka(Layar.AturPin) }
                }
                Garis()
                BarisSakelar(
                    "Lindungi layar", "Layar Strukin tidak bisa di-screenshot dan disamarkan di daftar aplikasi terakhir",
                    setel.layarAman,
                ) { vm.setLayarAman(it) }
            }

            JudulKecil("Cadangan & ekspor")
            Kelompok {
                Column(Modifier.padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        (if (setel.cadanganTerakhir > 0) "Cadangan terakhir ${tanggal(setel.cadanganTerakhir)}. " else "Belum pernah membuat cadangan. ") +
                            "File dikunci dengan sandimu (AES-256). Simpan ke Google Drive, WhatsApp, atau flashdisk, lalu buka di HP baru.",
                        fontSize = 12.sp, color = Warna.Abu,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TombolUtama("Buat cadangan", { mintaSandiCadangan = true }, Modifier.weight(1f))
                        TombolGaris("Pulihkan", {
                            vm.keluarSebentar()
                            bukaCadangan.launch(arrayOf("*/*"))
                        }, Modifier.weight(1f))
                    }
                    TombolGaris("Ekspor CSV untuk Excel", {
                        vm.keluarSebentar()
                        simpanCsv.launch("strukin-${LocalDate.now()}.csv")
                    }, Modifier.fillMaxWidth())
                }
            }
            Text("Lupa sandi cadangan berarti file itu tidak bisa dibuka siapa pun, termasuk pembuat Strukin.",
                fontSize = 11.sp, color = Warna.Abu)
        }
    }

    if (mintaSandiCadangan) {
        DialogSandi(
            judul = "Sandi cadangan",
            keterangan = "Minimal ${Cadangan.SANDI_MIN} karakter. Sandi ini dibutuhkan untuk membuka cadangan di HP baru.",
            minta2x = true,
            onBatal = { mintaSandiCadangan = false },
        ) { sandi ->
            mintaSandiCadangan = false
            sandiTertunda = sandi
            vm.keluarSebentar()
            simpanCadangan.launch("strukin-cadangan-${LocalDate.now()}.strukin")
        }
    }
    uriPulihkan?.let { uri ->
        DialogSandi(
            judul = "Buka cadangan",
            keterangan = "Masukkan sandi yang dipakai saat membuat cadangan ini. Struk yang sudah ada tidak akan dobel.",
            minta2x = false,
            onBatal = { uriPulihkan = null },
        ) { sandi ->
            uriPulihkan = null
            vm.pulihkan(uri, sandi)
        }
    }
    if (tanyaMatikanPin) {
        AlertDialog(
            onDismissRequest = { tanyaMatikanPin = false },
            title = { Text("Matikan PIN?") },
            text = { Text("Siapa pun yang memegang HP ini bisa membuka catatan belanjamu.") },
            confirmButton = { TextButton(onClick = { tanyaMatikanPin = false; vm.matikanPin() }) { Text("Matikan") } },
            dismissButton = { TextButton(onClick = { tanyaMatikanPin = false }) { Text("Batal") } },
        )
    }
}

private fun tanggal(ms: Long): String =
    Format.tanggalJam(Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDateTime())

@Composable
fun BarisSakelar(
    judul: String,
    keterangan: String?,
    nilai: Boolean,
    aktif: Boolean = true,
    ubah: (Boolean) -> Unit,
) {
    // Seluruh baris bisa diketuk (bukan hanya sakelarnya), dan terbaca sebagai satu sakelar oleh TalkBack.
    Row(
        Modifier.fillMaxWidth()
            .toggleable(value = nilai, enabled = aktif, role = Role.Switch, onValueChange = ubah)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(judul, fontSize = 14.sp)
            if (keterangan != null) Text(keterangan, fontSize = 11.sp, color = Warna.Abu)
        }
        Switch(
            checked = nilai, onCheckedChange = null, enabled = aktif,
            colors = SwitchDefaults.colors(checkedTrackColor = Warna.Maroon),
        )
    }
}

@Composable
private fun DialogSandi(
    judul: String,
    keterangan: String,
    minta2x: Boolean,
    onBatal: () -> Unit,
    onLanjut: (CharArray) -> Unit,
) {
    var sandi by remember { mutableStateOf("") }
    var ulang by remember { mutableStateOf("") }
    var galat by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onBatal,
        title = { Text(judul) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(keterangan, fontSize = 12.sp)
                OutlinedTextField(
                    sandi, { sandi = it.take(128) }, label = { Text("Sandi") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                )
                if (minta2x) OutlinedTextField(
                    ulang, { ulang = it.take(128) }, label = { Text("Ulangi sandi") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                )
                galat?.let { Text(it, color = Warna.MaroonTeks, fontSize = 12.sp) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                galat = when {
                    sandi.length < Cadangan.SANDI_MIN -> "Sandi minimal ${Cadangan.SANDI_MIN} karakter."
                    minta2x && sandi != ulang -> "Kedua sandi tidak sama."
                    else -> null
                }
                if (galat == null) onLanjut(sandi.toCharArray())
            }) { Text("Lanjut") }
        },
        dismissButton = { TextButton(onClick = onBatal) { Text("Batal") } },
    )
}

// ---------------- Atur PIN ----------------

@Composable
fun LayarAturPin(vm: AppViewModel) {
    var pertama by remember { mutableStateOf<String?>(null) }
    var isi by remember { mutableStateOf("") }
    var pesan by remember { mutableStateOf<String?>(null) }
    var proses by remember { mutableStateOf(false) }

    LayarPapanPin(
        judul = if (pertama == null) "Buat PIN baru" else "Ulangi PIN",
        keterangan = pesan ?: "6 angka. Hindari tanggal lahir dan angka berurutan.",
        terisi = isi.length,
        onKembali = { vm.kembali() },
        onAngka = { a ->
            if (proses || isi.length >= KunciPin.PANJANG) return@LayarPapanPin
            isi += a
            if (isi.length == KunciPin.PANJANG) {
                val awal = pertama
                if (awal == null) {
                    val alasan = KunciPin.alasanDitolak(isi.toCharArray())
                    if (alasan != null) {
                        pesan = alasan
                    } else {
                        pertama = isi
                    }
                    isi = ""
                } else if (awal != isi) {
                    pesan = "PIN tidak sama. Ulangi dari awal."
                    pertama = null
                    isi = ""
                } else {
                    proses = true
                    vm.aturPin(isi.toCharArray()) { galat ->
                        proses = false
                        if (galat != null) {
                            pesan = galat
                            pertama = null
                            isi = ""
                        } else {
                            vm.pesan = "PIN aktif. Strukin terkunci setiap kali ditinggalkan."
                            vm.kembali()
                        }
                    }
                }
            }
        },
        onHapus = { if (isi.isNotEmpty()) isi = isi.dropLast(1) },
        onBiometrik = null,
    )
}

// ---------------- Layar kunci ----------------

@Composable
fun LayarKunci(vm: AppViewModel, setel: Pengaturan) {
    val ctx = LocalContext.current
    val aktivitas = remember(ctx) { ctx.cariAktivitas() }
    val adaBiometrik = remember { bisaBiometrik(ctx) }
    val bisaSidikJari = setel.biometrik && adaBiometrik && aktivitas != null
    var isi by remember { mutableStateOf("") }
    var pesan by remember { mutableStateOf<String?>(null) }
    var proses by remember { mutableStateOf(false) }

    val mintaSidikJari: () -> Unit = {
        if (aktivitas != null) mintaBiometrik(aktivitas) { vm.bukaDenganBiometrik() }
    }
    LaunchedEffect(Unit) { if (bisaSidikJari) mintaSidikJari() }

    LayarPapanPin(
        judul = "Masukkan PIN",
        keterangan = pesan ?: "untuk membuka Strukin",
        terisi = isi.length,
        onKembali = null,
        onAngka = { a ->
            if (proses || isi.length >= KunciPin.PANJANG) return@LayarPapanPin
            isi += a
            if (isi.length == KunciPin.PANJANG) {
                proses = true
                vm.cobaPin(isi.toCharArray()) { hasil ->
                    proses = false
                    pesan = hasil
                    isi = ""
                }
            }
        },
        onHapus = { if (isi.isNotEmpty()) isi = isi.dropLast(1) },
        onBiometrik = if (bisaSidikJari) mintaSidikJari else null,
    )
}

@Composable
private fun LayarPapanPin(
    judul: String,
    keterangan: String,
    terisi: Int,
    onKembali: (() -> Unit)?,
    onAngka: (Char) -> Unit,
    onHapus: () -> Unit,
    onBiometrik: (() -> Unit)?,
) {
    // Layar pendek (HP kecil, layar terbagi): jarak dan tombol diperkecil supaya papan angka tetap muat.
    BoxWithConstraints(Modifier.fillMaxSize().background(Warna.Maroon).systemBarsPadding()) {
    val pendek = maxHeight < 620.dp
    val tinggiTombol = if (pendek) 50.dp else 64.dp
    val jarak = if (pendek) 8.dp else 12.dp
    Column(
        Modifier.fillMaxSize().padding(horizontal = 32.dp, vertical = if (pendek) 12.dp else 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (onKembali != null) {
            Row(Modifier.fillMaxWidth()) {
                TextButton(onClick = onKembali) { Text("Batal", color = Color.White) }
            }
        }
        Box(Modifier.padding(top = if (pendek) 4.dp else 32.dp).size(if (pendek) 44.dp else 56.dp).clip(RoundedCornerShape(18.dp)).background(Color.White),
            contentAlignment = Alignment.Center) {
            Text("S", color = Warna.Maroon, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
        Text(judul, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = if (pendek) 10.dp else 20.dp))
        Text(keterangan, color = Warna.MerahMuda, fontSize = 12.sp, textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp))
        Row(Modifier.padding(top = if (pendek) 14.dp else 28.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            repeat(KunciPin.PANJANG) { i ->
                Box(
                    Modifier.size(14.dp).clip(CircleShape)
                        .then(if (i < terisi) Modifier.background(Color.White) else Modifier.border(2.dp, Warna.MerahMuda, CircleShape))
                )
            }
        }
        Box(Modifier.weight(1f))
        val baris = listOf(listOf('1', '2', '3'), listOf('4', '5', '6'), listOf('7', '8', '9'))
        Column(verticalArrangement = Arrangement.spacedBy(jarak)) {
            baris.forEach { r ->
                Row(horizontalArrangement = Arrangement.spacedBy(jarak)) {
                    r.forEach { a -> TombolAngka(a.toString(), Modifier.weight(1f), tinggiTombol) { onAngka(a) } }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(jarak)) {
                if (onBiometrik != null) {
                    TombolAngka("Sidik jari", Modifier.weight(1f), tinggiTombol, kecil = true, onClick = onBiometrik)
                } else {
                    Box(Modifier.weight(1f))
                }
                TombolAngka("0", Modifier.weight(1f), tinggiTombol) { onAngka('0') }
                TombolAngka("Hapus", Modifier.weight(1f), tinggiTombol, kecil = true, onClick = onHapus)
            }
        }
    }
    }
}

@Composable
private fun TombolAngka(
    teks: String,
    modifier: Modifier,
    tinggi: androidx.compose.ui.unit.Dp,
    kecil: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        modifier.height(tinggi).clip(RoundedCornerShape(20.dp))
            .background(if (kecil) Color.Transparent else Warna.MaroonGelap)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(teks, color = Color.White, fontSize = if (kecil) 13.sp else 24.sp, fontWeight = FontWeight.Medium)
    }
}

// ---------------- Biometrik ----------------

private fun bisaBiometrik(ctx: Context): Boolean =
    BiometricManager.from(ctx).canAuthenticate(BIOMETRIC_WEAK) == BiometricManager.BIOMETRIC_SUCCESS

private fun mintaBiometrik(aktivitas: FragmentActivity, berhasil: () -> Unit) {
    val prompt = BiometricPrompt(
        aktivitas,
        ContextCompat.getMainExecutor(aktivitas),
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                berhasil()
            }
        },
    )
    val info = BiometricPrompt.PromptInfo.Builder()
        .setTitle("Buka Strukin")
        .setSubtitle("Pakai sidik jari yang terdaftar di HP ini")
        .setNegativeButtonText("Pakai PIN")
        .setAllowedAuthenticators(BIOMETRIC_WEAK)
        .build()
    prompt.authenticate(info)
}

private tailrec fun Context.cariAktivitas(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is ContextWrapper -> baseContext.cariAktivitas()
    else -> null
}
