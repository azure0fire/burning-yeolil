package com.azure0fire.yeolil

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class Task(val id: Long, val text: String)

/** 할 일은 폰 안 SharedPreferences 에만 저장한다. */
object Store {
    const val MAX = 100

    private fun prefs(c: Context) = c.getSharedPreferences("yeolil", Context.MODE_PRIVATE)

    @Synchronized
    fun tasks(c: Context): List<Task> {
        val arr = JSONArray(prefs(c).getString("tasks", "[]"))
        return (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            Task(o.getLong("id"), o.getString("text"))
        }
    }

    private fun save(c: Context, list: List<Task>) {
        val arr = JSONArray()
        list.forEach { arr.put(JSONObject().put("id", it.id).put("text", it.text)) }
        prefs(c).edit().putString("tasks", arr.toString()).apply()
    }

    fun isFull(c: Context) = tasks(c).size >= MAX

    /** 맨 아래에 넣는다. 비었거나 가득 차면 false. */
    @Synchronized
    fun add(c: Context, raw: String): Boolean {
        val text = raw.replace(Regex("\\s+"), " ").trim().take(200)
        val list = tasks(c)
        if (text.isEmpty() || list.size >= MAX) return false
        val p = prefs(c)
        val id = p.getLong("next", 1)
        p.edit().putLong("next", id + 1).apply()
        save(c, list + Task(id, text))
        return true
    }

    /** 태운다(끝낸다). 되돌리기용으로 자리를 기억한다. */
    @Synchronized
    fun burn(c: Context, id: Long) {
        val list = tasks(c).toMutableList()
        val index = list.indexOfFirst { it.id == id }
        if (index < 0) return
        val t = list.removeAt(index)
        save(c, list)
        val p = prefs(c)
        p.edit()
            .putString("undo", JSONObject().put("id", t.id).put("text", t.text).put("index", index).toString())
            .putInt("burnedAll", p.getInt("burnedAll", 0) + 1)
            .apply()
    }

    fun burnFirst(c: Context) {
        tasks(c).firstOrNull()?.let { burn(c, it.id) }
    }

    fun undoText(c: Context): String? =
        prefs(c).getString("undo", null)?.let { JSONObject(it).getString("text") }

    @Synchronized
    fun undo(c: Context) {
        val p = prefs(c)
        val o = p.getString("undo", null)?.let { JSONObject(it) } ?: return
        val list = tasks(c).toMutableList()
        if (list.size < MAX) {
            list.add(o.getInt("index").coerceIn(0, list.size), Task(o.getLong("id"), o.getString("text")))
            save(c, list)
        }
        p.edit().remove("undo").putInt("burnedAll", (p.getInt("burnedAll", 0) - 1).coerceAtLeast(0)).apply()
    }

    @Synchronized
    fun toTop(c: Context, id: Long) {
        val list = tasks(c).toMutableList()
        val index = list.indexOfFirst { it.id == id }
        if (index <= 0) return
        list.add(0, list.removeAt(index))
        save(c, list)
    }

    /** 지금까지 태운 개수. 날이 바뀌어도 0으로 돌아가지 않는다. */
    fun burnedAll(c: Context): Int = prefs(c).getInt("burnedAll", 0)

    fun notifyOn(c: Context) = prefs(c).getBoolean("notify", true)
    fun setNotify(c: Context, on: Boolean) = prefs(c).edit().putBoolean("notify", on).apply()
}
