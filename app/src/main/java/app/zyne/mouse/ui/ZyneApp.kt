package app.zyne.mouse.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.zyne.mouse.ZyneViewModel
import app.zyne.mouse.data.Game
import app.zyne.mouse.ui.components.Pill
import app.zyne.mouse.ui.components.ZText
import app.zyne.mouse.ui.components.focusRing
import app.zyne.mouse.ui.screens.AccountScreen
import app.zyne.mouse.ui.screens.ExtraSettingsDialog
import app.zyne.mouse.ui.screens.GameDialog
import app.zyne.mouse.ui.screens.AppPickerDialog
import app.zyne.mouse.ui.screens.KeymapDialog
import app.zyne.mouse.ui.screens.HomeScreen
import app.zyne.mouse.ui.screens.InputSettingsDialog
import app.zyne.mouse.ui.screens.PremiumNoticeDialog
import app.zyne.mouse.ui.screens.SettingsScreen
import app.zyne.mouse.ui.theme.Zyne
import app.zyne.mouse.ui.theme.ZyneMotion
import app.zyne.mouse.ui.theme.ZyneRadius
import app.zyne.mouse.ui.theme.ZyneShape
import app.zyne.mouse.ui.theme.ZyneSpace
import app.zyne.mouse.ui.theme.ZyneType
import app.zyne.mouse.ui.theme.rememberReduceMotion
import app.zyne.mouse.ui.theme.screenEnter
import app.zyne.mouse.ui.theme.screenExit
import app.zyne.mouse.ui.theme.zyneBlur

enum class Tab(val label: String, val icon: ImageVector) {
    Main("Main", Icons.Filled.PlayArrow),
    Account("Akun", Icons.Filled.Person),
    Settings("Setelan", Icons.Filled.Settings),
}

sealed interface DialogKind {
    data class GameDetail(val game: Game) : DialogKind
    data class Keymap(val game: Game) : DialogKind
    data object Picker : DialogKind
    data object Input : DialogKind
    data object Extra : DialogKind
    data object PremiumNotice : DialogKind
}

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun ZyneApp(vm: ZyneViewModel) {
    val repo = vm.repo
    val context = LocalContext.current
    val account by repo.account.collectAsState()
    val reduce = rememberReduceMotion()

    var tab by rememberSaveable { mutableStateOf(Tab.Main) }
    var dialog by remember { mutableStateOf<DialogKind?>(null) }

    val backdropBlur by animateDpAsState(
        targetValue = if (dialog != null && !reduce) ZyneMotion.dialogBackdropBlur else 0.dp,
        animationSpec = tween(ZyneMotion.DIALOG_MS, easing = ZyneMotion.easing),
        label = "backdropBlur",
    )

    Box(Modifier.fillMaxSize().background(Zyne.colors.bg)) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .zyneBlur(backdropBlur),
        ) {
            NavRail(selected = tab, onSelect = { tab = it })
            Column(Modifier.weight(1f).fillMaxSize()) {
            Header(
                credits = account.credits,
                cap = account.creditCap,
                premium = account.isPremium,
                shortId = account.shortId,
                onAddCredit = {
                    if (account.isPremium) {
                        Toast.makeText(context, "Akun premium tidak memakai kredit.", Toast.LENGTH_SHORT).show()
                    } else {
                        val granted = repo.grantAdReward()
                        val msg = if (granted > 0) "Mode contoh: +$granted kredit dari iklan." else "Kredit sudah penuh."
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                },
            )

            Box(Modifier.weight(1f).fillMaxWidth()) {
                AnimatedContent(
                    targetState = tab,
                    transitionSpec = {
                        val forward = targetState.ordinal > initialState.ordinal
                        screenEnter(reduce, forward) togetherWith screenExit(reduce, forward)
                    },
                    label = "tabs",
                ) { current ->
                    // Blur 16 dp -> 0 saat masuk, 0 -> 16 dp saat keluar. Tanpa blur kalau gerak dikurangi.
                    val blur by transition.animateDp(
                        transitionSpec = { tween(ZyneMotion.SCREEN_MS, easing = ZyneMotion.easing) },
                        label = "screenBlur",
                    ) { state -> if (state == EnterExitState.Visible || reduce) 0.dp else ZyneMotion.screenBlur }

                    Box(Modifier.fillMaxSize().zyneBlur(blur)) {
                        when (current) {
                            Tab.Main -> HomeScreen(
                                repo = repo,
                                onOpenGame = { dialog = DialogKind.GameDetail(it) },
                                onStart = { g ->
                                    repo.startGame(g) { r ->
                                        if (r is app.zyne.mouse.data.StartResult.Refused) {
                                            Toast.makeText(context, r.reason, Toast.LENGTH_LONG).show()
                                        }
                                    }
                                },
                                onAddGame = { dialog = DialogKind.Picker },
                            )
                            Tab.Account -> AccountScreen(repo)
                            Tab.Settings -> SettingsScreen(
                                repo = repo,
                                onOpenExtra = { dialog = DialogKind.Extra },
                                onOpenInput = { dialog = DialogKind.Input },
                            )
                        }
                    }
                }
            }

            }
        }

        // Dialog berada di luar area yang dikaburkan.
        when (val d = dialog) {
            is DialogKind.GameDetail -> GameDialog(
                repo, d.game,
                onEditKeymap = { dialog = DialogKind.Keymap(d.game) },
                onDismiss = { dialog = null },
            )
            is DialogKind.Keymap -> KeymapDialog(repo, d.game, onDismiss = { dialog = DialogKind.GameDetail(d.game) })
            DialogKind.Picker -> AppPickerDialog(repo, onDismiss = { dialog = null })
            DialogKind.Input -> InputSettingsDialog(
                repo = repo,
                onLockedTap = { dialog = DialogKind.PremiumNotice },
                onDismiss = { dialog = null },
            )
            DialogKind.Extra -> ExtraSettingsDialog(repo, onDismiss = { dialog = null })
            DialogKind.PremiumNotice -> PremiumNoticeDialog(
                onSeePlans = {
                    dialog = null
                    tab = Tab.Account
                },
                onDismiss = { dialog = null },
            )
            null -> Unit
        }
    }
}

