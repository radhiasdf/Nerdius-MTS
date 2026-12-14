package com.nerdius.game.ui.components

import android.graphics.BitmapFactory
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.nerdius.game.R
import com.nerdius.game.audio.LocalSound
import com.nerdius.game.audio.Sfx
import com.nerdius.game.ui.theme.BodyFont
import com.nerdius.game.ui.theme.GameFont
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// ---------------------------------------------------------------------------
// Assets
// ---------------------------------------------------------------------------

fun asset(path: String) = "file:///android_asset/$path"

@Composable
fun AssetImage(
    path: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
    alignment: Alignment = Alignment.Center,
) {
    AsyncImage(
        model = asset(path),
        contentDescription = null,
        contentScale = contentScale,
        alignment = alignment,
        modifier = modifier,
    )
}

/** Size-bounded (in bytes) cache of decoded canvas bitmaps, shared across screens. */
private val assetBitmapCache = object : android.util.LruCache<String, ImageBitmap>(
    (Runtime.getRuntime().maxMemory() / 6).toInt().coerceAtLeast(16 * 1024 * 1024)
) {
    override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 4
}

/** Decodes an asset into an [ImageBitmap] off the main thread (used for canvas-drawn sprites / parallax). */
@Composable
fun rememberAssetBitmap(path: String): ImageBitmap? {
    val context = LocalContext.current
    val bitmap by produceState(assetBitmapCache.get(path), path) {
        if (value != null) return@produceState
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.applicationContext.assets.open(path).use { stream ->
                    BitmapFactory.decodeStream(stream)?.let { bmp ->
                        bmp.prepareToDraw() // start the GPU upload now instead of on the first frame
                        bmp.asImageBitmap().also { assetBitmapCache.put(path, it) }
                    }
                }
            }.getOrNull()
        }
    }
    return bitmap
}

object GameArt {
    const val pub = "background/pub.webp"
    const val bookshelf = "background/bookshelf.webp"
    const val ocean = "background/ocean.webp"
    const val answerBox = "background/answerbox.webp"
    const val headerPlank = "icon/header plank.webp"
    const val navPlank = "icon/Plank bar.webp"
    const val scrollTop = "GUI/scroll_top.webp"
    const val scrollMid = "GUI/scroll_mid.webp"
    const val scrollBot = "GUI/scroll_bot.webp"
    const val pdf = "icon/pdf.webp"
    const val pdfFrontView = "icon/pdffrontview.webp"
    const val coins = "icon/coins.webp"
    const val gems = "icon/Gem.webp"
    const val fire = "icon/fire.webp"
    const val heart = "icon/Heart.webp"
    const val shield = "icon/shield.webp"
    const val hub = "icon/Hub.webp"
    const val map = "icon/map.webp"
    const val bazaar = "icon/chest.webp"
    const val bag = "icon/bag.webp"
    const val olanProfile = "character/Profiles/Olan profile.webp"
    const val snargerProfile = "character/Profiles/Snarger profile.webp"
    const val potion = "items/potion/hp-elixir.webp"
    val regionIslands = listOf("map/kingdom.webp", "map/lava.webp", "map/dessert.webp")
    const val bazaarRoom = "background/merlins_room.webp"
    const val meadow = "background/floating_island.webp"
    const val woodPanel = "background/wood-panel.webp"
    const val hero = "character/mc.webp"
    const val chest = "icon/chest.webp"
    const val title = "login/nerdius-title.webp"
    const val loginBackground = "login/background.webp"
    const val loginSigns = "login/login-signs.webp"
    const val signupSigns = "login/signup-signs.webp"
}

// ---------------------------------------------------------------------------
// Palette (web theme.ts)
// ---------------------------------------------------------------------------

object WebColors {
    val parchment = Color(0xFFFFF8E7)
    val ink = Color(0xFF352D26)
    val edge = Color(0xFF574432)
    val gold = Color(0xFFF4C35B)
    val muted = Color(0xFF6C604C)
}

// ---------------------------------------------------------------------------
// Material Community Icons (same glyph font the web version uses)
// ---------------------------------------------------------------------------

private val IconFont = FontFamily(Font(R.font.material_community_icons))

