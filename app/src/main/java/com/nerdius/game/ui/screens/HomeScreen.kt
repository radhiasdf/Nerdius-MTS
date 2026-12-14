package com.nerdius.game.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nerdius.game.data.model.Expedition
import com.nerdius.game.data.model.GameData
import com.nerdius.game.data.model.Region
import com.nerdius.game.ui.components.*
import com.nerdius.game.ui.viewmodel.ForgeUiState

/**
 * The Hub page (web: HomeScreen.tsx). Rendered inside [GameShell], which supplies the tavern
 * backdrop, the player header and the bottom navigation.
 */
@Composable
fun HomeScreen(
    gameData: GameData,
    forgeState: ForgeUiState,
    onOpenForgeDialog: () -> Unit,
    onContinue: (expedition: Expedition, region: Region) -> Unit,
    onSelectExpedition: (Expedition) -> Unit,
    onViewAll: () -> Unit,
) {
    val expeditions = gameData.expeditions
    val last = gameData.lastAdventure
    val lastExpedition = expeditions.firstOrNull { it.id == last?.expeditionId } ?: expeditions.firstOrNull()
    val lastRegion = lastExpedition?.regions?.firstOrNull { it.chapter == last?.chapter }
        ?: lastExpedition?.regions?.getOrNull(currentChapterIndex(lastExpedition))

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        StudyForgeScroll(forgeState, onOpenForgeDialog)
        Bookshelf(
            expeditions = expeditions,
            lastExpedition = lastExpedition,
            lastRegion = lastRegion,
            onContinue = onContinue,
            onSelectExpedition = onSelectExpedition,
            onViewAll = onViewAll,
        )
    }
}

fun currentChapterIndex(expedition: Expedition): Int {
    val count = expedition.regions.size
    if (count == 0) return 0
    return minOf(count - 1, Math.round(expedition.progress / 100f * count))
}

// ---------------------------------------------------------------------------
// CARD 1: THE STUDY FORGE (sliced scroll: top roller / parchment / bottom roller)
// ---------------------------------------------------------------------------

@Composable
private fun StudyForgeScroll(forgeState: ForgeUiState, onUpload: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .widthIn(max = 440.dp)
            .padding(top = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Top roller + crest ribbon
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .aspectRatio(3000f / 800f)
                .zIndex(3f)
        ) {
            AssetImage(GameArt.scrollTop, Modifier.fillMaxSize(), ContentScale.FillBounds)
            val crestShape = RoundedCornerShape(12.dp)
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = maxHeight * 0.28f)
                    .shadow(4.dp, crestShape)
                    .clip(crestShape)
                    .background(
                        Brush.verticalGradient(
                            0f to Color(0xFF6C3713), 0.6f to Color(0xFF4A220A), 1f to Color(0xFF351605)
                        )
                    )
                    .border(2.dp, Color(0xFFB37332), crestShape)
                    .padding(horizontal = 14.dp, vertical = 3.dp)
            ) {
                Text(
                    "The Study Forge",
                    style = gameText(15.sp, Color(0xFFFFF1C9), textShadow(1f, 2f)),
                    maxLines = 1,
                )
            }
        }

        // Parchment body
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .offset(y = (-1).dp)
        ) {
            val sidePad = maxWidth * 0.13f
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 160.dp)
            ) {
                AssetImage(GameArt.scrollMid, Modifier.matchParentSize(), ContentScale.FillBounds)
                Column(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 160.dp)
                        .padding(start = sidePad, end = sidePad, top = 8.dp, bottom = 10.dp)
                        .pressable(pressedOffset = 0.dp, onClick = onUpload),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
                ) {
                    FloatingPdfEmblem()
                    Text(
                        "Upload study material",
                        style = gameText(17.sp, Color(0xFF381E05)),
                        textAlign = TextAlign.Center,
                    )
                    val forging = forgeState is ForgeUiState.Forging
                    CssGoldButton(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 240.dp)
                            .heightIn(min = 42.dp),
                        enabled = !forging,
                        onClick = onUpload,
                    ) {
                        Text(
                            if (forging) "Forging..." else "Upload",
                            style = gameText(15.sp, Color(0xFF381E04)),
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                        GameIconGlyph(GameIcon.Upload, 16.dp, Color(0xFF3D2105))
                    }
                    Text(
                        if (forgeState is ForgeUiState.Forging) forgeState.progressMessage else "PDF · Max 10 MB",
                        style = bodyText(12.5.sp, Color(0xFF785A3A)),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        // Bottom roller
        AssetImage(
            GameArt.scrollBot,
            Modifier
                .fillMaxWidth()
                .aspectRatio(3000f / 473f)
                .offset(y = (-2).dp),
            ContentScale.FillBounds,
        )
    }
}

@Composable
private fun FloatingPdfEmblem() {
    val transition = rememberInfiniteTransition(label = "pdf-float")
    val dy by transition.animateFloat(
        initialValue = 0f,
        targetValue = -12f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "dy",
    )
    Box(Modifier.size(80.dp), contentAlignment = Alignment.Center) {
        AssetImage(
            GameArt.pdf,
            Modifier
                .wrapContentSize(unbounded = true)
                .requiredSize(144.dp)
                .graphicsLayer { translationY = dy.dp.toPx() },
        )
    }
}

// ---------------------------------------------------------------------------
// Bookshelf: Continue adventure + Study scrolls
// ---------------------------------------------------------------------------

