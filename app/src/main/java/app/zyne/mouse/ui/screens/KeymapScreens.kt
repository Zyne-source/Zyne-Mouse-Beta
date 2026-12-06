package app.zyne.mouse.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.zyne.mouse.data.AppInfo
import app.zyne.mouse.data.Game
import app.zyne.mouse.data.ZyneRepository
import app.zyne.mouse.input.Keymap
import app.zyne.mouse.ui.components.LabeledSlider
import app.zyne.mouse.ui.components.ListRow
import app.zyne.mouse.ui.components.ToggleRow
import app.zyne.mouse.ui.components.ZButton
import app.zyne.mouse.ui.components.ZText
import app.zyne.mouse.ui.components.ZyneDialog
import app.zyne.mouse.ui.theme.Zyne
import app.zyne.mouse.ui.theme.ZyneSpace
import app.zyne.mouse.ui.theme.ZyneType
import kotlin.math.roundToInt

private val FEATURED = listOf("com.dts.freefireth", "com.dts.freefiremax")

/** S03: pilih game dari app yang terpasang. */
@Composable
fun AppPickerDialog(repo: ZyneRepository, onDismiss: () -> Unit) {
    val apps = remember {
        val all = repo.installedApps()
        all.filter { it.packageName in FEATURED } + all.filter { it.packageName !in FEATURED }
    }
    ZyneDialog(title = "Daftarkan game", onDismiss = onDismiss) {
        ZText("Pilih game yang terpasang. Tata letak awal untuk game tembak (contoh Free Fire).", style = ZyneType.caption, color = Zyne.colors.textMuted)
        if (apps.isEmpty()) ZText("Tidak ada app yang bisa dibuka.", color = Zyne.colors.textMuted)
        apps.forEach { app: AppInfo ->
            ListRow(app.label, value = if (app.packageName in FEATURED) "Disarankan" else null, onClick = {
                repo.addGame(app)
                onDismiss()
            })
        }
    }
}

/** Editor tata letak: atur posisi tiap kontrol dalam persen layar, sensitivitas, dan penanda. */
@Composable
fun KeymapDialog(repo: ZyneRepository, game: Game, onDismiss: () -> Unit) {
    var km by remember { mutableStateOf(repo.keymap(game.packageName)) }
    var open by remember { mutableStateOf<String?>(null) }
    fun update(next: Keymap) { km = next; repo.saveKeymap(game.packageName, next) }

    ZyneDialog(title = "Tata letak: ${game.name}", onDismiss = onDismiss) {
        ZText(
            "Atur supaya lingkaran penanda tepat di atas tombol game. Nyalakan penanda lalu mulai game untuk melihat posisinya.",
            style = ZyneType.caption, color = Zyne.colors.textMuted,
        )
        LabeledSlider(
            label = "Sensitivitas kamera",
            valueText = "%.1fx".format(km.sensitivity),
            value = km.sensitivity,
            onValueChange = { update(km.copy(sensitivity = (it * 10).roundToInt() / 10f)) },
            range = 0.4f..4f,
        )
        LabeledSlider(
            label = "Jangkauan joystick",
            valueText = "${km.joystickRadiusPct.roundToInt()}%",
            value = km.joystickRadiusPct,
            onValueChange = { update(km.copy(joystickRadiusPct = it.roundToInt().toFloat())) },
            range = 4f..25f,
        )
        ToggleRow(
            label = "Tampilkan penanda saat main",
            checked = km.showMarkers,
            onCheckedChange = { update(km.copy(showMarkers = it)) },
        )
        if (km.points.isEmpty()) ZText("Tata letak masih kosong. Pakai contoh di bawah, atau tunggu editor langsung di atas game (segera).", style = ZyneType.caption, color = Zyne.colors.warning)
        km.points.forEach { p ->
            ListRow(p.label, value = "${p.xPct.roundToInt()}%, ${p.yPct.roundToInt()}%", onClick = { open = if (open == p.id) null else p.id })
            if (open == p.id) {
                Column(Modifier.fillMaxWidth().padding(bottom = ZyneSpace.sm), verticalArrangement = Arrangement.spacedBy(ZyneSpace.sm)) {
                    LabeledSlider(
                        label = "Horizontal", valueText = "${p.xPct.roundToInt()}%", value = p.xPct,
                        onValueChange = { v -> update(km.copy(points = km.points.map { if (it.id == p.id) it.copy(xPct = v.roundToInt().toFloat()) else it })) },
                        range = 0f..100f,
                    )
                    LabeledSlider(
                        label = "Vertikal", valueText = "${p.yPct.roundToInt()}%", value = p.yPct,
                        onValueChange = { v -> update(km.copy(points = km.points.map { if (it.id == p.id) it.copy(yPct = v.roundToInt().toFloat()) else it })) },
                        range = 0f..100f,
                    )
                }
            }
        }
        ZButton(text = "Pakai contoh tata letak", primary = false, onClick = { update(Keymap.example()) })
        ZButton(text = "Kosongkan tata letak", primary = false, onClick = { update(Keymap.empty()) })
    }
}
