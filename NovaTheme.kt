package com.novadesk.coreui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novadesk.coremodel.*

data class NovaDesignTokens(
    val isDark: Boolean,
    val accent: Color,
    val panelSurface: Color,
    val windowSurface: Color,
    val titleBarSurface: Color,
    val borderSubtle: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val enableEffects: Boolean,
    val enableAnimations: Boolean,
    val cornerRadius: Dp = 14.dp
)

val LocalNovaTokens = staticCompositionLocalOf {
    NovaDesignTokens(
        isDark = true,
        accent = Color(0xFF0078D4),
        panelSurface = Color(0xD91A1F2B),
        windowSurface = Color(0xF2151922),
        titleBarSurface = Color(0xFF1E2430),
        borderSubtle = Color(0x33FFFFFF),
        textPrimary = Color(0xFFF3F6FC),
        textSecondary = Color(0xFFA0AEC0),
        enableEffects = true,
        enableAnimations = true
    )
}

@Composable
fun NovaDeskTheme(
    prefs: DesktopPreferences,
    content: @Composable () -> Unit
) {
    val accent = Color(prefs.accentColor.hex)
    val effectiveEffects = prefs.enableBlurEffects && prefs.powerMode != PowerMode.POWER_SAVER
    val effectiveAnimations = prefs.enableAnimations && prefs.powerMode != PowerMode.POWER_SAVER
    val alpha = prefs.panelOpacity.coerceIn(0.65f, 0.98f)

    val tokens = if (prefs.isDarkTheme) {
        NovaDesignTokens(
            isDark = true,
            accent = accent,
            panelSurface = Color(0xFF161B26).copy(alpha = alpha),
            windowSurface = Color(0xFF131722).copy(alpha = (alpha + 0.08f).coerceAtMost(0.98f)),
            titleBarSurface = Color(0xFF1C2230),
            borderSubtle = Color.White.copy(alpha = 0.14f),
            textPrimary = Color(0xFFF4F7FB),
            textSecondary = Color(0xFF9AA7BD),
            enableEffects = effectiveEffects,
            enableAnimations = effectiveAnimations
        )
    } else {
        NovaDesignTokens(
            isDark = false,
            accent = accent,
            panelSurface = Color(0xFFF3F6FA).copy(alpha = alpha),
            windowSurface = Color(0xFFFAFBFD).copy(alpha = (alpha + 0.08f).coerceAtMost(0.99f)),
            titleBarSurface = Color(0xFFE9EEF5),
            borderSubtle = Color.Black.copy(alpha = 0.12f),
            textPrimary = Color(0xFF141821),
            textSecondary = Color(0xFF526075),
            enableEffects = effectiveEffects,
            enableAnimations = effectiveAnimations
        )
    }

    val colorScheme = if (prefs.isDarkTheme) {
        darkColorScheme(
            primary = accent,
            secondary = accent.copy(alpha = 0.8f),
            background = Color(0xFF0E1118),
            surface = Color(0xFF161B26),
            onPrimary = Color.White,
            onBackground = Color(0xFFF4F7FB),
            onSurface = Color(0xFFF4F7FB)
        )
    } else {
        lightColorScheme(
            primary = accent,
            secondary = accent.copy(alpha = 0.8f),
            background = Color(0xFFEFF3F8),
            surface = Color(0xFFFFFFFF),
            onPrimary = Color.White,
            onBackground = Color(0xFF141821),
            onSurface = Color(0xFF141821)
        )
    }

    val scale = prefs.fontScale.coerceIn(0.85f, 1.3f)
    val typography = Typography(
        headlineSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = (20 * scale).sp),
        titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = (15 * scale).sp),
        bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = (13.5 * scale).sp),
        bodySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = (12 * scale).sp),
        labelMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = (12 * scale).sp)
    )

    CompositionLocalProvider(LocalNovaTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content
        )
    }
}

@Composable
fun FluentSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp),
    color: Color = LocalNovaTokens.current.panelSurface,
    elevation: Dp = 8.dp,
    border: BorderStroke? = BorderStroke(1.dp, LocalNovaTokens.current.borderSubtle),
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalNovaTokens.current
    val actualElevation = if (tokens.enableEffects) elevation else 1.dp
    Box(
        modifier = modifier
            .shadow(actualElevation, shape, clip = false)
            .clip(shape)
            .background(color)
            .then(if (border != null) Modifier.border(border, shape) else Modifier),
        content = content
    )
}

