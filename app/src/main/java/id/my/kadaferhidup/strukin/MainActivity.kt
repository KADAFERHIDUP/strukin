package id.my.kadaferhidup.strukin

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.my.kadaferhidup.strukin.ui.AppViewModel
import id.my.kadaferhidup.strukin.ui.StrukinApp
import id.my.kadaferhidup.strukin.widget.StrukinWidget

/** FragmentActivity (turunan ComponentActivity) karena BiometricPrompt membutuhkannya. */
class MainActivity : FragmentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tanganiIntent(intent)
        setContent {
            val setel by vm.setel.collectAsStateWithLifecycle()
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
    }
}
