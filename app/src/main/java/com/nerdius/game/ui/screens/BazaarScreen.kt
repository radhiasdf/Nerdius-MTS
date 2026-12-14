package com.nerdius.game.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nerdius.game.audio.LocalSound
import com.nerdius.game.audio.Sfx
import com.nerdius.game.data.model.GameItem
import com.nerdius.game.data.model.Rarity
import com.nerdius.game.data.repository.GameRepository
import com.nerdius.game.ui.components.*
import kotlinx.coroutines.delay

fun rarityColor(rarity: Rarity) = when (rarity) {
    Rarity.Common -> Color(0xFFC9B79A)
    Rarity.Rare -> Color(0xFF5AAEFF)
    Rarity.Epic -> Color(0xFFC07BFF)
    Rarity.Legendary -> Color(0xFFFFB627)
}

/** Backdrop for the Bazaar tab: Merlin's room with the curtains. */
@Composable
fun BazaarBackdrop() {
    Box(Modifier.fillMaxSize()) {
        AssetImage(GameArt.bazaarRoom, Modifier.fillMaxSize(), ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(Color(0x33140A1E)))
    }
}

/** The Bazaar tab: a treasure chest and two summon buttons. Results play in [SummonRevealOverlay]. */
@Composable
fun BazaarScreen(
    gems: Int,
    onPerformSummon: (count: Int) -> Boolean,
) {
    val sound = LocalSound.current
    var notEnough by remember { mutableStateOf(false) }
    fun summon(count: Int) {
        if (onPerformSummon(count)) {
            sound?.play(Sfx.Whoosh)
        } else {
            sound?.play(Sfx.Wrong)
            notEnough = true
        }
    }
    LaunchedEffect(notEnough) {
        if (notEnough) {
            delay(2200)
            notEnough = false
        }
    }

    val float = rememberInfiniteTransition(label = "chest")
    val bob by float.animateFloat(
        0f, -10f, infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bob",
    )
    val glow by float.animateFloat(
        0.55f, 0.9f, infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "glow",
    )

    Column(
        Modifier
            .fillMaxSize()
            .padding(start = 16.dp, end = 16.dp, bottom = 120.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            // Spotlight glow behind the chest
            Box(
                Modifier
                    .size(300.dp)
                    .graphicsLayer { alpha = glow }
                    .background(Brush.radialGradient(listOf(Color(0x66FFE6A8), Color.Transparent)), CircleShape)
            )
            AssetImage(
                GameArt.chest,
                Modifier
                    .fillMaxWidth(0.78f)
                    .aspectRatio(1f)
                    .graphicsLayer { translationY = bob.dp.toPx() },
            )
        }

        AnimatedVisibility(notEnough, enter = fadeIn(), exit = fadeOut()) {
            Text(
                "Not enough gems! Win battles to earn more.",
                style = bodyText(14.sp, Color(0xFFFFF1D0), FontWeight.ExtraBold),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(bottom = 12.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xCC2A1408))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            SummonButton(
                label = "Summon 1x",
                cost = GameRepository.summonCost(1),
                face = Color(0xFF94CDF5),
                edge = Color(0xFF3F6E95),
                affordable = gems >= GameRepository.summonCost(1),
                modifier = Modifier.weight(1f),
            ) { summon(1) }
            SummonButton(
                label = "Summon 10x",
                cost = GameRepository.summonCost(10),
                face = Color(0xFFFFD43B),
                edge = Color(0xFF9A6A0C),
                affordable = gems >= GameRepository.summonCost(10),
                modifier = Modifier.weight(1f),
            ) { summon(10) }
        }
    }
}

@Composable
private fun SummonButton(
    label: String,
    cost: Int,
    face: Color,
    edge: Color,
    affordable: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier
            .pressable(pressedOffset = 3.dp, sound = null, onClick = onClick)
            .shadow(6.dp, shape)
            .clip(shape)
            .background(edge)
            .padding(bottom = 5.dp)
            .background(face, shape)
            .border(2.dp, Color.White.copy(alpha = 0.55f), shape)
            .padding(vertical = 12.dp)
            .graphicsLayer { alpha = if (affordable) 1f else 0.75f },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(label, style = gameText(22.sp, Color(0xFF4A2511)), maxLines = 1)
        Row(
            Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(Color(0xFF3B1F0E))
                .padding(start = 6.dp, end = 12.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            AssetImage(GameArt.gems, Modifier.size(24.dp))
            Text("x$cost", style = gameText(15.sp, Color(0xFFFFF1D0)))
        }
    }
}

