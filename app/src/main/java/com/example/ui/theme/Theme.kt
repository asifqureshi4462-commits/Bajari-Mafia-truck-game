package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

// Official Bajari Mafia / Rajouri Truck Mafia Palette
val BajariGold = Color(0xFFF5B041)
val BajariAmber = Color(0xFFE67E22)
val MafiaCrimson = Color(0xFFD63031)
val AsphaltDark = Color(0xFF0E0D0C)
val AsphaltSurface = Color(0xFF191715)
val AsphaltElevated = Color(0xFF25221F)
val HighwaySteel = Color(0xFFC8D0D4)
val HighwayGo = Color(0xFF2ECC71)
val PoliceBlue = Color(0xFF3498DB)
val TextPrimary = Color(0xFFF7F7F5)
val TextMuted = Color(0xFFABA79F)

val DisplayFont = FontFamily(Font(R.font.chakra_petch, FontWeight.Bold))
val BodyFont = FontFamily(Font(R.font.inter, FontWeight.Normal))

private val RajouriColorScheme = darkColorScheme(
    primary = BajariGold,
    onPrimary = AsphaltDark,
    secondary = MafiaCrimson,
    onSecondary = Color.White,
    tertiary = HighwayGo,
    onTertiary = AsphaltDark,
    background = AsphaltDark,
    onBackground = TextPrimary,
    surface = AsphaltSurface,
    onSurface = TextPrimary,
    surfaceVariant = AsphaltElevated,
    onSurfaceVariant = TextMuted,
    error = MafiaCrimson,
    onError = Color.White
)

private val RajouriTypography = Typography(
    displayLarge = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.Bold, fontSize = 36.sp, lineHeight = 40.sp, letterSpacing = 1.sp),
    headlineMedium = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 28.sp, letterSpacing = 0.8.sp),
    titleLarge = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 22.sp, letterSpacing = 0.6.sp),
    titleMedium = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 19.sp),
    bodyLarge = TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 18.sp),
    bodyMedium = TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.Bold, fontSize = 13.sp, letterSpacing = 0.8.sp),
    labelSmall = TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.Medium, fontSize = 11.sp)
)

@Composable
fun RajouriTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RajouriColorScheme,
        typography = RajouriTypography,
        content = content
    )
}
