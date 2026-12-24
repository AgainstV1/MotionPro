package com.motionpro.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.motionpro.model.Composition
import com.motionpro.model.ExportTarget
import com.motionpro.model.TemplateLibrary

/** Adobe After Effects-inspired Home Screen for MotionPro. */
@Composable
fun HomeScreen(
    savedComps: List<Composition>,
    editProReady: Boolean,
    editProPackage: String?,
    onOpenComp: (Composition) -> Unit,
    onCreateComp: (ExportTarget) -> Unit,
    onImportJson: () -> Unit,
    onDeleteComp: (String) -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(AeTheme.BgWindow)) {
        val showSideRail = maxWidth >= 680.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (showSideRail) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .width(226.dp)
                        .fillMaxHeight()
                        .background(AeTheme.BgWindowChrome)
                        .padding(18.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MoLogoBadge(size = 32.dp)
                        Column {
                            Text("MotionPro", color = AeTheme.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text("FX Companion for EditPro", color = AeTheme.Violet, fontSize = 9.5.sp)
                        }
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .clip(RoundedCornerShape(AeTheme.RadiusPill))
                            .background(AeTheme.Blue)
                            .clickable { onCreateComp(ExportTarget.EDITPRO_EFFECT_3D) }
                    ) {
                        Text("New Composition", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(32.dp)
                            .clip(RoundedCornerShape(AeTheme.RadiusPill))
                            .background(AeTheme.BgControl)
                            .border(0.75.dp, AeTheme.Violet.copy(alpha = 0.55f), RoundedCornerShape(AeTheme.RadiusPill))
                            .clickable(onClick = onImportJson)
                    ) {
                        Text("+ Import FX JSON", color = AeTheme.VioletBright, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Box(Modifier.fillMaxWidth().height(AeTheme.Hairline).background(AeTheme.BorderHairline))

                    // Bridge status chip
                    Column(
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(AeTheme.RadiusControl))
                            .background(AeTheme.BgPanelDeep)
                            .border(AeTheme.Hairline, if (editProReady) AeTheme.ValidGreen.copy(0.5f) else AeTheme.BorderHairline, RoundedCornerShape(AeTheme.RadiusControl))
                            .padding(9.dp)
                    ) {
                        Text("EDITPRO BRIDGE", color = AeTheme.TextDim, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
                        Text(
                            if (editProReady) "Linked: ${editProPackage ?: "EditPro"}"
                            else if (editProPackage != null) "Installed ($editProPackage)"
                            else "Share / Export JSON ready",
                            color = if (editProReady) AeTheme.ValidGreen else AeTheme.TextSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Spacer(Modifier.weight(1f))

                    Column(
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(AeTheme.RadiusControl))
                            .background(AeTheme.BgPanelDeep)
                            .border(AeTheme.Hairline, AeTheme.BorderHairline, RoundedCornerShape(AeTheme.RadiusControl))
                            .padding(9.dp)
                    ) {
                        Text("AE SHORTCUTS", color = AeTheme.TextDim, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
                        Text("Space · F9 · F (Graph)", color = AeTheme.TextMuted, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                        Text("C (3D Orbit) · B/N · J/K", color = AeTheme.TextMuted, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                        Text("U (Keys) · Ctrl+E (Send)", color = AeTheme.TextMuted, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                    }
                }
                Box(Modifier.width(AeTheme.Hairline).fillMaxHeight().background(AeTheme.BorderHairline))
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(horizontal = if (showSideRail) 26.dp else 16.dp, vertical = 20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    if (!showSideRail) {
                        MoLogoBadge(size = 28.dp)
                        Spacer(Modifier.width(10.dp))
                    }
                    Text(
                        if (showSideRail) "Compositions & FX Templates" else "MotionPro",
                        color = AeTheme.TextPrimary,
                        fontSize = if (showSideRail) 20.sp else 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    if (!showSideRail) {
                        AeSmallChip("+ Import", active = false, accent = AeTheme.Violet, onClick = onImportJson)
                    }
                }

                // Quick-Create Strip
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                ) {
                    QuickCreatePill("3D Transition", AeTheme.Violet) { onCreateComp(ExportTarget.EDITPRO_EFFECT_3D) }
                    QuickCreatePill("2D Transition", AeTheme.BlueTimecode) { onCreateComp(ExportTarget.EDITPRO_TRANSITION_2D) }
                    QuickCreatePill("Keyframe Preset", AeTheme.RamGreen) { onCreateComp(ExportTarget.EDITPRO_PRESET) }
                    QuickCreatePill("Color Look", AeTheme.Warning) { onCreateComp(ExportTarget.EDITPRO_LOOK) }
                }

                Box(Modifier.fillMaxWidth().height(AeTheme.Hairline).background(AeTheme.BorderHairline))

                val items = savedComps + TemplateLibrary.STARTERS
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 185.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(items, key = { (if (it.isCustom) "c_" else "t_") + it.id }) { comp ->
                        CompCard(comp = comp, onOpen = { onOpenComp(comp) }, onDelete = { onDeleteComp(comp.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickCreatePill(label: String, accent: Color, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(AeTheme.RadiusPill))
            .background(AeTheme.BgPanelElevated)
            .border(0.75.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(AeTheme.RadiusPill))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Box(Modifier.size(7.dp).clip(RoundedCornerShape(3.5.dp)).background(accent))
        Text("+ $label", color = AeTheme.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun CompCard(comp: Composition, onOpen: () -> Unit, onDelete: () -> Unit) {
    val accent = when (comp.target) {
        ExportTarget.EDITPRO_EFFECT_3D -> AeTheme.Violet
        ExportTarget.EDITPRO_TRANSITION_2D -> AeTheme.BlueTimecode
        ExportTarget.EDITPRO_PRESET -> AeTheme.RamGreen
        ExportTarget.EDITPRO_LOOK -> AeTheme.Warning
    }
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(AeTheme.RadiusCard))
            .background(AeTheme.BgPanel)
            .border(AeTheme.Hairline, AeTheme.BorderHairline, RoundedCornerShape(AeTheme.RadiusCard))
            .clickable(onClick = onOpen)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp)
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF0F1020), accent.copy(alpha = 0.42f), Color(0xFF141422))
                    )
                )
                .padding(8.dp)
        ) {
            Text(
                comp.target.shortLabel.uppercase(),
                color = Color.White,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0x88000000))
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            )
            if (comp.isCustom) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0x88000000))
                        .clickable(onClick = onDelete)
                        .padding(4.dp)
                ) {
                    AeGlyph(AeGlyphKind.TRASH, Color.White, 11.dp)
                }
            }
            Text(
                "%.2fs".format(comp.durationSec),
                color = Color(0xDDECECF2),
                fontSize = 9.5.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.align(Alignment.BottomEnd)
            )
        }
        Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(comp.name, color = AeTheme.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(comp.category, color = AeTheme.TextMuted, fontSize = 9.5.sp, maxLines = 1)
        }
    }
}
