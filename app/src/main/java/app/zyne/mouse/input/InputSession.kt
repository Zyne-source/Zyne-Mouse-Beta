package app.zyne.mouse.input

import android.content.Context
import android.content.Intent
import app.zyne.mouse.data.Game
import app.zyne.mouse.data.InputSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Satu sesi bermain: meluncurkan game dan menyalakan lapisan kontrol. */
object InputSession {
    class Pending(val keymap: Keymap, val input: InputSettings, val service: IInputService, val gamePackage: String, val onSave: (Keymap) -> Unit)

    @Volatile var pending: Pending? = null
        private set

    private val _active = MutableStateFlow(false)
    val active: StateFlow<Boolean> = _active.asStateFlow()

    private var appContext: Context? = null

    /** false kalau game tidak bisa diluncurkan. */
    fun begin(context: Context, game: Game, keymap: Keymap, input: InputSettings, service: IInputService, onSave: (Keymap) -> Unit): Boolean {
        val app = context.applicationContext
        val launch = app.packageManager.getLaunchIntentForPackage(game.packageName) ?: return false
        appContext = app
        pending = Pending(keymap, input, service, game.packageName, onSave)
        _active.value = true
        app.startForegroundService(Intent(app, InputOverlayService::class.java))
        app.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return true
    }

    fun end() {
        val app = appContext ?: return
        app.stopService(Intent(app, InputOverlayService::class.java))
        onServiceGone()
    }

    fun onServiceGone() {
        pending = null
        _active.value = false
    }
}
