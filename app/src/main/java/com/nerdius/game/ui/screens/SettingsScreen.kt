package com.nerdius.game.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nerdius.game.data.model.UserSettings
import com.nerdius.game.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: UserSettings,
    onUpdateSettings: (name: String?, sfxVolume: Float?, sfxMuted: Boolean?, reduceMotion: Boolean?) -> Unit,
    onBack: () -> Unit
) {
    var playerNameText by remember { mutableStateOf(settings.playerName) }
    var sfxVolume by remember { mutableFloatStateOf(settings.sfxVolume) }
    var sfxMuted by remember { mutableStateOf(settings.sfxMuted) }
    var reduceMotion by remember { mutableStateOf(settings.reduceMotion) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("PENGATURAN", fontWeight = FontWeight.Bold) },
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
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Profile Bento Card
            SettingsCard(title = "PROFIL PETUALANG") {
                OutlinedTextField(
                    value = playerNameText,
                    onValueChange = {
                        playerNameText = it
                        onUpdateSettings(it, null, null, null)
                    },
                    label = { Text("Nama Petualang") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GoldAccent,
                        unfocusedBorderColor = GoldBorder,
                        focusedLabelColor = GoldAccent,
                        unfocusedLabelColor = TextMuted,
                        focusedTextColor = TextLight,
                        unfocusedTextColor = TextLight
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Audio & Preferences Card
            SettingsCard(title = "PREFERENSI AUDIO & TAMPILAN") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Suara SFX (Mute)", color = TextLight)
                        Switch(
                            checked = sfxMuted,
                            onCheckedChange = {
                                sfxMuted = it
                                onUpdateSettings(null, null, it, null)
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = GoldAccent)
                        )
                    }

                    Text("Volume SFX", color = TextMuted, fontSize = 12.sp)
                    Slider(
                        value = sfxVolume,
                        onValueChange = {
                            sfxVolume = it
                            onUpdateSettings(null, it, null, null)
                        },
                        colors = SliderDefaults.colors(thumbColor = GoldAccent, activeTrackColor = GoldBorder)
                    )

                    HorizontalDivider(color = PlankWood)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Kurangi Animasi (Reduce Motion)", color = TextLight)
                        Switch(
                            checked = reduceMotion,
                            onCheckedChange = {
                                reduceMotion = it
                                onUpdateSettings(null, null, null, it)
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = GoldAccent)
                        )
                    }
                }
            }

            // Subscription Plan Card
            SettingsCard(title = "PAKET NAKAMA / MEMBERSHIP") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PlanRow("Free", "Rp0 / Bulan", "Aktif", GoldAccent)
                    PlanRow("Traveler", "Rp35.000 / Bulan", "Coming Soon", TextMuted)
                    PlanRow("Master", "Rp80.000 / Bulan", "Coming Soon", TextMuted)
                }
            }
        }
    }
}

@Composable
fun SettingsCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(CardBackground, RoundedCornerShape(12.dp))
            .border(1.dp, GoldBorder, RoundedCornerShape(12.dp))
            .padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                color = GoldAccent,
                fontSize = 14.sp
            )
            content()
        }
    }
}

@Composable
fun PlanRow(name: String, price: String, status: String, statusColor: androidx.compose.ui.graphics.Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(DarkBackground, RoundedCornerShape(8.dp))
            .padding(12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(name, fontWeight = FontWeight.Bold, color = TextLight)
            Text(price, fontSize = 12.sp, color = TextMuted)
        }
        Text(status, fontWeight = FontWeight.Bold, color = statusColor, fontSize = 12.sp)
    }
}
