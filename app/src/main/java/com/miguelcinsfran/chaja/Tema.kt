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

@Composable
fun ChajaTheme(content: @Composable () -> Unit) {
    // Esquema claro fijo, sin color dinámico. Los roles sin valor propio en la
    // paleta toman valores derivados de ella, nunca el morado de Material por
    // defecto; el terciario queda en los mismos tonos que el primario.
    val esquema = lightColorScheme(
        primary = Color(Paleta.Primario),
        onPrimary = Color(Paleta.SobrePrimario),
        primaryContainer = Color(Paleta.ContenedorSecundario),
        onPrimaryContainer = Color(Paleta.SobreSuperficie),
        inversePrimary = Color(Paleta.ContenedorSecundario),
        secondary = Color(Paleta.Primario),
        onSecondary = Color(Paleta.SobrePrimario),
        secondaryContainer = Color(Paleta.ContenedorSecundario),
        onSecondaryContainer = Color(Paleta.SobreContenedorSecundario),
        tertiary = Color(Paleta.Primario),
        onTertiary = Color(Paleta.SobrePrimario),
        tertiaryContainer = Color(Paleta.ContenedorSecundario),
        onTertiaryContainer = Color(Paleta.SobreSuperficie),
        background = Color(Paleta.Fondo),
        onBackground = Color(Paleta.SobreSuperficie),
        surface = Color(Paleta.Superficie),
        onSurface = Color(Paleta.SobreSuperficie),
        surfaceVariant = Color(Paleta.Fondo),
        onSurfaceVariant = Color(Paleta.SobreSuperficieVariante),
        surfaceTint = Color(Paleta.Superficie),
        inverseSurface = Color(Paleta.SobreSuperficie),
        inverseOnSurface = Color(Paleta.Superficie),
        error = Color(Paleta.Error),
        onError = Color(Paleta.SobreError),
        errorContainer = Color(Paleta.Fondo),
        onErrorContainer = Color(Paleta.Error),
        outline = Color(Paleta.Contorno),
        outlineVariant = Color(Paleta.ContornoVariante),
        scrim = Color(Paleta.SobreSuperficie),
        surfaceContainer = Color(Paleta.Superficie),
        surfaceContainerHigh = Color(Paleta.Fondo),
        surfaceContainerHighest = Color(Paleta.Fondo),
        surfaceContainerLow = Color(Paleta.Superficie),
        surfaceContainerLowest = Color(Paleta.Superficie)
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
