package app.zyne.mouse.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.runtime.remember
import app.zyne.mouse.ui.theme.ZyneShape
import androidx.compose.ui.unit.dp
import app.zyne.mouse.data.DeviceState
import app.zyne.mouse.data.Game
import app.zyne.mouse.data.ZyneRepository
import app.zyne.mouse.ui.components.Pill
import app.zyne.mouse.ui.components.ZText
import app.zyne.mouse.ui.components.zClickable
import app.zyne.mouse.ui.theme.Zyne
import app.zyne.mouse.ui.theme.ZyneRadius
import app.zyne.mouse.ui.theme.ZyneShape
import app.zyne.mouse.ui.theme.ZyneSpace
import app.zyne.mouse.ui.theme.ZyneType

/** S01: daftar game dan status perangkat. */
@Composable
fun HomeScreen(repo: ZyneRepository, onOpenGame: (Game) -> Unit, onStart: (Game) -> Unit, onAddGame: () -> Unit, modifier: Modifier = Modifier) {
    val games by repo.games.collectAsState()
    val devices by repo.devices.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = ZyneSpace.screenMargin),
        verticalArrangement = Arrangement.spacedBy(ZyneSpace.md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Pill(
                container = Zyne.colors.surface,
                description = "Daftarkan game baru",
                onClick = onAddGame,
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = Zyne.colors.text, modifier = Modifier.size(16.dp))
                ZText("Daftarkan game", style = ZyneType.label)
            }
            DevicePills(devices)
        }

        if (games.isEmpty()) {
            EmptyGames()
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(ZyneSpace.cardGap)) {
                items(games, key = { it.packageName }) { game ->
                    GameCard(game = game, onStart = { onStart(game) }, onOptions = { onOpenGame(game) })
                }
            }
        }
    }
}

@Composable
private fun DevicePills(devices: DeviceState) {
    Row(horizontalArrangement = Arrangement.spacedBy(ZyneSpace.sm), verticalAlignment = Alignment.CenterVertically) {
        DevicePill("Mouse", devices.mouse)
        DevicePill("Keyboard", devices.keyboard)
    }
}

@Composable
private fun DevicePill(name: String, connected: Boolean) {
    val state = if (connected) "terhubung" else "belum terhubung"
    Pill(
        container = Zyne.colors.surface,
        description = "$name, $state",
    ) {
        Box(
            Modifier
                .size(8.dp)
                .clip(ZyneShape(ZyneRadius.pill))
                .background(if (connected) Zyne.colors.accent else Zyne.colors.textDisabled)
        )
        ZText("$name: $state", style = ZyneType.label, color = if (connected) Zyne.colors.accent else Zyne.colors.textMuted)
    }
}

@Composable
private fun GameCard(game: Game, onStart: () -> Unit, onOptions: () -> Unit) {
    val shape = ZyneShape(ZyneRadius.card)
    val context = androidx.compose.ui.platform.LocalContext.current
    val icon = remember(game.packageName) { loadAppIcon(context, game.packageName) }
    Row(
        modifier = Modifier
            .width(360.dp)
            .background(Zyne.colors.accentContainer, shape)
            .padding(ZyneSpace.lg),
        horizontalArrangement = Arrangement.spacedBy(ZyneSpace.lg),
    ) {
        Box(
            modifier = Modifier.size(104.dp).clip(ZyneShape(ZyneRadius.chip)).background(Zyne.colors.surface),
            contentAlignment = Alignment.Center,
        ) {
            if (icon != null) {
                androidx.compose.foundation.Image(bitmap = icon, contentDescription = null, modifier = Modifier.fillMaxSize())
            } else {
                ZText(game.name.take(1).uppercase(), style = ZyneType.display, color = Zyne.colors.accent)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(ZyneSpace.xs), modifier = Modifier.weight(1f)) {
            ZText(game.name, style = ZyneType.display, maxLines = 1)
            ZText("Atur tombol sendiri", style = ZyneType.label, color = Zyne.colors.textMuted)
            Row(Modifier.padding(top = ZyneSpace.sm).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ZyneSpace.sm)) {
                Box(
                    modifier = Modifier.weight(1f).height(40.dp)
                        .zClickable(ZyneShape(ZyneRadius.chip), label = "Main ${game.name}", onClick = onStart)
                        .background(Zyne.colors.accent),
                    contentAlignment = Alignment.Center,
                ) { ZText("Main", style = ZyneType.label, color = Zyne.colors.onAccent) }
                Box(
                    modifier = Modifier.height(40.dp).width(72.dp)
                        .zClickable(ZyneShape(ZyneRadius.chip), label = "Opsi ${game.name}", onClick = onOptions)
                        .background(Zyne.colors.surface),
                    contentAlignment = Alignment.Center,
                ) { ZText("Atur", style = ZyneType.label) }
            }
        }
    }
}

private fun loadAppIcon(context: android.content.Context, pkg: String): androidx.compose.ui.graphics.ImageBitmap? = try {
    val d = context.packageManager.getApplicationIcon(pkg)
    val bmp = d.toBitmap(256, 256)
    bmp.asImageBitmap()
} catch (_: Throwable) {
    null
}

@Composable
private fun EmptyGames() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        ZText(
            "Belum ada game. Ketuk \"Daftarkan game\" untuk menambah.",
            color = Zyne.colors.textMuted,
        )
    }
}
