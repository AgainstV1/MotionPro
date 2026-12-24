package com.motionpro.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Adobe After Effects 2024–2026 inspired dark design tokens for MotionPro.
 * Subtle cool charcoal ramp paired with classic AE electric blue focus & violet/indigo brand identity.
 */
object AeTheme {
    // Structural dark neutral ramp (distinct slightly cooler AE slate vs EditPro's warm grey)
    val BgWindow = Color(0xFF121216)
    val BgWindowChrome = Color(0xFF18181E)
    val BgPanel = Color(0xFF1C1C22)
    val BgPanelDeep = Color(0xFF16161B)
    val BgPanelHeader = Color(0xFF23232B)
    val BgPanelElevated = Color(0xFF282832)
    val BgControl = Color(0xFF2F2F3A)
    val BgControlHover = Color(0xFF3A3A48)
    val BgInput = Color(0xFF21212A)
    val BgMonitorSurround = Color(0xFF0A0A0E)
    val BgTimelineLane = Color(0xFF18181F)
    val BgTimelineLaneAlt = Color(0xFF1D1D25)
    val BgTrackHeader = Color(0xFF202028)
    val BgRuler = Color(0xFF1A1A22)
    val BgMenuFrosted = Color(0xEE1E1E28)

    // Borders & hairlines
    val Border = Color(0xFF343440)
    val BorderSubtle = Color(0xFF282833)
    val BorderStrong = Color(0xFF4A4A5C)
    val BorderHairline = Color(0x1FFFFFFF)

    // Radii
    val RadiusPanel = 7.dp
    val RadiusControl = 5.dp
    val RadiusCard = 9.dp
    val RadiusPill = 999.dp
    val Hairline = 0.5.dp

    // AE Electric Blue focus + Violet/Periwinkle comp/badge accents
    val Blue = Color(0xFF2563EB)
    val BlueBright = Color(0xFF3B82F6)
    val BlueTimecode = Color(0xFF4DA3FF)
    val BlueSoft = Color(0x332D8CEB)
    val Violet = Color(0xFF9999FF)
    val VioletBright = Color(0xFFC084FC)
    val VioletSoft = Color(0x2E9999FF)
    val VioletDeep = Color(0xFF5B4BC4)

    // Badge colors (matching adaptive launcher icon)
    val BadgeBg = Color(0xFF00005B)
    val BadgeSheen = Color(0xFF1A0B6E)
    val BadgeFrame = Color(0xFFA78BFA)
    val BadgeFg = Color(0xFFD8B4FE)

    // Text ramp
    val TextPrimary = Color(0xFFECECF2)
    val TextSecondary = Color(0xFFB4B4C4)
    val TextMuted = Color(0xFF7D7D92)
    val TextDim = Color(0xFF5C5C70)

    // AE status & cache bar colors
    val RamGreen = Color(0xFF2EA866)
    val WorkAreaBg = Color(0x2E38BDF8)
    val KeyframeLinear = Color(0xFFCBD5E1)
    val KeyframeEasyEase = Color(0xFF38BDF8)
    val KeyframeHold = Color(0xFFFBBF24)
    val KeyframeSelected = Color(0xFF60A5FA)
    val StopwatchActive = Color(0xFF4DA3FF)
    val ValidGreen = Color(0xFF34D399)
    val Warning = Color(0xFFF59E0B)
    val Danger = Color(0xFFEF4444)

    // Tabular monospace styles
    val TimecodeLarge = TextStyle(
        color = BlueTimecode,
        fontSize = 15.sp,
        fontWeight = FontWeight.Medium,
        fontFamily = FontFamily.Monospace,
        fontFeatureSettings = "tnum",
        letterSpacing = 0.2.sp
    )

    val TimecodeSmall = TextStyle(
        color = BlueTimecode,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        fontFamily = FontFamily.Monospace,
        fontFeatureSettings = "tnum"
    )

    val PanelTabActive = TextStyle(
        color = TextPrimary,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.05.sp
    )

    val PanelTabInactive = TextStyle(
        color = TextMuted,
        fontSize = 11.sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = 0.05.sp
    )

    val HotText = TextStyle(
        color = BlueTimecode,
        fontSize = 10.5.sp,
        fontWeight = FontWeight.Medium,
        fontFamily = FontFamily.Monospace,
        fontFeatureSettings = "tnum"
    )
}