enum class GameIcon(val codepoint: Int) {
    Upload(984402),
    ChevronRight(983362),
    ArrowLeft(983117),
    BookOpen(988630),
    Magnify(983881),
    ChevronDown(983360),
    Close(983382),
}

@Composable
fun GameIconGlyph(icon: GameIcon, size: Dp, color: Color, modifier: Modifier = Modifier) {
    Text(
        text = String(Character.toChars(icon.codepoint)),
        modifier = modifier,
        style = TextStyle(fontFamily = IconFont, fontSize = size.value.sp, lineHeight = size.value.sp, color = color),
    )
}

// ---------------------------------------------------------------------------
// Text helpers
// ---------------------------------------------------------------------------

fun gameText(size: TextUnit, color: Color, shadow: Shadow? = null) = TextStyle(
    fontFamily = GameFont, fontSize = size, color = color, shadow = shadow,
)

fun bodyText(size: TextUnit, color: Color, weight: FontWeight = FontWeight.Normal, shadow: Shadow? = null) = TextStyle(
    fontFamily = BodyFont, fontSize = size, color = color, fontWeight = weight, shadow = shadow,
)

fun textShadow(alpha: Float = 0.85f, blur: Float = 3f, y: Float = 1f, color: Color = Color.Black) =
    Shadow(color.copy(alpha = alpha), Offset(0f, y * 2), blur * 2)

// ---------------------------------------------------------------------------
// Pressable modifier: pushes content down while pressed (css :active translateY)
// ---------------------------------------------------------------------------

@Composable
fun Modifier.pressable(
    enabled: Boolean = true,
    pressedOffset: Dp = 3.dp,
    pressedScale: Float = 1f,
    sound: Sfx? = Sfx.Click,
    onClick: () -> Unit,
): Modifier {
    val player = LocalSound.current
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val offset = if (pressed && enabled) pressedOffset else 0.dp
    return this
        .graphicsLayer {
            translationY = offset.toPx()
            val s = if (pressed && enabled) pressedScale else 1f
            scaleX = s; scaleY = s
        }
        .clickable(interactionSource = source, indication = null, enabled = enabled) {
            sound?.let { player?.play(it) }
            onClick()
        }
}

// ---------------------------------------------------------------------------
// .css-gold-btn — 3D gold fantasy action button
// ---------------------------------------------------------------------------

@Composable
fun CssGoldButton(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    cornerRadius: Dp = 14.dp,
    sound: Sfx? = Sfx.Click,
    onClick: () -> Unit,
    content: @Composable RowScope.() -> Unit,
) {
    val player = LocalSound.current
    val shape = RoundedCornerShape(cornerRadius)
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val bottomBorder = if (pressed) 2.dp else 5.dp
    Row(
        modifier = modifier
            .graphicsLayer {
                translationY = if (pressed) 3.dp.toPx() else 0f
                alpha = if (enabled) 1f else 0.65f
            }
            .shadow(if (pressed) 3.dp else 7.dp, shape, ambientColor = Color(0xFF2D1603), spotColor = Color(0xFF2D1603))
            .clip(shape)
            .background(Color(0xFF3D1B01))
            .padding(bottom = bottomBorder)
            .background(Color(0xFF5A2C03), shape)
            .padding(2.dp)
            .background(
                Brush.verticalGradient(
                    0f to Color(0xFFFFE575), 0.48f to Color(0xFFFAB72B), 1f to Color(0xFFE38D08)
                ),
                RoundedCornerShape(cornerRadius - 2.dp)
            )
            .clickable(interactionSource = source, indication = null, enabled = enabled) {
                sound?.let { player?.play(it) }
                onClick()
            },
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

// ---------------------------------------------------------------------------
// .game-button.gold — flat gold button used in battle
// ---------------------------------------------------------------------------

@Composable
fun GameGoldButton(
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    fontSize: TextUnit = 22.sp,
    sound: Sfx? = Sfx.Click,
    onClick: () -> Unit,
) {
    val player = LocalSound.current
    val shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomEnd = 20.dp, bottomStart = 14.dp)
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    Box(
        modifier = modifier
            .graphicsLayer {
                translationY = if (pressed && enabled) 2.dp.toPx() else 0f
                alpha = if (enabled) 1f else 0.55f
            }
            .clip(shape)
            .background(WebColors.edge)
            .padding(start = 2.dp, end = 2.dp, top = 2.dp, bottom = 5.dp)
            .background(WebColors.gold, RoundedCornerShape(12.dp, 12.dp, 16.dp, 12.dp))
            .drawBehind {
                // top highlight strip (::before)
                drawRoundRect(
                    Color.White.copy(alpha = 0.4f),
                    topLeft = Offset(10.dp.toPx(), 3.dp.toPx()),
                    size = Size(size.width - 20.dp.toPx(), 3.dp.toPx()),
                    cornerRadius = CornerRadius(9.dp.toPx()),
                )
            }
            .clickable(interactionSource = source, indication = null, enabled = enabled) {
                sound?.let { player?.play(it) }
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = gameText(fontSize, WebColors.ink), maxLines = 1)
    }
}

// ---------------------------------------------------------------------------
// Tavern backdrop (.hub-backdrop)
// ---------------------------------------------------------------------------

@Composable
fun TavernBackdrop(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize()) {
        AssetImage(GameArt.pub, Modifier.fillMaxSize(), ContentScale.Crop)
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0xA60E0A06), 0.5f to Color(0xC2120C07), 1f to Color(0xE00A0704)
                    )
                )
        )
    }
}

