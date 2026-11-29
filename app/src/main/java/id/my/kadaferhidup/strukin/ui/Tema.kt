package id.my.kadaferhidup.strukin.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.my.kadaferhidup.strukin.core.Toko

object Warna {
    val Maroon = Color(0xFF7A1016)
    val MaroonGelap = Color(0xFF5A0B10)
    val MaroonMuda = Color(0xFFB4626B)
    val MerahMuda = Color(0xFFF9DCE0)
    val Hitam = Color(0xFF141414)
    val Latar = Color(0xFFF6F3F2)
    val Garis = Color(0xFFE4DEDD)
    val GarisTipis = Color(0xFFF0EBEA)
    val Abu = Color(0xFF5C5656)
    val AbuMuda = Color(0xFFD8D1D0)
    val Hijau = Color(0xFF1E5B2E)
    val HijauMuda = Color(0xFFEAF3EC)
}

@Composable
fun TemaStrukin(isi: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Warna.Maroon,
            onPrimary = Color.White,
            secondary = Warna.Hitam,
            onSecondary = Color.White,
            background = Warna.Latar,
            onBackground = Warna.Hitam,
            surface = Color.White,
            onSurface = Warna.Hitam,
            surfaceVariant = Warna.Latar,
            onSurfaceVariant = Warna.Abu,
            outline = Warna.Garis,
            error = Warna.Maroon,
        ),
        content = isi,
    )
}

/** Kepala layar dengan tombol kembali. */
@Composable
fun Kepala(
    judul: String,
    onKembali: (() -> Unit)?,
    warna: Color = Warna.Hitam,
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
                modifier = Modifier.size(44.dp).clip(CircleShape).background(Color.White),
            ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali") }
        }
        Text(judul, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = warna, modifier = Modifier.weight(1f))
        kanan()
    }
}

/** Kelompok isi berlatar putih. */
@Composable
fun Kelompok(modifier: Modifier = Modifier, isi: @Composable ColumnScope.() -> Unit) {
    Surface(modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = Color.White) {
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
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Warna.Hitam),
    ) { Text(teks, fontWeight = FontWeight.SemiBold) }
}

/** Kotak inisial tempat: I hitam untuk Indomaret, A maroon untuk Alfamart, huruf awal nama untuk lainnya. */
@Composable
fun LambangToko(toko: Toko, ukuran: Int = 40, nama: String? = null) {
    val (huruf, warna) = when (toko) {
        Toko.INDOMARET -> "I" to Warna.Hitam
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

@Composable
fun Garis() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(Warna.GarisTipis))
}

@Composable
fun Lencana(teks: String, latar: Color = Warna.MerahMuda, warna: Color = Warna.Maroon) {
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
