package id.my.kadaferhidup.strukin

import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.printToString
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Aplikasi dijalankan sungguhan di emulator, lalu setiap layar dan alur utama diketuk seperti
 * pengguna: pembuka, isi manual, simpan, deteksi dobel, riwayat, statistik, semua menu Lainnya,
 * anggaran, daftar belanja, patungan, toko, dan pembuatan PIN.
 */
@RunWith(AndroidJUnit4::class)
class AlurAplikasiTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext

    private var aktivitas: ActivityScenario<MainActivity>? = null

    @Before
    fun dataBersih() {
        ctx.filesDir.listFiles()?.forEach { if (it.isFile) it.delete() }
    }

    @After
    fun tutup() {
        aktivitas?.close()
    }

    /** Isi layar saat ini, supaya tes yang gagal langsung menunjukkan apa yang sebenarnya tampil. */
    private fun ComposeTestRule.isiLayar(): String = try {
        onAllNodes(isRoot()).fetchSemanticsNodes().indices.joinToString("\n") { i ->
            onAllNodes(isRoot())[i].printToString(maxDepth = Int.MAX_VALUE)
        }
    } catch (e: Throwable) {
        "(layar tidak bisa dibaca: $e)"
    }

    private fun ComposeTestRule.tungguSampai(apa: String, ms: Long = 15_000, syarat: () -> Boolean) {
        try {
            waitUntil(ms, syarat)
        } catch (e: ComposeTimeoutException) {
            throw AssertionError("Tidak muncul dalam ${ms / 1000} detik: $apa\n--- Layar ---\n${isiLayar()}", e)
        }
    }

    private fun ComposeTestRule.tunggu(teks: String, substring: Boolean = false, ms: Long = 15_000) {
        tungguSampai("teks '$teks'", ms) { onAllNodesWithText(teks, substring = substring).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun ComposeTestRule.teks(teks: String, substring: Boolean = false): SemanticsNodeInteraction =
        onAllNodesWithText(teks, substring = substring).onFirst()

    private fun SemanticsNodeInteraction.gulirJikaBisa(): SemanticsNodeInteraction {
        try {
            performScrollTo()
        } catch (e: AssertionError) {
            // tidak di dalam wadah yang bisa digulir
        }
        return this
    }

    private fun ComposeTestRule.ketuk(teks: String, substring: Boolean = false) {
        tunggu(teks, substring)
        waitForIdle()
        // Jeda sebesar reaksi manusia: ketukan yang disuntik di frame yang sama dengan pergantian layar
        // tidak mencerminkan pemakaian nyata.
        Thread.sleep(400)
        teks(teks, substring).gulirJikaBisa().performClick()
        waitForIdle()
    }

    private fun ComposeTestRule.kembali() {
        onAllNodesWithContentDescription("Kembali").onFirst().performClick()
        waitForIdle()
    }

    private fun ComposeTestRule.isi(label: String, nilai: String) {
        tungguSampai("kolom isian '$label'") {
            onAllNodes(hasSetTextAction() and hasText(label, substring = true)).fetchSemanticsNodes().isNotEmpty()
        }
        val n = onAllNodes(hasSetTextAction() and hasText(label, substring = true)).onFirst()
        n.gulirJikaBisa()
        n.performTextReplacement(nilai)
        waitForIdle()
    }

    /** Jendela yang sedang fokus dan semua jendela yang terlihat (dialog sistem bisa menelan ketukan). */
    private fun jendela(): String {
        val pfd = InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand("dumpsys window windows")
        val teks = android.os.ParcelFileDescriptor.AutoCloseInputStream(pfd).bufferedReader().use { it.readText() }
        return teks.lines().filter {
            it.contains("mCurrentFocus") || it.contains("mFocusedApp") || it.trimStart().startsWith("Window #") ||
                it.contains("isOnScreen=true") || it.contains("isVisible=true")
        }.joinToString("\n").take(5000)
    }

    private fun tumpukan(): String {
        var hasil = "?"
        aktivitas?.onActivity { a ->
            val vm = androidx.lifecycle.ViewModelProvider(a)[id.my.kadaferhidup.strukin.ui.AppViewModel::class.java]
            hasil = vm.tumpukan.toList().toString() + " draf=" + (vm.draf != null) + " dobel=" + (vm.dobel != null)
        }
        return hasil
    }

    private fun keyboardTerbuka(): Boolean {
        var terbuka = false
        aktivitas?.onActivity { a ->
            val insets = androidx.core.view.ViewCompat.getRootWindowInsets(a.window.decorView)
            terbuka = insets?.isVisible(androidx.core.view.WindowInsetsCompat.Type.ime()) == true
        }
        return terbuka
    }

    private fun mulai() {
        aktivitas = ActivityScenario.launch(MainActivity::class.java)
        compose.tunggu("Mulai")
        compose.isi("Nama panggilan", "Ahmad Umraithi")
        compose.ketuk("Mulai")
        compose.tunggu("Halo,")
    }

    /** Isi struk laundry secara manual dari tombol + lalu simpan. */
    private fun simpanStrukManual() {
        compose.onNodeWithContentDescription("Pindai struk").performClick()
        compose.ketuk("Isi manual tanpa foto")
        compose.tunggu("Periksa hasil")
        compose.isi("Nama tempat", "Laundry Bersih")
        compose.isi("Total tertulis", "49.500")
        compose.ketuk("Tambah barang")
        compose.isi("Nama barang", "Cuci Setrika")
        compose.isi("Qty", "3")
        compose.isi("Harga satuan", "16.500")
        compose.onNodeWithText("Simpan").performClick()
        compose.waitForIdle()
        compose.tunggu("Jumlah barang cocok dengan total struk")
        compose.ketuk("Simpan struk")
        compose.tunggu("Detail struk")
    }

    @Test
    fun pembukaSampaiBeranda() {
        mulai()
        compose.teks("Ahmad Umraithi").assertExists()
        compose.teks("Belum ada struk", substring = true).assertExists()
    }

    @Test
    fun isiManualSimpanLaluDobelTerdeteksi() {
        mulai()
        simpanStrukManual()
        compose.teks("Laundry Bersih").assertExists()
        compose.teks("Rp49.500").assertExists()

        // Simpan struk yang sama lagi: harus muncul peringatan dobel.
        compose.kembali()
        compose.tunggu("Halo,")
        compose.onNodeWithContentDescription("Pindai struk").performClick()
        compose.tunggu("Isi manual tanpa foto")
        val sebelum = compose.isiLayar()
        val keyboardSebelum = keyboardTerbuka()
        compose.ketuk("Isi manual tanpa foto")
        try {
            compose.tunggu("Periksa hasil", ms = 5_000)
        } catch (e: AssertionError) {
            val tumpukanSetelahSentuh = tumpukan()
            // Ketukan sungguhan lewat sistem (seperti jari pengguna), bukan suntikan langsung Compose.
            val node = compose.teks("Isi manual tanpa foto").fetchSemanticsNode()
            val b = node.boundsInWindow
            val lokasi = IntArray(2)
            aktivitas?.onActivity { it.window.decorView.getLocationOnScreen(lokasi) }
            val x = (lokasi[0] + b.center.x).toInt()
            val y = (lokasi[1] + b.center.y).toInt()
            androidx.test.uiautomator.UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).click(x, y)
            Thread.sleep(1500)
            compose.waitForIdle()
            val tumpukanSetelahJari = tumpukan()
            val diJari = "ketukan sistem di ($x,$y): $tumpukanSetelahJari"
            if (tumpukanSetelahJari.contains("Periksa")) {
                throw AssertionError("Hanya ketukan suntikan Compose yang tidak sampai; $diJari", e)
            }
            compose.teks("Isi manual tanpa foto").performSemanticsAction(SemanticsActions.OnClick)
            compose.waitForIdle()
            throw AssertionError(
                "Ketukan 'Isi manual tanpa foto' tidak membuka layar periksa. Keyboard sebelum ketuk: " +
                    "$keyboardSebelum, sesudah: ${keyboardTerbuka()}. Tumpukan setelah sentuh: $tumpukanSetelahSentuh, " +
                    "$diJari, setelah aksi OnClick langsung: ${tumpukan()}\n--- Jendela ---\n${jendela()}" +
                    "\n--- Layar sebelum ketuk ---\n$sebelum", e,
            )
        }
        compose.isi("Nama tempat", "Laundry Bersih")
        compose.isi("Total tertulis", "49.500")
        compose.ketuk("Simpan struk")
        compose.tunggu("Struk ini sepertinya sudah tersimpan")
        compose.ketuk("Batal")
    }

    @Test
    fun simpanTanpaIsiDitolak() {
        mulai()
        compose.onNodeWithContentDescription("Pindai struk").performClick()
        compose.ketuk("Isi manual tanpa foto")
        compose.ketuk("Simpan struk")
        compose.tunggu("Isi total struk atau tambahkan barang dulu.")
    }

    @Test
    fun semuaTabDanMenuTerbuka() {
        mulai()
        simpanStrukManual()
        compose.ketuk("Patungan")
        compose.tunggu("Bagikan rincian")
        compose.isi("Nama teman", "Budi")
        compose.ketuk("Tambah")
        compose.tunggu("Budi", substring = true)
        compose.kembali()
        compose.kembali()

        compose.onNodeWithContentDescription("Riwayat").performClick()
        compose.tunggu("Riwayat struk")
        compose.teks("Laundry Bersih").assertExists()

        compose.onNodeWithContentDescription("Statistik").performClick()
        compose.tunggu("Belanja per tempat")
        compose.teks("Pola belanja").performScrollTo().assertExists()

        compose.onNodeWithContentDescription("Lainnya").performClick()
        compose.tunggu("Data & keamanan")

        compose.ketuk("Pantau harga")
        compose.tunggu("Cari barang")
        compose.kembali()

        compose.ketuk("Anggaran")
        compose.ketuk("Tambah anggaran")
        compose.isi("Batas sebulan", "1.500.000")
        compose.onNodeWithText("Simpan").performClick()
        compose.tunggu("Semua belanja")
        compose.teks("Rp49.500", substring = true).assertExists()
        compose.kembali()

        compose.ketuk("Daftar belanja")
        compose.isi("Tambah barang", "Sabun cuci")
        compose.ketuk("Tambah")
        compose.tunggu("Sabun cuci")
        compose.kembali()

        compose.ketuk("Toko kamu & peta")
        compose.tunggu("Indomaret terdekat")
        compose.teks("Laundry Bersih").assertExists()
        compose.kembali()

        compose.ketuk("Kunci, cadangan & ekspor")
        compose.tunggu("Buat cadangan")
        compose.teks("Ekspor CSV untuk Excel").performScrollTo().assertExists()
    }

    /** Tombol angka papan PIN; diambil yang paling atas (terakhir digambar) bila ada teks serupa di bawahnya. */
    private fun ketikPin(pin: String) {
        pin.forEach { c ->
            compose.onAllNodesWithText(c.toString()).onLast().performClick()
            compose.waitForIdle()
        }
    }

    @Test
    fun buatPinDanTolakPinLemah() {
        mulai()
        compose.onNodeWithContentDescription("Lainnya").performClick()
        compose.ketuk("Kunci, cadangan & ekspor")
        compose.ketuk("PIN 6 angka")
        compose.tunggu("Buat PIN baru")
        ketikPin("123456")
        compose.tunggu("terlalu mudah", substring = true)
        repeat(2) { ketikPin("207319") }
        compose.tunggu("PIN aktif", substring = true, ms = 30_000)
        compose.tunggu("Buka dengan sidik jari")
    }
}
