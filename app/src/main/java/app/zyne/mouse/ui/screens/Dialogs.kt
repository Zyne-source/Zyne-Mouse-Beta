package app.zyne.mouse.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.zyne.mouse.data.Game
import app.zyne.mouse.data.InputMode
import app.zyne.mouse.data.StartResult
import app.zyne.mouse.data.ZyneRepository
import app.zyne.mouse.ui.components.LabeledSlider
import app.zyne.mouse.ui.components.SegmentOption
import app.zyne.mouse.ui.components.Segmented
import app.zyne.mouse.ui.components.SwipeToStart
import app.zyne.mouse.ui.components.ToggleRow
import app.zyne.mouse.ui.components.ZButton
import app.zyne.mouse.ui.components.ZText
import app.zyne.mouse.ui.components.ZyneDialog
import app.zyne.mouse.ui.theme.Zyne
import app.zyne.mouse.ui.theme.ZyneRadius
import app.zyne.mouse.ui.theme.ZyneSpace
import app.zyne.mouse.ui.theme.ZyneType
import kotlin.math.roundToInt

private val LEVEL_NAMES = listOf("Normal", "Sedang", "Tinggi", "Maks")

/** S02 + S02b: detail satu game. Tab Utama berisi geser-untuk-mulai, tab Grafis berisi pengaturan tampilan. */
@Composable
fun GameDialog(repo: ZyneRepository, game: Game, onEditKeymap: () -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val account by repo.account.collectAsState()
    val devices by repo.devices.collectAsState()
    val graphics by repo.graphics.collectAsState()
    val engine by repo.engine.collectAsState()
    var tab by remember { mutableIntStateOf(0) }

    ZyneDialog(title = game.name, onDismiss = onDismiss) {
        ZText(game.packageName, style = ZyneType.caption, color = Zyne.colors.textMuted)
        Segmented(
            options = listOf(SegmentOption("Utama"), SegmentOption("Grafis")),
            selectedIndex = tab,
            onSelect = { tab = it },
            onLockedTap = {},
        )
        if (tab == 0) {
            val cost = if (account.isPremium) "Gratis untuk akun premium" else "Memakai 1 kredit, tidak dikembalikan"
            ZText(cost, style = ZyneType.label, color = Zyne.colors.textMuted)
            val problem = when {
                !engine.installed -> "Shizuku belum terpasang (lihat Setelan > Mesin input)."
                !engine.alive -> "Shizuku belum berjalan."
                !engine.permission -> "Izin Shizuku belum diberikan."
                !engine.overlay -> "Izin tampil di atas app lain belum diberikan."
                !devices.anyConnected -> "Belum ada mouse atau keyboard terhubung."
                else -> null
            }
            ZText(
                text = problem ?: "Siap. Esc jeda, F10 selesai.",
                style = ZyneType.label,
                color = if (problem == null) Zyne.colors.accent else Zyne.colors.warning,
            )
            SwipeToStart(
                label = "Geser untuk main",
                onComplete = {
                    repo.startGame(game) { result ->
                        when (result) {
                            StartResult.Started -> onDismiss()
                            is StartResult.Refused -> Toast.makeText(context, result.reason, Toast.LENGTH_LONG).show()
                        }
                    }
                },
            )
            ZButton(text = "Atur tata letak tombol", primary = false, onClick = onEditKeymap)
            ZButton(text = "Hapus dari daftar", primary = false, onClick = { repo.removeGame(game); onDismiss() })
        } else {
            LabeledSlider(
                label = "Filter tekstur",
                valueText = LEVEL_NAMES[graphics.textureLevel],
                value = graphics.textureLevel.toFloat(),
                onValueChange = { v -> repo.updateGraphics { it.copy(textureLevel = v.roundToInt()) } },
                range = 0f..3f,
                steps = 2,
            )
            LabeledSlider(
                label = "Filter resolusi",
                valueText = LEVEL_NAMES[graphics.resolutionLevel],
                value = graphics.resolutionLevel.toFloat(),
                onValueChange = { v -> repo.updateGraphics { it.copy(resolutionLevel = v.roundToInt()) } },
                range = 0f..3f,
                steps = 2,
            )
            ToggleRow(
                label = "Piksel tajam",
                description = "Tekstur tanpa penghalusan, tampak lebih tegas.",
                checked = graphics.sharpPixels,
                onCheckedChange = { c -> repo.updateGraphics { it.copy(sharpPixels = c) } },
            )
            ZText(
                "Baru tersimpan, belum diterapkan ke game.",
                style = ZyneType.caption,
                color = Zyne.colors.warning,
            )
            ZButton(text = "Pulihkan bawaan", primary = false, onClick = { repo.resetGraphics() })
        }
    }
}

