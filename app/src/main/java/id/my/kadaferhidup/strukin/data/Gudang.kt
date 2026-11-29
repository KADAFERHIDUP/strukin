package id.my.kadaferhidup.strukin.data

import android.content.Context
import android.util.Base64
import androidx.core.util.AtomicFile
import id.my.kadaferhidup.strukin.core.Anggaran
import id.my.kadaferhidup.strukin.core.CatatanStruk
import id.my.kadaferhidup.strukin.core.Kategori
import id.my.kadaferhidup.strukin.core.KunciPin
import id.my.kadaferhidup.strukin.core.Pemasukan
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Pilihan tampilan: ikut pengaturan HP, selalu terang, atau selalu gelap. */
enum class Tema(val label: String) { SISTEM("Ikuti HP"), TERANG("Terang"), GELAP("Gelap") }

/** Barang di daftar belanja. */
data class BarangDaftar(val nama: String, val centang: Boolean = false)

/** Semua pengaturan aplikasi. PIN hanya disimpan sebagai hash. */
data class Pengaturan(
    val nama: String = "",
    val sudahMulai: Boolean = false,
    val pinSalt: String? = null,
    val pinHash: String? = null,
    val pinIterasi: Int = 0,
    val pinGagal: Int = 0,
    val terkunciSampai: Long = 0,
    val biometrik: Boolean = false,
    val layarAman: Boolean = false,
    val anggaran: List<Anggaran> = emptyList(),
    val daftarBelanja: List<BarangDaftar> = emptyList(),
    /** Kategori yang dipilih pengguna untuk nama barang tertentu (kunci PantauHarga). */
    val kategoriPilihan: Map<String, Kategori> = emptyMap(),
    val cadanganTerakhir: Long = 0,
    val tema: Tema = Tema.SISTEM,
    /** Kabari lewat notifikasi saat anggaran terpakai 80% dan saat lewat batas. */
    val notifAnggaran: Boolean = false,
) {
    val pinAktif: Boolean get() = pinHash != null && pinSalt != null

    fun hashPin(): KunciPin.HashPin? =
        if (!pinAktif) null else KunciPin.HashPin(
            Base64.decode(pinSalt, Base64.NO_WRAP), pinIterasi, Base64.decode(pinHash, Base64.NO_WRAP)
        )

    fun denganPin(h: KunciPin.HashPin?): Pengaturan =
        if (h == null) copy(pinSalt = null, pinHash = null, pinIterasi = 0, pinGagal = 0, terkunciSampai = 0, biometrik = false)
        else copy(
            pinSalt = Base64.encodeToString(h.salt(), Base64.NO_WRAP),
            pinHash = Base64.encodeToString(h.hash(), Base64.NO_WRAP),
            pinIterasi = h.iterasi(), pinGagal = 0, terkunciSampai = 0,
        )

    fun keJson(sertakanPin: Boolean = true): JSONObject {
        val o = JSONObject()
            .put("nama", nama)
            .put("sudahMulai", sudahMulai)
            .put("biometrik", biometrik)
            .put("layarAman", layarAman)
            .put("cadanganTerakhir", cadanganTerakhir)
            .put("tema", tema.name)
            .put("notifAnggaran", notifAnggaran)
        if (sertakanPin && pinAktif) {
            o.put("pinSalt", pinSalt).put("pinHash", pinHash).put("pinIterasi", pinIterasi)
                .put("pinGagal", pinGagal).put("terkunciSampai", terkunciSampai)
        }
        val ang = JSONArray()
        anggaran.forEach { a ->
            ang.put(JSONObject().put("kategori", a.kategori()?.name ?: JSONObject.NULL).put("batas", a.batas()))
        }
        o.put("anggaran", ang)
        val daftar = JSONArray()
        daftarBelanja.forEach { daftar.put(JSONObject().put("nama", it.nama).put("centang", it.centang)) }
        o.put("daftarBelanja", daftar)
        val kat = JSONObject()
        kategoriPilihan.forEach { (k, v) -> kat.put(k, v.name) }
        o.put("kategoriPilihan", kat)
        return o
    }

    companion object {
        fun dariJson(o: JSONObject): Pengaturan {
            val ang = ArrayList<Anggaran>()
            o.optJSONArray("anggaran")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val a = arr.getJSONObject(i)
                    val kat = if (a.isNull("kategori")) null else StrukJson.kategori(a.getString("kategori"))
                    runCatching { ang.add(Anggaran(kat, a.getLong("batas"))) }
                }
            }
            val daftar = ArrayList<BarangDaftar>()
            o.optJSONArray("daftarBelanja")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val d = arr.getJSONObject(i)
                    daftar.add(BarangDaftar(d.getString("nama").take(60), d.optBoolean("centang")))
                }
            }
            val kat = HashMap<String, Kategori>()
            o.optJSONObject("kategoriPilihan")?.let { k ->
                k.keys().forEach { key -> kat[key] = StrukJson.kategori(k.getString(key)) }
            }
            return Pengaturan(
                nama = o.optString("nama").take(40),
                sudahMulai = o.optBoolean("sudahMulai"),
                pinSalt = if (o.has("pinSalt")) o.getString("pinSalt") else null,
                pinHash = if (o.has("pinHash")) o.getString("pinHash") else null,
                pinIterasi = o.optInt("pinIterasi"),
                pinGagal = o.optInt("pinGagal"),
                terkunciSampai = o.optLong("terkunciSampai"),
                biometrik = o.optBoolean("biometrik"),
                layarAman = o.optBoolean("layarAman"),
                anggaran = ang,
                daftarBelanja = daftar,
                kategoriPilihan = kat,
                cadanganTerakhir = o.optLong("cadanganTerakhir"),
                tema = runCatching { Tema.valueOf(o.optString("tema")) }.getOrDefault(Tema.SISTEM),
                notifAnggaran = o.optBoolean("notifAnggaran"),
            )
        }
    }
}

