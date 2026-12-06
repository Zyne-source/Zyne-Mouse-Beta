package app.zyne.mouse.data

import android.content.Context
import app.zyne.mouse.input.Keymap
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** Penyimpanan lokal sederhana (SharedPreferences). Kredit di sini masih lokal sampai backend dibuat. */
class LocalStore(context: Context) {
    private val p = context.getSharedPreferences("zyne", Context.MODE_PRIVATE)

    val shortId: String
        get() = p.getString("short_id", null) ?: UUID.randomUUID().toString().replace("-", "").take(8)
            .also { p.edit().putString("short_id", it).apply() }

    var credits: Int
        get() = p.getInt("credits", 100)
        set(v) = p.edit().putInt("credits", v).apply()

    var premium: Boolean
        get() = p.getBoolean("premium", false)
        set(v) = p.edit().putBoolean("premium", v).apply()

    var overlayMode: Int
        get() = p.getInt("overlay_mode", 2)
        set(v) = p.edit().putInt("overlay_mode", v).apply()

    fun games(): List<Game> {
        val arr = runCatching { JSONArray(p.getString("games", "[]")) }.getOrDefault(JSONArray())
        return (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            Game(o.getString("pkg"), o.getString("name"))
        }
    }

    fun saveGames(list: List<Game>) {
        val arr = JSONArray()
        list.forEach { arr.put(JSONObject().put("pkg", it.packageName).put("name", it.name)) }
        p.edit().putString("games", arr.toString()).apply()
    }

    fun keymap(pkg: String): Keymap? = Keymap.fromJson(p.getString("keymap_$pkg", null))

    fun saveKeymap(pkg: String, km: Keymap) = p.edit().putString("keymap_$pkg", km.toJson()).apply()

    fun deleteKeymap(pkg: String) = p.edit().remove("keymap_$pkg").apply()
}
