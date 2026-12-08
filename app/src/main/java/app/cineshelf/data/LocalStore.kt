package app.cineshelf.data

import android.content.Context
import java.io.File
import org.json.JSONArray
import org.json.JSONObject

/** Small on-device persistence: sources, My List, watch progress and cached catalogs. */
class LocalStore(context: Context) {
    private val prefs = context.getSharedPreferences("cineshelf", Context.MODE_PRIVATE)
    private val cacheDir = File(context.filesDir, "catalogs").apply { mkdirs() }

    fun loadSources(): List<CatalogSource> = runCatching {
        val a = JSONArray(prefs.getString("sources", null) ?: "[]")
        (0 until a.length()).map { i ->
            val o = a.getJSONObject(i)
            CatalogSource(o.getString("id"), o.getString("name"), o.getString("url"), o.optLong("addedAt"))
        }
    }.getOrDefault(emptyList())

    fun saveSources(list: List<CatalogSource>) {
        val a = JSONArray()
        list.forEach {
            a.put(JSONObject().put("id", it.id).put("name", it.name).put("url", it.url).put("addedAt", it.addedAt))
        }
        prefs.edit().putString("sources", a.toString()).apply()
    }

    fun loadMyList(): List<String> = runCatching {
        val a = JSONArray(prefs.getString("mylist", null) ?: "[]")
        (0 until a.length()).map { a.getString(it) }
    }.getOrDefault(emptyList())

    fun saveMyList(ids: List<String>) {
        prefs.edit().putString("mylist", JSONArray(ids).toString()).apply()
    }

    fun loadProgress(): Map<String, Progress> = runCatching {
        val o = JSONObject(prefs.getString("progress", null) ?: "{}")
        o.keys().asSequence().associateWith { k ->
            val p = o.getJSONObject(k)
            Progress(p.getLong("pos"), p.getLong("dur"), p.getLong("at"))
        }
    }.getOrDefault(emptyMap())

    fun saveProgress(map: Map<String, Progress>) {
        val o = JSONObject()
        map.forEach { (k, v) -> o.put(k, JSONObject().put("pos", v.positionMs).put("dur", v.durationMs).put("at", v.updatedAt)) }
        prefs.edit().putString("progress", o.toString()).apply()
    }

    fun readCache(id: String): String? = File(cacheDir, "$id.json").takeIf { it.exists() }?.readText()
    fun writeCache(id: String, json: String) = File(cacheDir, "$id.json").writeText(json)
    fun deleteCache(id: String) { File(cacheDir, "$id.json").delete() }
}
