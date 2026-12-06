package app.zyne.mouse.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import app.zyne.mouse.data.Links
import app.zyne.mouse.input.ShizukuInput
import androidx.compose.ui.unit.dp
import app.zyne.mouse.data.ZyneRepository
import app.zyne.mouse.ui.components.ListRow
import app.zyne.mouse.ui.components.StatChip
import app.zyne.mouse.ui.components.StatusChip
import app.zyne.mouse.ui.components.ZButton
import app.zyne.mouse.ui.components.ZCard
import app.zyne.mouse.ui.components.ZText
import app.zyne.mouse.ui.theme.Zyne
import app.zyne.mouse.ui.theme.ZyneSpace
import app.zyne.mouse.ui.theme.ZyneType
import kotlinx.coroutines.delay

private fun formatUptime(millis: Long): String {
    val total = millis / 1000
    val days = total / 86_400
    val h = (total % 86_400) / 3_600
    val m = (total % 3_600) / 60
    val s = total % 60
    return "%d hari %02d:%02d:%02d".format(days, h, m, s)
}

/** S05: status layanan, pengaturan, dan tautan komunitas. */
@Composable
fun SettingsScreen(
    repo: ZyneRepository,
    onOpenExtra: () -> Unit,
    onOpenInput: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val service by repo.service.collectAsState()
    val engine by repo.engine.collectAsState()
    val sessionActive by repo.sessionActive.collectAsState()
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            now = System.currentTimeMillis()
        }
    }

    fun openLink(url: String) {
        if (url.isBlank()) return
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            .onFailure { Toast.makeText(context, "Tidak bisa membuka tautan.", Toast.LENGTH_SHORT).show() }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ZyneSpace.screenMargin),
        verticalArrangement = Arrangement.spacedBy(ZyneSpace.cardGap),
    ) {
        ZCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                ZText("Status layanan", style = ZyneType.title, color = Zyne.colors.textMuted)
                StatusChip(if (service.connected) "Berjalan" else "Berhenti", ok = service.connected)
            }
            ZText(
                formatUptime(now - service.startedAtMillis),
                style = ZyneType.display,
                color = Zyne.colors.accent,
                modifier = Modifier.padding(vertical = ZyneSpace.sm),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ZyneSpace.md)) {
                StatChip("UID", if (service.uid >= 0) service.uid.toString() else "-", Modifier.weight(1f))
                StatChip("SHIZUKU", service.version, Modifier.weight(1f))
                StatChip("SESI", if (sessionActive) "Aktif" else "Idle", Modifier.weight(1f))
            }
            if (sessionActive) {
                ZButton(text = "Hentikan sesi", primary = false, onClick = { repo.stopSession() })
            }
        }

        ZCard(title = "Mesin input") {
            EngineRow("Shizuku terpasang", engine.installed)
            EngineRow("Shizuku berjalan", engine.alive)
            EngineRow("Izin Shizuku untuk Zyne Mouse", engine.permission)
            EngineRow("Tampil di atas app lain", engine.overlay)
            EngineRow("Akses penggunaan (berhenti otomatis)", engine.usage)
            Row(Modifier.fillMaxWidth().padding(top = ZyneSpace.sm), horizontalArrangement = Arrangement.spacedBy(ZyneSpace.sm)) {
                ZButton(text = "Buka Shizuku", primary = false, modifier = Modifier.weight(1f), onClick = { ShizukuInput.openShizukuApp(context) })
                ZButton(
                    text = "Beri izin Shizuku", modifier = Modifier.weight(1f),
                    enabled = engine.alive && !engine.permission,
                    onClick = { ShizukuInput.requestPermission() },
                )
            }
            ZButton(
                text = "Izinkan tampil di atas app lain",
                primary = false,
                enabled = !engine.overlay,
                onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                },
            )
            ZText(
                "Cara: pasang Shizuku, nyalakan Opsi pengembang > Debugging nirkabel, lalu di Shizuku pilih \"Mulai lewat Debugging nirkabel\" dan pasangkan. Kembali ke sini, beri izin, lalu daftarkan game.",
                style = ZyneType.caption,
                color = Zyne.colors.textMuted,
                modifier = Modifier.padding(top = ZyneSpace.sm),
            )
            ZText(
                "Saat bermain: Esc jeda atau lanjut, F10 selesai. Bisa juga dihentikan dari notifikasi.",
                style = ZyneType.caption,
                color = Zyne.colors.textMuted,
            )
        }

        var diag by remember { androidx.compose.runtime.mutableStateOf("") }
        ZCard(title = "Diagnostik") {
            ZButton(
                text = "Beri akses penggunaan",
                primary = false,
                enabled = !engine.usage,
                onClick = { runCatching { context.startActivity(Intent(android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } },
            )
            val input by repo.inputSettings.collectAsState()
            ZText("Mode overlay (uji layar hitam)", style = ZyneType.label, color = Zyne.colors.textMuted)
            app.zyne.mouse.ui.components.Segmented(
                options = listOf(
                    app.zyne.mouse.ui.components.SegmentOption("Tanpa"),
                    app.zyne.mouse.ui.components.SegmentOption("Tak fokus"),
                    app.zyne.mouse.ui.components.SegmentOption("Fokus penuh"),
                ),
                selectedIndex = input.overlayMode,
                onSelect = { i -> repo.updateInput { it.copy(overlayMode = i) } },
                onLockedTap = {},
            )
            ZText(
                "Kalau game: Tanpa = hanya suntik sentuhan, Tak fokus = overlay tidak mengambil fokus (mouse belum tertangkap), Fokus penuh = cara lengkap.",
                style = ZyneType.caption,
                color = Zyne.colors.textMuted,
            )
            ZText(
                "Kalau game tidak bisa dimulai, jalankan ini lalu kirim hasilnya.",
                style = ZyneType.caption,
                color = Zyne.colors.textMuted,
            )
            ZButton(
                text = "Jalankan dan salin laporan",
                primary = false,
                onClick = {
                    diag = ShizukuInput.report(context)
                    val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    cm.setPrimaryClip(android.content.ClipData.newPlainText("zyne", diag))
                    Toast.makeText(context, "Laporan disalin.", Toast.LENGTH_SHORT).show()
                },
            )
            if (diag.isNotEmpty()) ZText(diag, style = ZyneType.caption)
        }

        ZCard(title = "Dasar") {
            ListRow("Opsi tambahan", onClick = onOpenExtra)
            ListRow("Input", onClick = onOpenInput)
            ListRow(
                "Bahasa",
                value = "Ikut sistem",
                onClick = { Toast.makeText(context, "Pilihan bahasa menyusul.", Toast.LENGTH_SHORT).show() },
            )
        }

        ZCard(title = "Komunitas") {
            ListRow("WhatsApp", enabled = Links.WHATSAPP.isNotBlank(), onClick = { openLink(Links.WHATSAPP) })
            ListRow("Discord", enabled = Links.DISCORD.isNotBlank(), onClick = { openLink(Links.DISCORD) })
            ListRow("TikTok", enabled = Links.TIKTOK.isNotBlank(), onClick = { openLink(Links.TIKTOK) })
        }
    }
}

@Composable
private fun EngineRow(label: String, ok: Boolean) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        ZText(label, style = ZyneType.body)
        StatusChip(if (ok) "Siap" else "Belum", ok = ok)
    }
}
