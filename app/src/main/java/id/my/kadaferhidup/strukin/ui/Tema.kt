package id.my.kadaferhidup.strukin.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.my.kadaferhidup.strukin.core.Toko
import id.my.kadaferhidup.strukin.data.Tema

/**
 * Warna yang berubah antara tampilan terang dan gelap. Maroon dan hitam untuk permukaan merek
 * (kartu belanja maroon, layar pindai hitam) sengaja tetap sama di kedua tampilan.
 */
data class Palet(
    val latar: Color,
    val kartu: Color,
    val kartuGelap: Color,
    val teks: Color,
    val abu: Color,
    val garis: Color,
    val garisTipis: Color,
    val maroonTeks: Color,
    val sorot: Color,
    val sorotTeks: Color,
    val hijau: Color,
    val hijauMuda: Color,
    val lambangHitam: Color,
    val chip: Color,
    val pil: Color,
    val masuk: Color,
    val keluar: Color,
)

val PaletTerang = Palet(
    latar = Color(0xFFF6F3F2), kartu = Color.White, kartuGelap = Color(0xFF141414), teks = Color(0xFF141414),
    abu = Color(0xFF5C5656), garis = Color(0xFFE4DEDD), garisTipis = Color(0xFFF0EBEA),
    maroonTeks = Color(0xFF7A1016), sorot = Color(0xFFF9DCE0), sorotTeks = Color(0xFF5A0B10),
    hijau = Color(0xFF1E5B2E), hijauMuda = Color(0xFFEAF3EC), lambangHitam = Color(0xFF141414),
    chip = Color(0xFFE9E4E2), pil = Color(0xFF141414),
    masuk = Color(0xFF2E8B57), keluar = Color(0xFF7A1016),
)

/** Gelap hangat (bukan abu kebiruan), senada dengan maroon. Teks maroon dicerahkan supaya terbaca. */
val PaletGelap = Palet(
    latar = Color(0xFF121010), kartu = Color(0xFF1E1A1A), kartuGelap = Color(0xFF2A2424), teks = Color(0xFFF2EDEC),
    abu = Color(0xFFB3AAA9), garis = Color(0xFF3A3434), garisTipis = Color(0xFF2B2626),
    maroonTeks = Color(0xFFF0939B), sorot = Color(0xFF3E1A1E), sorotTeks = Color(0xFFF6C3C8),
    hijau = Color(0xFF9AD4A8), hijauMuda = Color(0xFF1B2E20), lambangHitam = Color(0xFF3D3636),
    chip = Color(0xFF2E2828), pil = Color(0xFF7A1016),
    masuk = Color(0xFF4FAF73), keluar = Color(0xFFD9606B),
)

val LocalPalet = staticCompositionLocalOf { PaletTerang }

object Warna {
    val Maroon = Color(0xFF7A1016)
    val MaroonGelap = Color(0xFF5A0B10)
    val MaroonMuda = Color(0xFFB4626B)
    /** Teks merah muda di atas permukaan maroon. */
    val MerahMuda = Color(0xFFF9DCE0)
    /** Permukaan gelap merek: layar pembuka, layar pindai. */
    val Hitam = Color(0xFF141414)
    /** Teks abu terang di atas permukaan gelap. */
    val AbuMuda = Color(0xFFD8D1D0)