/**
 * Penyimpanan di memori internal aplikasi (tidak bisa dibaca aplikasi lain).
 * Ditulis dengan AtomicFile: jika HP mati saat menyimpan, file lama tetap utuh.
 */
class Gudang(context: Context) {
    private val dir = context.applicationContext.filesDir
    private val berkasStruk = AtomicFile(File(dir, "struk.json"))
    private val berkasSetel = AtomicFile(File(dir, "pengaturan.json"))
    private val berkasMasuk = AtomicFile(File(dir, "pemasukan.json"))
    val folderFoto: File = File(dir, "foto").apply { mkdirs() }

    /** True jika file struk ternyata rusak saat dimuat; isinya sudah diamankan, tidak ditimpa. */
    @Volatile
    var adaBerkasRusak = false
        private set

    @Synchronized
    fun muatStruk(): List<CatatanStruk> {
        if (!berkasStruk.baseFile.exists()) return emptyList()
        return try {
            StrukJson.daftarDariJson(JSONArray(String(berkasStruk.readFully(), Charsets.UTF_8)))
        } catch (e: Exception) {
            // Jangan pernah menimpa data yang gagal dibaca: simpan salinannya untuk dipulihkan.
            val aman = File(dir, "struk-rusak.json")
            if (!aman.exists()) berkasStruk.baseFile.copyTo(aman)
            adaBerkasRusak = true
            emptyList()
        }
    }

    @Synchronized
    fun simpanStruk(semua: List<CatatanStruk>) = tulis(berkasStruk, StrukJson.daftarKeJson(semua).toString())

    @Synchronized
    fun muatPemasukan(): List<Pemasukan> {
        if (!berkasMasuk.baseFile.exists()) return emptyList()
        return try {
            PemasukanJson.daftarDariJson(JSONArray(String(berkasMasuk.readFully(), Charsets.UTF_8)))
        } catch (e: Exception) {
            val aman = File(dir, "pemasukan-rusak.json")
            if (!aman.exists()) berkasMasuk.baseFile.copyTo(aman)
            adaBerkasRusak = true
            emptyList()
        }
    }

    @Synchronized
    fun simpanPemasukan(semua: List<Pemasukan>) = tulis(berkasMasuk, PemasukanJson.daftarKeJson(semua).toString())

    @Synchronized
    fun muatPengaturan(): Pengaturan = runCatching {
        if (!berkasSetel.baseFile.exists()) Pengaturan()
        else Pengaturan.dariJson(JSONObject(String(berkasSetel.readFully(), Charsets.UTF_8)))
    }.getOrDefault(Pengaturan())

    @Synchronized
    fun simpanPengaturan(p: Pengaturan) = tulis(berkasSetel, p.keJson().toString())

    fun foto(id: Long): File = File(folderFoto, "$id.jpg")

    private fun tulis(berkas: AtomicFile, isi: String) {
        val out = berkas.startWrite()
        try {
            out.write(isi.toByteArray(Charsets.UTF_8))
            berkas.finishWrite(out)
        } catch (e: Exception) {
            berkas.failWrite(out)
            throw e
        }
    }
}
