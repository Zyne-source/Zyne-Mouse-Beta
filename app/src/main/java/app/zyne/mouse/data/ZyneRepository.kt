package app.zyne.mouse.data

import android.content.Context
import android.content.Intent
import android.provider.Settings
import app.zyne.mouse.input.InputSession
import app.zyne.mouse.input.Keymap
import app.zyne.mouse.input.ShizukuInput
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Batas antara layar dan data. Bagian input, perangkat, daftar game dan tata letak sudah nyata.
 * Kredit, premium dan iklan masih lokal sampai backend dibuat (replica-backend).
 */
interface ZyneRepository {
    val account: StateFlow<Account>
    val games: StateFlow<List<Game>>
    val devices: StateFlow<DeviceState>
    val service: StateFlow<ServiceStatus>
    val engine: StateFlow<EngineStatus>
    val sessionActive: StateFlow<Boolean>
    val inputSettings: StateFlow<InputSettings>
    val graphics: StateFlow<GraphicsSettings>
    val plans: List<Plan>

    fun refreshEngine()
    fun installedApps(): List<AppInfo>
    fun addGame(app: AppInfo)
    fun removeGame(game: Game)
    fun keymap(packageName: String): Keymap
    fun saveKeymap(packageName: String, keymap: Keymap)
    fun startGame(game: Game, onResult: (StartResult) -> Unit)
    fun stopSession()
    fun grantAdReward(): Int
    fun purchase(plan: Plan)
    fun updateInput(transform: (InputSettings) -> InputSettings)
    fun resetInput()
    fun updateGraphics(transform: (GraphicsSettings) -> GraphicsSettings)
    fun resetGraphics()
}