/** --adventure-wood-surface */
val AdventureWoodSurface = Brush.linearGradient(
    0f to Color(0xFF603A23), 0.4f to Color(0xFF795031), 1f to Color(0xFF54301D),
)

// ---------------------------------------------------------------------------
// Player header (PlayerHeader.tsx)
// ---------------------------------------------------------------------------

@Composable
fun PlayerHeader(
    name: String,
    xp: Int,
    gold: Int,
    gems: Int,
    streak: Int = 1,
    modifier: Modifier = Modifier,
    onPressProfile: () -> Unit = {},
) {
    val level = xp / 200 + 1
    val progress = (xp % 200) / 200f
    Box(
        modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 4.dp)
            .heightIn(min = 94.dp)
    ) {
        AssetImage(GameArt.headerPlank, Modifier.matchParentSize(), ContentScale.FillBounds)
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 94.dp)
                .padding(start = 12.dp, end = 14.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Arch-framed portrait
            val archShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
            Box(
                Modifier
                    .size(56.dp, 66.dp)
                    .clip(archShape)
                    .background(Color(0xFF2F1708))
                    .border(2.dp, Color(0xFFFFF8EA), archShape)
                    .pressable(onClick = onPressProfile),
                contentAlignment = Alignment.BottomCenter,
            ) {
                AssetImage(
                    GameArt.olanProfile,
                    Modifier
                        .fillMaxSize(1.12f)
                        .offset(y = 2.dp),
                    ContentScale.Crop,
                    alignment = BiasAlignment(0f, -0.56f),
                )
            }
            // Name / rank / xp
            Column(
                Modifier
                    .weight(1f)
                    .pressable(onClick = onPressProfile),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        name,
                        style = gameText(16.sp, Color(0xFFFFF8EA), textShadow()),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    StreakPill(streak)
                }
                Text(
                    "Scholar · ${"%,d".format(xp)} XP",
                    style = bodyText(11.sp, Color(0xFFF3D8A5), FontWeight.ExtraBold, textShadow(0.8f, 2f)),
                    maxLines = 1,
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        Modifier
                            .weight(1f)
                            .height(8.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color(0xFF271408))
                            .border(1.dp, Color(0xFF573514), RoundedCornerShape(5.dp))
                            .padding(1.dp)
                    ) {
                        Box(
                            Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(progress.coerceIn(0f, 1f))
                                .clip(RoundedCornerShape(4.dp))
                                .background(WebColors.gold)
                        )
                    }
                    Text("Lv.$level", style = gameText(11.sp, WebColors.gold, textShadow(1f, 2f, color = Color(0xFF271408))))
                }
            }
            // Resources
            Column(
                Modifier.width(124.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ResourcePill(GameArt.coins, "%,d".format(gold), 56.dp)
                ResourcePill(GameArt.gems, "%,d".format(gems), 64.dp)
            }
        }
    }
}

