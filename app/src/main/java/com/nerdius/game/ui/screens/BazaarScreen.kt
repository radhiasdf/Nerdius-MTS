package com.nerdius.game.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nerdius.game.data.model.SummonRewardItem
import com.nerdius.game.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BazaarScreen(
    gems: Int,
    summonRewards: List<SummonRewardItem>,
    onPerformSummon: (count: Int) -> Boolean,
    onClearRewards: () -> Unit,
    onBack: () -> Unit
) {
    var showInsufficientGemsPopup by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("BAZAAR SUMMON", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PlankWood,
                    titleContentColor = GoldAccent,
                    navigationIconContentColor = GoldAccent
                )
            )
        },
        containerColor = DarkBackground
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Gems Balance Badge
            Surface(
                color = CardBackground,
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, GoldBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("💎 GEMS SAYA: ", fontWeight = FontWeight.Bold, color = TextLight)
                    Text("$gems", fontWeight = FontWeight.Bold, color = RarityEpic, fontSize = 18.sp)
                }
            }

            if (summonRewards.isNotEmpty()) {
                // Summon Reveal Screen
                Text(
                    text = "REWARD GACHA DIBUKA!",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = GoldAccent
                )

                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(summonRewards) { item ->
                        SummonCardItem(item)
                    }
                }

                Button(
                    onClick = onClearRewards,
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("KUMPULKAN SEMUA", color = DarkBackground, fontWeight = FontWeight.Bold)
                }
            } else {
                // Chest / Gacha Banners
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .background(CardBackground, RoundedCornerShape(16.dp))
                        .border(2.dp, GoldBorder, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("🎁", fontSize = 80.sp)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "PETI BAZAAR AJAIB",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = GoldAccent
                        )
                        Text(
                            text = "Dapatkan Robe, Staff, Sword, dan Elixir langka!",
                            fontSize = 13.sp,
                            color = TextMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )
                    }
                }

                // Summon Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Button(
                        onClick = {
                            val success = onPerformSummon(1)
                            if (!success) showInsufficientGemsPopup = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PlankWood),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("SUMMON 1X", fontWeight = FontWeight.Bold, color = TextLight)
                            Text("100 Gems", fontSize = 12.sp, color = GoldAccent)
                        }
                    }

                    Button(
                        onClick = {
                            val success = onPerformSummon(10)
                            if (!success) showInsufficientGemsPopup = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("SUMMON 10X", fontWeight = FontWeight.Bold, color = DarkBackground)
                            Text("900 Gems (DISKON!)", fontSize = 12.sp, color = DarkBackground)
                        }
                    }
                }
            }
        }

        // Insufficient Gems Popup Dialog
        if (showInsufficientGemsPopup) {
            AlertDialog(
                onDismissRequest = { showInsufficientGemsPopup = false },
                title = { Text("GEMS TIDAK CUKUP", color = HpRed, fontWeight = FontWeight.Bold) },
                text = { Text("Selesaikan ekspedisi battle quiz untuk mendapatkan tambahan gems!", color = TextLight) },
                confirmButton = {
                    Button(
                        onClick = { showInsufficientGemsPopup = false },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldAccent)
                    ) {
                        Text("OK", color = DarkBackground, fontWeight = FontWeight.Bold)
                    }
                },
                containerColor = CardBackground
            )
        }
    }
}

@Composable
fun SummonCardItem(item: SummonRewardItem) {
    val rarityColor = when (item.rarity) {
        "Rare" -> RarityRare
        "Epic" -> RarityEpic
        "Legendary" -> RarityLegendary
        else -> RarityCommon
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(110.dp)
            .background(CardBackground, RoundedCornerShape(12.dp))
            .border(2.dp, rarityColor, RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = item.rarity.uppercase(),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = rarityColor
                )
                Text(
                    text = item.category,
                    fontSize = 10.sp,
                    color = TextMuted
                )
            }

            Text(
                text = item.name,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = TextLight
            )
        }
    }
}
