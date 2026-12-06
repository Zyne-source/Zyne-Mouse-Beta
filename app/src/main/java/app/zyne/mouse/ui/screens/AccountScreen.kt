package app.zyne.mouse.ui.screens

import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.zyne.mouse.data.Plan
import app.zyne.mouse.data.ZyneRepository
import app.zyne.mouse.ui.components.InfoRow
import app.zyne.mouse.ui.components.ZButton
import app.zyne.mouse.ui.components.ZCard
import app.zyne.mouse.ui.components.ZText
import app.zyne.mouse.ui.components.zClickable
import app.zyne.mouse.ui.theme.Zyne
import app.zyne.mouse.ui.theme.ZyneRadius
import app.zyne.mouse.ui.theme.ZyneShape
import app.zyne.mouse.ui.theme.ZyneSpace
import app.zyne.mouse.ui.theme.ZyneType
import java.text.NumberFormat
import java.util.Locale

private val BENEFITS = listOf(
    "Tanpa iklan",
    "Kredit tanpa batas",
    "Mode input Virtual dan Hybrid",
    "Interval tap hingga 1 ms",
    "Makro (segera)",
)

private fun rupiah(value: Int): String =
    "Rp" + NumberFormat.getIntegerInstance(Locale("id", "ID")).format(value)

/** S04: profil, perangkat, dan paket premium. */
@Composable
fun AccountScreen(repo: ZyneRepository, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val account by repo.account.collectAsState()
    var selected by remember { mutableIntStateOf(0) }

    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = ZyneSpace.screenMargin),
        horizontalArrangement = Arrangement.spacedBy(ZyneSpace.cardGap),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(ZyneSpace.cardGap),
        ) {
            ZCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ZyneSpace.md)) {
                    Box(
                        Modifier.size(48.dp).clip(CircleShape).background(Zyne.colors.accentContainer),
                        contentAlignment = Alignment.Center,
                    ) { ZText("Z", style = ZyneType.title, color = Zyne.colors.accent) }
                    Column {
                        ZText("user-${account.shortId}", style = ZyneType.title, color = Zyne.colors.accent, maxLines = 1)
                        ZText(if (account.isPremium) "Zyne Premium" else "Zyne Free", style = ZyneType.label)
                    }
                }
            }
            ZCard(title = "LISENSI") {
                ZText(
                    if (account.isPremium) "Premium aktif." else "Akun gratis. Ambil premium untuk membuka semua fitur.",
                    color = Zyne.colors.textMuted,
                )
            }
            ZCard(title = "PERANGKAT") {
                InfoRow("Model", Build.MODEL)
                InfoRow("Android", "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
                InfoRow("ABI", Build.SUPPORTED_ABIS.firstOrNull() ?: "-")
            }
        }

        Column(
            modifier = Modifier
                .weight(2f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(ZyneSpace.cardGap),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ZyneSpace.cardGap)) {
                repo.plans.forEachIndexed { index, plan ->
                    PlanCard(
                        plan = plan,
                        selected = index == selected,
                        onSelect = { selected = index },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            ZCard {
                BENEFITS.forEach { text ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(ZyneSpace.md),
                        modifier = Modifier.padding(vertical = ZyneSpace.xs),
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, tint = Zyne.colors.accent, modifier = Modifier.size(18.dp))
                        ZText(text)
                    }
                }
            }
            ZButton(
                text = if (account.isPremium) "Premium aktif" else "Ambil premium",
                enabled = !account.isPremium,
                onClick = {
                    repo.purchase(repo.plans[selected])
                    Toast.makeText(context, "Mode contoh: pembayaran belum tersambung.", Toast.LENGTH_SHORT).show()
                },
            )
            ZText(
                "Mode contoh: tombol ini hanya mengaktifkan premium di perangkat ini. Pembayaran Google Play menyusul.",
                style = ZyneType.caption,
                color = Zyne.colors.warning,
            )
        }
    }
}

@Composable
private fun PlanCard(plan: Plan, selected: Boolean, onSelect: () -> Unit, modifier: Modifier = Modifier) {
    val shape = ZyneShape(ZyneRadius.card)
    val borderColor = if (selected) Zyne.colors.text else Zyne.colors.border
    val description = "${plan.title}, ${rupiah(plan.priceIdr)}" + if (selected) ", dipilih" else ""
    Column(
        modifier = modifier
            .semantics { contentDescription = description; role = Role.RadioButton; this.selected = selected }
            .zClickable(shape, role = Role.RadioButton, onClick = onSelect)
            .background(Zyne.colors.surface)
            .border(2.dp, borderColor, shape)
            .padding(ZyneSpace.md),
        verticalArrangement = Arrangement.spacedBy(ZyneSpace.xs),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ZyneSpace.sm)) {
            ZText(plan.title, style = ZyneType.label, color = Zyne.colors.textMuted)
            if (plan.badge != null) {
                ZText(
                    plan.badge,
                    style = ZyneType.caption,
                    color = Zyne.colors.onAccent,
                    modifier = Modifier
                        .clip(ZyneShape(ZyneRadius.pill))
                        .background(Zyne.colors.accent)
                        .padding(horizontal = ZyneSpace.sm, vertical = 2.dp),
                )
            }
        }
        ZText(rupiah(plan.priceIdr), style = ZyneType.price)
        ZText("~ ${rupiah(plan.perMonthIdr)} / bulan", style = ZyneType.caption, color = Zyne.colors.textMuted)
    }
}
