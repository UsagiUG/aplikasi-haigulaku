package com.haigulaku.app.layanan

import com.haigulaku.app.data.Menu
import org.json.JSONObject
import java.text.Normalizer

/** Pencarian menu lokal (tersedia offline). */
class LayananMenu(private val daftar: List<Menu>) {

    /** Cari menu yang nama atau keterangannya memuat semua kata di [kueri]. Nama yang cocok di depan diurutkan lebih dulu. */
    fun cariMenu(kueri: String): List<Menu> {
        val kata = normal(kueri).split(' ').filter { it.isNotBlank() }
        if (kata.isEmpty()) return daftar.sortedBy { it.nama }
        return daftar
            .filter { m -> val teks = normal(m.nama + " " + m.keterangan); kata.all { teks.contains(it) } }
            .sortedWith(compareBy({ !normal(it.nama).startsWith(kata.first()) }, { it.nama }))
    }

    fun ambilMenu(id: String): Menu? = daftar.firstOrNull { it.id == id }

    companion object {
        fun dariJson(json: String): LayananMenu {
            val arr = JSONObject(json).getJSONArray("menu")
            val daftar = (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Menu(
                    id = o.getString("id"),
                    nama = o.getString("nama"),
                    karbohidratG = o.getDouble("karbohidratG"),
                    ukuranPorsi = o.getString("ukuranPorsi"),
                    keterangan = o.optString("keterangan"),
                )
            }
            return LayananMenu(daftar)
        }

        private fun normal(s: String): String =
            Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD)
                .replace(Regex("\\p{M}"), "")
                .replace(Regex("[^a-z0-9 ]"), " ")
    }
}
