package com.nerdius.game.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.nerdius.game.audio.LocalSound
import com.nerdius.game.audio.Sfx
import com.nerdius.game.data.model.GameData
import com.nerdius.game.data.model.GameItem
import com.nerdius.game.data.model.ItemCatalog
import com.nerdius.game.data.model.ItemSlot
import com.nerdius.game.data.model.Rarity
import com.nerdius.game.ui.components.*

/** Backdrop for the Bag tab: the sunny meadow. */
@Composable
fun MeadowBackdrop() {
    AssetImage(GameArt.meadow, Modifier.fillMaxSize(), ContentScale.Crop)
}

private enum class BagTab(val label: String) { Equipment("Equipment"), Potions("Potions") }

/**
 * The Bag tab: the hero with four equipment slots, and the bag grid below.
 * Tap an item to see it and equip / unequip it. Rendered under an overlaid header.
 */
@Composable
fun InventoryScreen(
    gameData: GameData,
    onToggleEquip: (GameItem) -> Unit,
) {
    var tab by remember { mutableStateOf(BagTab.Equipment) }
    var rarityFilter by remember { mutableStateOf<Rarity?>(null) }
    var inspecting by remember { mutableStateOf<GameItem?>(null) }

    // Inventory holds names (duplicates allowed); show each item once with a count.
    val owned = remember(gameData.inventory.toList()) {
        gameData.inventory.groupingBy { it }.eachCount()
            .mapNotNull { (name, count) -> ItemCatalog.find(name)?.let { it to count } }
            .sortedWith(compareByDescending<Pair<GameItem, Int>> { it.first.rarity.ordinal }.thenBy { it.first.name })
    }
    val shown = owned.filter { (item, _) ->
        (if (tab == BagTab.Potions) item.slot == ItemSlot.Potion else item.slot.isEquipment) &&
            (rarityFilter == null || item.rarity == rarityFilter)
    }
    val equipped = gameData.equipped.mapNotNull { (slot, name) -> ItemCatalog.find(name)?.let { slot to it } }.toMap()

    Column(Modifier.fillMaxSize()) {
        Spacer(Modifier.statusBarsPadding().height(112.dp))
        HeroWithSlots(equipped, onSlotClick = { item -> inspecting = item })
        BagPanel(
            modifier = Modifier.weight(1f),
            tab = tab,
            onTab = { tab = it },
            rarityFilter = rarityFilter,
            onRarityFilter = { rarityFilter = it },
            items = shown,
            equippedNames = gameData.equipped.values.toSet(),
            onItemClick = { inspecting = it },
        )
    }

    inspecting?.let { item ->
        ItemDetailDialog(
            item = item,
            count = owned.firstOrNull { it.first == item }?.second ?: 0,
            isEquipped = gameData.equipped[item.slot.name] == item.name,
            onToggleEquip = { onToggleEquip(item); inspecting = null },
            onDismiss = { inspecting = null },
        )
    }
}

@Composable
private fun HeroWithSlots(equipped: Map<String, GameItem>, onSlotClick: (GameItem) -> Unit) {
    val float = rememberInfiniteTransition(label = "hero")
    val bob by float.animateFloat(
        0f, -6f, infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bob",
    )
    Box(
        Modifier
            .fillMaxWidth()
            .height(230.dp)
            .padding(horizontal = 16.dp)
    ) {
        AssetImage(
            GameArt.hero,
            Modifier
                .align(Alignment.Center)
                .size(230.dp)
                .graphicsLayer { translationY = bob.dp.toPx() },
        )
        Column(Modifier.align(Alignment.CenterStart), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            EquipSlot(ItemSlot.Accessory, equipped[ItemSlot.Accessory.name], onSlotClick)
            EquipSlot(ItemSlot.Weapon, equipped[ItemSlot.Weapon.name], onSlotClick)
        }
        Column(Modifier.align(Alignment.CenterEnd), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            EquipSlot(ItemSlot.Armor, equipped[ItemSlot.Armor.name], onSlotClick)
            EquipSlot(ItemSlot.Potion, equipped[ItemSlot.Potion.name], onSlotClick)
        }
    }
}

@Composable
private fun EquipSlot(slot: ItemSlot, item: GameItem?, onClick: (GameItem) -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Box(
            Modifier
                .size(64.dp)
                .pressable(enabled = item != null, pressedOffset = 1.dp) { item?.let(onClick) }
                .clip(shape)
                .background(Color(0xFF8A5A2B))
                .padding(2.5.dp)
                .background(Color(0xFFF6E3C0), RoundedCornerShape(10.dp))
                .border(1.dp, Color(0xFFD9B98A), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (item != null) {
                AssetImage(item.art, Modifier.size(50.dp))
            } else {
                Box(Modifier.size(8.dp).rotate(45f).background(Color(0xFFD9B98A)))
            }
        }
        Text(
            slot.label,
            style = bodyText(11.sp, Color(0xFF4A2E17), FontWeight.ExtraBold),
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFFFFF4DC))
                .padding(horizontal = 8.dp, vertical = 1.dp),
        )
    }
}

