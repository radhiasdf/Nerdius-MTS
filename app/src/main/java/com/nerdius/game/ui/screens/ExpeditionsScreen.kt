package com.nerdius.game.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nerdius.game.data.model.Expedition
import com.nerdius.game.data.model.GameData
import com.nerdius.game.data.model.Rewards
import com.nerdius.game.data.model.gradeArt
import com.nerdius.game.data.model.gradeForPercent
import com.nerdius.game.data.model.scoreKey
import com.nerdius.game.ui.components.*

/** The Expedition tab: every study scroll, searchable by name. Tapping one opens its islands. */
@Composable
fun ExpeditionsScreen(
    gameData: GameData,
    onBack: () -> Unit,
    onSelectExpedition: (Expedition) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val expeditions = gameData.expeditions
    val filtered = remember(expeditions, query) {
        val q = query.trim()
        if (q.isEmpty()) expeditions
        else expeditions.filter { it.displayTitle().contains(q, true) || it.file.contains(q, true) }
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LibraryBackButton(onBack)
                TitlePill("Self Adventure", 22.sp)
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SmallWoodLabel("Search study scrolls")
                ScrollSearchField(query) { query = it }
            }
        }
        if (filtered.isEmpty()) {
            item {
                Text(
                    if (expeditions.isEmpty()) "No scrolls yet. Upload a PDF in the Hub to forge one!"
                    else "No scrolls match \"${query.trim()}\".",
                    style = bodyText(15.sp, Color(0xFFFFF1D0), FontWeight.Bold, textShadow()),
                    modifier = Modifier.padding(top = 24.dp).fillMaxWidth(),
                )
            }
        }
        items(filtered, key = { it.id }) { expedition ->
            ScrollCard(expedition, expeditionGrade(gameData, expedition)) { onSelectExpedition(expedition) }
        }
    }
}

/** Average of the best chapter scores played so far, as a letter grade; null if never played. */
fun expeditionGrade(gameData: GameData, expedition: Expedition): String? {
    val scores = expedition.regions.mapNotNull { gameData.bestScores[scoreKey(expedition.id, it.chapter)] }
    return if (scores.isEmpty()) null else gradeForPercent(scores.average().toInt())
}

@Composable
private fun SmallWoodLabel(text: String) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        Modifier
            .clip(shape)
            .background(Color(0xFF6C3713))
            .border(1.5.dp, Color(0xFFB37332), shape)
            .padding(horizontal = 12.dp, vertical = 5.dp)
    ) {
        Text(text, style = gameText(13.sp, Color(0xFFFFF1D0)))
    }
}

@Composable
private fun ScrollSearchField(value: String, onValueChange: (String) -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = bodyText(16.sp, WebColors.ink, FontWeight.Bold),
        cursorBrush = SolidColor(WebColors.ink),
        modifier = Modifier
            .fillMaxWidth()
            .shadow(3.dp, shape)
            .clip(shape)
            .background(Color(0xFFFFF4DC))
            .border(2.dp, Color(0xFFC79A62), shape)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        decorationBox = { inner ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GameIconGlyph(GameIcon.Magnify, 20.dp, Color(0xFF7A5A3A))
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) Text("Search PDF name...", style = bodyText(16.sp, Color(0xFFA08C70)))
                    inner()
                }
                if (value.isNotEmpty()) {
                    GameIconGlyph(
                        GameIcon.Close, 18.dp, Color(0xFF7A5A3A),
                        Modifier.pressable(pressedOffset = 0.dp) { onValueChange("") },
                    )
                }
            }
        },
    )
}

/** One study scroll: rolled top with ribbon, parchment body, and a wooden corner holding the grade stamp. */
@Composable
private fun ScrollCard(expedition: Expedition, grade: String?, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().pressable(pressedOffset = 2.dp, onClick = onClick)) {
        AssetImage(
            GameArt.scrollTop,
            Modifier
                .fillMaxWidth()
                .aspectRatio(3000f / 800f)
                .graphicsLayer { scaleX = 1.04f },
            ContentScale.FillBounds,
        )
        val shape = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp)
        Box(
            Modifier
                .fillMaxWidth()
                .offset(y = (-14).dp)
                .padding(horizontal = 4.dp)
                .shadow(5.dp, shape)
                .clip(shape)
                .background(Color(0xFFFFC978))
                .height(IntrinsicSize.Min)
        ) {
            // Wooden corner (diagonal) on the right
            Canvas(Modifier.matchParentSize()) {
                val path = Path().apply {
                    moveTo(size.width * 0.70f, size.height)
                    lineTo(size.width, size.height * 0.18f)
                    lineTo(size.width, size.height)
                    close()
                }
                drawPath(path, Color(0xFF5A3A1E))
                drawLine(Color(0xFF3E2512), Offset(size.width * 0.70f, size.height), Offset(size.width, size.height * 0.18f), 4f)
            }
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 14.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        expedition.displayTitle(),
                        style = gameText(18.sp, Color(0xFF432A17)),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text("${expedition.progress}% progress", style = bodyText(13.sp, Color(0xFF6B4A2B), FontWeight.Bold))
                    RewardLine(GameArt.gems, "Up to ${"%,d".format(Rewards.maxGems(expedition))}")
                    RewardLine(GameArt.coins, "Up to ${"%,d".format(Rewards.maxGold(expedition))}")
                }
                Box(Modifier.width(96.dp).align(Alignment.Bottom), contentAlignment = Alignment.Center) {
                    if (grade != null) {
                        AssetImage(gradeArt(grade), Modifier.size(84.dp).rotate(-12f).graphicsLayer { alpha = 0.85f })
                    }
                }
            }
        }
    }
}

@Composable
private fun RewardLine(icon: String, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        AssetImage(icon, Modifier.size(22.dp))
        Text(text, style = bodyText(13.sp, Color(0xFF432A17), FontWeight.ExtraBold))
    }
}
