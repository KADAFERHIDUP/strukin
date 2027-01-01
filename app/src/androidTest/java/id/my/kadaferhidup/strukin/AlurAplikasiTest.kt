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
import id.my.kadaferhidup.strukin.core.Anggaran
import id.my.kadaferhidup.strukin.core.CatatanStruk
import id.my.kadaferhidup.strukin.core.ItemStruk
import id.my.kadaferhidup.strukin.core.Kategori
import id.my.kadaferhidup.strukin.core.Pemasukan
import id.my.kadaferhidup.strukin.core.Struk
import id.my.kadaferhidup.strukin.core.SumberPemasukan
import id.my.kadaferhidup.strukin.core.Toko
import id.my.kadaferhidup.strukin.data.Gudang
import id.my.kadaferhidup.strukin.data.Pengaturan
import id.my.kadaferhidup.strukin.data.Tema
import id.my.kadaferhidup.strukin.ui.AppViewModel
import id.my.kadaferhidup.strukin.ui.Layar
import id.my.kadaferhidup.strukin.ui.Format
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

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
    private val WAKTU_STRUK = LocalDate.now().atTime(0, 5)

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
        var titik = titikDiam(node)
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
            titik = titikDiam(node)
        }
        perangkat.click(titik.first, titik.second)
        perangkat.waitForIdle()
        waitForIdle()
    }

    /** Titik tengah setelah tombol berhenti bergerak (dialog bergeser naik saat keyboard muncul). */
    private fun ComposeTestRule.titikDiam(node: SemanticsNodeInteraction): Pair<Int, Int> {
        var lama = titikTengah(node)
        repeat(20) {
            Thread.sleep(150)
            waitForIdle()
            val baru = titikTengah(node)
            if (baru == lama) return baru
            lama = baru
        }
        return lama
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
     * Ketuk lalu tunggu [harapan]. Jika ketukan tidak sampai, dicatat sebagai PERINGATAN di logcat lalu
     * diketuk sekali lagi, supaya masalah seperti pesan yang menutupi tombol tetap ketahuan di log CI.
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
        tungguBeranda()
    }

    /** Pemilih bulan hanya ada di Beranda (dan halaman Pemasukan). */
    private fun tungguBeranda() {
        compose.tungguSampai("Beranda") {
            compose.onAllNodesWithContentDescription("Bulan sebelumnya").fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun bukaIsiManual() {
        compose.tunggu("Terang, lurus, TOTAL terlihat")
        compose.ketukLalu("Isi manual", "Periksa")
    }

    /** Waktu struk langsung di draf; pemilih tanggal dan jam punya tes sendiri. */
    private fun aturWaktu(w: LocalDateTime) {
        aktivitas?.onActivity {
            val v = ViewModelProvider(it)[AppViewModel::class.java]
            val d = requireNotNull(v.draf)
            v.ubahDraf(d.denganIsi(d.toko(), w, d.items(), d.potonganLain(), d.total()))
        }
        compose.waitForIdle()
    }

    /** Isi struk laundry secara manual dari tombol + lalu simpan. */
    private fun simpanStrukManual() {
        compose.jari(compose.onNodeWithContentDescription("Pindai struk"))
        bukaIsiManual()
        compose.isi("Nama tempat", "Laundry Bersih")
        aturWaktu(WAKTU_STRUK)
        compose.isi("Total struk", "49.500")
        compose.ketuk("Tambah barang")
        compose.isi("Nama barang", "Cuci Setrika")
        compose.isi("Qty", "3")
        compose.isi("Harga satuan", "16.500")
        compose.jari(compose.onNodeWithText("Simpan"))
        compose.waitForIdle()
        compose.tunggu("Cocok dengan total")
        compose.ketuk("Simpan struk")
        compose.tunggu("Detail struk")
    }

    @Test
    fun pembukaSampaiBeranda() {
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.tunggu("Mulai")
            shell("mkdir -p $FOLDER_CUPLIKAN")
            cuplik("terang-0-pembuka")
        }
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
        tungguBeranda()
        compose.jari(compose.onNodeWithContentDescription("Pindai struk"))
        bukaIsiManual()
        // Struk yang sama (tempat, total, dan waktu di struk sama) diisi lagi tanpa rincian barang.
        compose.isi("Nama tempat", "Laundry Bersih")
        aturWaktu(WAKTU_STRUK)
        compose.isi("Total struk", "49.500")
        compose.ketuk("Simpan struk")
        compose.tunggu("Struk sudah ada")
        compose.ketuk("Batal")
    }

    @Test
    fun simpanTanpaIsiDitolak() {
        mulai()
        compose.jari(compose.onNodeWithContentDescription("Pindai struk"))
        bukaIsiManual()
        compose.ketuk("Simpan struk")
        compose.tunggu("Isi total atau barang dulu")
    }

    @Test
    fun semuaTabDanMenuTerbuka() {
        mulai()
        simpanStrukManual()
        compose.ketuk("Patungan")
        compose.tunggu("Bagikan")
        compose.isi("Nama teman", "Budi")
        compose.ketuk("Tambah")
        compose.tunggu("Budi", substring = true)
        compose.kembali()
        compose.kembali()

        compose.jari(compose.onNodeWithContentDescription("Riwayat"))
        compose.tunggu("Cari")
        compose.teks("Laundry Bersih").assertExists()
        // Saringan mencakup semua jenis tempat, termasuk yang harus digeser dulu.
        compose.ketuk("Laundry & jasa")
        compose.tunggu("Laundry Bersih")
        compose.ketukLalu("Apotek", "Tidak ditemukan")
        compose.ketuk("Apotek")
        compose.tunggu("Laundry Bersih")

        compose.jari(compose.onNodeWithContentDescription("Statistik"))
        compose.tunggu("Tahun")
        compose.onNodeWithContentDescription("Grafik pemasukan dan pengeluaran").assertExists()
        compose.ketukLalu("Hari", Format.hari(LocalDate.now()))
        compose.ketukLalu("Tahun", LocalDate.now().year.toString())
        compose.teks("Laundry & jasa").performScrollTo().assertExists()

        compose.jari(compose.onNodeWithContentDescription("Lainnya"))
        compose.tunggu("Tampilan")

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
        compose.isi("Nama barang", "Sabun cuci")
        compose.ketuk("Tambah")
        compose.tunggu("Sabun cuci")
        compose.kembali()

        compose.ketukLalu("Toko & peta", "Terdekat")
        compose.teks("SPBU").assertExists()
        compose.teks("Laundry Bersih").assertExists()
        compose.kembali()

        compose.ketukLalu("Kunci & cadangan", "Buat cadangan")
        compose.teks("Ekspor CSV").performScrollTo().assertExists()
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
        compose.ketuk("Kunci & cadangan")
        compose.ketuk("PIN 6 angka")
        compose.tunggu("Buat PIN baru")
        ketikPin("123456")
        compose.tunggu("terlalu mudah", substring = true)
        repeat(2) { ketikPin("207319") }
        compose.tunggu("PIN aktif", substring = true, ms = 30_000)
        compose.tunggu("Sidik jari")
    }

    private fun vm(): AppViewModel {
        var v: AppViewModel? = null
        aktivitas?.onActivity { v = ViewModelProvider(it)[AppViewModel::class.java] }
        return requireNotNull(v)
    }

    @Test
    fun pemasukanDanSisaUang() {
        mulai()
        compose.ketukLalu("Pemasukan", "Tambah pemasukan")
        compose.ketuk("Tambah pemasukan")
        compose.isi("Jumlah (Rp)", "3.000.000")
        compose.isi("Catatan", "Gaji November")
        compose.jari(compose.onNodeWithText("Simpan"))
        compose.tunggu("Gaji November")
        compose.teks("+Rp3.000.000").assertExists()
        assertTrue("jam pemasukan ikut dicatat", vm().pemasukan.value.single().jam() != null)

        // Belanja Rp49.500 mengurangi sisa uang di Beranda.
        simpanStrukManual()
        compose.kembali()
        compose.tunggu("Sisa uang", substring = true)
        compose.teks("Rp2.950.500").assertExists()
    }

    @Test
    fun tanggalDanJamDipilihTanpaMengetik() {
        mulai()
        compose.jari(compose.onNodeWithContentDescription("Pindai struk"))
        bukaIsiManual()
        aturWaktu(WAKTU_STRUK)
        compose.ketukLalu("Jam", "Pilih")
        compose.jari(compose.onNodeWithText("Pilih"))
        compose.ketukLalu("Tanggal", "Pilih")
        compose.jari(compose.onNodeWithText("Pilih"))
        compose.waitForIdle()
        assertEquals(WAKTU_STRUK, vm().draf?.waktu())
    }

    /** Data contoh sebulan; semua layar utama dipotret, terang dan gelap, sebagai artefak CI. */
    @Test
    fun cuplikanLayarBerisiData() {
        val kini = LocalDateTime.now().withSecond(0).withNano(0)
        fun barang(n: String, harga: Long, k: Kategori) = ItemStruk(n, 1, harga, harga, 0, k, false)
        val isi = listOf(
            Triple(Toko.ALFAMART, null, barang("Susu UHT", 18_500, Kategori.SUSU_BAYI)),
            Triple(Toko.TIDAK_DIKENAL, "LAUNDRY BERSIH", barang("Cuci Setrika", 49_500, Kategori.JASA)),
            Triple(Toko.TIDAK_DIKENAL, "SPBU BATUPHAT", barang("Pertalite", 50_000, Kategori.BBM)),
            Triple(Toko.INDOMARET, null, barang("Mie goreng", 31_000, Kategori.MAKANAN_INSTAN)),
            Triple(Toko.TIDAK_DIKENAL, "KEDAI KOPI", barang("Nasi goreng", 42_000, Kategori.MAKAN_LUAR)),
            Triple(Toko.TIDAK_DIKENAL, "ATM BSI", barang("Tarik tunai", 300_000, Kategori.TARIK_TUNAI)),
            Triple(Toko.TIDAK_DIKENAL, "APOTEK SEHAT", barang("Vitamin", 27_000, Kategori.KESEHATAN)),
            Triple(Toko.TIDAK_DIKENAL, "PLN", barang("Token listrik", 102_500, Kategori.TAGIHAN)),
        )
        val struk = (0 until 24).map { i ->
            val (toko, nama, b) = isi[i % isi.size]
            CatatanStruk(i + 1L, Struk(toko, null, nama, null, kini.minusHours(i * 31L), listOf(b), 0, b.subtotal(),
                null, null, null, null, null, emptyList()))
        }
        val masuk = listOf(
            Pemasukan(1, kini.toLocalDate(), 1_500_000, SumberPemasukan.GAJI, "", LocalTime.of(0, 1)),
            Pemasukan(2, kini.toLocalDate().minusDays(9), 400_000, SumberPemasukan.USAHA, "Jualan kue", LocalTime.of(16, 20)),
            Pemasukan(3, kini.toLocalDate().minusDays(40), 1_500_000, SumberPemasukan.GAJI, "", LocalTime.of(9, 0)),
        )
        Gudang(ctx).apply {
            simpanStruk(struk)
            simpanPemasukan(masuk)
            simpanPengaturan(Pengaturan(nama = "Ahmad Umraithi", sudahMulai = true, anggaran = listOf(Anggaran(null, 1_500_000))))
        }
        shell("mkdir -p $FOLDER_CUPLIKAN")
        aktivitas = ActivityScenario.launch(MainActivity::class.java)
        for (tema in listOf(Tema.TERANG, Tema.GELAP)) {
            aktivitas?.onActivity { ViewModelProvider(it)[AppViewModel::class.java].setTema(tema) }
            val t = tema.name.lowercase()
            fun tab(nama: String, tanda: String) {
                compose.jari(compose.onNodeWithContentDescription(nama))
                compose.tunggu(tanda)
            }
            tungguBeranda()
            cuplik("$t-1-beranda")
            compose.ketukLalu("Pemasukan", "Tambah pemasukan")
            cuplik("$t-2-pemasukan")
            compose.ketuk("Tambah pemasukan")
            compose.tunggu("Catatan")
            cuplik("$t-3-dialog")
            compose.ketuk("Batal")
            compose.ketuk("Pengeluaran")
            tab("Riwayat", "Cari")
            cuplik("$t-4-riwayat")
            tab("Statistik", "Tahun")
            compose.ketuk("Bulan")
            compose.jari(compose.onNodeWithContentDescription("Sebelumnya"))
            cuplik("$t-5-statistik-bulan")
            compose.jari(compose.onNodeWithContentDescription("Berikutnya"))
            compose.ketuk("Hari")
            cuplik("$t-6-statistik-hari")
            compose.ketuk("Tahun")
            cuplik("$t-7-statistik-tahun")
            tab("Lainnya", "Tampilan")
            cuplik("$t-8-lainnya")
            compose.jari(compose.onNodeWithContentDescription("Pindai struk"))
            compose.tunggu("Terang, lurus, TOTAL terlihat")
            cuplik("$t-9-pindai")
            bukaIsiManual()
            cuplik("$t-10-periksa")
            compose.kembali()
            compose.kembali()
            compose.jari(compose.onNodeWithContentDescription("Beranda"))
            tungguBeranda()
            val lain = listOf(
                Layar.Detail(2), Layar.HalPatungan(2), Layar.HalPantau, Layar.HalAnggaran, Layar.HalDaftar, Layar.HalToko,
                Layar.Keamanan, Layar.AturPin,
            )
            lain.forEachIndexed { i, l ->
                aktivitas?.onActivity { ViewModelProvider(it)[AppViewModel::class.java].buka(l) }
                cuplik("$t-${11 + i}-layar")
                if (l == Layar.AturPin) compose.ketuk("Batal") else compose.kembali()
            }
        }
    }

    private fun shell(perintah: String) {
        val fd = InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(perintah)
        android.os.ParcelFileDescriptor.AutoCloseInputStream(fd).use { it.readBytes() }
    }

    private fun cuplik(nama: String) {
        compose.waitForIdle()
        Thread.sleep(400)
        shell("screencap -p $FOLDER_CUPLIKAN/$nama.png")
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
        tungguBeranda()
        compose.jari(compose.onNodeWithContentDescription("Statistik"))
        compose.tunggu("Tahun")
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
        compose.tunggu("Cari")
        compose.tunggu("1 struk tersimpan, 1 dilewati")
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
        compose.ketuk("Notifikasi")
        compose.waitUntil(5_000) { vm().setel.value.notifAnggaran }
        compose.ketuk("Tambah anggaran")
        compose.isi("Batas sebulan", "40.000")
        compose.jari(compose.onNodeWithText("Simpan"))
        compose.tunggu("Semua belanja")
        compose.kembali()
        compose.jari(compose.onNodeWithContentDescription("Beranda"))
        tungguBeranda()
        simpanStrukManual()
        compose.waitUntil(10_000) { nm.activeNotifications.any { it.id == 999 } }
        val n = nm.activeNotifications.first { it.id == 999 }.notification
        assertEquals("Anggaran lewat batas", n.extras.getString(android.app.Notification.EXTRA_TITLE))
        assertTrue(n.extras.getCharSequence(android.app.Notification.EXTRA_TEXT).toString().contains("Rp9.500"))
        nm.cancelAll()
    }

    private companion object {
        const val FOLDER_CUPLIKAN = "/sdcard/Pictures/strukin"
    }
}