/** S07: mode dan prioritas input. Mode Virtual dan Hybrid aktif terkunci untuk akun gratis. */
@Composable
fun InputSettingsDialog(repo: ZyneRepository, onLockedTap: () -> Unit, onDismiss: () -> Unit) {
    val account by repo.account.collectAsState()
    val input by repo.inputSettings.collectAsState()
    val premium = account.isPremium

    ZyneDialog(title = "Pengaturan input", onDismiss = onDismiss) {
        ZText("Mode input", style = ZyneType.title)
        Segmented(
            options = listOf(SegmentOption("Kompatibel"), SegmentOption("Virtual", locked = !premium)),
            selectedIndex = input.mode.ordinal,
            onSelect = { i -> repo.updateInput { it.copy(mode = InputMode.entries[i]) } },
            onLockedTap = onLockedTap,
        )
        ZText("Input hybrid", style = ZyneType.title)
        Segmented(
            options = listOf(SegmentOption("Mati"), SegmentOption("Aktif", locked = !premium)),
            selectedIndex = if (input.hybrid) 1 else 0,
            onSelect = { i -> repo.updateInput { it.copy(hybrid = i == 1) } },
            onLockedTap = onLockedTap,
        )
        LabeledSlider(
            label = "Prioritas input",
            valueText = input.priority.toString(),
            value = input.priority.toFloat(),
            onValueChange = { v -> repo.updateInput { it.copy(priority = v.roundToInt()) } },
            range = -20f..20f,
            steps = 39,
            hint = "Makin tinggi, input makin didahulukan. Belum berefek pada input sungguhan.",
        )
        ZButton(text = "Pulihkan bawaan", primary = false, onClick = { repo.resetInput() })
    }
}

/** S06: pintasan dua opsi pengembang Android. */
@Composable
fun ExtraSettingsDialog(repo: ZyneRepository, onDismiss: () -> Unit) {
    val input by repo.inputSettings.collectAsState()
    ZyneDialog(title = "Opsi tambahan", onDismiss = onDismiss) {
        ToggleRow(
            label = "Tampilkan koordinat sentuhan",
            checked = input.showCoordinates,
            onCheckedChange = { c -> repo.updateInput { it.copy(showCoordinates = c) } },
        )
        ToggleRow(
            label = "Tampilkan titik sentuhan",
            checked = input.showTouches,
            onCheckedChange = { c -> repo.updateInput { it.copy(showTouches = c) } },
        )
        ZText(
            "Ini jalan pintas untuk dua opsi pengembang Android. Belum mengubah pengaturan sistem; menunggu helper input.",
            style = ZyneType.caption,
            color = Zyne.colors.warning,
        )
    }
}

/** Dialog kecil: fitur terkunci. */
@Composable
fun PremiumNoticeDialog(onSeePlans: () -> Unit, onDismiss: () -> Unit) {
    ZyneDialog(title = "Fitur premium", onDismiss = onDismiss) {
        ZText("Pilihan ini hanya untuk akun premium.", color = Zyne.colors.textMuted)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ZyneSpace.md)) {
            Box(Modifier.weight(1f)) { ZButton(text = "Nanti", primary = false, onClick = onDismiss) }
            Box(Modifier.weight(1f)) { ZButton(text = "Lihat paket", onClick = onSeePlans) }
        }
    }
}