    val Latar: Color @Composable @ReadOnlyComposable get() = LocalPalet.current.latar
    val Kartu: Color @Composable @ReadOnlyComposable get() = LocalPalet.current.kartu
    val KartuGelap: Color @Composable @ReadOnlyComposable get() = LocalPalet.current.kartuGelap
    val Teks: Color @Composable @ReadOnlyComposable get() = LocalPalet.current.teks
    val Abu: Color @Composable @ReadOnlyComposable get() = LocalPalet.current.abu
    val Garis: Color @Composable @ReadOnlyComposable get() = LocalPalet.current.garis
    val GarisTipis: Color @Composable @ReadOnlyComposable get() = LocalPalet.current.garisTipis
    val MaroonTeks: Color @Composable @ReadOnlyComposable get() = LocalPalet.current.maroonTeks
    val Sorot: Color @Composable @ReadOnlyComposable get() = LocalPalet.current.sorot
    val SorotTeks: Color @Composable @ReadOnlyComposable get() = LocalPalet.current.sorotTeks
    val Hijau: Color @Composable @ReadOnlyComposable get() = LocalPalet.current.hijau
    val HijauMuda: Color @Composable @ReadOnlyComposable get() = LocalPalet.current.hijauMuda
    val LambangHitam: Color @Composable @ReadOnlyComposable get() = LocalPalet.current.lambangHitam
    val Chip: Color @Composable @ReadOnlyComposable get() = LocalPalet.current.chip
    /** Warna grafik: hijau untuk pemasukan, maroon untuk pengeluaran; beda terang supaya terbaca buta warna. */
    val Masuk: Color @Composable @ReadOnlyComposable get() = LocalPalet.current.masuk
    val Keluar: Color @Composable @ReadOnlyComposable get() = LocalPalet.current.keluar
    val Pil: Color @Composable @ReadOnlyComposable get() = LocalPalet.current.pil
}

/** Tampilan gelap atau tidak, menurut pilihan pengguna. */
@Composable
fun pakaiGelap(t: Tema): Boolean = when (t) {
    Tema.SISTEM -> isSystemInDarkTheme()
    Tema.TERANG -> false
    Tema.GELAP -> true
}

@Composable
fun TemaStrukin(gelap: Boolean = false, isi: @Composable () -> Unit) {
    val p = if (gelap) PaletGelap else PaletTerang
    val skema = if (gelap) {
        darkColorScheme(
            primary = p.maroonTeks, onPrimary = Warna.Hitam,
            primaryContainer = Warna.Maroon, onPrimaryContainer = Color.White,
            secondary = p.teks, onSecondary = p.latar,
            secondaryContainer = p.sorot, onSecondaryContainer = p.sorotTeks,
            background = p.latar, onBackground = p.teks,
            surface = p.kartu, onSurface = p.teks,
            surfaceVariant = p.kartuGelap, onSurfaceVariant = p.abu,
            surfaceContainerLowest = p.latar, surfaceContainerLow = p.kartu, surfaceContainer = p.kartu,
            surfaceContainerHigh = p.kartuGelap, surfaceContainerHighest = p.kartuGelap,
            outline = p.garis, outlineVariant = p.garisTipis, error = p.maroonTeks,
        )
    } else {
        lightColorScheme(
            primary = Warna.Maroon, onPrimary = Color.White,
            primaryContainer = p.sorot, onPrimaryContainer = p.sorotTeks,
            secondary = Warna.Hitam, onSecondary = Color.White,
            secondaryContainer = p.sorot, onSecondaryContainer = p.sorotTeks,
            background = p.latar, onBackground = p.teks,
            surface = p.kartu, onSurface = p.teks,
            surfaceVariant = p.latar, onSurfaceVariant = p.abu,
            surfaceContainerLowest = Color.White, surfaceContainerLow = Color.White, surfaceContainer = Color.White,
            surfaceContainerHigh = Color.White, surfaceContainerHighest = p.latar,
            outline = p.garis, outlineVariant = p.garisTipis, error = Warna.Maroon,
        )
    }
    CompositionLocalProvider(LocalPalet provides p) {
        MaterialTheme(colorScheme = skema, content = isi)
    }
}

/** Kepala layar dengan tombol kembali. */
@Composable
fun Kepala(
    judul: String,
    onKembali: (() -> Unit)?,
    warna: Color = Warna.Teks,
    kanan: @Composable RowScope.() -> Unit = {},
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (onKembali != null) {
            IconButton(
                onClick = onKembali,
                modifier = Modifier.size(44.dp).clip(CircleShape).background(Warna.Kartu),
            ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Warna.Teks) }
        }
        Text(judul, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = warna, modifier = Modifier.weight(1f))
        kanan()
    }
}

