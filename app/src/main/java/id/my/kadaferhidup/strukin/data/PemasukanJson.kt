package id.my.kadaferhidup.strukin.data

import id.my.kadaferhidup.strukin.core.Pemasukan
import id.my.kadaferhidup.strukin.core.SumberPemasukan
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalTime

/** Pemasukan ↔ JSON untuk penyimpanan di HP dan file cadangan. */
object PemasukanJson {
    fun keJson(p: Pemasukan): JSONObject = JSONObject()
        .put("id", p.id())
        .put("tanggal", p.tanggal().toString())
        .put("jumlah", p.jumlah())
        .put("sumber", p.sumber().name)
        .put("catatan", p.catatan())
        .apply { p.jam()?.let { put("jam", it.toString()) } }

    fun dariJson(o: JSONObject): Pemasukan = Pemasukan(
        o.getLong("id"),
        LocalDate.parse(o.getString("tanggal")),
        o.getLong("jumlah"),
        runCatching { SumberPemasukan.valueOf(o.getString("sumber")) }.getOrDefault(SumberPemasukan.LAINNYA),
        o.optString("catatan"),
        // Catatan dari versi 0.3 belum punya jam.
        o.optString("jam").takeIf { it.isNotEmpty() }?.let { runCatching { LocalTime.parse(it) }.getOrNull() },
    )

    fun daftarKeJson(semua: List<Pemasukan>): JSONArray = JSONArray().apply { semua.forEach { put(keJson(it)) } }

    /** Baris yang rusak dilewati satu per satu, bukan membuang semuanya. */
    fun daftarDariJson(arr: JSONArray): List<Pemasukan> {
        val hasil = ArrayList<Pemasukan>()
        for (i in 0 until arr.length()) {
            runCatching { hasil.add(dariJson(arr.getJSONObject(i))) }
        }
        return hasil
    }
}
