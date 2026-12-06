package app.zyne.mouse.ui.theme

import android.os.Build
import android.provider.Settings
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Nilai berasal dari replica/design/tokens.json. Ganti nilai lewat replica-brand, bukan di komponen.
@Immutable
data class ZyneColors(
    val bg: Color = Color(0xFF0A0C14),
    val surface: Color = Color(0xFF171B2A),
    val surfaceInset: Color = Color(0xFF10131E),
    val border: Color = Color(0xFF2A2F45),
    val text: Color = Color(0xFFECEEFA),
    val textMuted: Color = Color(0xFF9AA0BB),
    val textDisabled: Color = Color(0xFF7A8099),
    val accent: Color = Color(0xFF8B7CFF),
    val onAccent: Color = Color(0xFF0A0C14),
    val amber: Color = Color(0xFFFFB347),
    val amberContainer: Color = Color(0xFF33260F),
    val primaryContainer: Color = Color(0xFF3B3290),
    val accentContainer: Color = Color(0xFF241F55),
    val statusOkBg: Color = Color(0xFF123A2A),
    val statusOkText: Color = Color(0xFF4ADE80),
    val danger: Color = Color(0xFFFF7D8D),
    val warning: Color = Color(0xFFFFB347),
    val scrim: Color = Color(0x8C000000),
)

val LocalZyneColors = staticCompositionLocalOf { ZyneColors() }

object Zyne {
    val colors: ZyneColors
        @Composable @ReadOnlyComposable get() = LocalZyneColors.current
}

object ZyneSpace {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val screenMargin = 36.dp
    val rowHeight = 48.dp
    val touchMin = 48.dp
    val cardGap = 12.dp
    val cardPadding = 12.dp
}

object ZyneRadius {
    val pill = 6.dp
    val chip = 14.dp
    val button = 18.dp
    val card = 15.dp
    val dialog = 20.dp
}

object ZyneType {
    val display = TextStyle(fontSize = 23.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold)
    val title = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold)
    val price = TextStyle(fontSize = 18.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold)
    val body = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium)
    val label = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium)
    val caption = TextStyle(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Normal)
}

object ZyneMotion {
    const val SCREEN_MS = 320
    const val DIALOG_MS = 280
    const val MICRO_MS = 120
    const val REDUCED_MS = 80
    val easing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)
    val screenBlur: Dp = 16.dp
    val dialogBackdropBlur: Dp = 12.dp
    const val SLIDE_OFFSET_PX = 24
}

/** Bentuk khas Zyne: dua sudut dipotong miring (kiri atas dan kanan bawah). */
fun ZyneShape(r: Dp): CutCornerShape = CutCornerShape(topStart = r * 0.7f, topEnd = 0.dp, bottomEnd = r * 0.7f, bottomStart = 0.dp)

private val ZyneShapes = Shapes(
    small = ZyneShape(ZyneRadius.chip),
    medium = ZyneShape(ZyneRadius.card),
    large = ZyneShape(ZyneRadius.dialog),
)

@Composable
fun ZyneTheme(content: @Composable () -> Unit) {
    val z = ZyneColors()
    val scheme = darkColorScheme(
        background = z.bg,
        surface = z.surface,
        onSurface = z.text,
        onBackground = z.text,
        primary = z.accent,
        onPrimary = z.onAccent,
        primaryContainer = z.primaryContainer,
        onPrimaryContainer = z.text,
        secondaryContainer = z.accentContainer,
        onSecondaryContainer = z.text,
        outline = z.border,
        error = z.danger,
        scrim = z.scrim,
    )
    CompositionLocalProvider(LocalZyneColors provides z) {
        MaterialTheme(colorScheme = scheme, shapes = ZyneShapes, content = content)
    }
}

/** Blur hanya aktif di Android 12+ (API 31). Di bawah itu tidak melakukan apa-apa. */
fun Modifier.zyneBlur(radius: Dp): Modifier =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && radius > 0.dp)
        this.blur(radius, BlurredEdgeTreatment.Unbounded)
    else this

/** Mengikuti "Hapus animasi" Android: skala animasi 0 berarti tanpa gerak dan tanpa blur. */
@Composable
fun rememberReduceMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
}

fun screenEnter(reduce: Boolean, forward: Boolean): EnterTransition =
    if (reduce) fadeIn(tween(ZyneMotion.REDUCED_MS)) else
        fadeIn(tween(ZyneMotion.SCREEN_MS, easing = ZyneMotion.easing)) +
            slideInHorizontally(tween(ZyneMotion.SCREEN_MS, easing = ZyneMotion.easing)) {
                if (forward) ZyneMotion.SLIDE_OFFSET_PX else -ZyneMotion.SLIDE_OFFSET_PX
            }

fun screenExit(reduce: Boolean, forward: Boolean): ExitTransition =
    if (reduce) fadeOut(tween(ZyneMotion.REDUCED_MS)) else
        fadeOut(tween(ZyneMotion.SCREEN_MS, easing = ZyneMotion.easing)) +
            slideOutHorizontally(tween(ZyneMotion.SCREEN_MS, easing = ZyneMotion.easing)) {
                if (forward) -ZyneMotion.SLIDE_OFFSET_PX else ZyneMotion.SLIDE_OFFSET_PX
            }

fun dialogEnter(reduce: Boolean): EnterTransition =
    if (reduce) fadeIn(tween(ZyneMotion.REDUCED_MS)) else
        fadeIn(tween(ZyneMotion.DIALOG_MS, easing = ZyneMotion.easing)) +
            scaleIn(tween(ZyneMotion.DIALOG_MS, easing = ZyneMotion.easing), initialScale = 0.96f)
