package com.motionpro.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Calm, minimal After Effects-inspired dark slate palette for MotionPro.
 * Neutral charcoal surfaces, hairline dividers, silver-outlined cards, and crisp blue selection accents.
 */
object AeTheme {
    // Structural matte slate ramp
    val BgWindow = Color(0xFF15151A)
    val BgWindowChrome = Color(0xFF1B1B22)
    val BgPanel = Color(0xFF202028)
    val BgPanelDeep = Color(0xFF191920)
    val BgPanelHeader = Color(0xFF23232C)
    val BgPanelElevated = Color(0xFF272731)
    val BgControl = Color(0xFF2E2E3A)
    val BgControlHover = Color(0xFF393947)
    val BgInput = Color(0xFF191921)
    val BgMonitorSurround = Color(0xFF1B1B22)
    val BgTimelineLane = Color(0xFF1C1C24)
    val BgTimelineLaneAlt = Color(0xFF202029)
    val BgTrackHeader = Color(0xFF1E1E26)
    val BgRuler = Color(0xFF1A1A22)
    val BgMenuFrosted = Color(0xF020202A)

    // Neutral card / silver outline tokens
    val CardGrey = Color(0xFF26262E)
    val CardGreyHover = Color(0xFF2E2E38)
    val SilverOutline = Color(0xFFB4BBC6)
    val SilverOutlineSubtle = Color(0x73AEB6C2)
    val SilverIcon = Color(0xFFC6CCD6)

    // Hairlines & dividers
    val Divider = Color(0xFF111116)
    val Border = Color(0xFF30303C)
    val BorderSubtle = Color(0xFF292933)
    val BorderStrong = Color(0xFF454556)
    val BorderHairline = Color(0x18FFFFFF)

    // Radii
    val RadiusPanel = 6.dp
    val RadiusControl = 4.dp
    val RadiusCard = 7.dp
    val RadiusPill = 999.dp
    val Hairline = 0.75.dp

    // Functional accents (used sparingly for active state, selection box, playhead & keyframes)
    val Blue = Color(0xFF3B82F6)
    val BlueBright = Color(0xFF5694F8)
    val BlueTimecode = Color(0xFF5B9CF5)
    val BlueSoft = Color(0x283B82F6)
    val Violet = Color(0xFFA79BF6)
    val VioletSoft = Color(0x22A79BF6)

    // Brand badge (clean indigo/silver-violet)
    val BadgeBg = Color(0xFF0E0E3A)
    val BadgeSheen = Color(0xFF19194F)
    val BadgeFrame = Color(0xFFB4BBC6)
    val BadgeFg = Color(0xFFE5E7EB)

    // Text ramp
    val TextPrimary = Color(0xFFE8E8EE)
    val TextSecondary = Color(0xFFB2B2C0)
    val TextMuted = Color(0xFF7D7D8E)
    val TextDim = Color(0xFF5A5A6A)

    // Soft matte AE layer bar palette (inspired by reference)
    val LayerLavender = Color(0xFF9F92DF)
    val LayerPeach = Color(0xFFE3A291)
    val LayerMint = Color(0xFF7FC2A4)
    val LayerSky = Color(0xFF7AB2E2)

    // Keyframe & status
    val RamGreen = Color(0xFF34A86B)
    val WorkAreaBg = Color(0x203B82F6)
    val KeyframeLinear = Color(0xFFD1D5DB)
    val KeyframeEasyEase = Color(0xFF5B9CF5)
    val KeyframeHold = Color(0xFFE5B84B)
    val KeyframeSelected = Color(0xFF93C5FD)
    val StopwatchActive = Color(0xFF5B9CF5)
    val ValidGreen = Color(0xFF34D399)
    val Warning = Color(0xFFE5A93B)
    val Danger = Color(0xFFE05252)

    val TimecodeLarge = TextStyle(
        color = BlueTimecode,
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        fontFamily = FontFamily.Monospace,
        fontFeatureSettings = "tnum",
        letterSpacing = 0.3.sp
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
        letterSpacing = 0.1.sp
    )

    val PanelTabInactive = TextStyle(
        color = TextMuted,
        fontSize = 11.sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = 0.1.sp
    )

    val HotText = TextStyle(
        color = BlueTimecode,
        fontSize = 10.sp,
        fontWeight = FontWeight.Medium,
        fontFamily = FontFamily.Monospace,
        fontFeatureSettings = "tnum"
    )
}
