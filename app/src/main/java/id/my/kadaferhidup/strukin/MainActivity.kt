package id.my.kadaferhidup.strukin

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.my.kadaferhidup.strukin.ui.AppViewModel
import id.my.kadaferhidup.strukin.ui.StrukinApp
import id.my.kadaferhidup.strukin.ui.pakaiGelap
import id.my.kadaferhidup.strukin.widget.StrukinWidget

/** FragmentActivity (turunan ComponentActivity) karena BiometricPrompt membutuhkannya. */
class MainActivity : FragmentActivity() {
    private companion object {
        val LATAR = AndroidColor.rgb(0xF6, 0xF3, 0xF2)
        val KARTU_GELAP = AndroidColor.rgb(0x1E, 0x1A, 0x1A)
    }

    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Edge-to-edge di semua versi Android, sama seperti yang dipaksakan Android 15 untuk targetSdk 35.
        // Tanpa ini, di Android 14 ke bawah jendela mengecil saat keyboard muncul DAN imePadding ikut
        // menambah jarak, sehingga tombol seperti "Mulai" dan "Simpan struk" terdorong ke balik keyboard.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(LATAR, LATAR),
            navigationBarStyle = SystemBarStyle.light(AndroidColor.WHITE, AndroidColor.WHITE),
        )
        super.onCreate(savedInstanceState)
        tanganiIntent(intent)
        setContent {
            val setel by vm.setel.collectAsStateWithLifecycle()
            val gelap = pakaiGelap(setel.tema)
            // Ikon status bar terang di tampilan gelap dan di layar kunci (berlatar maroon).
            LaunchedEffect(gelap, vm.terkunci) {
                enableEdgeToEdge(
                    statusBarStyle = if (gelap) SystemBarStyle.dark(AndroidColor.TRANSPARENT) else SystemBarStyle.light(LATAR, LATAR),
                    navigationBarStyle = if (gelap) SystemBarStyle.dark(KARTU_GELAP) else SystemBarStyle.light(AndroidColor.WHITE, AndroidColor.WHITE),
                )
                WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = !gelap && !vm.terkunci
            }
            LaunchedEffect(setel.layarAman) {
                if (setel.layarAman) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
            StrukinApp(vm, onKeluar = { finish() })
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        tanganiIntent(intent)
    }

    override fun onStart() {
        super.onStart()
        vm.saatMulai()
    }

    override fun onStop() {
        super.onStop()
        vm.saatBerhenti(isChangingConfigurations)
        StrukinWidget.perbarui(this)
    }

    private fun tanganiIntent(intent: Intent?) {
        if (intent?.action == StrukinWidget.AKSI_PINDAI) {
            vm.mintaPindai = true
        }
        if (intent?.action == Notifikasi.AKSI_ANGGARAN) {
            vm.mintaAnggaran = true
        }
    }
}
