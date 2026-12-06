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

    /** Memberi penyuntik yang siap pakai. Hasil null berarti gagal; alasannya di lastError. */
    fun withService(context: Context, callback: (IInputService?) -> Unit) {
        val current = service
        if (current != null) {
            callback(current)
            return
        }
        try {
            val inj = DirectInjector()
            val d = inj.diag()
            if (d.isNotEmpty()) {
                lastError = d
                callback(null)
            } else {
                service = inj
                lastError = ""
                callback(inj)
            }
        } catch (t: Throwable) {
            lastError = t.javaClass.simpleName + ": " + (t.message ?: "")
            callback(null)
        }
    }

    /** Laporan singkat untuk dikirim saat ada masalah. Tidak berisi data pribadi. */
    fun report(context: Context): String {
        val sb = StringBuilder("Zyne diagnostik\n")
        sb.append("Android ${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT}), ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}\n")
        sb.append("Shizuku terpasang: ${isInstalled(context)}\n")
        sb.append("Shizuku berjalan: ${isAlive()}, versi ${serverVersion()}, uid ${serverUid()}\n")
        sb.append("Izin Shizuku: ${hasPermission()}\n")
        sb.append("Izin overlay: ${android.provider.Settings.canDrawOverlays(context)}\n")
        val result = try {
            val inj = DirectInjector()
            val d = inj.diag()
            inj.destroy()
            if (d.isEmpty()) "OK" else d
        } catch (t: Throwable) {
            "GALAT " + t.javaClass.simpleName + ": " + (t.message ?: "")
        }
        sb.append("Penyuntik: $result\n")
        return sb.toString()
    }

    val serviceBound: Boolean get() = service != null
}
