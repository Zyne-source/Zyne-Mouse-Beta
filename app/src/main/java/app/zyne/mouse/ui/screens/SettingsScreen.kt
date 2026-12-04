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
import app.zyne.mouse.data.ZyneRepository
import app.zyne.mouse.ui.components.ListRow
import app.zyne.mouse.ui.components.StatChip
import app.zyne.mouse.ui.components.StatusChip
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
                StatChip("PID", service.pid.toString(), Modifier.weight(1f))
                StatChip("UID", service.uid.toString(), Modifier.weight(1f))
                StatChip("VER", service.version, Modifier.weight(1f))
            }
            ZText(
                "Mode contoh: ini proses app, belum helper input.",
                style = ZyneType.caption,
                color = Zyne.colors.warning,
                modifier = Modifier.padding(top = ZyneSpace.xs),
            )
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
