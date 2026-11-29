package id.my.kadaferhidup.strukin.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.exifinterface.media.ExifInterface
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.my.kadaferhidup.strukin.core.Anggaran
import id.my.kadaferhidup.strukin.core.Cadangan
import id.my.kadaferhidup.strukin.core.CatatanStruk
import id.my.kadaferhidup.strukin.core.DeteksiDobel
import id.my.kadaferhidup.strukin.core.EksporCsv
import id.my.kadaferhidup.strukin.core.ItemStruk
import id.my.kadaferhidup.strukin.core.Kategori
import id.my.kadaferhidup.strukin.core.KunciPin
import id.my.kadaferhidup.strukin.core.LaporanBulan
import id.my.kadaferhidup.strukin.core.Pemasukan
import id.my.kadaferhidup.strukin.core.Rupiah
import id.my.kadaferhidup.strukin.core.SumberPemasukan
import id.my.kadaferhidup.strukin.core.PantauHarga
import id.my.kadaferhidup.strukin.core.PembacaStruk
import id.my.kadaferhidup.strukin.core.Struk
import id.my.kadaferhidup.strukin.core.Toko
import id.my.kadaferhidup.strukin.data.BarangDaftar
import id.my.kadaferhidup.strukin.data.Gudang
import id.my.kadaferhidup.strukin.data.PemasukanJson
import id.my.kadaferhidup.strukin.data.Pengaturan
import id.my.kadaferhidup.strukin.data.Tema
import id.my.kadaferhidup.strukin.data.StrukJson
import id.my.kadaferhidup.strukin.Notifikasi
import id.my.kadaferhidup.strukin.ocr.Ocr
import id.my.kadaferhidup.strukin.widget.StrukinWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.util.concurrent.Executors

sealed interface Layar {
    data object Pembuka : Layar
    data object Beranda : Layar
    data object Riwayat : Layar
    data object Statistik : Layar
    data object Lainnya : Layar
    data object Pindai : Layar
    data object Periksa : Layar
    data class Detail(val id: Long) : Layar
    data object HalPantau : Layar
    data object HalAnggaran : Layar
    data object HalDaftar : Layar
    data class HalPatungan(val id: Long) : Layar
    data object HalToko : Layar
    data object Keamanan : Layar
    data object AturPin : Layar
    data object HalPemasukan : Layar
}

/** Paling banyak foto yang dipindai sekaligus. */
const val MAKS_ANTREAN = 10

