package com.zabletmist.gestortiempo.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp

@Immutable
class Paleta(
    val oscuro: Boolean,
    val fondo: Color,
    val superficie: Color,
    val superficieAlta: Color,
    val texto: Color,
    val tenue: Color,
    val morado: Color,
    val acento: Color,
    val peligro: Color,
    val bien: Color,
)

val DegradadoHero = Brush.linearGradient(
    colors = listOf(Color(0xFF5A00B8), Color(0xFF8000EA), Color(0xFFB65DFF)),
)

val PaletaOscura = Paleta(
    oscuro = true,
    fondo = Color(0xFF0F0F14),
    superficie = Color(0xFF1A1A22),
    superficieAlta = Color(0xFF24242E),
    texto = Color(0xFFEBEBF2),
    tenue = Color(0xFF9A9AA8),
    morado = Color(0xFF8000EA),
    acento = Color(0xFFB65DFF),
    peligro = Color(0xFFFF6B74),
    bien = Color(0xFF4CD08A),
)

/** Tema claro de alto contraste: texto casi negro sobre blanco. */
val PaletaClara = Paleta(
    oscuro = false,
    fondo = Color(0xFFFFFFFF),
    superficie = Color(0xFFF3EFF8),
    superficieAlta = Color(0xFFE4DCEF),
    texto = Color(0xFF0B0812),
    tenue = Color(0xFF4B4558),
    morado = Color(0xFF6A00CC),
    acento = Color(0xFF5A00B0),
    peligro = Color(0xFFB3001B),
    bien = Color(0xFF11703D),
)

val LocalPaleta = staticCompositionLocalOf { PaletaOscura }

/** Acceso corto a los colores del tema actual: P.fondo, P.acento, etc. */
object P {
    val fondo: Color @Composable @ReadOnlyComposable get() = LocalPaleta.current.fondo
    val superficie: Color @Composable @ReadOnlyComposable get() = LocalPaleta.current.superficie
    val superficieAlta: Color @Composable @ReadOnlyComposable get() = LocalPaleta.current.superficieAlta
    val texto: Color @Composable @ReadOnlyComposable get() = LocalPaleta.current.texto
    val tenue: Color @Composable @ReadOnlyComposable get() = LocalPaleta.current.tenue
    val morado: Color @Composable @ReadOnlyComposable get() = LocalPaleta.current.morado
    val acento: Color @Composable @ReadOnlyComposable get() = LocalPaleta.current.acento
    val peligro: Color @Composable @ReadOnlyComposable get() = LocalPaleta.current.peligro
    val bien: Color @Composable @ReadOnlyComposable get() = LocalPaleta.current.bien
}

/** Multiplicadores del tamaño de letra elegido dentro de la app (se suman al del sistema). */
val ESCALAS = listOf(1.0f, 1.15f, 1.3f)

// Letras grandes por defecto (pensado para vista cansada).
private val Tipografia = Typography(
    headlineMedium = TextStyle(fontSize = 32.sp, lineHeight = 40.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 20.sp, lineHeight = 28.sp),
    bodyMedium = TextStyle(fontSize = 18.sp, lineHeight = 26.sp),
    bodySmall = TextStyle(fontSize = 17.sp, lineHeight = 24.sp),
    labelLarge = TextStyle(fontSize = 19.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold),
)

@Composable
fun TemaGestor(oscuro: Boolean, escala: Float, contenido: @Composable () -> Unit) {
    val p = if (oscuro) PaletaOscura else PaletaClara
    val esquema = if (oscuro) {
        darkColorScheme(
            primary = p.morado, onPrimary = Color.White,
            background = p.fondo, onBackground = p.texto,
            surface = p.superficie, onSurface = p.texto,
            surfaceVariant = p.superficieAlta, onSurfaceVariant = p.tenue,
            error = p.peligro,
        )
    } else {
        lightColorScheme(
            primary = p.morado, onPrimary = Color.White,
            background = p.fondo, onBackground = p.texto,
            surface = p.superficie, onSurface = p.texto,
            surfaceVariant = p.superficieAlta, onSurfaceVariant = p.tenue,
            error = p.peligro,
        )
    }
    val d = LocalDensity.current
    CompositionLocalProvider(
        LocalPaleta provides p,
        LocalDensity provides Density(d.density, (d.fontScale * escala).coerceAtMost(2.0f)),
    ) {
        MaterialTheme(colorScheme = esquema, typography = Tipografia, content = contenido)
    }
}
