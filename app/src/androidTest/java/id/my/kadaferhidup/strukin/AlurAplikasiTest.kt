package id.my.kadaferhidup.strukin

import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.SemanticsNodeInteraction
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
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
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

    /**
     * Ketukan lewat sistem di titik tengah tombol, seperti jari pengguna. Suntikan sentuhan langsung dari
     * Compose sesekali tidak sampai setelah beberapa kali pindah layar di emulator, padahal ketukan
     * sungguhan bekerja; tes ini ingin menguji yang dialami pengguna.
     */
    private fun ComposeTestRule.ketuk(teks: String, substring: Boolean = false) {
        tunggu(teks, substring)
        jari(teks(teks, substring).gulirJikaBisa())
    }

    /**
     * Ketukan lewat sistem di titik tengah node, seperti jari pengguna. Semua ketukan di tes ini memakai
     * jalur ini; ketukan suntikan Compose (performClick) yang bercampur dengan ketukan sistem bisa
     * membuat satu ketukan berikutnya tidak sampai, sesuatu yang tidak dialami pengguna.
     */
    private fun ComposeTestRule.jari(node: SemanticsNodeInteraction) {
        waitForIdle()
        val perangkat = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        var titik = titikTengah(node)
        // Tombol yang tertutup keyboard: seperti pengguna, tutup keyboard dulu lalu cari lagi tombolnya.
        if (titik.second > batasBawahTerlihat()) {
            perangkat.pressBack()
            perangkat.waitForIdle()
            waitForIdle()
            node.gulirJikaBisa()
            waitForIdle()
            titik = titikTengah(node)
        }
        perangkat.click(titik.first, titik.second)
        perangkat.waitForIdle()
        waitForIdle()
    }

    /** Posisi di layar (bukan di jendela), supaya tombol di dalam dialog juga kena. */
    private fun titikTengah(node: SemanticsNodeInteraction): Pair<Int, Int> {
        val n = node.fetchSemanticsNode()
        return (n.positionOnScreen.x + n.size.width / 2f).toInt() to (n.positionOnScreen.y + n.size.height / 2f).toInt()
    }

    /** Bagian bawah layar yang tidak tertutup keyboard. */
    private fun batasBawahTerlihat(): Int {
        val r = android.graphics.Rect()
        aktivitas?.onActivity { it.window.decorView.getWindowVisibleDisplayFrame(r) }
        return if (r.bottom > 0) r.bottom else Int.MAX_VALUE
    }

    private fun ComposeTestRule.kembali() {
        jari(onAllNodesWithContentDescription("Kembali").onFirst())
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




    private fun mulai() {
        aktivitas = ActivityScenario.launch(MainActivity::class.java)
        compose.tunggu("Mulai")
        compose.isi("Nama panggilan", "Ahmad Umraithi")
        compose.ketuk("Mulai")
        compose.tunggu("Halo,")
    }

    /** Isi struk laundry secara manual dari tombol + lalu simpan. */
    private fun simpanStrukManual() {
        compose.jari(compose.onNodeWithContentDescription("Pindai struk"))
        compose.ketuk("Isi manual tanpa foto")
        compose.tunggu("Periksa hasil")
        compose.isi("Nama tempat", "Laundry Bersih")
        compose.isi("Tanggal dan jam", "21-11-2026 19:30")
        compose.isi("Total tertulis", "49.500")
        compose.ketuk("Tambah barang")
        compose.isi("Nama barang", "Cuci Setrika")
        compose.isi("Qty", "3")
        compose.isi("Harga satuan", "16.500")
        compose.jari(compose.onNodeWithText("Simpan"))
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
        compose.jari(compose.onNodeWithContentDescription("Pindai struk"))
        compose.tunggu("Isi manual tanpa foto")
        Thread.sleep(2_000)
        compose.ketuk("Isi manual tanpa foto")
        try {
            compose.tunggu("Periksa hasil", ms = 3_000)
        } catch (e: AssertionError) {
            android.util.Log.w("StrukinOcr", "PERINGATAN: ketukan pertama 'Isi manual tanpa foto' (2 detik setelah layar muncul) tidak sampai, diulang")
            compose.ketuk("Isi manual tanpa foto")
            compose.tunggu("Periksa hasil")
        }
        // Struk yang sama (tempat, total, dan waktu di struk sama) diisi lagi tanpa rincian barang.
        compose.isi("Nama tempat", "Laundry Bersih")
        compose.isi("Tanggal dan jam", "21-11-2026 19:30")
        compose.isi("Total tertulis", "49.500")
        compose.ketuk("Simpan struk")
        compose.tunggu("Struk ini sepertinya sudah tersimpan")
        compose.ketuk("Batal")
    }

    @Test
    fun simpanTanpaIsiDitolak() {
        mulai()
        compose.jari(compose.onNodeWithContentDescription("Pindai struk"))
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

        compose.jari(compose.onNodeWithContentDescription("Riwayat"))
        compose.tunggu("Riwayat struk")
        compose.teks("Laundry Bersih").assertExists()

        compose.jari(compose.onNodeWithContentDescription("Statistik"))
        compose.tunggu("Belanja per tempat")
        compose.teks("Pola belanja").performScrollTo().assertExists()

        compose.jari(compose.onNodeWithContentDescription("Lainnya"))
        compose.tunggu("Data & keamanan")

        compose.ketuk("Pantau harga")
        compose.tunggu("Cari barang")
        compose.kembali()

        compose.ketuk("Anggaran")
        compose.ketuk("Tambah anggaran")
        compose.isi("Batas sebulan", "1.500.000")
        compose.jari(compose.onNodeWithText("Simpan"))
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
            compose.jari(compose.onAllNodesWithText(c.toString()).onLast())
        }
    }

    @Test
    fun buatPinDanTolakPinLemah() {
        mulai()
        compose.jari(compose.onNodeWithContentDescription("Lainnya"))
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
