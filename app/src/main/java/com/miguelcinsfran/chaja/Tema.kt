package com.miguelcinsfran.chaja

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight

// Valores ARGB de la paleta. Se declaran acá como constantes para que las
// pruebas de contraste los lean sin depender de Android.
object Paleta {
    const val Fondo: ULong = 0xFFEEF7FAu
    const val Superficie: ULong = 0xFFFFFFFFu
    const val SobreSuperficie: ULong = 0xFF1F252Bu
    const val SobreSuperficieVariante: ULong = 0xFF5B646Cu
    const val Primario: ULong = 0xFF146D6Au
    const val SobrePrimario: ULong = 0xFFFFFFFFu
    const val ContenedorSecundario: ULong = 0xFFC5F0E5u
    const val SobreContenedorSecundario: ULong = 0xFF1F252Bu
    const val Error: ULong = 0xFFAF2C23u
    const val SobreError: ULong = 0xFFFFFFFFu
    const val Contorno: ULong = 0xFF72787Fu
    const val ContornoVariante: ULong = 0xFFC8D5D0u
}

// Color(ULong) es el constructor empaquetado de Compose, que lee el espacio
// de color de los bits altos; la paleta guarda ARGB, así que se pasa a Long.
private fun colorArgb(argb: ULong): Color = Color(argb.toLong())

@Composable
fun ChajaTheme(content: @Composable () -> Unit) {
    // Esquema claro fijo, sin color dinámico. Los roles sin valor propio en la
    // paleta toman valores derivados de ella, nunca el morado de Material por
    // defecto; el terciario queda en los mismos tonos que el primario.
    val esquema = lightColorScheme(
        primary = colorArgb(Paleta.Primario),
        onPrimary = colorArgb(Paleta.SobrePrimario),
        primaryContainer = colorArgb(Paleta.ContenedorSecundario),
        onPrimaryContainer = colorArgb(Paleta.SobreSuperficie),
        inversePrimary = colorArgb(Paleta.ContenedorSecundario),
        secondary = colorArgb(Paleta.Primario),
        onSecondary = colorArgb(Paleta.SobrePrimario),
        secondaryContainer = colorArgb(Paleta.ContenedorSecundario),
        onSecondaryContainer = colorArgb(Paleta.SobreContenedorSecundario),
        tertiary = colorArgb(Paleta.Primario),
        onTertiary = colorArgb(Paleta.SobrePrimario),
        tertiaryContainer = colorArgb(Paleta.ContenedorSecundario),
        onTertiaryContainer = colorArgb(Paleta.SobreSuperficie),
        background = colorArgb(Paleta.Fondo),
        onBackground = colorArgb(Paleta.SobreSuperficie),
        surface = colorArgb(Paleta.Superficie),
        onSurface = colorArgb(Paleta.SobreSuperficie),
        surfaceVariant = colorArgb(Paleta.Fondo),
        onSurfaceVariant = colorArgb(Paleta.SobreSuperficieVariante),
        surfaceTint = colorArgb(Paleta.Superficie),
        inverseSurface = colorArgb(Paleta.SobreSuperficie),
        inverseOnSurface = colorArgb(Paleta.Superficie),
        error = colorArgb(Paleta.Error),
        onError = colorArgb(Paleta.SobreError),
        errorContainer = colorArgb(Paleta.Fondo),
        onErrorContainer = colorArgb(Paleta.Error),
        outline = colorArgb(Paleta.Contorno),
        outlineVariant = colorArgb(Paleta.ContornoVariante),
        scrim = colorArgb(Paleta.SobreSuperficie),
        surfaceContainer = colorArgb(Paleta.Superficie),
        surfaceContainerHigh = colorArgb(Paleta.Fondo),
        surfaceContainerHighest = colorArgb(Paleta.Fondo),
        surfaceContainerLow = colorArgb(Paleta.Superficie),
        surfaceContainerLowest = colorArgb(Paleta.Superficie)
    )

    // Tipografía del sistema, sin fuentes descargadas: cuerpo en peso regular
    // y títulos y etiquetas en peso medio, con los tamaños de Material.
    val tipografiaBase = Typography()
    val tipografia = Typography(
        headlineLarge = tipografiaBase.headlineLarge.copy(fontWeight = FontWeight.Medium),
        headlineMedium = tipografiaBase.headlineMedium.copy(fontWeight = FontWeight.Medium),
        headlineSmall = tipografiaBase.headlineSmall.copy(fontWeight = FontWeight.Medium),
        titleLarge = tipografiaBase.titleLarge.copy(fontWeight = FontWeight.Medium),
        titleMedium = tipografiaBase.titleMedium.copy(fontWeight = FontWeight.Medium),
        titleSmall = tipografiaBase.titleSmall.copy(fontWeight = FontWeight.Medium),
        labelLarge = tipografiaBase.labelLarge.copy(fontWeight = FontWeight.Medium),
        labelMedium = tipografiaBase.labelMedium.copy(fontWeight = FontWeight.Medium),
        labelSmall = tipografiaBase.labelSmall.copy(fontWeight = FontWeight.Medium)
    )

    MaterialTheme(colorScheme = esquema, typography = tipografia, content = content)
}
