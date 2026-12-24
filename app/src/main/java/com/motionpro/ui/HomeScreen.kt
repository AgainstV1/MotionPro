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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.motionpro.model.Composition
import com.motionpro.model.ExportTarget
import com.motionpro.model.TemplateLibrary

/** Clean, calm Home Screen with matte grey silver-outlined cards and zero commentary text. */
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
                        .width(214.dp)
                        .fillMaxHeight()
                        .background(AeTheme.BgWindowChrome)
                        .padding(18.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MoLogoBadge(size = 28.dp)
                        Text("MotionPro", color = AeTheme.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .clip(RoundedCornerShape(AeTheme.RadiusControl))
                            .background(AeTheme.Blue)
                            .clickable { onCreateComp(ExportTarget.EDITPRO_EFFECT_3D) }
                    ) {
                        Text("New", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(32.dp)
                            .clip(RoundedCornerShape(AeTheme.RadiusControl))
                            .background(AeTheme.CardGrey)
                            .border(1.dp, AeTheme.SilverOutlineSubtle, RoundedCornerShape(AeTheme.RadiusControl))
                            .clickable(onClick = onImportJson)
                    ) {
                        Text("Import JSON", color = AeTheme.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                    }

                    Spacer(Modifier.weight(1f))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(Modifier.size(6.dp).clip(RoundedCornerShape(3.dp)).background(if (editProReady) AeTheme.ValidGreen else AeTheme.TextDim))
                        Text(
                            editProPackage ?: "EditPro",
                            color = AeTheme.TextMuted,
                            fontSize = 10.sp
                        )
                    }
                }
                Box(Modifier.width(AeTheme.Hairline).fillMaxHeight().background(AeTheme.BorderSubtle))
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
                        MoLogoBadge(size = 26.dp)
                        Spacer(Modifier.width(10.dp))
                    }
                    Text(
                        "MotionPro",
                        color = AeTheme.TextPrimary,
                        fontSize = if (showSideRail) 18.sp else 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    if (!showSideRail) {
                        AeSmallChip("Import", active = false, onClick = onImportJson)
                    }
                }

                // Minimal create pills
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                ) {
                    QuickCreatePill("3D Transition") { onCreateComp(ExportTarget.EDITPRO_EFFECT_3D) }
                    QuickCreatePill("2D Transition") { onCreateComp(ExportTarget.EDITPRO_TRANSITION_2D) }
                    QuickCreatePill("Preset") { onCreateComp(ExportTarget.EDITPRO_PRESET) }
                    QuickCreatePill("Look") { onCreateComp(ExportTarget.EDITPRO_LOOK) }
                }

                Box(Modifier.fillMaxWidth().height(AeTheme.Hairline).background(AeTheme.BorderSubtle))

                val items = savedComps + TemplateLibrary.STARTERS
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 168.dp),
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
private fun QuickCreatePill(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(AeTheme.RadiusControl))
            .background(AeTheme.CardGrey)
            .border(1.dp, AeTheme.SilverOutlineSubtle, RoundedCornerShape(AeTheme.RadiusControl))
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp)
    ) {
        Text("+ $label", color = AeTheme.TextPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Medium)
    }
}

/** Flat grey card with crisp silver outline, subtle wireframe icon, and clear label. */
@Composable
private fun CompCard(comp: Composition, onOpen: () -> Unit, onDelete: () -> Unit) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(AeTheme.RadiusCard))
            .background(AeTheme.CardGrey)
            .border(1.dp, AeTheme.SilverOutline, RoundedCornerShape(AeTheme.RadiusCard))
            .clickable(onClick = onOpen)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(76.dp)
                .background(AeTheme.CardGrey)
                .padding(8.dp)
        ) {
            EffectWireframeGlyph(
                target = comp.target,
                tint = AeTheme.SilverIcon,
                size = 30.dp,
                modifier = Modifier.align(Alignment.Center)
            )
            Text(
                comp.target.shortLabel.uppercase(),
                color = AeTheme.SilverIcon,
                fontSize = 8.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.6.sp,
                modifier = Modifier.align(Alignment.TopStart)
            )
            Text(
                "%.2fs".format(comp.durationSec),
                color = AeTheme.TextMuted,
                fontSize = 8.5.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.align(Alignment.BottomEnd)
            )
            if (comp.isCustom) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .clickable(onClick = onDelete)
                        .padding(2.dp)
                ) {
                    AeGlyph(AeGlyphKind.TRASH, AeTheme.TextMuted, 11.dp)
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(AeTheme.Hairline).background(AeTheme.SilverOutlineSubtle))
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                comp.name,
                color = AeTheme.TextPrimary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
