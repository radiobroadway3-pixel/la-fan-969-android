package ar.comunicarte.lafan969.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val IceBgTop = Color(0xFFDDE3EC)
val IceBgMid = Color(0xFFE9EDF3)
val IceBgBottom = Color(0xFFDFE4ED)
val FrostedSurface = Color(0xCCFFFFFF)
val FrostedStrong = Color(0xE8F4F7FB)
val FrostedBorder = Color(0x160F172A)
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
    cornerRadius: Int = 20,
    borderColor: Color = FrostedBorder,
    backgroundColor: Color = FrostedSurface,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius.dp),
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 0.dp
    ) {
        content()
    }
}

@Composable
fun FrostedSegmentedControl(
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(50),
        color = Color(0x99FFFFFF),
        border = BorderStroke(1.dp, FrostedBorder),
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items.forEachIndexed { index, label ->
                val selected = index == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .background(if (selected) Color.White else Color.Transparent)
                        .clickable { onSelect(index) }
                        .padding(vertical = 8.dp, horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) InkPrimary else SlateMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
