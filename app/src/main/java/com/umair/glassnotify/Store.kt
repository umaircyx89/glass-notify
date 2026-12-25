package com.umair.glassnotify

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class Item(val app: String, val title: String, val text: String, val time: Long)

object Store {
    private fun prefs(c: Context) = c.getSharedPreferences("store", Context.MODE_PRIVATE)
    fun all(c: Context): List<Item> {
        val a = JSONArray(prefs(c).getString("items", "[]")!!)
        return (0 until a.length()).map {
            val o = a.getJSONObject(it)
            Item(o.getString("a"), o.getString("t"), o.getString("x"), o.getLong("w"))
        }
    }
    fun add(c: Context, i: Item) {
        val old = all(c)
        if (old.take(20).any { it.app == i.app && it.title == i.title && it.text == i.text && i.time - it.time < 60000 }) return
        val a = JSONArray()
        (listOf(i) + old).take(300).forEach {
            a.put(JSONObject().put("a", it.app).put("t", it.title).put("x", it.text).put("w", it.time))
        }
        prefs(c).edit().putString("items", a.toString()).apply()
    }
}
