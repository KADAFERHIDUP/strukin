package id.my.kadaferhidup.strukin.data

import id.my.kadaferhidup.strukin.core.CatatanStruk
import id.my.kadaferhidup.strukin.core.ItemStruk
import id.my.kadaferhidup.strukin.core.Kategori
import id.my.kadaferhidup.strukin.core.Struk
import id.my.kadaferhidup.strukin.core.Toko
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDateTime

/** Struk ↔ JSON untuk penyimpanan di HP dan file cadangan. Uang tetap Long rupiah. */
object StrukJson {

    fun keJson(c: CatatanStruk): JSONObject {
        val s = c.struk()
        val items = JSONArray()
        for (i in s.items()) {
            items.put(
                JSONObject()
                    .put("nama", i.nama())
                    .put("qty", i.qty())
                    .put("harga", i.hargaSatuan())
                    .put("subtotal", i.subtotal())
                    .put("potongan", i.potongan())
                    .put("kategori", i.kategori().name)
                    .put("perluCek", i.perluCek())
            )
        }
        val o = JSONObject()
            .put("id", c.id())
            .put("toko", s.toko().name)
            .put("potonganLain", s.potonganLain())
            .put("items", items)
        taruh(o, "cabang", s.cabang())
        taruh(o, "namaToko", s.namaToko())
        taruh(o, "alamat", s.alamat())
        taruh(o, "waktu", s.waktu()?.toString())
        taruh(o, "total", s.total())
        taruh(o, "tunai", s.tunai())
        taruh(o, "kembali", s.kembali())
        taruh(o, "metode", s.metodeBayar())
        taruh(o, "jumlahItem", s.jumlahItemTertulis())
        taruh(o, "poin", s.poinMember())
        return o
    }

    fun dariJson(o: JSONObject): CatatanStruk {
        val arr = o.getJSONArray("items")
        val items = ArrayList<ItemStruk>(arr.length())
        for (k in 0 until arr.length()) {
            val i = arr.getJSONObject(k)
            items.add(
                ItemStruk(
                    i.getString("nama").take(80),
                    i.getLong("qty"),
                    i.getLong("harga"),
                    i.getLong("subtotal"),
                    i.optLong("potongan", 0),
                    kategori(i.optString("kategori")),
                    i.optBoolean("perluCek", false),
                )
            )
        }
        val struk = Struk(
            toko(o.optString("toko")),
            teks(o, "cabang"),
            teks(o, "namaToko"),
            teks(o, "alamat"),
            teks(o, "waktu")?.let { runCatching { LocalDateTime.parse(it) }.getOrNull() },
            items,
            o.optLong("potonganLain", 0),
            angka(o, "total"),
            angka(o, "tunai"),
            angka(o, "kembali"),
            teks(o, "metode"),
            angka(o, "jumlahItem")?.toInt(),
            angka(o, "poin"),
            emptyList(),
        )
        return CatatanStruk(o.getLong("id"), struk)
    }

    fun daftarKeJson(semua: List<CatatanStruk>): JSONArray {
        val arr = JSONArray()
        semua.forEach { arr.put(keJson(it)) }
        return arr
    }

    fun daftarDariJson(arr: JSONArray): List<CatatanStruk> {
        val hasil = ArrayList<CatatanStruk>(arr.length())
        for (k in 0 until arr.length()) {
            // Satu catatan rusak tidak boleh menghapus semua catatan lain.
            runCatching { hasil.add(dariJson(arr.getJSONObject(k))) }
        }
        return hasil
    }

    private fun taruh(o: JSONObject, k: String, v: Any?) {
        if (v != null) o.put(k, v)
    }

    private fun teks(o: JSONObject, k: String): String? =
        if (o.has(k) && !o.isNull(k)) o.getString(k).take(200) else null

    private fun angka(o: JSONObject, k: String): Long? =
        if (o.has(k) && !o.isNull(k)) o.getLong(k) else null

    private fun toko(n: String): Toko = runCatching { Toko.valueOf(n) }.getOrDefault(Toko.TIDAK_DIKENAL)

    fun kategori(n: String?): Kategori =
        if (n == null) Kategori.LAINNYA else runCatching { Kategori.valueOf(n) }.getOrDefault(Kategori.LAINNYA)
}
