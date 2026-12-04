package com.nerdius.game.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nerdius.game.data.model.Expedition
import com.nerdius.game.data.model.Region
import com.nerdius.game.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdventureScreen(
    expeditions: List<Expedition>,
    onStartBattle: (expeditionId: String, chapter: Int) -> Unit,
    onBack: () -> Unit
) {
    var selectedExpedition by remember { mutableStateOf(expeditions.firstOrNull()) }
    var selectedRegion by remember { mutableStateOf<Region?>(selectedExpedition?.regions?.firstOrNull()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("PILIH EKSPEDISI", fontWeight = FontWeight.Bold) },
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Expedition Selector Tabs / List
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(expeditions) { expedition ->
                    ExpeditionCard(
                        expedition = expedition,
                        isSelected = expedition.id == selectedExpedition?.id,
                        onSelect = {
                            selectedExpedition = expedition
                            selectedRegion = expedition.regions.firstOrNull()
                        }
                    )
                }

                selectedExpedition?.let { exp ->
                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "BAB / REGION (${exp.title})",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = GoldAccent
                        )
                    }

                    items(exp.regions) { region ->
                        RegionCard(
                            region = region,
                            isSelected = region.chapter == selectedRegion?.chapter,
                            onSelect = { selectedRegion = region }
                        )
                    }
                }

                selectedRegion?.let { region ->
                    item {
                        Spacer(modifier = Modifier.height(16.dp))
                        RegionBriefingCard(
                            region = region,
                            onStart = {
                                selectedExpedition?.let { exp ->
                                    onStartBattle(exp.id, region.chapter)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ExpeditionCard(
    expedition: Expedition,
    isSelected: Boolean,
    onSelect: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (isSelected) PlankWood else CardBackground,
                RoundedCornerShape(12.dp)
            )
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) GoldAccent else GoldBorder,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onSelect)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = expedition.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = TextLight
                )
                Text(
                    text = "${expedition.regions.size} Chapter • Progres: ${expedition.progress}%",
                    fontSize = 12.sp,
                    color = TextMuted
                )
            }
        }
    }
}

@Composable
fun RegionCard(
    region: Region,
    isSelected: Boolean,
    onSelect: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (isSelected) SilverPanel else CardBackground,
                RoundedCornerShape(8.dp)
            )
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) GoldAccent else TextMuted,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onSelect)
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Chapter ${region.chapter}: ${region.title}",
                fontWeight = FontWeight.Bold,
                color = TextLight,
                fontSize = 14.sp
            )
            Text(
                text = "${region.questions} Soal",
                fontSize = 12.sp,
                color = GoldAccent
            )
        }
    }
}

@Composable
fun RegionBriefingCard(
    region: Region,
    onStart: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CardBackground, RoundedCornerShape(16.dp))
            .border(2.dp, GoldBorder, RoundedCornerShape(16.dp))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "MATERI RINGKAS - ${region.title}",
            fontWeight = FontWeight.Bold,
            color = GoldAccent,
            fontSize = 16.sp
        )

        Text(
            text = region.material ?: region.summary,
            fontSize = 14.sp,
            color = TextLight,
            lineHeight = 20.sp
        )

        Button(
            onClick = onStart,
            colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text(
                text = "MULAI BATTLE (10 SOAL)",
                color = DarkBackground,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }
    }
}
