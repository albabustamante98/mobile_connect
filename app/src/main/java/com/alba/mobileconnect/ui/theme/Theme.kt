package com.alba.mobileconnect.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Colores que usarán automáticamente los componentes de Material 3
private val PaletaMobileConnect = lightColorScheme(
    primary = Magenta,
    onPrimary = Color.White,
    secondary = Coral,
    onSecondary = Color.White,
    tertiary = Morado,
    onTertiary = Color.White,
    background = FondoClaro,
    onBackground = TextoPrincipal,
    surface = Color.White,
    onSurface = TextoPrincipal,
    onSurfaceVariant = TextoSecundario,
    outline = BordeCampo
)

@Composable
fun MobileConnectTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = PaletaMobileConnect,
        typography = Typography,
        content = content
    )
}