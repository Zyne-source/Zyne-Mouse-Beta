package app.zyne.mouse.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

/**
 * Batas antara layar dan data. FakeZyneRepository dipakai sekarang; saat replica-backend jalan,
 * ganti dengan implementasi Supabase tanpa mengubah satu pun layar.
 */
interface ZyneRepository {
    val account: StateFlow<Account>
    val games: StateFlow<List<Game>>
    val devices: StateFlow<DeviceState>
    val service: StateFlow<ServiceStatus>
    val inputSettings: StateFlow<InputSettings>
    val graphics: StateFlow<GraphicsSettings>
    val plans: List<Plan>

    fun addSampleGame()
    fun startGame(game: Game): StartResult
    fun grantAdReward(): Int
    fun purchase(plan: Plan)
    fun updateInput(transform: (InputSettings) -> InputSettings)
    fun resetInput()
    fun updateGraphics(transform: (GraphicsSettings) -> GraphicsSettings)
    fun resetGraphics()
}

/** Data contoh. Aturan kredit sama dengan rencana server: 1 kredit per peluncuran, tanpa pengembalian. */
class FakeZyneRepository(
    override val devices: StateFlow<DeviceState>,
    processId: Int,
    processUid: Int,
) : ZyneRepository {

    private val _account = MutableStateFlow(
        Account(
            shortId = UUID.randomUUID().toString().replace("-", "").take(8),
            credits = CREDIT_START,
            creditCap = CREDIT_CAP,
            isPremium = false,
        )
    )
    override val account: StateFlow<Account> = _account.asStateFlow()

    private val _games = MutableStateFlow(listOf(Game("contoh.game.satu", "Game Contoh")))
    override val games: StateFlow<List<Game>> = _games.asStateFlow()

    private val _service = MutableStateFlow(
        ServiceStatus(
            connected = true,
            startedAtMillis = System.currentTimeMillis(),
            pid = processId,
            uid = processUid,
            version = "0.1.0",
        )
    )
    override val service: StateFlow<ServiceStatus> = _service.asStateFlow()

    private val _input = MutableStateFlow(InputSettings())
    override val inputSettings: StateFlow<InputSettings> = _input.asStateFlow()

    private val _graphics = MutableStateFlow(GraphicsSettings())
    override val graphics: StateFlow<GraphicsSettings> = _graphics.asStateFlow()

    // Harga sementara. Tentukan harga sendiri sebelum rilis.
    override val plans = listOf(
        Plan(months = 1, priceIdr = 19_000, title = "1 bulan"),
        Plan(months = 3, priceIdr = 49_000, title = "3 bulan"),
        Plan(months = 12, priceIdr = 99_000, title = "1 tahun", badge = "Paling hemat"),
    )

    override fun addSampleGame() {
        _games.update { list ->
            val n = list.size + 1
            list + Game("contoh.game.$n", "Game Contoh $n")
        }
    }

    override fun startGame(game: Game): StartResult {
        val acc = _account.value
        if (!_service.value.connected) return StartResult.Refused("Layanan input belum berjalan.")
        if (!devices.value.anyConnected) return StartResult.Refused("Hubungkan mouse atau keyboard dulu.")
        if (!acc.isPremium && acc.credits <= 0) return StartResult.Refused("Kredit habis. Tonton iklan atau ambil premium.")
        if (!acc.isPremium) _account.update { it.copy(credits = it.credits - CREDIT_PER_GAME) }
        return StartResult.Started
    }

    override fun grantAdReward(): Int {
        var granted = 0
        _account.update {
            val next = minOf(it.creditCap, it.credits + AD_REWARD)
            granted = next - it.credits
            it.copy(credits = next)
        }
        return granted
    }

    override fun purchase(plan: Plan) {
        _account.update { it.copy(isPremium = true) }
    }

    override fun updateInput(transform: (InputSettings) -> InputSettings) = _input.update(transform)
    override fun resetInput() { _input.value = InputSettings() }
    override fun updateGraphics(transform: (GraphicsSettings) -> GraphicsSettings) = _graphics.update(transform)
    override fun resetGraphics() { _graphics.value = GraphicsSettings() }

    companion object {
        const val CREDIT_START = 100
        const val CREDIT_CAP = 100
        const val CREDIT_PER_GAME = 1
        const val AD_REWARD = 10
    }
}
