package app.zyne.mouse.data

data class Game(val packageName: String, val name: String)

enum class InputMode { Compat, Virtual }

data class InputSettings(
    val mode: InputMode = InputMode.Compat,
    val hybrid: Boolean = false,
    val priority: Int = 0,
    val showCoordinates: Boolean = false,
    val showTouches: Boolean = false,
    /** 0 = tanpa overlay, 1 = overlay tidak mengambil fokus, 2 = overlay fokus dan tangkap mouse. */
    val overlayMode: Int = 2,
)

data class GraphicsSettings(
    val textureLevel: Int = 0,
    val resolutionLevel: Int = 0,
    val sharpPixels: Boolean = true,
)

data class DeviceState(val mouse: Boolean = false, val keyboard: Boolean = false) {
    val anyConnected: Boolean get() = mouse || keyboard
}

data class Account(
    val shortId: String,
    val credits: Int,
    val creditCap: Int,
    val isPremium: Boolean,
)

data class ServiceStatus(
    val connected: Boolean,
    val startedAtMillis: Long,
    val uid: Int,
    val version: String,
)

/** Kesiapan mesin input: Shizuku terpasang, berjalan, diizinkan, plus izin tampil di atas app lain. */
data class EngineStatus(
    val installed: Boolean = false,
    val alive: Boolean = false,
    val permission: Boolean = false,
    val overlay: Boolean = false,
    val usage: Boolean = false,
) {
    val ready: Boolean get() = installed && alive && permission && overlay
}

data class AppInfo(val packageName: String, val label: String)

data class Plan(val months: Int, val priceIdr: Int, val title: String, val badge: String? = null) {
    val perMonthIdr: Int get() = priceIdr / months
}

sealed interface StartResult {
    data object Started : StartResult
    data class Refused(val reason: String) : StartResult
}