class RealZyneRepository(
    private val context: Context,
    override val devices: StateFlow<DeviceState>,
) : ZyneRepository {
    private val store = LocalStore(context)

    private val _account = MutableStateFlow(
        Account(store.shortId, store.credits, CREDIT_CAP, store.premium)
    )
    override val account = _account.asStateFlow()

    private val _games = MutableStateFlow(store.games())
    override val games = _games.asStateFlow()

    private val _engine = MutableStateFlow(EngineStatus())
    override val engine = _engine.asStateFlow()

    private val _service = MutableStateFlow(ServiceStatus(false, System.currentTimeMillis(), -1, "-"))
    override val service = _service.asStateFlow()

    override val sessionActive: StateFlow<Boolean> = InputSession.active

    private val _input = MutableStateFlow(InputSettings(overlayMode = store.overlayMode))
    override val inputSettings = _input.asStateFlow()

    private val _graphics = MutableStateFlow(GraphicsSettings())
    override val graphics = _graphics.asStateFlow()

    // Harga sementara. Tentukan harga sendiri sebelum rilis.
    override val plans = listOf(
        Plan(months = 1, priceIdr = 19_000, title = "1 bulan"),
        Plan(months = 3, priceIdr = 49_000, title = "3 bulan"),
        Plan(months = 12, priceIdr = 99_000, title = "1 tahun", badge = "Paling hemat"),
    )

    init { refreshEngine() }

    override fun refreshEngine() {
        val e = EngineStatus(
            installed = ShizukuInput.isInstalled(context),
            alive = ShizukuInput.isAlive(),
            permission = ShizukuInput.isAlive() && ShizukuInput.hasPermission(),
            overlay = Settings.canDrawOverlays(context),
            usage = hasUsageAccess(),
        )
        _engine.value = e
        val connected = e.alive && e.permission
        _service.update {
            ServiceStatus(
                connected = connected,
                startedAtMillis = if (connected && !it.connected) System.currentTimeMillis() else it.startedAtMillis,
                uid = if (connected) ShizukuInput.serverUid() else -1,
                version = if (connected) ShizukuInput.serverVersion().toString() else "-",
            )
        }
    }

    private fun hasUsageAccess(): Boolean = try {
        val ops = context.getSystemService(Context.APP_OPS_SERVICE) as android.app.AppOpsManager
        ops.checkOpNoThrow(android.app.AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), context.packageName) ==
            android.app.AppOpsManager.MODE_ALLOWED
    } catch (_: Throwable) {
        false
    }

    override fun installedApps(): List<AppInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(intent, 0)
            .map { AppInfo(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
            .filter { it.packageName != context.packageName }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    override fun addGame(app: AppInfo) {
        if (_games.value.any { it.packageName == app.packageName }) return
        _games.update { it + Game(app.packageName, app.label) }
        store.saveGames(_games.value)
    }

    override fun removeGame(game: Game) {
        _games.update { list -> list.filterNot { it.packageName == game.packageName } }
        store.saveGames(_games.value)
        store.deleteKeymap(game.packageName)
    }

    override fun keymap(packageName: String): Keymap = store.keymap(packageName) ?: Keymap.empty()

    private fun repoKeymapEmpty(game: Game) = keymap(game.packageName).points.isEmpty()

    override fun saveKeymap(packageName: String, keymap: Keymap) = store.saveKeymap(packageName, keymap)

    override fun startGame(game: Game, onResult: (StartResult) -> Unit) {
        refreshEngine()
        val acc = _account.value
        val e = _engine.value
        fun refuse(msg: String) = onResult(StartResult.Refused(msg))
        when {
            InputSession.active.value -> return refuse("Sesi sedang berjalan. Hentikan dulu dari notifikasi.")
            !e.installed -> return refuse("Shizuku belum terpasang. Lihat Setelan > Mesin input.")
            !e.alive -> return refuse("Shizuku belum berjalan. Mulai lewat Debugging nirkabel.")
            !e.permission -> return refuse("Beri izin Shizuku untuk Zyne Mouse di Setelan.")
            !e.overlay -> return refuse("Izinkan Zyne Mouse tampil di atas app lain.")
            !devices.value.anyConnected -> return refuse("Hubungkan mouse atau keyboard dulu.")
            !acc.isPremium && acc.credits < CREDIT_PER_GAME -> return refuse("Kredit kurang (butuh $CREDIT_PER_GAME). Tonton iklan atau ambil premium.")
            context.packageManager.getLaunchIntentForPackage(game.packageName) == null ->
                return refuse("Game tidak ditemukan di perangkat.")
        }
        ShizukuInput.withService(context) { svc ->
            if (svc == null) {
                refuse("Helper input gagal: ${ShizukuInput.lastError.ifBlank { "tidak diketahui" }}")
                return@withService
            }
            // Semua pemeriksaan lolos dan helper siap: 1 kredit dipakai, tidak dikembalikan.
            val ok = InputSession.begin(context, game, keymap(game.packageName), _input.value, svc) { km -> store.saveKeymap(game.packageName, km) }
            if (!ok) {
                refuse("Game gagal diluncurkan.")
                return@withService
            }
            if (!acc.isPremium) {
                _account.update { it.copy(credits = it.credits - CREDIT_PER_GAME) }
                store.credits = _account.value.credits
            }
            onResult(StartResult.Started)
        }
    }

    override fun stopSession() = InputSession.end()

    override fun grantAdReward(): Int {
        var granted = 0
        _account.update {
            val next = minOf(it.creditCap, it.credits + AD_REWARD)
            granted = next - it.credits
            it.copy(credits = next)
        }
        store.credits = _account.value.credits
        return granted
    }

    override fun purchase(plan: Plan) {
        _account.update { it.copy(isPremium = true) }
        store.premium = true
    }

    override fun updateInput(transform: (InputSettings) -> InputSettings) {
        _input.update(transform)
        store.overlayMode = _input.value.overlayMode
    }
    override fun resetInput() { _input.value = InputSettings() }
    override fun updateGraphics(transform: (GraphicsSettings) -> GraphicsSettings) = _graphics.update(transform)
    override fun resetGraphics() { _graphics.value = GraphicsSettings() }

    companion object {
        const val CREDIT_CAP = 100
        const val CREDIT_PER_GAME = 5
        const val AD_REWARD = 10
    }
}
