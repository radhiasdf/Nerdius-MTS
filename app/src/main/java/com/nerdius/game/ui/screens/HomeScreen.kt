package com.nerdius.game.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.nerdius.game.data.model.GameData
import com.nerdius.game.data.model.UserSettings
import com.nerdius.game.ui.theme.*
import com.nerdius.game.ui.viewmodel.ForgeUiState

@Composable
fun HomeScreen(
    gameData: GameData,
    userSettings: UserSettings,
    forgeState: ForgeUiState,
    onNavigateToAdventure: () -> Unit,
    onNavigateToBazaar: () -> Unit,
    onNavigateToInventory: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onOpenForgeDialog: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Tavern Background Image
        AsyncImage(
            model = "file:///android_asset/background/pub.webp",
            contentDescription = "Pub Background",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Dark Overlay for readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.35f))
        )

        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Top Player Plank Header
            TopPlayerHeader(
                playerName = userSettings.playerName,
                gold = gameData.gold,
                gems = gameData.gems,
                xp = gameData.xp,
                onOpenSettings = onNavigateToSettings
            )

            // Main Content Area (Scrollable)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // "The Study Forge" Scroll Card
                StudyForgeScrollCard(
                    forgeState = forgeState,
                    onOpenForgeDialog = onOpenForgeDialog
                )

                // "Continue Adventure" Bookshelf Section
                ContinueAdventureSection(
                    gameData = gameData,
                    onStartAdventure = onNavigateToAdventure
                )
            }

            // Bottom Navigation Bar
            BottomNavBar(
                activeTab = "hub",
                onNavigateToHub = {},
                onNavigateToAdventure = onNavigateToAdventure,
                onNavigateToBazaar = onNavigateToBazaar,
                onNavigateToInventory = onNavigateToInventory
            )
        }
    }
}

@Composable
fun TopPlayerHeader(
    playerName: String,
    gold: Int,
    gems: Int,
    xp: Int,
    onOpenSettings: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(90.dp)
            .padding(8.dp)
    ) {
        // Plank Background
        AsyncImage(
            model = "file:///android_asset/icon/header plank.webp",
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize()
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Player Avatar & Info
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AsyncImage(
                    model = "file:///android_asset/character/Profiles/Nerd profile.png",
                    contentDescription = "Avatar",
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .border(2.dp, GoldBorder, CircleShape)
                )

                Column {
                    Text(
                        text = playerName,
                        fontWeight = FontWeight.Bold,
                        color = TextLight,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "Scholar • $xp XP",
                        color = GoldAccent,
                        fontSize = 11.sp
                    )
                }
            }

            // Gold & Gems Badges
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Gold
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    AsyncImage(
                        model = "file:///android_asset/icon/coins.webp",
                        contentDescription = "Gold",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "$gold", fontWeight = FontWeight.Bold, color = TextLight, fontSize = 12.sp)
                }

                // Gems
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    AsyncImage(
                        model = "file:///android_asset/icon/Gem.webp",
                        contentDescription = "Gems",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "$gems", fontWeight = FontWeight.Bold, color = RarityEpic, fontSize = 12.sp)
                }

                // Settings Button
                IconButton(onClick = onOpenSettings) {
                    Text("⚙️", fontSize = 20.sp)
                }
            }
        }
    }
}

@Composable
fun StudyForgeScrollCard(
    forgeState: ForgeUiState,
    onOpenForgeDialog: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(0.92f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Scroll Top
            AsyncImage(
                model = "file:///android_asset/GUI/scroll_top.png",
                contentDescription = null,
                contentScale = ContentScale.FillWidth,
                modifier = Modifier.fillMaxWidth()
            )

            // Scroll Middle Body
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = "file:///android_asset/GUI/scroll_mid.png",
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.matchParentSize()
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(20.dp)
                ) {
                    AsyncImage(
                        model = "file:///android_asset/icon/pdf.png",
                        contentDescription = "PDF Icon",
                        modifier = Modifier.size(54.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Upload study material",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Color(0xFF3E2723)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = onOpenForgeDialog,
                        colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
                        shape = RoundedCornerShape(12.dp),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .height(44.dp)
                    ) {
                        Text(
                            text = "UPLOAD PDF / FORGE ✨",
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF2D1F17),
                            fontSize = 14.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "PDF • Max 25 MB\nUpload PDF untuk buat 10-soal region otomatis!",
                        fontSize = 11.sp,
                        color = Color(0xFF5D4037),
                        textAlign = TextAlign.Center
                    )

                    if (forgeState is ForgeUiState.Forging) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = forgeState.progressMessage,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFD84315)
                        )
                    }
                }
            }

            // Scroll Bottom
            AsyncImage(
                model = "file:///android_asset/GUI/scroll_bot.png",
                contentDescription = null,
                contentScale = ContentScale.FillWidth,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun ContinueAdventureSection(
    gameData: GameData,
    onStartAdventure: () -> Unit
) {
    val activeExpedition = gameData.expeditions.firstOrNull()
    val activeRegion = activeExpedition?.regions?.firstOrNull()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(190.dp),
        contentAlignment = Alignment.Center
    ) {
        // Bookshelf Background Frame
        AsyncImage(
            model = "file:///android_asset/background/bookshelf.webp",
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(16.dp))
                .border(2.dp, GoldBorder, RoundedCornerShape(16.dp))
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.3f))
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Header Banner "Continue Adventure"
                Surface(
                    color = PlankWood,
                    shape = RoundedCornerShape(8.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, GoldAccent)
                ) {
                    Text(
                        text = "📖 Continue Adventure",
                        color = GoldAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                // Inner Card with Chapter Info & START Button
                Surface(
                    color = CardBackground.copy(alpha = 0.95f),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, GoldBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = activeExpedition?.title ?: "Tutorial",
                                fontWeight = FontWeight.Bold,
                                color = TextLight,
                                fontSize = 16.sp
                            )
                            Text(
                                text = "Chapter ${activeRegion?.chapter ?: 1} - ${activeRegion?.title ?: "Basics"}",
                                fontSize = 12.sp,
                                color = TextMuted
                            )
                        }

                        Button(
                            onClick = onStartAdventure,
                            colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(40.dp)
                        ) {
                            Text("START", fontWeight = FontWeight.Bold, color = DarkBackground)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BottomNavBar(
    activeTab: String,
    onNavigateToHub: () -> Unit,
    onNavigateToAdventure: () -> Unit,
    onNavigateToBazaar: () -> Unit,
    onNavigateToInventory: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(75.dp)
    ) {
        // Plank background
        AsyncImage(
            model = "file:///android_asset/login-signup/Plank selected.png",
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize()
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavItem("Hub", "file:///android_asset/icon/Hub.webp", activeTab == "hub", onNavigateToHub)
            NavItem("Expedition", "file:///android_asset/icon/map.webp", activeTab == "expedition", onNavigateToAdventure)
            NavItem("Bazaar", "file:///android_asset/icon/chest.webp", activeTab == "bazaar", onNavigateToBazaar)
            NavItem("Bag", "file:///android_asset/icon/bag.webp", activeTab == "bag", onNavigateToInventory)
        }
    }
}

@Composable
fun NavItem(
    label: String,
    iconAssetPath: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        AsyncImage(
            model = iconAssetPath,
            contentDescription = label,
            modifier = Modifier.size(28.dp)
        )
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color = if (isSelected) GoldAccent else TextLight
        )
    }
}