@Composable
private fun Header(
    credits: Int,
    cap: Int,
    premium: Boolean,
    shortId: String,
    onAddCredit: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ZyneSpace.screenMargin, vertical = ZyneSpace.sm),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ZText("Zyne Mouse", style = ZyneType.title, color = Zyne.colors.textMuted)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ZyneSpace.sm)) {
            Pill(
                container = Zyne.colors.amberContainer,
                description = if (premium) "Kredit tanpa batas" else "Kredit $credits dari $cap",
            ) {
                ZText(
                    if (premium) "Kredit tanpa batas" else "Kredit $credits / $cap",
                    style = ZyneType.label,
                    color = Zyne.colors.amber,
                )
            }
            Pill(
                container = Zyne.colors.accent,
                description = "Tambah kredit lewat iklan",
                onClick = onAddCredit,
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = Zyne.colors.onAccent, modifier = Modifier.size(16.dp))
            }
            Pill(container = Zyne.colors.primaryContainer, description = "ID akun $shortId") {
                ZText(shortId, style = ZyneType.label)
            }
        }
    }
}

@Composable
private fun NavRail(selected: Tab, onSelect: (Tab) -> Unit) {
    Column(
        modifier = Modifier.width(72.dp).fillMaxHeight().background(Zyne.colors.surfaceInset),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(ZyneSpace.xs),
    ) {
        Box(
            Modifier.padding(vertical = ZyneSpace.md).size(38.dp).clip(ZyneShape(ZyneRadius.chip)).background(Zyne.colors.accent),
            contentAlignment = Alignment.Center,
        ) { ZText("Z", style = ZyneType.display, color = Zyne.colors.onAccent) }
        Tab.entries.forEach { tab ->
            val isSelected = tab == selected
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .focusRing(androidx.compose.ui.graphics.RectangleShape)
                    .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(tab) })
                    .background(if (isSelected) Zyne.colors.accentContainer else Zyne.colors.surfaceInset),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(tab.icon, contentDescription = null, tint = if (isSelected) Zyne.colors.accent else Zyne.colors.textMuted, modifier = Modifier.size(20.dp))
                ZText(tab.label, style = ZyneType.caption, color = if (isSelected) Zyne.colors.text else Zyne.colors.textMuted)
            }
        }
    }
}
