package app.zyne.mouse.input

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import rikka.shizuku.Shizuku

/** Jembatan ke Shizuku: status, izin, dan mengikat helper input yang berjalan sebagai shell. */
object ShizukuInput {
    const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
    const val PERMISSION_REQUEST_CODE = 4101

    private val main = Handler(Looper.getMainLooper())
    private var service: IInputService? = null
    private var binding = false
    @Volatile var lastError: String = ""
        private set
    private val waiting = ArrayList<(IInputService?) -> Unit>()

    fun isInstalled(context: Context): Boolean = try {
        context.packageManager.getPackageInfo(SHIZUKU_PACKAGE, 0)
        true
    } catch (_: Throwable) {
        false
    }

    fun isAlive(): Boolean = try {
        Shizuku.pingBinder()
    } catch (_: Throwable) {
        false
    }

    fun hasPermission(): Boolean = try {
        Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    } catch (_: Throwable) {
        false
    }

    fun requestPermission() {
        try {
            Shizuku.requestPermission(PERMISSION_REQUEST_CODE)
        } catch (_: Throwable) {
        }
    }

    fun serverUid(): Int = try { Shizuku.getUid() } catch (_: Throwable) { -1 }
    fun serverVersion(): Int = try { Shizuku.getVersion() } catch (_: Throwable) { -1 }

    fun openShizukuApp(context: Context) {
        val launch = context.packageManager.getLaunchIntentForPackage(SHIZUKU_PACKAGE)
        val intent = launch ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://shizuku.rikka.app/download/"))
        runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            service = if (binder != null && binder.pingBinder()) IInputService.Stub.asInterface(binder) else null
            binding = false
            val d = try { service?.diag().orEmpty() } catch (t: Throwable) { t.message.orEmpty() }
            if (d.isNotEmpty()) {
                lastError = d
                service = null
            } else if (service != null) lastError = ""
            flush(service)
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            service = null
            binding = false
        }
    }

    private fun flush(result: IInputService?) {
        val callbacks = ArrayList(waiting)
        waiting.clear()
        callbacks.forEach { it(result) }
    }

    /** Memberi helper input yang siap pakai (mengikatnya dulu kalau belum). Hasil null berarti gagal. */
    fun withService(context: Context, callback: (IInputService?) -> Unit) {
        val current = service
        if (current != null && current.asBinder().pingBinder()) {
            callback(current)
            return
        }
        waiting.add(callback)
        if (binding) return
        binding = true
        try {
            val args = Shizuku.UserServiceArgs(ComponentName(context.packageName, InputUserService::class.java.name))
                .processNameSuffix("input")
                .daemon(false)
                .debuggable(false)
                .version(1)
            Shizuku.bindUserService(args, connection)
        } catch (t: Throwable) {
            binding = false
            lastError = "bind: ${t.javaClass.simpleName} ${t.message}"
            flush(null)
            return
        }
        main.postDelayed({
            if (binding && waiting.isNotEmpty()) {
                binding = false
                lastError = "helper tidak merespons dalam 10 detik"
                flush(null)
            }
        }, 10_000)
    }

    val serviceBound: Boolean get() = service?.asBinder()?.pingBinder() == true
}