/** Aplikasi dikunci jika ditinggalkan lebih lama dari ini. */
const val JEDA_KUNCI_MS = 30_000L

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val gudang = Gudang(app)
    /** Semua tulis ke disk lewat satu antrean supaya urutannya tidak pernah tertukar. */
    private val penulis = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    private val pembaca = PembacaStruk()

    private val _struk = MutableStateFlow<List<CatatanStruk>>(emptyList())
    val struk: StateFlow<List<CatatanStruk>> = _struk
    private val _setel = MutableStateFlow(Pengaturan())
    val setel: StateFlow<Pengaturan> = _setel
    private val _pemasukan = MutableStateFlow<List<Pemasukan>>(emptyList())
    val pemasukan: StateFlow<List<Pemasukan>> = _pemasukan

    val tumpukan = mutableStateListOf<Layar>()
    val layar: Layar? get() = tumpukan.lastOrNull()

    var draf by mutableStateOf<Struk?>(null)
        private set
    var drafId by mutableStateOf<Long?>(null)
        private set
    /** Bertambah setiap kali draf baru dibuka, supaya isian di layar periksa ikut direset. */
    var drafSesi by mutableStateOf(0)
        private set
    private var drafFoto: File? = null

    var sibuk by mutableStateOf<String?>(null)
        private set
    var pesan by mutableStateOf<String?>(null)
    var terkunci by mutableStateOf(false)
        private set
    var dobel by mutableStateOf<CatatanStruk?>(null)
    var siap by mutableStateOf(false)
        private set
    /** Diset saat aplikasi dibuka dari tombol "Pindai struk" di widget. */
    var mintaPindai by mutableStateOf(false)
    /** Diset saat aplikasi dibuka dari notifikasi anggaran. */
    var mintaAnggaran by mutableStateOf(false)

    // Antrean "pindai beberapa struk sekaligus": foto diperiksa satu per satu.
    private val antrean = ArrayDeque<File>()
    var antreanTotal by mutableStateOf(0)
        private set
    var antreanKe by mutableStateOf(0)
        private set
    private var antreanTersimpan = 0
    private var antreanDilewati = 0
    val dalamAntrean: Boolean get() = antreanTotal > 0

    private var keluarSengajaSejak = 0L
    private var waktuKeluar = 0L

    init {
        viewModelScope.launch {
            val (s, p) = withContext(Dispatchers.IO) { gudang.muatStruk() to gudang.muatPengaturan() }
            _pemasukan.value = withContext(Dispatchers.IO) { gudang.muatPemasukan() }
            _struk.value = s
            _setel.value = p
            terkunci = p.pinAktif
            if (gudang.adaBerkasRusak) {
                pesan = "Sebagian catatan lama tidak bisa dibaca dan sudah diamankan. Pulihkan dari file cadangan jika ada."
            }
            tumpukan.add(if (p.sudahMulai) Layar.Beranda else Layar.Pembuka)
            siap = true
        }
    }

    // ---------------- Navigasi ----------------

    fun buka(l: Layar) {
        tumpukan.add(l)
    }

    fun keTab(l: Layar) {
        tumpukan.clear()
        tumpukan.add(l)
    }

    /** True jika ada layar yang ditutup; false jika sudah di layar paling bawah. */
    fun kembali(): Boolean {
        // Kembali dari layar periksa saat memindai banyak struk: hentikan antreannya, jangan tinggalkan setengah jalan.
        if (layar is Layar.Periksa && dalamAntrean) {
            hentikanAntrean()
            return true
        }
        if (tumpukan.size <= 1) return false
        tumpukan.removeAt(tumpukan.lastIndex)
        return true
    }

    // ---------------- Kunci aplikasi ----------------

    /**
     * Dipanggil sebelum membuka kamera, galeri, peta, atau pemilih file supaya tidak langsung dikunci.
     * Berlaku 2 menit saja, supaya kalau aplikasi lain tidak jadi terbuka, kunci tetap bekerja.
     */
    fun keluarSebentar() {
        keluarSengajaSejak = System.currentTimeMillis()
    }

    /** @param berubahKonfigurasi true saat layar diputar: itu bukan meninggalkan aplikasi. */
    fun saatBerhenti(berubahKonfigurasi: Boolean) {
        if (berubahKonfigurasi) return
        val sengaja = keluarSengajaSejak > 0 && System.currentTimeMillis() - keluarSengajaSejak < 120_000
        waktuKeluar = if (sengaja) 0L else System.currentTimeMillis()
    }

    fun saatMulai() {
        keluarSengajaSejak = 0
        // Jeda 30 detik: membalas chat sebentar lalu kembali tidak perlu memasukkan PIN lagi.
        if (_setel.value.pinAktif && waktuKeluar > 0 && System.currentTimeMillis() - waktuKeluar > JEDA_KUNCI_MS) {
            terkunci = true
        }
        waktuKeluar = 0
    }

    /** Mengembalikan pesan untuk pengguna, atau null jika PIN benar. */
    fun cobaPin(pin: CharArray, hasil: (String?) -> Unit) {
        val p = _setel.value
        val hash = p.hashPin() ?: run { terkunci = false; hasil(null); return }
        viewModelScope.launch {
            val penjaga = KunciPin.Penjaga(Clock.systemUTC(), p.pinGagal, Instant.ofEpochMilli(p.terkunciSampai))
            val benar = withContext(Dispatchers.Default) { penjaga.coba(pin, hash) }
            KunciPin.hapus(pin)
            simpanSetel(p.copy(pinGagal = penjaga.gagal(), terkunciSampai = penjaga.terkunciSampai().toEpochMilli()))
            if (benar) {
                terkunci = false
                hasil(null)
            } else if (penjaga.terkunci()) {
                hasil("Terlalu banyak salah. Coba lagi dalam ${penjaga.sisaJeda().seconds} detik.")
            } else {
                val sisa = KunciPin.GAGAL_SEBELUM_JEDA - penjaga.gagal()
                hasil(if (sisa > 0) "PIN salah. $sisa kali lagi sebelum dikunci sementara." else "PIN salah.")
            }
        }
    }

    fun bukaDenganBiometrik() {
        terkunci = false
        simpanSetel(_setel.value.copy(pinGagal = 0, terkunciSampai = 0))
    }

    fun aturPin(pin: CharArray, selesai: (String?) -> Unit) {
        val alasan = KunciPin.alasanDitolak(pin)
        if (alasan != null) {
            selesai(alasan)
            return
        }
        viewModelScope.launch {
            val h = withContext(Dispatchers.Default) { KunciPin.buat(pin) }
            KunciPin.hapus(pin)
            simpanSetel(_setel.value.denganPin(h))
            selesai(null)
        }
    }

    fun matikanPin() = simpanSetel(_setel.value.denganPin(null))

    fun setBiometrik(aktif: Boolean) = simpanSetel(_setel.value.copy(biometrik = aktif))
    fun setLayarAman(aktif: Boolean) = simpanSetel(_setel.value.copy(layarAman = aktif))
    fun setTema(t: Tema) = simpanSetel(_setel.value.copy(tema = t))
    fun setNotifAnggaran(aktif: Boolean) = simpanSetel(_setel.value.copy(notifAnggaran = aktif))

    fun selesaiPembuka(nama: String) {
        simpanSetel(_setel.value.copy(nama = nama.trim().take(40), sudahMulai = true))
        keTab(Layar.Beranda)
    }

    // ---------------- Pindai & periksa ----------------

    fun prosesFoto(uri: Uri) {
        sibuk = "Membaca struk…"
        viewModelScope.launch {
            try {
                val app = getApplication<Application>()
                val salinan = withContext(Dispatchers.IO) { salinKeDraf(uri) }
                val teks = Ocr.bacaTeks(app, Uri.fromFile(salinan))
                val hasil = terapkanKategoriPilihan(pembaca.baca(teks))
                drafFoto = salinan
                draf = hasil
                drafId = null
                drafSesi++
                buka(Layar.Periksa)
            } catch (e: Exception) {
                pesan = "Foto tidak bisa dibaca. Coba foto ulang dengan cahaya lebih terang."
            } finally {
                sibuk = null
            }
        }
    }

    /** Beberapa foto dari galeri: disalin dulu ke memori aplikasi, lalu diperiksa satu per satu. */
    fun prosesBanyak(uris: List<Uri>) {
        if (uris.isEmpty()) return
        if (uris.size == 1) {
            prosesFoto(uris[0])
            return
        }
        sibuk = "Menyiapkan ${minOf(uris.size, MAKS_ANTREAN)} foto…"
        viewModelScope.launch {
            val dir = File(getApplication<Application>().cacheDir, "antrean")
            val berkas = withContext(Dispatchers.IO) {
                dir.listFiles()?.forEach { it.delete() }
                dir.mkdirs()
                uris.take(MAKS_ANTREAN).mapIndexedNotNull { i, u -> runCatching { salin(u, File(dir, "$i.jpg")) }.getOrNull() }
            }
            antrean.clear()
            antrean.addAll(berkas)
            antreanTotal = berkas.size
            antreanKe = 0
            antreanTersimpan = 0
            antreanDilewati = uris.size - berkas.size
            sibuk = null
            if (uris.size > MAKS_ANTREAN) pesan = "Paling banyak $MAKS_ANTREAN foto sekaligus; sisanya tidak diambil."
            lanjutAntrean()
        }
    }

    private fun lanjutAntrean() {
        val f = antrean.removeFirstOrNull()
        if (f == null) {
            selesaiAntrean()
            return
        }
        antreanKe++
        sibuk = "Membaca struk $antreanKe dari $antreanTotal…"
        viewModelScope.launch {
            val hasil = runCatching {
                terapkanKategoriPilihan(pembaca.baca(Ocr.bacaTeks(getApplication<Application>(), Uri.fromFile(f))))
            }
            sibuk = null
            hasil.onSuccess { s ->
                drafFoto = f
                draf = s
                drafId = null
                drafSesi++
                if (layar !is Layar.Periksa) buka(Layar.Periksa)
            }.onFailure {
                f.delete()
                antreanDilewati++
                pesan = "Foto ke-$antreanKe tidak terbaca, dilewati."
                lanjutAntrean()
            }
        }
    }

    /** Struk di antrean yang tidak jadi disimpan. */
    fun lewatiAntrean() {
        drafFoto?.delete()
        drafFoto = null
        draf = null
        dobel = null
        antreanDilewati++
        lanjutAntrean()
    }

    /** Menghentikan antrean di tengah jalan; struk yang sudah disimpan tetap tersimpan. */
    fun hentikanAntrean() {
        drafFoto?.delete()
        drafFoto = null
        draf = null
        antreanDilewati += 1 + antrean.size
        antrean.forEach { it.delete() }
        antrean.clear()
        selesaiAntrean()
    }

    private fun selesaiAntrean() {
        val tersimpan = antreanTersimpan
        val dilewati = antreanDilewati
        antreanTotal = 0
        antreanKe = 0
        while (layar is Layar.Periksa || layar is Layar.Pindai) {
            if (!kembali()) break
        }
        if (tersimpan > 0) keTab(Layar.Riwayat)
        pesan = when {
            tersimpan == 0 -> "Tidak ada struk yang disimpan."
            dilewati == 0 -> "$tersimpan struk tersimpan."
            else -> "$tersimpan struk tersimpan, $dilewati dilewati."
        }
    }

    fun manual() {
        draf = Struk(Toko.TIDAK_DIKENAL, null, null, null, LocalDateTime.now().withSecond(0).withNano(0),
            emptyList(), 0, null, null, null, null, null, null, emptyList())
        drafId = null
        drafFoto = null
        drafSesi++
        buka(Layar.Periksa)
    }

    fun ubah(id: Long) {
        val c = _struk.value.firstOrNull { it.id() == id } ?: return
        draf = c.struk()
        drafId = id
        drafFoto = null
        drafSesi++
        buka(Layar.Periksa)
    }

    fun ubahDraf(s: Struk) {
        draf = s
    }

    /** Mengganti, menambah (index = -1), atau menghapus (item = null) satu barang di draf. */
    fun ubahItem(index: Int, item: ItemStruk?) {
        val d = draf ?: return
        val items = d.items().toMutableList()
        when {
            item == null && index in items.indices -> items.removeAt(index)
            item != null && index in items.indices -> {
                if (items[index].kategori() != item.kategori()) ingatKategori(item.nama(), item.kategori())
                items[index] = item
            }
            item != null -> items.add(item)
        }
        draf = d.denganIsi(d.toko(), d.waktu(), items, d.potonganLain(), d.total())
    }

    fun ubahNamaToko(nama: String) {
        val d = draf ?: return
        draf = d.denganNamaToko(nama)
    }

    fun simpanDraf(paksa: Boolean = false) {
        val d = (draf ?: return).denganBarangPengganti()
        if (d.items().isEmpty() && (d.total() ?: 0L) <= 0L) {
            pesan = "Isi total struk atau tambahkan barang dulu."
            return
        }
        if (d.waktu() == null) {
            pesan = "Isi tanggal struk dulu, supaya masuk ke bulan yang benar."
            return
        }
        val semua = _struk.value
        val idLama = drafId
        if (idLama == null && !paksa) {
            val sama = DeteksiDobel.cari(d, semua)
            if (sama.isPresent) {
                dobel = sama.get()
                return
            }
        }
        dobel = null
        val id = idLama ?: ((semua.maxOfOrNull { it.id() } ?: 0L) + 1)
        val catatan = CatatanStruk(id, d.denganIsi(d.toko(), d.waktu(), d.items(), d.potonganLain(), d.total()))
        val baru = semua.filter { it.id() != id } + catatan
        val foto = drafFoto
        viewModelScope.launch {
            withContext(penulis) {
                gudang.simpanStruk(baru)
                if (foto != null) simpanFotoKecil(foto, gudang.foto(id))
            }
            _struk.value = baru
            centangYangDibeli(d)
            StrukinWidget.perbarui(getApplication<Application>())
            kabariAnggaran(semua, baru, d)
            draf = null
            drafId = null
            drafFoto = null
            if (dalamAntrean) {
                antreanTersimpan++
                lanjutAntrean()
                return@launch
            }
            pesan = cekAnggaran(baru, d)
            while (layar is Layar.Periksa || layar is Layar.Pindai || layar is Layar.Detail) {
                if (!kembali()) break
            }
            buka(Layar.Detail(id))
        }
    }

    /** Barang di daftar belanja yang ada di struk baru otomatis dicentang. */
    private fun centangYangDibeli(s: Struk) {
        val p = _setel.value
        if (p.daftarBelanja.isEmpty()) return
        val dibeli = s.items().map { PantauHarga.kunci(it.nama()) }
        var berubah = false
        val baru = p.daftarBelanja.map { b ->
            val k = PantauHarga.kunci(b.nama)
            if (!b.centang && k.isNotEmpty() && dibeli.any { it == k || (k.length >= 3 && it.contains(k)) || (it.length >= 4 && k.contains(it)) }) {
                berubah = true
                b.copy(centang = true)
            } else {
                b
            }
        }
        if (berubah) simpanSetel(p.copy(daftarBelanja = baru))
    }

    fun hapus(id: Long) {
        val baru = _struk.value.filter { it.id() != id }
        viewModelScope.launch {
            withContext(penulis) {
                gudang.simpanStruk(baru)
                gudang.foto(id).delete()
            }
            _struk.value = baru
            StrukinWidget.perbarui(getApplication<Application>())
            kembali()
            pesan = "Struk dihapus."
        }
    }

    fun fotoStruk(id: Long): File? = gudang.foto(id).takeIf { it.exists() }

    /** Notifikasi hanya untuk bulan berjalan dan hanya saat ambang 80% atau batas baru terlewati. */
    private fun kabariAnggaran(sebelum: List<CatatanStruk>, sesudah: List<CatatanStruk>, s: Struk) {
        val p = _setel.value
        val w = s.waktu() ?: return
        if (!p.notifAnggaran || p.anggaran.isEmpty() || YearMonth.from(w) != YearMonth.now()) return
        Notifikasi.kirimAnggaran(getApplication<Application>(), Anggaran.ambangBaru(p.anggaran, sebelum, sesudah, YearMonth.now()))
    }

    private fun cekAnggaran(semua: List<CatatanStruk>, s: Struk): String {
        val bulan = YearMonth.from(s.waktu() ?: LocalDateTime.now())
        val lewat = Anggaran.semuaStatus(_setel.value.anggaran, semua, bulan)
            .filter { it.level() != Anggaran.Level.AMAN }
        if (lewat.isEmpty()) return "Struk tersimpan."
        val a = lewat.first()
        return if (a.level() == Anggaran.Level.LEWAT) "Tersimpan. Anggaran ${a.label()} sudah lewat batas."
        else "Tersimpan. Anggaran ${a.label()} terpakai ${a.persen()}%."
    }

    private fun terapkanKategoriPilihan(s: Struk): Struk {
        val pilihan = _setel.value.kategoriPilihan
        if (pilihan.isEmpty()) return s
        val items = s.items().map { i ->
            val k = pilihan[PantauHarga.kunci(i.nama())]
            if (k == null) i else ItemStruk(i.nama(), i.qty(), i.hargaSatuan(), i.subtotal(), i.potongan(), k, i.perluCek())
        }
        return s.denganIsi(s.toko(), s.waktu(), items, s.potonganLain(), s.total())
    }

    private fun ingatKategori(nama: String, k: Kategori) {
        val p = _setel.value
        simpanSetel(p.copy(kategoriPilihan = p.kategoriPilihan + (PantauHarga.kunci(nama) to k)))
    }

    private fun salinKeDraf(uri: Uri): File {
        val dir = File(getApplication<Application>().cacheDir, "kamera").apply { mkdirs() }
        return salin(uri, File(dir, "draf.jpg"))
    }

    /** Menyalin foto ke memori aplikasi, paling besar 30 MB. */
    private fun salin(uri: Uri, tujuan: File): File {
        val app = getApplication<Application>()
        if (uri.scheme == "file" && uri.path == tujuan.path) return tujuan
        app.contentResolver.openInputStream(uri).use { masuk ->
            requireNotNull(masuk) { "foto tidak bisa dibuka" }
            tujuan.outputStream().use { keluar ->
                val buf = ByteArray(64 * 1024)
                var total = 0L
                while (true) {
                    val n = masuk.read(buf)
                    if (n < 0) break
                    total += n
                    require(total <= 30L * 1024 * 1024) { "foto terlalu besar" }
                    keluar.write(buf, 0, n)
                }
            }
        }
        return tujuan
    }

    /** Foto struk disimpan kecil (sisi terpanjang ±1600 px) dan sudah diputar sesuai EXIF. */
    private fun simpanFotoKecil(asal: File, tujuan: File) {
        runCatching {
            val batas = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(asal.path, batas)
            var skala = 1
            while (maxOf(batas.outWidth, batas.outHeight) / skala > 1600) skala *= 2
            val bmp = BitmapFactory.decodeFile(asal.path, BitmapFactory.Options().apply { inSampleSize = skala })
                ?: return
            val putar = when (ExifInterface(asal.path).getAttributeInt(
                ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL
            )) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
            val akhir = if (putar == 0f) bmp
            else Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, Matrix().apply { postRotate(putar) }, true)
            tujuan.outputStream().use { akhir.compress(Bitmap.CompressFormat.JPEG, 80, it) }
        }
        asal.delete()
    }

    // ---------------- Anggaran & daftar belanja ----------------

    fun tambahAnggaran(kategori: Kategori?, batas: Long): String? {
        val a = runCatching { Anggaran(kategori, batas) }.getOrElse { return it.message }
        val p = _setel.value
        simpanSetel(p.copy(anggaran = p.anggaran.filter { it.kategori() != kategori } + a))
        return null
    }

    fun hapusAnggaran(a: Anggaran) {
        val p = _setel.value
        simpanSetel(p.copy(anggaran = p.anggaran - a))
    }

    fun tambahDaftar(nama: String) {
        val n = nama.trim().take(60)
        if (n.isEmpty()) return
        val p = _setel.value
        if (p.daftarBelanja.any { it.nama.equals(n, ignoreCase = true) && !it.centang }) return
        simpanSetel(p.copy(daftarBelanja = p.daftarBelanja + BarangDaftar(n)))
    }

    fun centangDaftar(i: Int) {
        val p = _setel.value
        val d = p.daftarBelanja.toMutableList()
        if (i !in d.indices) return
        d[i] = d[i].copy(centang = !d[i].centang)
        simpanSetel(p.copy(daftarBelanja = d))
    }

    fun hapusDaftar(i: Int) {
        val p = _setel.value
        val d = p.daftarBelanja.toMutableList()
        if (i !in d.indices) return
        d.removeAt(i)
        simpanSetel(p.copy(daftarBelanja = d))
    }

    fun bersihkanTercentang() {
        val p = _setel.value
        simpanSetel(p.copy(daftarBelanja = p.daftarBelanja.filter { !it.centang }))
    }

    // ---------------- Pemasukan ----------------

    /** @return pesan galat untuk pengguna, atau null jika tersimpan. */
    fun tambahPemasukan(tanggal: LocalDate, jumlah: Long, sumber: SumberPemasukan, catatan: String): String? {
        val semua = _pemasukan.value
        val p = runCatching {
            Pemasukan((semua.maxOfOrNull { it.id() } ?: 0L) + 1, tanggal, jumlah, sumber, catatan)
        }.getOrElse { return it.message }
        val baru = semua + p
        _pemasukan.value = baru
        viewModelScope.launch(penulis) { gudang.simpanPemasukan(baru) }
        pesan = "Pemasukan ${Rupiah.format(jumlah)} tercatat."
        return null
    }

    fun hapusPemasukan(id: Long) {
        val baru = _pemasukan.value.filter { it.id() != id }
        _pemasukan.value = baru
        viewModelScope.launch(penulis) { gudang.simpanPemasukan(baru) }
        pesan = "Pemasukan dihapus."
    }

    // ---------------- Laporan PDF ----------------

    fun buatLaporan(uri: Uri, bulan: YearMonth) {
        sibuk = "Menyusun laporan…"
        viewModelScope.launch {
            try {
                val l = withContext(Dispatchers.Default) {
                    LaporanBulan.susun(_struk.value, _pemasukan.value, _setel.value.anggaran, bulan)
                }
                withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openOutputStream(uri, "wt").use {
                        LaporanPdf.tulis(l, _setel.value.nama, requireNotNull(it))
                    }
                }
                pesan = "Laporan ${Format.bulan(bulan)} tersimpan."
            } catch (e: Exception) {
                pesan = "Laporan gagal disimpan."
            } finally {
                sibuk = null
            }
        }
    }

    // ---------------- Cadangan, pulihkan, ekspor ----------------

    fun buatCadangan(uri: Uri, sandi: CharArray) {
        sibuk = "Mengunci cadangan…"
        viewModelScope.launch {
            try {
                val isi = JSONObject()
                    .put("aplikasi", "Strukin")
                    .put("versi", 1)
                    .put("dibuat", LocalDateTime.now().toString())
                    .put("struk", StrukJson.daftarKeJson(_struk.value))
                    .put("pemasukan", PemasukanJson.daftarKeJson(_pemasukan.value))
                    .put("pengaturan", _setel.value.keJson(sertakanPin = false))
                val berkas = withContext(Dispatchers.Default) {
                    Cadangan.kunci(isi.toString().toByteArray(Charsets.UTF_8), sandi)
                }
                withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openOutputStream(uri, "wt").use {
                        requireNotNull(it).write(berkas)
                    }
                }
                simpanSetel(_setel.value.copy(cadanganTerakhir = System.currentTimeMillis()))
                pesan = "Cadangan tersimpan. Ingat sandinya: tanpa sandi, file ini tidak bisa dibuka."
            } catch (e: IllegalArgumentException) {
                pesan = e.message
            } catch (e: Exception) {
                pesan = "Cadangan gagal disimpan."
            } finally {
                KunciPin.hapus(sandi)
                sibuk = null
            }
        }
    }

    fun pulihkan(uri: Uri, sandi: CharArray) {
        sibuk = "Membuka cadangan…"
        viewModelScope.launch {
            try {
                val berkas = withContext(Dispatchers.IO) { bacaTerbatas(uri, Cadangan.UKURAN_MAKS) }
                val isi = withContext(Dispatchers.Default) { Cadangan.buka(berkas, sandi) }
                val o = JSONObject(String(isi, Charsets.UTF_8))
                val dariCadangan = StrukJson.daftarDariJson(o.getJSONArray("struk"))
                val cadSetel = Pengaturan.dariJson(o.optJSONObject("pengaturan") ?: JSONObject())
                var semua = _struk.value
                var berikut = (semua.maxOfOrNull { it.id() } ?: 0L) + 1
                var ditambah = 0
                for (c in dariCadangan) {
                    if (DeteksiDobel.cari(c.struk(), semua).isPresent) continue
                    semua = semua + CatatanStruk(berikut++, c.struk())
                    ditambah++
                }
                val p = _setel.value
                val daftarGabung = (p.daftarBelanja + cadSetel.daftarBelanja).distinctBy { it.nama.lowercase() }
                simpanSetel(
                    p.copy(
                        anggaran = p.anggaran.ifEmpty { cadSetel.anggaran },
                        daftarBelanja = daftarGabung,
                        kategoriPilihan = cadSetel.kategoriPilihan + p.kategoriPilihan,
                    )
                )
                var masuk = _pemasukan.value
                var masukDitambah = 0
                o.optJSONArray("pemasukan")?.let { arr ->
                    var idBerikut = (masuk.maxOfOrNull { it.id() } ?: 0L) + 1
                    for (m in PemasukanJson.daftarDariJson(arr)) {
                        if (masuk.any { it.samaIsi(m) }) continue
                        masuk = masuk + Pemasukan(idBerikut++, m.tanggal(), m.jumlah(), m.sumber(), m.catatan())
                        masukDitambah++
                    }
                }
                withContext(penulis) {
                    gudang.simpanStruk(semua)
                    gudang.simpanPemasukan(masuk)
                }
                _struk.value = semua
                _pemasukan.value = masuk
                StrukinWidget.perbarui(getApplication<Application>())
                pesan = when {
                    ditambah == 0 && masukDitambah == 0 -> "Semua isi cadangan sudah ada di HP ini."
                    masukDitambah == 0 -> "$ditambah struk dipulihkan."
                    else -> "$ditambah struk dan $masukDitambah pemasukan dipulihkan."
                }
            } catch (e: Cadangan.GagalDibuka) {
                pesan = e.message
            } catch (e: Exception) {
                pesan = "File cadangan tidak bisa dibaca."
            } finally {
                KunciPin.hapus(sandi)
                sibuk = null
            }
        }
    }

    fun eksporCsv(uri: Uri) {
        viewModelScope.launch {
            try {
                val csv = EksporCsv.buat(_struk.value)
                withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openOutputStream(uri, "wt").use {
                        val out = requireNotNull(it)
                        out.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())) // BOM supaya Excel membaca UTF-8
                        out.write(csv.toByteArray(Charsets.UTF_8))
                    }
                }
                pesan = "CSV tersimpan."
            } catch (e: Exception) {
                pesan = "CSV gagal disimpan."
            }
        }
    }

    private fun bacaTerbatas(uri: Uri, maks: Int): ByteArray {
        getApplication<Application>().contentResolver.openInputStream(uri).use { masuk ->
            requireNotNull(masuk)
            val out = ByteArrayOutputStream()
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = masuk.read(buf)
                if (n < 0) break
                if (out.size() + n > maks) throw Cadangan.GagalDibuka("File terlalu besar untuk cadangan Strukin.")
                out.write(buf, 0, n)
            }
            return out.toByteArray()
        }
    }

    override fun onCleared() {
        penulis.close()
    }

    private fun simpanSetel(p: Pengaturan) {
        _setel.value = p
        viewModelScope.launch(penulis) { gudang.simpanPengaturan(p) }
    }
}