/** Kelompok isi berlatar putih. */
@Composable
fun Kelompok(modifier: Modifier = Modifier, isi: @Composable ColumnScope.() -> Unit) {
    Surface(modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = Warna.Kartu) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 6.dp), content = isi)
    }
}

@Composable
fun JudulKecil(teks: String, modifier: Modifier = Modifier) {
    Text(teks, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = modifier.padding(top = 6.dp))
}

@Composable
fun TombolUtama(teks: String, onClick: () -> Unit, modifier: Modifier = Modifier, aktif: Boolean = true) {
    Button(
        onClick = onClick,
        enabled = aktif,
        modifier = modifier.height(52.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Warna.Maroon, contentColor = Color.White),
    ) { Text(teks, fontWeight = FontWeight.SemiBold) }
}

@Composable
fun TombolGaris(teks: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(52.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Warna.Teks),
    ) { Text(teks, fontWeight = FontWeight.SemiBold) }
}

/** Kotak inisial tempat: I hitam untuk Indomaret, A maroon untuk Alfamart, huruf awal nama untuk lainnya. */
@Composable
fun LambangToko(toko: Toko, ukuran: Int = 40, nama: String? = null) {
    val (huruf, warna) = when (toko) {
        Toko.INDOMARET -> "I" to Warna.LambangHitam
        Toko.ALFAMART -> "A" to Warna.Maroon
        else -> (nama?.firstOrNull { it.isLetter() }?.uppercase() ?: "?") to Warna.MaroonMuda
    }
    Box(
        Modifier.size(ukuran.dp).clip(RoundedCornerShape(12.dp)).background(warna),
        contentAlignment = Alignment.Center,
    ) { Text(huruf, color = Color.White, fontWeight = FontWeight.SemiBold) }
}

/** Batang kemajuan sederhana. */
@Composable
fun Batang(persen: Int, warna: Color = Warna.Maroon, latar: Color = Warna.GarisTipis, tinggi: Int = 8) {
    Box(Modifier.fillMaxWidth().height(tinggi.dp).clip(RoundedCornerShape(8.dp)).background(latar)) {
        Box(
            Modifier.fillMaxWidth(persen.coerceIn(0, 100) / 100f).height(tinggi.dp)
                .clip(RoundedCornerShape(8.dp)).background(warna)
        )
    }
}

/** Satu baris daftar yang bisa diketuk. */
@Composable
fun BarisMenu(judul: String, keterangan: String? = null, garisAtas: Boolean = false, onClick: () -> Unit) {
    Column {
        if (garisAtas) Box(Modifier.fillMaxWidth().height(1.dp).background(Warna.GarisTipis))
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(judul, fontSize = 14.sp, modifier = Modifier.weight(1f))
            if (keterangan != null) Text(keterangan, fontSize = 12.sp, color = Warna.Abu)
        }
    }
}

/** Keterangan singkat saat daftar masih kosong. */
@Composable
fun Kosong(teks: String) {
    Text(teks, fontSize = 13.sp, color = Warna.Abu, modifier = Modifier.padding(vertical = 12.dp))
}

@Composable
fun Garis() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(Warna.GarisTipis))
}

@Composable
fun Lencana(teks: String, latar: Color = Warna.Sorot, warna: Color = Warna.SorotTeks) {
    Text(
        teks,
        fontSize = 10.sp,
        fontWeight = FontWeight.SemiBold,
        color = warna,
        modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(latar).padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

@Composable
fun Jarak(dp: Int) = Spacer(Modifier.height(dp.dp))

@Composable
fun JarakLebar(dp: Int) = Spacer(Modifier.width(dp.dp))

@Composable
fun KotakGaris(modifier: Modifier = Modifier, isi: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).border(1.dp, Warna.Garis, RoundedCornerShape(16.dp)).padding(12.dp),
        content = isi,
    )
}
