package id.my.kadaferhidup.strukin

import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.isDialog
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
import androidx.lifecycle.ViewModelProvider
import id.my.kadaferhidup.strukin.data.Tema
import id.my.kadaferhidup.strukin.ui.AppViewModel
import id.my.kadaferhidup.strukin.ui.Format
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.format.DateTimeFormatter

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

    /** Hari ini, supaya struk selalu masuk bulan berjalan (anggaran dan notifikasi hanya untuk bulan ini). */
    private val TANGGAL_STRUK = LocalDate.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy")) + " 00:05"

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
            // Seperti pengguna: tombol back menutup keyboard. Tidak dipakai saat dialog terbuka, karena
            // di sana back bisa ikut menutup dialognya (dialog sendiri naik di atas keyboard).
            if (onAllNodes(isDialog()).fetchSemanticsNodes().isEmpty()) perangkat.pressBack()
            Thread.sleep(500)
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

    /** Bagian bawah layar yang tidak tertutup keyboard (dihitung dari inset keyboard, karena aplikasi edge-to-edge). */
    private fun batasBawahTerlihat(): Int {
        var batas = Int.MAX_VALUE
        aktivitas?.onActivity { a ->
            val v = a.window.decorView
            val insets = androidx.core.view.ViewCompat.getRootWindowInsets(v)
            val ime = androidx.core.view.WindowInsetsCompat.Type.ime()
            if (insets != null && insets.isVisible(ime)) {
                val lokasi = IntArray(2)
                v.getLocationOnScreen(lokasi)
                batas = lokasi[1] + v.height - insets.getInsets(ime).bottom
            }
        }
        return batas
    }

    /**
     * Ketuk lalu tunggu [harapan]. Jika ketukan pertama tidak sampai (terlihat di emulator setelah tombol
     * kembali di aplikasi diketuk), dicatat sebagai PERINGATAN di logcat lalu diketuk sekali lagi.
     */
    private fun ComposeTestRule.ketukLalu(teks: String, harapan: String) {
        ketuk(teks)
        try {
            tunggu(harapan, ms = 3_000)
        } catch (e: AssertionError) {
            android.util.Log.w("StrukinOcr", "PERINGATAN: ketukan '$teks' tidak sampai, diulang")
            ketuk(teks)
            tunggu(harapan)
        }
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
        compose.ketukLalu("Isi manual tanpa foto", "Periksa hasil")
        compose.isi("Nama tempat", "Laundry Bersih")
        compose.isi("Tanggal dan jam", TANGGAL_STRUK)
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
        compose.isi("Tanggal dan jam", TANGGAL_STRUK)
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

        compose.ketukLalu("Pantau harga", "Cari barang")
        compose.kembali()

        compose.ketukLalu("Anggaran", "Tambah anggaran")
        compose.ketuk("Tambah anggaran")
        compose.isi("Batas sebulan", "1.500.000")
        compose.jari(compose.onNodeWithText("Simpan"))
        compose.tunggu("Semua belanja")
        compose.teks("Rp49.500", substring = true).assertExists()
        compose.kembali()

        compose.ketukLalu("Daftar belanja", "Daftarku")
        compose.isi("Tambah barang", "Sabun cuci")
        compose.ketuk("Tambah")
        compose.tunggu("Sabun cuci")
        compose.kembali()

        compose.ketukLalu("Toko kamu & peta", "Indomaret terdekat")
        compose.teks("Laundry Bersih").assertExists()
        compose.kembali()

        compose.ketukLalu("Kunci, cadangan & ekspor", "Buat cadangan")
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

    private fun jalankan(perintah: String): String {
        val pfd = InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(perintah)
        return android.os.ParcelFileDescriptor.AutoCloseInputStream(pfd).bufferedReader().use { it.readText() }
    }

    private fun vm(): AppViewModel {
        var v: AppViewModel? = null
        aktivitas?.onActivity { v = ViewModelProvider(it)[AppViewModel::class.java] }
        return requireNotNull(v)
    }

    @Test
    fun pemasukanDanSisaUang() {
        mulai()
        compose.tunggu("Catat pemasukan supaya", substring = true)
        compose.ketukLalu("Catat", "Catat pemasukan")
        compose.ketuk("Catat pemasukan")
        compose.isi("Jumlah (Rp)", "3.000.000")
        compose.isi("Catatan", "Gaji November")
        compose.jari(compose.onNodeWithText("Simpan"))
        compose.tunggu("Gaji November")
        compose.teks("+Rp3.000.000").assertExists()

        // Belanja Rp49.500 mengurangi sisa uang di Beranda.
        compose.kembali()
        simpanStrukManual()
        compose.kembali()
        compose.tunggu("Sisa uang", substring = true)
        compose.teks("Rp2.950.500").assertExists()
    }

    @Test
    fun temaGelapBisaDipilih() {
        mulai()
        compose.jari(compose.onNodeWithContentDescription("Lainnya"))
        compose.tunggu("Tampilan")
        compose.ketuk("Gelap")
        compose.waitUntil(5_000) { vm().setel.value.tema == Tema.GELAP }
        // Semua tab tetap tampil di tampilan gelap.
        compose.jari(compose.onNodeWithContentDescription("Beranda"))
        compose.tunggu("Halo,")
        compose.jari(compose.onNodeWithContentDescription("Statistik"))
        compose.tunggu("Belanja per tempat")
        compose.jari(compose.onNodeWithContentDescription("Lainnya"))
        compose.ketuk("Terang")
        compose.waitUntil(5_000) { vm().setel.value.tema == Tema.TERANG }
    }

    @Test
    fun pindaiBeberapaStrukSekaligus() {
        mulai()
        val aset = InstrumentationRegistry.getInstrumentation().context.assets
        val uris = listOf("alfamart-asli-12nov.png", "alfamart-asli-22nov.png").map { nama ->
            val f = java.io.File(ctx.cacheDir, "uji-$nama")
            aset.open("struk/$nama").use { masuk -> f.outputStream().use { masuk.copyTo(it) } }
            android.net.Uri.fromFile(f)
        }
        aktivitas?.onActivity { ViewModelProvider(it)[AppViewModel::class.java].prosesBanyak(uris) }
        compose.tunggu("Struk 1 dari 2", ms = 60_000)
        compose.teks("Rp16.900").assertExists()
        compose.ketuk("Simpan struk")
        compose.tunggu("Struk 2 dari 2", ms = 60_000)
        compose.teks("Rp53.300").assertExists()
        compose.ketuk("Lewati")
        compose.tunggu("Riwayat struk")
        compose.tunggu("1 struk tersimpan, 1 dilewati.")
        assertEquals(1, vm().struk.value.size)
    }

    @Test
    fun notifikasiAnggaranSaatLewatBatas() {
        val inst = InstrumentationRegistry.getInstrumentation()
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            inst.uiAutomation.grantRuntimePermission(ctx.packageName, android.Manifest.permission.POST_NOTIFICATIONS)
        }
        val nm = ctx.getSystemService(android.app.NotificationManager::class.java)
        nm.cancelAll()
        mulai()
        compose.jari(compose.onNodeWithContentDescription("Lainnya"))
        compose.ketukLalu("Anggaran", "Tambah anggaran")
        compose.ketuk("Kabari lewat notifikasi")
        compose.waitUntil(5_000) { vm().setel.value.notifAnggaran }
        compose.ketuk("Tambah anggaran")
        compose.isi("Batas sebulan", "40.000")
        compose.jari(compose.onNodeWithText("Simpan"))
        compose.tunggu("Semua belanja")
        compose.kembali()
        compose.jari(compose.onNodeWithContentDescription("Beranda"))
        compose.tunggu("Halo,")
        simpanStrukManual()
        compose.waitUntil(10_000) { nm.activeNotifications.any { it.id == 999 } }
        val n = nm.activeNotifications.first { it.id == 999 }.notification
        assertEquals("Anggaran lewat batas", n.extras.getString(android.app.Notification.EXTRA_TITLE))
        assertTrue(n.extras.getCharSequence(android.app.Notification.EXTRA_TEXT).toString().contains("Rp9.500"))
        nm.cancelAll()
    }

    /**
     * Percobaan: ketukan yang hilang terlihat setelah kolom teks diisi. Dibandingkan: kolom diisi lewat
     * jalur tes (SetText, tanpa keyboard) dan diketik sungguhan lewat keyboard. Hasil dicatat di logcat.
     */
    @Test
    fun percobaanKetukanSetelahMengisiKolom() {
        mulai()
        val hasil = StringBuilder()
        val inst = InstrumentationRegistry.getInstrumentation()
        for ((n, cara) in listOf("jalur tes", "keyboard", "jalur tes", "keyboard").withIndex()) {
            // Setelah ada pemasukan, ajakan "Catat" di Beranda berganti kartu sisa uang.
            if (n == 0) compose.ketukLalu("Catat", "Catat pemasukan")
            else compose.ketukLalu("Sisa uang ${Format.bulan(java.time.YearMonth.now())}", "Catat pemasukan")
            compose.ketuk("Catat pemasukan")
            if (cara == "jalur tes") {
                compose.isi("Jumlah (Rp)", "${n + 1}000")
            } else {
                compose.ketuk("Jumlah (Rp)")
                inst.sendStringSync("${n + 1}000")
                compose.waitForIdle()
            }
            compose.jari(compose.onNodeWithText("Simpan"))
            compose.tunggu("+Rp${n + 1}.000")
            compose.kembali()
            compose.tunggu("Halo,")
            compose.jari(compose.onNodeWithContentDescription("Pindai struk"))
            compose.tunggu("Isi manual tanpa foto")
            // Catat sentuhan yang benar-benar sampai ke jendela aplikasi.
            val sentuhan = StringBuilder()
            aktivitas?.onActivity { a ->
                val asli = a.window.callback
                a.window.callback = object : android.view.Window.Callback by asli {
                    override fun dispatchTouchEvent(e: android.view.MotionEvent): Boolean {
                        val r = asli.dispatchTouchEvent(e)
                        sentuhan.append(android.view.MotionEvent.actionToString(e.actionMasked)).append("→").append(r).append(' ')
                        return r
                    }
                }
            }
            var fokusView = "?"
            aktivitas?.onActivity { fokusView = "fokus=" + (it.window.decorView.findFocus()?.javaClass?.simpleName ?: "tidak ada") }
            val ime = jalankan("dumpsys input_method").lines()
                .filter { it.contains("mInputShown") || it.contains("mShowRequested") || it.contains("mServedView") }
                .joinToString(" | ") { it.trim() }.take(400)
            compose.ketuk("Isi manual tanpa foto")
            val sampai = try {
                compose.tunggu("Periksa hasil", ms = 3_000); true
            } catch (e: AssertionError) {
                false
            }
            aktivitas?.onActivity { a ->
                val cb = a.window.callback
                // kembalikan callback asli (delegasi pertama yang dibungkus)
                if (cb.javaClass.name.contains("percobaan")) Unit
            }
            hasil.append("$cara: ${if (sampai) "sampai" else "HILANG"} [$fokusView] [sentuhan: $sentuhan]; ")
            if (!sampai) {
                compose.ketuk("Isi manual tanpa foto")
                compose.tunggu("Periksa hasil")
            }
            compose.kembali()
            compose.tunggu("Isi manual tanpa foto")
            compose.kembali()
            compose.tunggu("Halo,")
        }
        android.util.Log.w("StrukinOcr", "PERCOBAAN ketukan setelah mengisi kolom: $hasil")
    }
}
