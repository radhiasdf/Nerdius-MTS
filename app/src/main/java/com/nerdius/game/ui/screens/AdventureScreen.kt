package com.nerdius.game.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.nerdius.game.data.model.Expedition
import com.nerdius.game.data.model.Region
import com.nerdius.game.data.model.gradeArt
import com.nerdius.game.data.model.gradeForPercent
import com.nerdius.game.data.model.scoreKey
import com.nerdius.game.ui.components.*
import kotlinx.coroutines.delay

/**
 * Region map for one study scroll (web: ExpeditionMapScreen + AdventurePath).
 * Each chapter is an island on the ocean; tapping an island starts its battle.
 * Rendered inside [GameShell] with the header overlaid on top of the ocean.
 */
@Composable
fun ExpeditionMapScreen(
    expedition: Expedition,
    bestScores: Map<String, Int>,
    onBack: () -> Unit,
    onSelectRegion: (Expedition, Region) -> Unit,
) {
    var selected by remember(expedition.id) {
        mutableIntStateOf(expedition.regions.getOrNull(currentChapterIndex(expedition))?.chapter ?: 1)
    }
    var launching by remember { mutableStateOf<Region?>(null) }

    // Let the selection animation play briefly before jumping into the battle.
    LaunchedEffect(launching) {
        val region = launching ?: return@LaunchedEffect
        delay(320)
        launching = null
        onSelectRegion(expedition, region)
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(AdventureWoodSurface)
            .verticalScroll(rememberScrollState())
    ) {
        Box(Modifier.fillMaxWidth()) {
            AssetImage(GameArt.ocean, Modifier.matchParentSize(), ContentScale.Crop)
            val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 122.dp + statusBar, bottom = 22.dp + 108.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    LibraryBackButton(onBack)
                    TitlePill(expedition.displayTitle())
                }
                RegionIslands(
                    chapters = expedition.regions,
                    gradeFor = { region ->
                        bestScores[scoreKey(expedition.id, region.chapter)]?.let(::gradeForPercent)
                    },
                    selected = selected,
                    onSelect = { region ->
                        selected = region.chapter
                        if (launching == null) launching = region
                    },
                )
            }
        }
    }
}

@Composable
private fun RegionIslands(
    chapters: List<Region>,
    gradeFor: (Region) -> String?,
    selected: Int,
    onSelect: (Region) -> Unit,
) {
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .aspectRatio(1f / 1.35f)
    ) {
        val w = maxWidth
        val h = maxHeight
        chapters.forEachIndexed { index, region ->
            val slot = index % GameArt.regionIslands.size
            // .region-island-1 { top: 32%; left: 0 }  -2 { top: 65%; right: 0 }  -3 { top: 0; right: 0 }
            val (top, alignLeft) = when (slot) {
                0 -> 0.32f to true
                1 -> 0.65f to false
                else -> 0f to false
            }
            val active = region.chapter == selected
            Box(
                Modifier
                    .zIndex(if (active) 1f else 0f)
                    .offset(x = if (alignLeft) 0.dp else w * 0.27f, y = h * top)
                    .size(w * 0.73f, (h * 0.32f).coerceAtLeast(48.dp))
                    .pressable(pressedOffset = 0.dp, pressedScale = 0.97f) { onSelect(region) }
            ) {
                IslandVisual(
                    art = GameArt.regionIslands[slot],
                    chapter = region.chapter,
                    grade = gradeFor(region),
                    active = active,
                    pivotLeft = slot == 0,
                )
            }
        }
    }
}

@Composable
private fun IslandVisual(art: String, chapter: Int, grade: String?, active: Boolean, pivotLeft: Boolean) {
    val scale by animateFloatAsState(
        if (active) 1.08f else 1f,
        tween(220, easing = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)),
        label = "island-scale",
    )
    val transition = rememberInfiniteTransition(label = "island")
    // region-selected-bounce: two quick hops then a rest, 3.2s loop
    val bounce by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            keyframes {
                durationMillis = 3200
                0f at 0
                -6f at 300
                0f at 600
                -6f at 900
                0f at 1200
                0f at 3200
            }
        ),
        label = "bounce",
    )
    val shineAngle by transition.animateFloat(
        0f, 360f, infiniteRepeatable(tween(3600, easing = LinearEasing)), label = "shine",
    )

    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(if (pivotLeft) 0f else 1f, 0.5f)
                translationY = if (active) bounce.dp.toPx() else 0f
            }
    ) {
        if (active) {
            // .region-selection-shine: a rotating highlight ring around the island
            Box(
                Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val stroke = size.minDimension * 0.04f
                        val inset = size.minDimension * 0.06f
                        rotate(shineAngle) {
                            drawOval(
                                brush = Brush.sweepGradient(
                                    0f to Color.Transparent,
                                    0.125f to Color.Transparent,
                                    0.22f to Color.White,
                                    0.32f to Color.Transparent,
                                    0.64f to Color.Transparent,
                                    0.74f to Color.White.copy(alpha = 0.7f),
                                    0.83f to Color.Transparent,
                                    1f to Color.Transparent,
                                    center = center,
                                ),
                                topLeft = Offset(inset, inset),
                                size = Size(size.width - inset * 2, size.height - inset * 2),
                                style = Stroke(stroke),
                            )
                        }
                    }
            )
        }
        AssetImage(art, Modifier.fillMaxSize())
        if (grade != null) {
            AssetImage(
                gradeArt(grade),
                Modifier
                    .align(Alignment.Center)
                    .fillMaxSize(0.42f)
                    .rotate(-12f)
                    .graphicsLayer { alpha = 0.8f },
            )
        }
        // .chapter-node { left: 50%; bottom: 12% }
        BoxWithConstraints(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = maxHeight * 0.12f)
            ) { ChapterNode(chapter, active) }
        }
    }
}

@Composable
private fun ChapterNode(chapter: Int, active: Boolean) {
    // 36dp node + (when selected) a 3dp cream outline offset by 2dp
    Box(
        Modifier
            .size(46.dp)
            .then(if (active) Modifier.border(3.dp, Color(0xFFFFF5CE), CircleShape) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(36.dp)
                .shadow(3.dp, CircleShape)
                .clip(CircleShape)
                .background(Color(0xFF5B350F))
                .padding(3.dp)
                .clip(CircleShape)
                .background(Color(0xFFFFDB7A)),
            contentAlignment = Alignment.Center,
        ) {
            Text("$chapter", style = gameText(16.sp, Color(0xFF3B200C)))
        }
    }
}
