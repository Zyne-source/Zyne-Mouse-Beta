package app.zyne.mouse.input

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import app.zyne.mouse.R
import app.zyne.mouse.data.InputSettings

/** Lapisan tak tersentuh di atas game: menangkap mouse (pointer capture) dan keyboard, lalu menyuntikkan sentuhan. */
class InputOverlayService : Service() {
    private var view: OverlayView? = null
    private var wm: WindowManager? = null
    private var params: WindowManager.LayoutParams? = null

    private fun applyTouchable(touchable: Boolean) {
        val lp = params ?: return
        val v = view ?: return
        lp.flags = if (touchable) lp.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv() else lp.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        runCatching { wm?.updateViewLayout(v, lp) }
    }
    private val h = Handler(Looper.getMainLooper())
    private var startedAt = 0L
    private var awayCount = 0

    /** Berhenti otomatis kalau game sudah tidak di depan (butuh akses penggunaan). */
    private val tick = object : Runnable {
        override fun run() {
            val s = InputSession.pending ?: return
            if (hasUsage() && System.currentTimeMillis() - startedAt > 15_000) {
                val fg = foregroundPackage()
                if (fg == s.gamePackage) awayCount = 0
                else if (fg != null && fg != "com.android.systemui") awayCount++
                if (awayCount >= 3) {
                    InputSession.end()
                    return
                }
            }
            h.postDelayed(this, 1000)
        }
    }

    private fun hasUsage(): Boolean = try {
        val ops = getSystemService(Context.APP_OPS_SERVICE) as android.app.AppOpsManager
        ops.checkOpNoThrow(android.app.AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), packageName) ==
            android.app.AppOpsManager.MODE_ALLOWED
    } catch (_: Throwable) {
        false
    }

    private fun foregroundPackage(): String? {
        val usm = getSystemService(android.app.usage.UsageStatsManager::class.java) ?: return null
        val now = System.currentTimeMillis()
        val ev = usm.queryEvents(now - 60_000, now)
        val e = android.app.usage.UsageEvents.Event()
        var pkg: String? = null
        while (ev.hasNextEvent()) {
            ev.getNextEvent(e)
            if (e.eventType == android.app.usage.UsageEvents.Event.ACTIVITY_RESUMED) pkg = e.packageName
        }
        return pkg
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            InputSession.end()
            return START_NOT_STICKY
        }
        startInForeground()
        val s = InputSession.pending
        if (s == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (view == null && s.input.overlayMode != 0) addOverlay(s)
        startedAt = System.currentTimeMillis()
        awayCount = 0
        h.removeCallbacks(tick)
        h.postDelayed(tick, 1000)
        return START_NOT_STICKY
    }

    private fun startInForeground() {
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(NotificationChannel(CHANNEL, "Sesi input", NotificationManager.IMPORTANCE_LOW))
        }
        val stop = PendingIntent.getService(
            this, 1, Intent(this, InputOverlayService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Zyne Mouse aktif")
            .setContentText("Esc: jeda atau lanjut. F10: selesai.")
            .setOngoing(true)
            .addAction(Notification.Action.Builder(null, "Hentikan", stop).build())
            .build()
        startForeground(NOTIF_ID, n)
    }

    private fun addOverlay(s: InputSession.Pending) {
        val manager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        wm = manager
        val (w, h) = if (Build.VERSION.SDK_INT >= 30) {
            val b = manager.currentWindowMetrics.bounds
            b.width() to b.height()
        } else {
            val m = android.util.DisplayMetrics()
            @Suppress("DEPRECATION") manager.defaultDisplay.getRealMetrics(m)
            m.widthPixels to m.heightPixels
        }
        val sink: (Int, Int, Float, Float) -> Unit = { a, id, x, y ->
            try { s.service.touch(a, id, x, y) } catch (_: Throwable) {}
        }
        val v: OverlayView = OverlayView(this, s, w, h, sink, { InputSession.end() }) { touchable -> applyTouchable(touchable) }
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            // Tak tersentuh: sentuhan hasil suntikan menembus ke game. Tetap fokus agar menerima keyboard dan mouse.
            (if (s.input.overlayMode == 1) WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE else 0) or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
            PixelFormat.TRANSLUCENT,
        )
        if (Build.VERSION.SDK_INT >= 28) {
            lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        manager.addView(v, lp)
        view = v
        params = lp
    }

    override fun onDestroy() {
        h.removeCallbacks(tick)
        view?.let { v ->
            v.shutdown()
            runCatching { wm?.removeView(v) }
        }
        view = null
        InputSession.onServiceGone()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL = "zyne_session"
        const val NOTIF_ID = 77
        const val ACTION_STOP = "app.zyne.mouse.STOP"
    }
}

