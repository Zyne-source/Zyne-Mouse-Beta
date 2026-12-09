package com.zyne.mouse

import android.app.Activity
import android.content.pm.PackageManager
import android.app.ActivityManager
import android.content.Intent
import android.content.BroadcastReceiver
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Debug
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.SystemClock
import android.provider.Settings
import android.view.Gravity
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.*
import java.io.BufferedReader
import java.io.InputStreamReader
import kotlin.math.max
import rikka.shizuku.Shizuku
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("zyne_map", MODE_PRIVATE) }
    private val profiles = listOf("Free Fire", "Free Fire MAX", "PUBG Mobile", "Call of Duty Mobile", "Game Lain")
    private val slots = (1..6).map { Triple("Aksi $it", "key_$it", "map_$it") }
    private val keyLabels = mutableListOf<TextView>()
    private val xInputs = mutableListOf<EditText>()
    private val yInputs = mutableListOf<EditText>()
    private var captureIndex = -1
    private lateinit var macroList: TextView
    private lateinit var diagnosticText: TextView
    private lateinit var mouseStats: TextView
    private lateinit var cpuStats: TextView
    private lateinit var gameStateText: TextView
    private var gameReceiverRegistered = false
    private lateinit var shizukuStatus: TextView
    private val bridgeExecutor = Executors.newSingleThreadExecutor()
    private val shizukuPermissionListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
        if (requestCode == SHIZUKU_REQUEST_CODE) runOnUiThread { refreshShizukuStatus() }
    }
    private val binderReceivedListener = Shizuku.OnBinderReceivedListener { runOnUiThread { refreshShizukuStatus() } }
    private val binderDeadListener = Shizuku.OnBinderDeadListener { runOnUiThread { refreshShizukuStatus() } }
    companion object { private const val SHIZUKU_REQUEST_CODE = 7310 }
    private lateinit var testPad: MouseTestView
    private var overlayView: TextView? = null
    private var overlayParams: WindowManager.LayoutParams? = null
    private val handler = Handler(Looper.getMainLooper())
    private var monitoring = false
    private var lastCpuTime = 0L
    private var lastWallTime = 0L
    private val cpuTask = object : Runnable {
        override fun run() {
            if (!monitoring) return
            val cpu = Process.getElapsedCpuTime()
            val wall = SystemClock.elapsedRealtime()
            val deltaWall = max(1L, wall - lastWallTime)
            val deltaCpu = max(0L, cpu - lastCpuTime)
            val cores = max(1, Runtime.getRuntime().availableProcessors())
            val usage = (deltaCpu.toDouble() / deltaWall.toDouble() * 100.0 / cores).coerceIn(0.0, 100.0)
            val debug = Debug.MemoryInfo()
            Debug.getMemoryInfo(debug)
            val am = getSystemService(ACTIVITY_SERVICE) as ActivityManager
            val mem = ActivityManager.MemoryInfo()
            am.getMemoryInfo(mem)
            cpuStats.text = "CPU aplikasi: ${"%.1f".format(usage)}% (perkiraan)\nRAM proses: ${debug.totalPss / 1024} MB\nRAM perangkat tersedia: ${mem.availMem / (1024 * 1024)} MB\nCore CPU terdeteksi: $cores"
            lastCpuTime = cpu
            lastWallTime = wall
            handler.postDelayed(this, 1000)
        }
    }

    private val gameReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: android.content.Context?, intent: Intent?) {
            if (intent?.action != ZyneAccessibilityService.ACTION_GAME_STATE || !::gameStateText.isInitialized) return
            val app = intent.getStringExtra(ZyneAccessibilityService.EXTRA_LABEL) ?: "Aplikasi tidak dikenal"
            val pkg = intent.getStringExtra(ZyneAccessibilityService.EXTRA_PACKAGE) ?: "-"
            gameStateText.text = "Aplikasi aktif terakhir: $app\nPaket: $pkg"
        }
    }

    private fun profileId(): String = profiles.getOrElse(prefs.getInt("active_profile", 0)) { profiles[0] }
        .lowercase().replace(" ", "_")
    private fun scoped(key: String) = "${profileId()}_$key"
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun label(text: String, size: Float = 14f): TextView = TextView(this).apply {
        this.text = text; textSize = size; setTextColor(Color.rgb(226, 238, 242))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(16, 24, 32)
        window.navigationBarColor = Color.rgb(16, 24, 32)
        buildUi()
    }

    private fun section(page: LinearLayout, title: String, subtitle: String? = null) {
        page.addView(label(title, 18f).apply {
            setTypeface(null, Typeface.BOLD); setTextColor(Color.rgb(66, 214, 197))
            setPadding(0, dp(22), 0, dp(7))
        })
        if (subtitle != null) page.addView(label(subtitle, 13f).apply { setPadding(0, 0, 0, dp(10)) })
    }

    private fun button(text: String, action: () -> Unit) = Button(this).apply {
        this.text = text; setOnClickListener { action() }
    }

    private fun buildUi() {
        keyLabels.clear(); xInputs.clear(); yInputs.clear()
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(30))
            setBackgroundColor(Color.rgb(13, 20, 28))
        }
        val scroll = ScrollView(this).apply { addView(page) }
        page.addView(label("ZYNE MOUSE", 27f).apply {
            setTextColor(Color.rgb(66, 214, 197)); setTypeface(null, Typeface.BOLD)
        })
        page.addView(label("INPUT CONTROL  •  v1.0.0").apply { setPadding(0, dp(4), 0, dp(14)) })

        section(page, "GAME PROFILE", "Pengaturan keymap dipisahkan per profil.")
        val spinner = Spinner(this)
        spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, profiles)
        spinner.setSelection(prefs.getInt("active_profile", 0).coerceIn(profiles.indices))
        page.addView(spinner)
        spinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                val previous = prefs.getInt("active_profile", 0)
                if (position != previous) { prefs.edit().putInt("active_profile", position).apply(); buildUi() }
            }
        }

        section(page, "KEY MAPPING", "Tombol keyboard fisik → ketukan layar. Periksa koordinat berdasarkan resolusi HP.")
        slots.forEachIndexed { index, slot ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; setPadding(dp(14), dp(12), dp(14), dp(12))
                background = GradientDrawable().apply { setColor(Color.rgb(26, 37, 48)); cornerRadius = dp(12).toFloat() }
            }
            card.addView(label(slot.first, 16f).apply { setTypeface(null, Typeface.BOLD) })
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            val code = prefs.getInt(scoped(slot.second), 0)
            val keyText = label("Tombol: ${if (code == 0) "belum dipilih" else KeyEvent.keyCodeToString(code)}")
            keyLabels.add(keyText)
            row.addView(keyText, LinearLayout.LayoutParams(0, dp(48), 1f))
            row.addView(button("Pilih tombol") {
                captureIndex = index; keyText.text = "Tekan tombol keyboard fisik…"
                window.decorView.isFocusableInTouchMode = true; window.decorView.requestFocus()
            })
            card.addView(row)
            val coords = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            val values = (prefs.getString(scoped(slot.third), "540,900") ?: "540,900").split(",")
            val x = numberInput("X", values.getOrNull(0) ?: "540")
            val y = numberInput("Y", values.getOrNull(1) ?: "900")
            xInputs.add(x); yInputs.add(y)
            coords.addView(x, LinearLayout.LayoutParams(0, dp(48), 1f).apply { rightMargin = dp(8) })
            coords.addView(y, LinearLayout.LayoutParams(0, dp(48), 1f))
            card.addView(coords)
            page.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })
        }
        page.addView(button("Simpan mapping profil") {
            val edit = prefs.edit()
            slots.forEachIndexed { i, slot ->
                val x = xInputs[i].text.toString().toIntOrNull() ?: 540
                val y = yInputs[i].text.toString().toIntOrNull() ?: 900
                edit.putString(scoped(slot.third), "$x,$y")
            }
            edit.apply(); Toast.makeText(this, "Mapping profil disimpan", Toast.LENGTH_SHORT).show()
        })
        page.addView(button("Ekspor profil") { exportProfile() })
        page.addView(button("Impor profil dari file .txt") { importProfile() })
        val passthrough = CheckBox(this).apply {
            text = "Biarkan tombol mapping diteruskan ke game/aplikasi"
            setTextColor(Color.WHITE); isChecked = prefs.getBoolean("passthrough_keys", false)
            setOnCheckedChangeListener { _, checked -> prefs.edit().putBoolean("passthrough_keys", checked).apply() }
        }
        page.addView(passthrough)

        section(page, "MOUSE ENGINE • AREA UJI", "Uji gerakan, tombol, roda, dan estimasi polling mouse saat pointer berada di area ini.")
        testPad = MouseTestView(this).apply {
            speed = prefs.getInt("cursor_speed", 10) / 10f
            acceleration = prefs.getInt("cursor_accel", 0) / 100f
            onStats = { mouseStats.text = it }
        }
        page.addView(testPad, LinearLayout.LayoutParams(-1, dp(220)))
        mouseStats = label("Gerakkan mouse di area uji untuk membaca input.")
        mouseStats.setPadding(0, dp(8), 0, dp(8)); page.addView(mouseStats)
        page.addView(button("Kunci pointer untuk uji gerakan relatif") {
            if (Build.VERSION.SDK_INT >= 26) {
                testPad.requestFocus(); testPad.requestPointerCapture()
                Toast.makeText(this, "Pointer capture aktif di aplikasi Zyne. Tekan Escape untuk melepas.", Toast.LENGTH_LONG).show()
            } else Toast.makeText(this, "Pointer capture memerlukan Android 8.0+", Toast.LENGTH_SHORT).show()
        })
        page.addView(button("Lepas pointer capture") { if (Build.VERSION.SDK_INT >= 26) testPad.releasePointerCapture() })

        section(page, "ANALOG MOVEMENT • TEST PAD", "Pad analog ini menguji arah dan besar input di Zyne. Ini belum menyuntik joystick ke game lain.")
        val analogReadout = label("X: 0.00 • Y: 0.00 • Magnitudo: 0.00")
        page.addView(analogReadout)
        page.addView(AnalogPadView(this).apply {
            onVector = { x, y, magnitude -> analogReadout.text = "X: ${"%.2f".format(x)} • Y: ${"%.2f".format(y)} • Magnitudo: ${"%.2f".format(magnitude)}" }
        }, LinearLayout.LayoutParams(-1, dp(190)))

        section(page, "CURSOR TUNING • PREVIEW", "Pengaturan ini hanya memengaruhi area uji Zyne, bukan sensitivitas game atau sistem Android.")
        addSlider(page, "Kecepatan cursor preview", 1, 30, prefs.getInt("cursor_speed", 10)) { value ->
            prefs.edit().putInt("cursor_speed", value).apply(); testPad.speed = value / 10f
        }
        addSlider(page, "Akselerasi cursor preview", 0, 100, prefs.getInt("cursor_accel", 0)) { value ->
            prefs.edit().putInt("cursor_accel", value).apply(); testPad.acceleration = value / 100f
        }
        addSlider(page, "Ukuran pointer preview", 8, 40, prefs.getInt("cursor_size", 18)) { value ->
            prefs.edit().putInt("cursor_size", value).apply(); testPad.cursorRadius = dp(value).toFloat(); testPad.invalidate()
        }
        testPad.cursorRadius = dp(prefs.getInt("cursor_size", 18)).toFloat()

        section(page, "MACRO STUDIO", "Maksimal 10 ketukan, jeda 300–5000 ms, satu kali jalan. Bukan perekam input penuh.")
        val mx = numberInput("Koordinat X", "540")
        val my = numberInput("Koordinat Y", "900")
        val md = numberInput("Jeda (ms)", "500")
        page.addView(mx); page.addView(my); page.addView(md)
        page.addView(button("Tambah langkah") {
            val x = mx.text.toString().toIntOrNull(); val y = my.text.toString().toIntOrNull(); val d = md.text.toString().toLongOrNull()
            if (x == null || y == null || d == null || d !in 300L..5000L) Toast.makeText(this, "Koordinat/jeda tidak valid", Toast.LENGTH_SHORT).show()
            else {
                val list = macroSteps().toMutableList()
                if (list.size >= 10) Toast.makeText(this, "Maksimal 10 langkah", Toast.LENGTH_SHORT).show()
                else { list.add("$x,$y,$d"); saveMacro(list); refreshMacroList() }
            }
        })
        macroList = label(""); page.addView(macroList); refreshMacroList()
        val macroIndex = numberInput("Nomor langkah (mulai dari 1)", "1")
        page.addView(macroIndex)
        page.addView(button("Hapus langkah terpilih") {
            val index = (macroIndex.text.toString().toIntOrNull() ?: 0) - 1
            val list = macroSteps().toMutableList()
            if (index in list.indices) { list.removeAt(index); saveMacro(list); refreshMacroList() }
            else Toast.makeText(this, "Nomor langkah tidak valid", Toast.LENGTH_SHORT).show()
        })
        page.addView(button("Geser langkah ke atas") {
            val index = (macroIndex.text.toString().toIntOrNull() ?: 0) - 1
            val list = macroSteps().toMutableList()
            if (index in 1 until list.size) { val item = list.removeAt(index); list.add(index - 1, item); saveMacro(list); refreshMacroList() }
            else Toast.makeText(this, "Langkah tidak bisa digeser ke atas", Toast.LENGTH_SHORT).show()
        })
        page.addView(button("Geser langkah ke bawah") {
            val index = (macroIndex.text.toString().toIntOrNull() ?: 0) - 1
            val list = macroSteps().toMutableList()
            if (index in 0 until list.lastIndex) { val item = list.removeAt(index); list.add(index + 1, item); saveMacro(list); refreshMacroList() }
            else Toast.makeText(this, "Langkah tidak bisa digeser ke bawah", Toast.LENGTH_SHORT).show()
        })
        page.addView(button("Putar macro sekali") {
            if (macroSteps().isEmpty()) Toast.makeText(this, "Macro masih kosong", Toast.LENGTH_SHORT).show()
            else ZyneAccessibilityService.playMacro(this, macroSteps())
        })
        page.addView(button("Hapus langkah terakhir") { val list = macroSteps().toMutableList(); if (list.isNotEmpty()) list.removeAt(list.lastIndex); saveMacro(list); refreshMacroList() })
        page.addView(button("Hentikan macro") { ZyneAccessibilityService.stopMacro(this) })
        page.addView(button("Hapus semua langkah") { saveMacro(emptyList()); refreshMacroList() })

        section(page, "FLOATING PANEL", "Panel mengambang sederhana di atas aplikasi lain. Memerlukan izin tampil di atas aplikasi.")
        page.addView(button("Tampilkan / sembunyikan floating panel") { toggleOverlay() })

        section(page, "GAME-STATE DETECTION", "Mendeteksi aplikasi yang berpindah ke depan melalui event Accessibility. Tidak membaca isi layar atau data game.")
        gameStateText = label("Belum ada event aplikasi. Aktifkan layanan Accessibility Zyne.")
        page.addView(gameStateText)
        page.addView(button("Buka pengaturan deteksi aplikasi") { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) })

        section(page, "SHIZUKU + ADB ACTIVATION", "Aktifkan Shizuku melalui Wireless Debugging dari aplikasi Shizuku. Zyne meminta izin secara terpisah dan hanya menjalankan pemeriksaan baca-saja.")
        shizukuStatus = label("Memeriksa status Shizuku…")
        page.addView(shizukuStatus)
        page.addView(button("Periksa / perbarui status Shizuku") { refreshShizukuStatus() })
        page.addView(button("Minta izin Shizuku untuk Zyne") { requestShizukuPermission() })
        page.addView(button("Buka aplikasi Shizuku") { openShizukuApp() })
        page.addView(button("Jalankan diagnostik ADB baca-saja") { runReadOnlyBridgeDiagnostic() })

        section(page, "ADB & SYSTEM TOOLS", "Pairing Wireless Debugging dilakukan di aplikasi Shizuku dan pengaturan Android. Zyne tidak mengaktifkan debugging secara diam-diam.")
        page.addView(button("Buka Opsi Pengembang") {
            try { startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)) }
            catch (_: Exception) { startActivity(Intent(Settings.ACTION_SETTINGS)) }
        })
        page.addView(button("Buka pengaturan Wireless Debugging") {
            try { startActivity(Intent("android.settings.WIRELESS_DEBUGGING_SETTINGS")) }
            catch (_: Exception) { startActivity(Intent(Settings.ACTION_SETTINGS)) }
        })

        section(page, "SYSTEM MONITOR", "Pengukuran informatif; Zyne tidak melakukan overclock atau memaksa RAM perangkat.")
        diagnosticText = label(""); page.addView(diagnosticText); refreshDiagnostics()
        cpuStats = label("Monitor CPU belum dijalankan."); cpuStats.setPadding(0, dp(8), 0, dp(8)); page.addView(cpuStats)
        page.addView(button("Mulai / hentikan monitor CPU & RAM") { toggleMonitor() })
        page.addView(button("Bersihkan cache milik Zyne") {
            val bytes = cacheSize(cacheDir) + (externalCacheDir?.let { cacheSize(it) } ?: 0L)
            cacheDir.deleteRecursively(); externalCacheDir?.deleteRecursively()
            Toast.makeText(this, "Cache Zyne dibersihkan (${bytes / 1024} KB). Tidak menghapus cache game.", Toast.LENGTH_LONG).show()
        })
        page.addView(button("Lepaskan memori yang tidak terpakai oleh Zyne") {
            val before = Debug.getPss()
            onTrimMemory(android.content.ComponentCallbacks2.TRIM_MEMORY_COMPLETE)
            System.gc()
            Toast.makeText(this, "Permintaan trim memori proses Zyne dikirim. Tidak mengubah RAM aplikasi lain.", Toast.LENGTH_LONG).show()
            diagnosticText.text = "PSS sebelum trim: ${before / 1024} MB. Hasil dapat berubah-ubah; Android tetap mengelola memori sistem."
        })
        page.addView(button("Buka pengaturan Accessibility") { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) })
        page.addView(label("STATUS KEMAMPUAN\n• Pointer capture & input grab: tersedia hanya di area uji Zyne (Android 8+).\n• Mouse-look game: belum; pointer capture aplikasi tidak otomatis mengendalikan kamera game lain.\n• Analog pad: tersedia sebagai penguji vektor; injection joystick ke game belum didukung.\n• Hardware polling setter: tidak tersedia melalui API Android umum; monitor hanya estimasi event.\n• Shizuku: meminta izin runtime dan menjalankan diagnostik baca-saja jika layanan aktif.\n• ADB: pairing Wireless Debugging tetap dilakukan pengguna melalui Shizuku/Android; tidak ada aktivasi diam-diam.\n• Memory trim: hanya meminta Android melepas memori proses Zyne sendiri.\n• CPU/GPU boost: tidak tersedia untuk aplikasi biasa tanpa dukungan OEM/root.\nTidak ada bypass anti-cheat.", 12f).apply { setPadding(0, dp(18), 0, 0) })
        setContentView(scroll)
    }

    private fun refreshShizukuStatus() {
        if (!::shizukuStatus.isInitialized) return
        val binder = try { Shizuku.pingBinder() } catch (_: Throwable) { false }
        val granted = binder && try { Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED } catch (_: Throwable) { false }
        shizukuStatus.text = when {
            !binder -> "Shizuku: tidak terhubung. Jalankan Shizuku dan aktifkan melalui Wireless Debugging."
            granted -> "Shizuku: terhubung • izin Zyne diberikan."
            else -> "Shizuku: terhubung • izin Zyne belum diberikan."
        }
    }

    private fun requestShizukuPermission() {
        if (!Shizuku.pingBinder()) {
            Toast.makeText(this, "Jalankan Shizuku terlebih dahulu melalui Wireless Debugging.", Toast.LENGTH_LONG).show()
            refreshShizukuStatus()
            return
        }
        if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Izin Shizuku sudah diberikan.", Toast.LENGTH_SHORT).show()
            refreshShizukuStatus()
        } else {
            Shizuku.addRequestPermissionResultListener(shizukuPermissionListener)
            Shizuku.requestPermission(SHIZUKU_REQUEST_CODE)
        }
    }

    private fun openShizukuApp() {
        val launch = packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")
        if (launch != null) startActivity(launch)
        else {
            Toast.makeText(this, "Shizuku belum terpasang. Buka situs resmi Shizuku untuk memasangnya.", Toast.LENGTH_LONG).show()
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://shizuku.rikka.app/")))
        }
    }

    private fun runReadOnlyBridgeDiagnostic() {
        if (!Shizuku.pingBinder() || Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Hubungkan Shizuku dan berikan izin terlebih dahulu.", Toast.LENGTH_LONG).show()
            refreshShizukuStatus()
            return
        }
        Toast.makeText(this, "Menjalankan pemeriksaan baca-saja…", Toast.LENGTH_SHORT).show()
        bridgeExecutor.execute {
            val result = try {
                val m = Shizuku::class.java.getDeclaredMethod("newProcess", Array<String>::class.java, Array<String>::class.java, String::class.java)
                m.isAccessible = true
                val process = m.invoke(null, arrayOf("sh", "-c", "getprop ro.build.version.release; settings get system pointer_speed; wm size"), null, null) as java.lang.Process
                val output = process.inputStream.bufferedReader().use { it.readText() }
                val code = process.waitFor()
                if (code == 0) output.ifBlank { "Tidak ada keluaran dari sistem." } else "Perintah gagal (kode $code)."
            } catch (e: Throwable) { "Diagnostik gagal: ${e.message ?: e.javaClass.simpleName}" }
            runOnUiThread {
                if (::shizukuStatus.isInitialized) shizukuStatus.text = "Shizuku diagnostic (read-only):\\n$result"
            }
        }
    }

    override fun onStart() {
        super.onStart()
        try {
            Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
            Shizuku.addBinderDeadListener(binderDeadListener)
            Shizuku.addRequestPermissionResultListener(shizukuPermissionListener)
        } catch (_: Throwable) {}
    }

    override fun onStop() {
        try {
            Shizuku.removeBinderReceivedListener(binderReceivedListener)
            Shizuku.removeBinderDeadListener(binderDeadListener)
            Shizuku.removeRequestPermissionResultListener(shizukuPermissionListener)
        } catch (_: Throwable) {}
        super.onStop()
    }

    private fun addSlider(page: LinearLayout, title: String, min: Int, max: Int, current: Int, changed: (Int) -> Unit) {
        page.addView(label("$title: $current").apply { setPadding(0, dp(8), 0, 0) })
        val text = page.getChildAt(page.childCount - 1) as TextView
        page.addView(SeekBar(this).apply {
            this.max = max - min; progress = (current - min).coerceIn(0, this.max)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    val value = progress + min; text.text = "$title: $value"; changed(value)
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        })
    }

    private fun numberInput(hintText: String, value: String) = EditText(this).apply {
        hint = hintText; inputType = 2; setSingleLine(); setText(value)
        setTextColor(Color.WHITE); setHintTextColor(Color.GRAY)
    }

    private fun macroSteps(): List<String> = (prefs.getString("macro_steps", "") ?: "").split(";").filter { it.isNotBlank() }
    private fun saveMacro(steps: List<String>) { prefs.edit().putString("macro_steps", steps.joinToString(";")).apply() }
    private fun refreshMacroList() {
        if (!::macroList.isInitialized) return
        val steps = macroSteps()
        macroList.text = if (steps.isEmpty()) "Belum ada langkah tersimpan." else steps.mapIndexed { i, s ->
            val p = s.split(","); "${i + 1}. X ${p.getOrNull(0)} • Y ${p.getOrNull(1)} • jeda ${p.getOrNull(2)} ms"
        }.joinToString("\n")
    }

    private fun exportProfile() {
        val profile = profileId()
        val lines = mutableListOf("ZYNE_PROFILE_V1", "profile=$profile", "passthrough=${prefs.getBoolean("passthrough_keys", false)}")
        slots.forEach { slot ->
            lines.add("${slot.second}=${prefs.getInt(scoped(slot.second), 0)}")
            lines.add("${slot.third}=${prefs.getString(scoped(slot.third), "540,900")}")
        }
        val intent = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_SUBJECT, "Zyne Mouse - $profile"); putExtra(Intent.EXTRA_TEXT, lines.joinToString("\n")) }
        startActivity(Intent.createChooser(intent, "Ekspor profil Zyne"))
    }

    private fun importProfile() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply { addCategory(Intent.CATEGORY_OPENABLE); type = "text/plain" }
        startActivityForResult(intent, 2001)
    }

    @Deprecated("Legacy activity result used for broad Android compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != 2001 || resultCode != RESULT_OK) return
        val uri: Uri = data?.data ?: return
        try {
            val text = contentResolver.openInputStream(uri)?.use { input -> BufferedReader(InputStreamReader(input)).readText() } ?: ""
            val values = text.lines().mapNotNull { line ->
                val at = line.indexOf('='); if (at <= 0) null else line.substring(0, at).trim() to line.substring(at + 1).trim()
            }.toMap()
            if (values["ZYNE_PROFILE_V1"] != null || text.startsWith("ZYNE_PROFILE_V1")) {
                val edit = prefs.edit(); val prefix = profileId() + "_"
                slots.forEach { slot ->
                    values[slot.second]?.toIntOrNull()?.let { edit.putInt(prefix + slot.second, it) }
                    values[slot.third]?.let { coord -> if (coord.matches(Regex("\\d+,\\d+"))) edit.putString(prefix + slot.third, coord) }
                }
                values["passthrough"]?.toBooleanStrictOrNull()?.let { edit.putBoolean("passthrough_keys", it) }
                edit.apply(); Toast.makeText(this, "Profil berhasil diimpor ke ${profileId()}", Toast.LENGTH_LONG).show(); buildUi()
            } else Toast.makeText(this, "Format file bukan profil Zyne", Toast.LENGTH_LONG).show()
        } catch (e: Exception) { Toast.makeText(this, "Gagal membaca profil: ${e.message}", Toast.LENGTH_LONG).show() }
    }

    private fun refreshDiagnostics() {
        val dm = resources.displayMetrics
        val am = getSystemService(ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo(); am.getMemoryInfo(mi)
        val devices = InputDevice.getDeviceIds().toList().mapNotNull { InputDevice.getDevice(it) }
        val mouse = devices.any { it.sources and InputDevice.SOURCE_MOUSE == InputDevice.SOURCE_MOUSE }
        val keyboard = devices.any { it.sources and InputDevice.SOURCE_KEYBOARD == InputDevice.SOURCE_KEYBOARD }
        diagnosticText.text = "Android ${Build.VERSION.RELEASE} • API ${Build.VERSION.SDK_INT}\nResolusi ${dm.widthPixels} × ${dm.heightPixels} px\nRAM tersedia ${mi.availMem / (1024 * 1024)} MB\nMouse fisik ${if (mouse) "terdeteksi" else "tidak terdeteksi"} • Keyboard fisik ${if (keyboard) "terdeteksi" else "tidak terdeteksi"}"
    }

    private fun toggleMonitor() {
        monitoring = !monitoring
        if (monitoring) {
            lastCpuTime = Process.getElapsedCpuTime(); lastWallTime = SystemClock.elapsedRealtime()
            handler.post(cpuTask); Toast.makeText(this, "Monitor dimulai", Toast.LENGTH_SHORT).show()
        } else { handler.removeCallbacks(cpuTask); cpuStats.text = "Monitor CPU dihentikan." }
    }

    private fun cacheSize(file: java.io.File): Long = if (!file.exists()) 0L else if (file.isFile) file.length() else file.listFiles()?.sumOf { cacheSize(it) } ?: 0L

    private fun toggleOverlay() {
        if (overlayView != null) {
            try { (getSystemService(WINDOW_SERVICE) as WindowManager).removeView(overlayView) } catch (_: Exception) {}
            overlayView = null; Toast.makeText(this, "Floating panel disembunyikan", Toast.LENGTH_SHORT).show(); return
        }
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            Toast.makeText(this, "Izinkan Zyne tampil di atas aplikasi, lalu tekan tombol lagi", Toast.LENGTH_LONG).show(); return
        }
        try {
            val wm = getSystemService(WINDOW_SERVICE) as WindowManager
            val bubble = TextView(this).apply {
                text = "  ZYNE  •  ${profileId().uppercase()}  \n  Ketuk untuk buka kontrol  "
                setTextColor(Color.WHITE); textSize = 12f; setPadding(dp(12), dp(10), dp(12), dp(10))
                background = GradientDrawable().apply { setColor(Color.rgb(22, 45, 55)); cornerRadius = dp(16).toFloat(); setStroke(dp(1), Color.rgb(66, 214, 197)) }
                setOnClickListener { startActivity(Intent(this@MainActivity, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)) }
            }
            val type = if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE
            val params = WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT, type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT).apply { gravity = Gravity.TOP or Gravity.START; x = dp(20); y = dp(120) }
            bubble.setOnTouchListener(object : View.OnTouchListener {
                var downX = 0; var downY = 0; var touchX = 0f; var touchY = 0f
                override fun onTouch(v: View, e: MotionEvent): Boolean {
                    when (e.action) {
                        MotionEvent.ACTION_DOWN -> { downX = params.x; downY = params.y; touchX = e.rawX; touchY = e.rawY; return false }
                        MotionEvent.ACTION_MOVE -> { params.x = downX + (e.rawX - touchX).toInt(); params.y = downY + (e.rawY - touchY).toInt(); wm.updateViewLayout(bubble, params); return true }
                    }
                    return false
                }
            })
            wm.addView(bubble, params); overlayView = bubble; overlayParams = params
            Toast.makeText(this, "Floating panel aktif dan bisa digeser", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) { Toast.makeText(this, "Overlay gagal: ${e.message}", Toast.LENGTH_LONG).show() }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode == KeyEvent.KEYCODE_ESCAPE && Build.VERSION.SDK_INT >= 26) {
            testPad.releasePointerCapture()
            return true
        }
        if (captureIndex >= 0) {
            val index = captureIndex; prefs.edit().putInt(scoped(slots[index].second), keyCode).apply()
            keyLabels.getOrNull(index)?.text = "Tombol: ${KeyEvent.keyCodeToString(keyCode)}"; captureIndex = -1; return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onResume() {
        super.onResume()
        if (!gameReceiverRegistered) {
            val filter = IntentFilter(ZyneAccessibilityService.ACTION_GAME_STATE)
            if (Build.VERSION.SDK_INT >= 33) {
                registerReceiver(gameReceiver, filter, android.content.Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("DEPRECATION")
                registerReceiver(gameReceiver, filter)
            }
            gameReceiverRegistered = true
        }
    }

    override fun onPause() {
        if (gameReceiverRegistered) {
            unregisterReceiver(gameReceiver)
            gameReceiverRegistered = false
        }
        super.onPause()
    }

    override fun onDestroy() {
        bridgeExecutor.shutdownNow()
        monitoring = false; handler.removeCallbacks(cpuTask)
        overlayView?.let { try { (getSystemService(WINDOW_SERVICE) as WindowManager).removeView(it) } catch (_: Exception) {} }
        overlayView = null
        super.onDestroy()
    }
}