// ---------------------------------------------------------------------------
// Summon reveal: one card at a time, then a summary of everything found
// ---------------------------------------------------------------------------

@Composable
fun SummonRevealOverlay(rewards: List<GameItem>, reduceMotion: Boolean = false, onDone: () -> Unit) {
    var index by remember(rewards) { mutableIntStateOf(0) }
    var revealed by remember(rewards) { mutableStateOf(false) }
    var summary by remember(rewards) { mutableStateOf(false) }
    val flip = remember(rewards) { Animatable(0f) }
    val sound = LocalSound.current

    LaunchedEffect(revealed, index) {
        if (revealed) {
            sound?.play(Sfx.Flip)
            if (reduceMotion) flip.snapTo(180f) else flip.animateTo(180f, tween(520, easing = FastOutSlowInEasing))
            // Rarer finds get the treasure fanfare.
            sound?.play(if (rewards[index].rarity >= Rarity.Epic) Sfx.Treasure else Sfx.Sparkle)
        } else {
            flip.snapTo(0f)
        }
    }
    BackHandler { if (summary) onDone() else summary = true }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF120C1A))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
    ) {
        AssetImage(GameArt.bazaarRoom, Modifier.fillMaxSize().graphicsLayer { alpha = 0.22f }, ContentScale.Crop)

        if (summary) {
            SummonSummary(rewards, onDone)
            return@Box
        }

        val item = rewards[index]
        Column(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                Pill("${index + 1} / ${rewards.size}", Modifier.align(Alignment.Center).padding(top = 52.dp))
                Pill("Skip", Modifier.align(Alignment.TopEnd).pressable(pressedOffset = 1.dp) { summary = true })
            }
            Spacer(Modifier.weight(0.6f))
            Box(
                Modifier
                    .width(250.dp)
                    .aspectRatio(250f / 360f)
                    .pressable(pressedOffset = 0.dp, pressedScale = 0.98f, sound = null) {
                        when {
                            !revealed -> revealed = true
                            flip.isRunning -> Unit
                            index < rewards.lastIndex -> { index++; revealed = false }
                            else -> summary = true
                        }
                    }
                    .graphicsLayer {
                        rotationY = flip.value
                        cameraDistance = 14f * density
                    }
            ) {
                if (flip.value <= 90f) CardBack() else Box(Modifier.graphicsLayer { rotationY = 180f }) { CardFront(item) }
            }
            Spacer(Modifier.height(18.dp))
            AssetImage(GameArt.chest, Modifier.size(110.dp))
            Text(
                if (revealed) item.name else "Tap the card to reveal",
                style = bodyText(16.sp, Color(0xFFFFF1D0), FontWeight.ExtraBold),
                textAlign = TextAlign.Center,
            )
            Text(
                when {
                    !revealed -> "One discovery at a time"
                    index < rewards.lastIndex -> "Tap again for the next card"
                    else -> "Tap again to view your treasures"
                },
                style = bodyText(13.sp, Color(0xFFB9AFC4)),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp),
            )
            Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun Pill(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = gameText(14.sp, Color(0xFFFFE8B8)),
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color(0x99000000))
            .border(1.dp, Color(0x66FFE8B8), RoundedCornerShape(999.dp))
            .padding(horizontal = 14.dp, vertical = 7.dp),
    )
}