@Composable
fun NovaWallpaperCanvas(
    preset: WallpaperPreset,
    accent: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        when (preset) {
            WallpaperPreset.FLUENT_BLOOM -> {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = if (isDark) listOf(Color(0xFF0A1224), Color(0xFF102447), Color(0xFF0B1528))
                        else listOf(Color(0xFFD9E8FA), Color(0xFFBFD9F8), Color(0xFFE7F0FD))
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.55f), Color.Transparent),
                        center = Offset(w * 0.55f, h * 0.48f),
                        radius = w * 0.45f
                    ),
                    radius = w * 0.45f,
                    center = Offset(w * 0.55f, h * 0.48f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF38BDF8).copy(alpha = 0.35f), Color.Transparent),
                        center = Offset(w * 0.32f, h * 0.62f),
                        radius = w * 0.35f
                    ),
                    radius = w * 0.35f,
                    center = Offset(w * 0.32f, h * 0.62f)
                )
            }
            WallpaperPreset.SEQUOIA_DUSK -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF1A103C), Color(0xFF4A1D5E), Color(0xFFB84A58), Color(0xFFF2994A))
                    )
                )
            }
            WallpaperPreset.ARCTIC_GLASS -> {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF0F2027), Color(0xFF203A43), Color(0xFF2C5364))
                    )
                )
            }
            WallpaperPreset.MIDNIGHT_AURORA -> {
                drawRect(Color(0xFF070B14))
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF10B981).copy(alpha = 0.35f), Color.Transparent),
                        center = Offset(w * 0.25f, h * 0.3f),
                        radius = w * 0.5f
                    ),
                    radius = w * 0.5f,
                    center = Offset(w * 0.25f, h * 0.3f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF6366F1).copy(alpha = 0.4f), Color.Transparent),
                        center = Offset(w * 0.75f, h * 0.7f),
                        radius = w * 0.5f
                    ),
                    radius = w * 0.5f,
                    center = Offset(w * 0.75f, h * 0.7f)
                )
            }
            WallpaperPreset.MINIMAL_SLATE -> {
                drawRect(if (isDark) Color(0xFF141820) else Color(0xFFE2E8F0))
            }
        }
    }
}

fun iconForApp(appId: String): Pair<ImageVector, Color> {
    return when (BuiltInAppId.fromId(appId)) {
        BuiltInAppId.FILE_EXPLORER -> Icons.Rounded.FolderOpen to Color(0xFFF59E0B)
        BuiltInAppId.BROWSER -> Icons.Rounded.Public to Color(0xFF0EA5E9)
        BuiltInAppId.CALCULATOR -> Icons.Rounded.Calculate to Color(0xFF10B981)
        BuiltInAppId.NOTEPAD -> Icons.Rounded.EditNote to Color(0xFF3B82F6)
        BuiltInAppId.TEXT_EDITOR -> Icons.Rounded.Code to Color(0xFF8B5CF6)
        BuiltInAppId.CALENDAR -> Icons.Rounded.CalendarMonth to Color(0xFFEF4444)
        BuiltInAppId.CLOCK -> Icons.Rounded.Schedule to Color(0xFF06B6D4)
        BuiltInAppId.IMAGE_VIEWER -> Icons.Rounded.PhotoLibrary to Color(0xFFEC4899)
        BuiltInAppId.PDF_READER -> Icons.Rounded.PictureAsPdf to Color(0xFFDC2626)
        BuiltInAppId.TASK_MANAGER -> Icons.Rounded.Insights to Color(0xFF14B8A6)
        BuiltInAppId.TERMINAL -> Icons.Rounded.Terminal to Color(0xFF334155)
        BuiltInAppId.SETTINGS -> Icons.Rounded.Settings to Color(0xFF64748B)
        BuiltInAppId.STORE -> Icons.Rounded.ShoppingBag to Color(0xFF2563EB)
        BuiltInAppId.DOWNLOADS -> Icons.Rounded.Download to Color(0xFF0284C7)
        BuiltInAppId.ARCHIVE_MANAGER -> Icons.Rounded.FolderZip to Color(0xFFD97706)
        BuiltInAppId.MEDIA_PLAYER -> Icons.Rounded.PlayCircleFilled to Color(0xFFF97316)
        BuiltInAppId.REMOTE_WINDOWS -> Icons.Rounded.DesktopWindows to Color(0xFF0078D4)
        BuiltInAppId.SECURITY_CENTER -> Icons.Rounded.VerifiedUser to Color(0xFF16A34A)
        BuiltInAppId.WORKSPACES -> Icons.Rounded.ViewQuilt to Color(0xFF7C3AED)
        BuiltInAppId.UPDATES -> Icons.Rounded.SystemUpdate to Color(0xFF4F46E5)
        null -> Icons.Rounded.Apps to Color(0xFF6366F1)
    }
}