@Composable
private fun Bookshelf(
    expeditions: List<Expedition>,
    lastExpedition: Expedition?,
    lastRegion: Region?,
    onContinue: (Expedition, Region) -> Unit,
    onSelectExpedition: (Expedition) -> Unit,
    onViewAll: () -> Unit,
) {
    // Bleed past the hub's 12dp side padding so the wooden posts reach the screen edges.
    BoxWithConstraints(
        Modifier
            .layout { measurable, constraints ->
                val extra = 24.dp.roundToPx()
                val placeable = measurable.measure(
                    constraints.copy(
                        minWidth = constraints.maxWidth + extra,
                        maxWidth = constraints.maxWidth + extra,
                    )
                )
                layout(constraints.maxWidth, placeable.height) { placeable.place(-extra / 2, 0) }
            }
            .aspectRatio(1053f / 1494f)
    ) {
        val w = maxWidth
        val h = maxHeight
        // background: bookshelf at 114% width, cropped to the box
        Box(Modifier.fillMaxSize().clipToBounds()) {
            AssetImage(
                GameArt.bookshelf,
                Modifier
                    .align(Alignment.Center)
                    .requiredSize(w * 1.14f, h),
                ContentScale.FillBounds,
            )
        }

        // Continue adventure card: inset 28% 12% 53%
        if (lastExpedition != null && lastRegion != null) {
            Box(
                Modifier
                    .padding(start = w * 0.12f, end = w * 0.12f, top = h * 0.28f, bottom = h * 0.53f)
                    .fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                ContinueAdventureCard(lastExpedition, lastRegion) { onContinue(lastExpedition, lastRegion) }
            }
        }

        // View all pill: right 10%, centered at 55.5%
        Box(
            Modifier
                .fillMaxSize()
                .padding(end = w * 0.10f)
        ) {
            ViewAllPill(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(y = h * 0.555f - 15.dp),
                onViewAll,
            )
        }

        // Study scroll cards: inset 61% 10% 7.5%
        LazyRow(
            Modifier
                .padding(start = w * 0.10f, end = w * 0.10f, top = h * 0.61f, bottom = h * 0.075f)
                .fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(start = 2.dp, end = 2.dp, top = 4.dp, bottom = 6.dp),
        ) {
            items(expeditions, key = { it.id }) { expedition ->
                StudyScrollCard(
                    expedition,
                    Modifier
                        .width((w * 0.31f).coerceIn(108.dp, 136.dp))
                        .fillMaxHeight(),
                ) { onSelectExpedition(expedition) }
            }
        }
    }
}

@Composable
private fun ContinueAdventureCard(expedition: Expedition, region: Region, onStart: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color(0xFFB29168)) // bottom border colour
            .padding(bottom = 2.dp)
            .background(Color(0xFFE7CEAA), shape)
            .padding(start = 2.dp, end = 2.dp, top = 2.dp)
            .background(Color(0xFFFFF1D7), RoundedCornerShape(10.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                expedition.displayTitle(),
                style = gameText(17.sp, Color(0xFF432A17)),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "Chapter ${region.chapter} · ${region.title}",
                style = bodyText(11.sp, Color(0xFF765538)),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        // continue-start-shake
        val transition = rememberInfiniteTransition(label = "shake")
        val t by transition.animateFloat(
            0f, 1f, infiniteRepeatable(tween(2600, easing = LinearEasing)), label = "t",
        )
        CssGoldButton(
            modifier = Modifier
                .heightIn(min = 46.dp)
                .graphicsLayer {
                    // read the animated value here (draw phase) so the card doesn't recompose each frame
                    val shakeX = when {
                        t < 0.2f -> -2f * (t / 0.2f)
                        t < 0.4f -> -2f + 4f * ((t - 0.2f) / 0.2f)
                        t < 0.6f -> 2f - 2f * ((t - 0.4f) / 0.2f)
                        else -> 0f
                    }
                    translationX = shakeX.dp.toPx()
                    rotationZ = shakeX * 0.175f
                },
            onClick = onStart,
        ) {
            Text("START", style = gameText(16.sp, Color(0xFF381E04)), modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
        }
    }
}

@Composable
private fun ViewAllPill(modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier
            .pressable(pressedOffset = 0.dp, pressedScale = 0.96f, onClick = onClick)
            .shadow(4.dp, shape)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFF42220D), Color(0xFF291204))))
            .border(1.5.dp, Color(0xFF75441D), shape)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text("View all", style = gameText(12.sp, Color(0xFFFFEED1)))
        GameIconGlyph(GameIcon.ChevronRight, 16.dp, Color(0xFFFFD899))
    }
}

@Composable
private fun StudyScrollCard(expedition: Expedition, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier
            .pressable(pressedOffset = 1.dp, onClick = onClick)
            .shadow(5.dp, shape)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    0f to Color(0xFF694328), 0.7f to Color(0xFF43291B), 1f to Color(0xFF342015),
                )
            )
            .border(2.5.dp, Color(0xFFB58B57), shape)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        AssetImage(
            GameArt.pdfFrontView,
            Modifier
                .fillMaxWidth()
                .weight(1f),
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                expedition.displayTitle(),
                style = gameText(15.5.sp, Color(0xFFFFF1D3)),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 17.sp,
            )
            Text(
                expedition.file,
                style = bodyText(12.sp, Color(0xFFE0C8A3), FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(top = 1.dp),
            ) {
                GameIconGlyph(GameIcon.BookOpen, 14.dp, Color(0xFFE6C99E))
                Text("${expedition.regions.size} chapters", style = gameText(11.5.sp, Color(0xFFF0D8AF)))
            }
        }
    }
}

/** The tutorial's stored title carries a topic suffix; the web shows just "Tutorial". */
fun Expedition.displayTitle(): String = if (id == "tutorial") "Tutorial" else title