@Composable
private fun CardFrame(accent: Color, content: @Composable BoxScope.() -> Unit) {
    val outer = RoundedCornerShape(18.dp)
    Box(
        Modifier
            .fillMaxSize()
            .shadow(14.dp, outer, ambientColor = accent, spotColor = accent)
            .clip(outer)
            .background(Brush.verticalGradient(listOf(Color(0xFFFFD98A), Color(0xFFD69A3C))))
            .padding(5.dp)
            .background(Color(0xFF3A210F), RoundedCornerShape(14.dp))
            .padding(3.dp)
            .background(
                Brush.verticalGradient(listOf(Color(0xFF7A4A24), Color(0xFF5B341A), Color(0xFF7A4A24))),
                RoundedCornerShape(12.dp),
            )
            .border(1.5.dp, Color(0xFFE7B864).copy(alpha = 0.7f), RoundedCornerShape(12.dp))
    ) {
        // Diamond on the top edge
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-6).dp)
                .size(18.dp)
                .rotate(45f)
                .background(Color(0xFFFFD98A))
                .border(2.dp, Color(0xFF8A5A2B))
        )
        content()
    }
}

@Composable
private fun CardBack() {
    CardFrame(Color(0xFFFFC56B)) {
        Box(
            Modifier
                .align(Alignment.Center)
                .fillMaxWidth(0.62f)
                .fillMaxHeight(0.5f)
                .background(Brush.radialGradient(listOf(Color(0xFFFFF0C2), Color(0xFFE59A3D), Color.Transparent)), RoundedCornerShape(50))
        )
        AssetImage(GameArt.title, Modifier.align(Alignment.Center).fillMaxWidth(0.9f))
        Text(
            "A treasure awaits",
            style = bodyText(13.sp, Color(0xFFFFE8C2), FontWeight.ExtraBold),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 22.dp),
        )
    }
}

@Composable
private fun CardFront(item: GameItem) {
    val color = rarityColor(item.rarity)
    CardFrame(color) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            RarityBadge(item.rarity)
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(150.dp)
                        .background(Brush.radialGradient(listOf(color.copy(alpha = 0.55f), Color.Transparent)), CircleShape)
                )
                AssetImage(item.art, Modifier.size(120.dp))
            }
            Text("—  DISCOVERED  —", style = bodyText(11.sp, Color(0xFFE9CFA5), FontWeight.ExtraBold))
            Text(
                item.name,
                style = gameText(22.sp, Color(0xFFFFF4DE), textShadow()),
                textAlign = TextAlign.Center,
                maxLines = 2,
            )
            Text("✦", style = bodyText(16.sp, Color(0xFFE9CFA5)), modifier = Modifier.padding(top = 4.dp))
        }
    }
}

@Composable
fun RarityBadge(rarity: Rarity, small: Boolean = false) {
    val color = rarityColor(rarity)
    Text(
        rarity.label.uppercase(),
        style = gameText(if (small) 9.sp else 12.sp, Color(0xFFFFF4DE)),
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color(0xFF2A170A))
            .border(1.5.dp, color, RoundedCornerShape(999.dp))
            .padding(horizontal = if (small) 6.dp else 12.dp, vertical = if (small) 1.dp else 3.dp),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SummonSummary(rewards: List<GameItem>, onDone: () -> Unit) {
    val tileSize = if (rewards.size == 1) 170.dp else 104.dp
    Column(
        Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
    ) {
        TitlePill("Your treasures", 24.sp)
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            rewards.forEach { TreasureTile(it, tileSize) }
        }
        GameGoldButton("Collect", Modifier.fillMaxWidth(0.7f).heightIn(min = 52.dp), fontSize = 22.sp, sound = Sfx.Cash, onClick = onDone)
    }
}

@Composable
private fun TreasureTile(item: GameItem, size: Dp) {
    val color = rarityColor(item.rarity)
    val shape: Shape = RoundedCornerShape(14.dp)
    Column(
        Modifier
            .width(size)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFF7A4A24), Color(0xFF4E2C14))))
            .border(2.dp, color, shape)
            .drawBehind {
                drawCircle(color.copy(alpha = 0.25f), radius = this.size.minDimension * 0.4f, center = Offset(this.size.width / 2, this.size.height * 0.42f))
            }
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        RarityBadge(item.rarity, small = true)
        AssetImage(item.art, Modifier.size(size * 0.55f))
        Text(
            item.name,
            style = bodyText(11.sp, Color(0xFFFFF1D0), FontWeight.ExtraBold),
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
