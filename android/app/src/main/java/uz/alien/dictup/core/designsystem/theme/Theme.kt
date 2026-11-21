package uz.alien.dictup.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.RippleConfiguration
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.unit.dp

/** Eski `shapes.xml` dagi burchaklar. */
object AppShapes {
    val Corner6 = RoundedCornerShape(6.dp)
    val Corner8 = RoundedCornerShape(8.dp)
    val Corner10 = RoundedCornerShape(10.dp)
    val Corner12 = RoundedCornerShape(12.dp)
    val Corner16 = RoundedCornerShape(16.dp)
    val Corner18 = RoundedCornerShape(18.dp)
    val Corner20 = RoundedCornerShape(20.dp)
    val Corner24 = RoundedCornerShape(24.dp)
    val Circle = RoundedCornerShape(50)
}

object AppTheme {
    val colors: AppColors
        @Composable @ReadOnlyComposable get() = LocalAppColors.current
}

/**
 * Ilova temasi. Ranglar [AppTheme.colors] orqali olinadi. Material komponentlari (switch va h.k.)
 * eski `Theme.Words` dagidek ilova palitrasidan foydalanadi.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkAppColors else LightAppColors
    val scheme = if (darkTheme) darkColorScheme() else lightColorScheme()
    val colorScheme = scheme.copy(
        primary = colors.primary,
        onPrimary = AppPalette.White,
        secondary = colors.secondary,
        onSecondary = AppPalette.White,
        background = colors.mainBackground,
        onBackground = colors.primaryText,
        surface = colors.background,
        onSurface = colors.primaryText,
        surfaceContainerHighest = colors.innerBackground,
        outline = colors.textNoBackground,
    )
    CompositionLocalProvider(LocalAppColors provides colors) {
        MaterialTheme(colorScheme = colorScheme, typography = AppTypography) {
            CompositionLocalProvider(
                LocalTextStyle provides BaseTextStyle,
                LocalContentColor provides colors.primaryText,
                LocalRippleConfiguration provides appRippleConfiguration(colors),
                content = content,
            )
        }
    }
}

/**
 * Eski `ripple` drawable'lar `@color/background_ripple` bilan chizilgan: rang shaffofligi bilan birga.
 */
@OptIn(ExperimentalMaterial3Api::class)
private fun appRippleConfiguration(colors: AppColors): RippleConfiguration {
    val alpha = colors.backgroundRipple.alpha
    return RippleConfiguration(
        color = colors.backgroundRipple.copy(alpha = 1f),
        rippleAlpha = RippleAlpha(
            draggedAlpha = alpha,
            focusedAlpha = alpha,
            hoveredAlpha = alpha,
            pressedAlpha = alpha,
        ),
    )
}