@Composable
private fun BagPanel(
    modifier: Modifier,
    tab: BagTab,
    onTab: (BagTab) -> Unit,
    rarityFilter: Rarity?,
    onRarityFilter: (Rarity?) -> Unit,
    items: List<Pair<GameItem, Int>>,
    equippedNames: Set<String>,
    onItemClick: (GameItem) -> Unit,
) {
    Box(
        modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, top = 18.dp, bottom = 92.dp)
    ) {
        AssetImage(GameArt.woodPanel, Modifier.matchParentSize(), ContentScale.FillBounds)
        Column(Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp, top = 30.dp, bottom = 16.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RarityDropdown(rarityFilter, onRarityFilter, Modifier.weight(1f))
                BagTab.entries.forEach { t -> TabChip(t.label, t == tab) { onTab(t) } }
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x55241005))
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(items, key = { it.first.name }) { (item, count) ->
                    BagTile(item, count, item.name in equippedNames) { onItemClick(item) }
                }
                // Empty slots so the grid always looks like a bag
                items(maxOf(0, 12 - items.size)) { EmptyTile() }
            }
        }
        // "Bag" sign hanging over the top edge
        TitlePill("Bag", 20.sp, Modifier.align(Alignment.TopCenter).offset(y = (-16).dp))
    }
}

@Composable
private fun RarityDropdown(value: Rarity?, onChange: (Rarity?) -> Unit, modifier: Modifier) {
    var open by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(10.dp)
    Box(modifier) {
        Row(
            Modifier
                .fillMaxWidth()
                .pressable(pressedOffset = 1.dp) { open = true }
                .clip(shape)
                .background(Color(0xFF4A2A14))
                .border(1.5.dp, Color(0xFFC79A62), shape)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(value?.label ?: "Rarity", style = gameText(13.sp, Color(0xFFFFF1D0)), modifier = Modifier.weight(1f), maxLines = 1)
            GameIconGlyph(GameIcon.ChevronDown, 16.dp, Color(0xFFFFD899))
        }
        DropdownMenu(open, onDismissRequest = { open = false }, containerColor = Color(0xFFFFF1D7)) {
            DropdownMenuItem(text = { Text("All rarities", style = bodyText(14.sp, WebColors.ink, FontWeight.Bold)) }, onClick = { onChange(null); open = false })
            Rarity.entries.forEach { r ->
                DropdownMenuItem(
                    text = { Text(r.label, style = bodyText(14.sp, WebColors.ink, FontWeight.Bold)) },
                    leadingIcon = { Box(Modifier.size(10.dp).clip(CircleShape).background(rarityColor(r))) },
                    onClick = { onChange(r); open = false },
                )
            }
        }
    }
}

@Composable
private fun TabChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Text(
        label,
        style = gameText(13.sp, if (selected) WebColors.ink else Color(0xFFFFF1D0)),
        modifier = Modifier
            .pressable(pressedOffset = 1.dp, onClick = onClick)
            .clip(shape)
            .background(if (selected) Brush.verticalGradient(listOf(Color(0xFFFFE9A8), Color(0xFFF4C35B))) else Brush.verticalGradient(listOf(Color(0xFF5A341A), Color(0xFF41230F))))
            .border(1.5.dp, Color(0xFF8A5A2B), shape)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    )
}

@Composable
private fun BagTile(item: GameItem, count: Int, equipped: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        Modifier
            .aspectRatio(1f)
            .pressable(pressedOffset = 1.dp, onClick = onClick)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFF8C5C33), Color(0xFF6B4423))))
            .border(2.dp, if (equipped) Color(0xFFFFD43B) else rarityColor(item.rarity).copy(alpha = 0.8f), shape),
        contentAlignment = Alignment.Center,
    ) {
        AssetImage(item.art, Modifier.fillMaxSize(0.78f))
        if (count > 1) {
            Text(
                "x$count",
                style = bodyText(11.sp, Color(0xFFFFF4DE), FontWeight.Black, textShadow()),
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 4.dp, bottom = 1.dp),
            )
        }
        if (equipped) {
            Text(
                "E",
                style = gameText(10.sp, WebColors.ink),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(3.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFFD43B))
                    .padding(horizontal = 4.dp),
            )
        }
    }
}

@Composable
private fun EmptyTile() {
    val shape = RoundedCornerShape(10.dp)
    Box(
        Modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(Color(0x33000000))
            .border(1.5.dp, Color(0x55E7C79A), shape),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(6.dp).rotate(45f).background(Color(0x55E7C79A)))
    }
}

@Composable
private fun ItemDetailDialog(
    item: GameItem,
    count: Int,
    isEquipped: Boolean,
    onToggleEquip: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFFDBA864))
                .padding(4.dp)
                .background(Color(0xFF61391F), RoundedCornerShape(12.dp))
                .padding(3.dp)
                .background(Color(0xFFFFF1D7), RoundedCornerShape(10.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            RarityBadge(item.rarity)
            Box(contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(150.dp)
                        .background(Brush.radialGradient(listOf(rarityColor(item.rarity).copy(alpha = 0.5f), Color.Transparent)), CircleShape)
                )
                AssetImage(item.art, Modifier.size(120.dp))
            }
            Text(item.name, style = gameText(24.sp, WebColors.ink), textAlign = TextAlign.Center)
            Text(
                "${item.slot.label}${if (count > 1) " · You own $count" else ""}",
                style = bodyText(14.sp, WebColors.muted, FontWeight.Bold),
            )
            if (item.slot == ItemSlot.Potion) {
                Text(
                    "Equip it to bring it into battle. Each use restores 1 heart.",
                    style = bodyText(13.sp, WebColors.muted),
                    textAlign = TextAlign.Center,
                )
            }
            GameGoldButton(
                if (isEquipped) "Unequip" else "Equip",
                Modifier.fillMaxWidth().heightIn(min = 48.dp),
                fontSize = 20.sp,
                sound = if (isEquipped) Sfx.Unequip else Sfx.Equip,
                onClick = onToggleEquip,
            )
            Text(
                "Close",
                style = gameText(15.sp, Color(0xFF785A3A)),
                modifier = Modifier.pressable(pressedOffset = 1.dp, onClick = onDismiss).padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }
    }
}