@Composable
private fun StreakPill(count: Int) {
    Row(
        Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color(0xD92A221C))
            .border(1.dp, Color(0xFF6B5A4D), RoundedCornerShape(999.dp))
            .padding(start = 4.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        AssetImage(GameArt.fire, Modifier.size(14.dp).graphicsLayer { alpha = 0.72f })
        Text("$count", style = bodyText(11.sp, Color(0xFFA89F96), FontWeight.Black))
    }
}

@Composable
private fun ResourcePill(icon: String, label: String, iconSize: Dp) {
    Box(
        Modifier
            .padding(start = 10.dp)
            .fillMaxWidth()
            .height(24.dp),
    ) {
        Box(
            Modifier
                .matchParentSize()
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xD92E1808))
                .border(1.dp, Color(0xFF573514), RoundedCornerShape(20.dp))
        )
        Text(
            label,
            style = bodyText(13.sp, Color(0xFFFFF4D4), FontWeight.ExtraBold, textShadow(0.7f, 2f)),
            maxLines = 1,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 8.dp),
        )
        // Oversized icon that overhangs the pill's left edge
        AssetImage(
            icon,
            Modifier
                .align(Alignment.CenterStart)
                .wrapContentSize(unbounded = true)
                .requiredSize(iconSize)
                .offset(x = 8.dp - iconSize / 2),
        )
    }
}

// ---------------------------------------------------------------------------
// Bottom navigation (BottomNavItem.tsx + .navbar)
// ---------------------------------------------------------------------------

enum class NavTab(val label: String, val icon: String) {
    Hub("Hub", GameArt.hub),
    Expedition("Expedition", GameArt.map),
    Bazaar("Bazaar", GameArt.bazaar),
    Bag("Bag", GameArt.bag),
}

@Composable
fun GameNavBar(
    selected: NavTab,
    modifier: Modifier = Modifier,
    onSelect: (NavTab) -> Unit,
) {
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = 84.dp)
    ) {
        AssetImage(GameArt.navPlank, Modifier.matchParentSize(), ContentScale.FillBounds)
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 84.dp)
                .padding(start = 8.dp, end = 8.dp, top = 5.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            NavTab.entries.forEach { tab ->
                NavItem(tab, tab == selected, Modifier.weight(1f)) { onSelect(tab) }
            }
        }
    }
}

@Composable
private fun NavItem(tab: NavTab, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(15.dp)
    Box(
        modifier
            .height(72.dp)
            .offset(y = if (selected) (-5).dp else (-4).dp)
            .pressable(pressedOffset = 2.dp, sound = Sfx.Pop, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Box(
                Modifier
                    .matchParentSize()
                    .clip(shape)
                    .background(WebColors.edge)
                    .padding(start = 2.dp, end = 2.dp, top = 2.dp, bottom = 4.dp)
                    .background(WebColors.gold, RoundedCornerShape(13.dp))
            )
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 3.dp, start = 10.dp, end = 10.dp)
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFFFFF0B0))
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            AssetImage(tab.icon, Modifier.size(60.dp, 52.dp))
            Text(
                tab.label,
                style = gameText(11.sp, if (selected) WebColors.ink else WebColors.parchment),
                modifier = Modifier.offset(y = (-7).dp),
                maxLines = 1,
            )
        }
        if (selected) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = 6.dp)
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(WebColors.edge)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(WebColors.parchment)
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Title pill (.adventure-title-pill) and back button (.adventure-library-back)
// ---------------------------------------------------------------------------

@Composable
fun TitlePill(text: String, fontSize: TextUnit = 24.sp, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier
            .shadow(4.dp, shape)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFF6C3713), Color(0xFF351605))))
            .border(2.dp, Color(0xFFB37332), shape)
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Text(text, style = gameText(fontSize, Color(0xFFFFF1D0)), maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun LibraryBackButton(onClick: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        Modifier
            .size(44.dp)
            .pressable(pressedOffset = 1.dp, onClick = onClick)
            .clip(shape)
            .background(Color(0xFF58391F))
            .border(1.dp, Color(0xFFB98A50), shape),
        contentAlignment = Alignment.Center,
    ) {
        GameIconGlyph(GameIcon.ArrowLeft, 22.dp, Color(0xFFFFF1D0))
    }
}
