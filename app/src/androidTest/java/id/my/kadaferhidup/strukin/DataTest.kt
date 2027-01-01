package id.my.kadaferhidup.strukin

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import id.my.kadaferhidup.strukin.core.Anggaran
import id.my.kadaferhidup.strukin.core.CatatanStruk
import id.my.kadaferhidup.strukin.core.Kategori
import id.my.kadaferhidup.strukin.core.KunciPin
import id.my.kadaferhidup.strukin.core.PembacaStruk
import id.my.kadaferhidup.strukin.core.Pemasukan
import id.my.kadaferhidup.strukin.core.SumberPemasukan
import id.my.kadaferhidup.strukin.data.BarangDaftar
import id.my.kadaferhidup.strukin.data.Gudang
import id.my.kadaferhidup.strukin.data.PemasukanJson
import id.my.kadaferhidup.strukin.data.Pengaturan
import id.my.kadaferhidup.strukin.data.StrukJson
import id.my.kadaferhidup.strukin.data.Tema
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate

/** Penyimpanan di HP: JSON bolak-balik tanpa kehilangan data, dan file rusak tidak pernah ditimpa. */
@RunWith(AndroidJUnit4::class)
class DataTest {
    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun bersihkan() {
        ctx.filesDir.listFiles()?.forEach { if (it.isFile) it.delete() }
    }

    @Test
    fun strukBolakBalikJsonTetapSama() {
        val s = PembacaStruk().baca(
            "ALFAMART BATUPHAT LHOKS / 0812\nJL. LINTAS MEDAN\nGARUDA KRBWG90G 1 11,200 11,200\nDisc. -1,800\n" +
                "Total Belanja 9,400\nTunai 10,000\nKembalian 600\nTgl. 22-11-2026 23:36:03\nA-POIN ANDA 9109"
        )
        val asal = CatatanStruk(7, s)
        val balik = StrukJson.dariJson(JSONObject(StrukJson.keJson(asal).toString()))
        assertEquals(7L, balik.id())
        val b = balik.struk()
        assertEquals(s.toko(), b.toko())
        assertEquals(s.cabang(), b.cabang())
        assertEquals(s.alamat(), b.alamat())
        assertEquals(s.waktu(), b.waktu())
        assertEquals(s.items(), b.items())
        assertEquals(s.total(), b.total())
        assertEquals(s.tunai(), b.tunai())
        assertEquals(s.kembali(), b.kembali())
        assertEquals(s.poinMember(), b.poinMember())
        assertEquals("Alfamart Batuphat Lhoks", b.namaTampil())
    }

    @Test
    fun strukUmumMenyimpanNamaTempat() {
        val s = PembacaStruk().baca("LAUNDRY BERSIH WANGI\n25/11/2026 09:15\nCuci Setrika 3,5 Kg x 7.000 24.500\nTotal : Rp 24.500")
        val b = StrukJson.dariJson(JSONObject(StrukJson.keJson(CatatanStruk(1, s)).toString())).struk()
        assertEquals("Laundry Bersih Wangi", b.namaTampil())
        assertEquals(Kategori.JASA, b.items()[0].kategori())
    }

    @Test
    fun pengaturanBolakBalikTanpaKehilanganPin() {
        val pin = KunciPin.buat("207319".toCharArray())
        val p = Pengaturan(
            nama = "Ahmad Umraithi", sudahMulai = true, biometrik = true, layarAman = true,
            anggaran = listOf(Anggaran(null, 1_500_000), Anggaran(Kategori.CAMILAN, 250_000)),
            daftarBelanja = listOf(BarangDaftar("Galon", true), BarangDaftar("Telur")),
            kategoriPilihan = mapOf("GOLDA COF" to Kategori.MINUMAN),
        ).denganPin(pin)
        val b = Pengaturan.dariJson(JSONObject(p.keJson().toString()))
        assertEquals(p, b)
        assertTrue(KunciPin.cocok("207319".toCharArray(), b.hashPin()!!))
        assertFalse(JSONObject(p.keJson(sertakanPin = false).toString()).has("pinHash"))
    }

    @Test
    fun gudangMenyimpanDanMemuatUlang() {
        val g = Gudang(ctx)
        val s = PembacaStruk().baca("INDOMARET\n10.11.26-12:00\nTELUR AYAM 1 28,000 28,000\nTOTAL 28,000")
        g.simpanStruk(listOf(CatatanStruk(1, s), CatatanStruk(2, s)))
        val muat = Gudang(ctx).muatStruk()
        assertEquals(2, muat.size)
        assertEquals(28_000L, muat[1].struk().total())
    }

    @Test
    fun fileRusakDiamankanDanTidakDitimpaDiam() {
        File(ctx.filesDir, "struk.json").writeText("{ini bukan json")
        val g = Gudang(ctx)
        assertTrue(g.muatStruk().isEmpty())
        assertTrue(g.adaBerkasRusak)
        assertEquals("{ini bukan json", File(ctx.filesDir, "struk-rusak.json").readText())
    }

    @Test
    fun pemasukanTersimpanDanTemaIkutPengaturan() {
        val g = Gudang(ctx)
        val masuk = listOf(
            Pemasukan(1, LocalDate.of(2026, 11, 1), 3_000_000, SumberPemasukan.GAJI, "Gaji November"),
            Pemasukan(2, LocalDate.of(2026, 11, 15), 250_000, SumberPemasukan.USAHA, "", java.time.LocalTime.of(16, 20)),
        )
        g.simpanPemasukan(masuk)
        assertEquals(masuk, Gudang(ctx).muatPemasukan())

        g.simpanPengaturan(Pengaturan(nama = "Ahmad Umraithi", tema = Tema.GELAP, notifAnggaran = true))
        val p = Gudang(ctx).muatPengaturan()
        assertEquals(Tema.GELAP, p.tema)
        assertTrue(p.notifAnggaran)
    }

    @Test
    fun filePemasukanRusakDiamankan() {
        File(ctx.filesDir, "pemasukan.json").writeText("{rusak")
        val g = Gudang(ctx)
        assertTrue(g.muatPemasukan().isEmpty())
        assertTrue(g.adaBerkasRusak)
        assertEquals("{rusak", File(ctx.filesDir, "pemasukan-rusak.json").readText())
    }

    /** Pemasukan dari versi 0.3 (tanpa jam) tetap terbaca setelah aplikasi diperbarui. */
    @Test
    fun pemasukanVersiLamaTanpaJamTerbaca() {
        val lama = PemasukanJson.dariJson(
            JSONObject("""{"id":7,"tanggal":"2026-11-01","jumlah":3000000,"sumber":"GAJI","catatan":"Gaji"}"""),
        )
        assertEquals(Pemasukan(7, LocalDate.of(2026, 11, 1), 3_000_000, SumberPemasukan.GAJI, "Gaji"), lama)
        assertEquals(null, lama.jam())
    }
}
