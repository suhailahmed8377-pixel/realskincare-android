package realskincare.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF0E2920),
    onPrimary = Color(0xFFFBF9F6),
    primaryContainer = Color(0xFFD5EDE4),
    onPrimaryContainer = Color(0xFF0E2920),
    secondary = Color(0xFFB58A32),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF6E8C6),
    onSecondaryContainer = Color(0xFF3E2C07),
    background = Color(0xFFFBF9F6),
    onBackground = Color(0xFF141816),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF141816),
    surfaceVariant = Color(0xFFEDF1EE),
    onSurfaceVariant = Color(0xFF424B47),
    error = Color(0xFFB3261E),
    onError = Color.White,
)

@Composable
fun RealSkincareTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        content = content,
    )
}
