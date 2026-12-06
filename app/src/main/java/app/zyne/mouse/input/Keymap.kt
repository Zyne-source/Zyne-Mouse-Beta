package app.zyne.mouse.input

import android.view.KeyEvent
import org.json.JSONArray
import org.json.JSONObject

/** Satu titik di layar game. xPct dan yPct adalah persen lebar dan tinggi layar (0..100). */
/** Jenis kontrol: joystick (WASD), look (tombol pindah mode kamera), fire (klik kiri), scope (klik kanan), key (satu tombol). */
fun typeFor(id: String) = when (id) {
    "joystick" -> "joystick"
    "camera" -> "look"
    "fire" -> "fire"
    "scope" -> "scope"
    else -> "key"
}

data class ControlPoint(
    val id: String,
    val label: String,
    val keyCode: Int?,
    val xPct: Float,
    val yPct: Float,
    val type: String = typeFor(id),
)

data class Keymap(
    val points: List<ControlPoint>,
    val sensitivity: Float = 1.6f,
    val joystickRadiusPct: Float = 12f,
    val showMarkers: Boolean = true,
    val cursorSpeed: Float = 1.4f,
) {
    fun point(id: String): ControlPoint? = points.firstOrNull { it.id == id }

    fun toJson(): String {
        val arr = JSONArray()
        points.forEach {
            arr.put(JSONObject().put("id", it.id).put("label", it.label).put("key", it.keyCode ?: -1)
                .put("x", it.xPct.toDouble()).put("y", it.yPct.toDouble()).put("type", it.type))
        }
        return JSONObject().put("points", arr).put("sens", sensitivity.toDouble())
            .put("joy", joystickRadiusPct.toDouble()).put("markers", showMarkers).put("cs", cursorSpeed.toDouble()).toString()
    }

    companion object {
        const val JOYSTICK = "joystick"
        const val CAMERA = "camera"
        const val FIRE = "fire"
        const val SCOPE = "scope"

        fun fromJson(text: String?): Keymap? {
            if (text.isNullOrBlank()) return null
            return try {
                val o = JSONObject(text)
                val arr = o.getJSONArray("points")
                val list = (0 until arr.length()).map {
                    val p = arr.getJSONObject(it)
                    val key = p.getInt("key")
                    ControlPoint(p.getString("id"), p.getString("label"), if (key < 0) null else key,
                        p.getDouble("x").toFloat(), p.getDouble("y").toFloat(), p.optString("type", typeFor(p.getString("id"))))
                }
                Keymap(list, o.getDouble("sens").toFloat(), o.getDouble("joy").toFloat(), o.optBoolean("markers", true), o.optDouble("cs", 1.4).toFloat())
            } catch (_: Exception) {
                null
            }
        }

        /**
         * Tata letak bawaan untuk game tembak landscape. Posisi hanya perkiraan:
         * sesuaikan dengan tampilan tombol di game Anda lewat editor tata letak.
         */
        /** Tata letak awal kosong: tiap pemain mengatur tombolnya sendiri. */
        fun empty() = Keymap(points = emptyList())

        /** Contoh opsional untuk game tembak. Bukan bawaan; hanya dipakai kalau pemain memintanya. */
        fun example() = Keymap(
            points = listOf(
                ControlPoint(JOYSTICK, "Joystick (W A S D)", null, 14f, 68f),
                ControlPoint(CAMERA, "Kamera / FPS Look (Tab)", KeyEvent.KEYCODE_TAB, 68f, 42f),
                ControlPoint(FIRE, "Tembak (klik kiri)", null, 86f, 62f),
                ControlPoint(SCOPE, "Bidik (klik kanan)", null, 78f, 45f),
                ControlPoint("jump", "Lompat (Spasi)", KeyEvent.KEYCODE_SPACE, 92f, 80f),
                ControlPoint("crouch", "Jongkok (C)", KeyEvent.KEYCODE_C, 80f, 84f),
                ControlPoint("prone", "Tiarap (Z)", KeyEvent.KEYCODE_Z, 88f, 92f),
                ControlPoint("reload", "Isi peluru (R)", KeyEvent.KEYCODE_R, 72f, 72f),
                ControlPoint("pickup", "Ambil (F)", KeyEvent.KEYCODE_F, 60f, 58f),
                ControlPoint("grenade", "Granat (G)", KeyEvent.KEYCODE_G, 60f, 26f),
                ControlPoint("slot1", "Senjata 1 (angka 1)", KeyEvent.KEYCODE_1, 50f, 90f),
                ControlPoint("slot2", "Senjata 2 (angka 2)", KeyEvent.KEYCODE_2, 56f, 90f),
                ControlPoint("heal", "Obat (H)", KeyEvent.KEYCODE_H, 40f, 85f),
            ),
        )
    }
}
