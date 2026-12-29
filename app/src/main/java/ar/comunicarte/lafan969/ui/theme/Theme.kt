package ar.comunicarte.lafan969.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val IceBgTop = Color(0xFFDDE3EC)
val IceBgMid = Color(0xFFE9EDF3)
val IceBgBottom = Color(0xFFDFE4ED)
val FrostedSurface = Color(0xB8FFFFFF)
val FrostedStrong = Color(0xD6F4F7FB)
val FrostedBorder = Color(0x180F172A)
val CrimsonAccent = Color(0xFFD91B3E)
val InkPrimary = Color(0xFF0F172A)
val SlateMuted = Color(0xFF475569)

// Paleta Modo Conducción (Oscuro alto contraste)
val DriveBg = Color(0xFF0A0C10)
val DriveSurface = Color(0xFF151821)
val DriveText = Color(0xFFF4F5F7)

@Composable
fun LaFanTheme(content: @Composable () -> Unit) {
    val colorScheme = lightColorScheme(
        primary = CrimsonAccent,
        onPrimary = Color.White,
        background = IceBgMid,
        surface = FrostedSurface,
        onBackground = InkPrimary,
        onSurface = InkPrimary
    )
    MaterialTheme(colorScheme = colorScheme, content = content)
}

@Composable
fun FrostedCard(
    modifier: Modifier = Modifier,
    cornerRadius: Int = 22,
    borderColor: Color = FrostedBorder,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius.dp),
        color = FrostedSurface,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 2.dp
    ) {
        content()
    }
}
