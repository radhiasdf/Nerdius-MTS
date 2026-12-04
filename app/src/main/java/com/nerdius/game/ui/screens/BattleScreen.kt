package com.nerdius.game.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nerdius.game.data.model.BattleSnapshot
import com.nerdius.game.ui.theme.*

@Composable
fun BattleScreen(
    snapshot: BattleSnapshot?,
    onAnswer: (questionId: String, selectedIndex: Int) -> Unit,
    onRestart: () -> Unit,
    onExit: () -> Unit,
    onComplete: () -> Unit
) {
    var showPauseDialog by remember { mutableStateOf(false) }
    var selectedOptionIndex by remember { mutableStateOf<Int?>(null) }

    if (snapshot == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBackground),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = GoldAccent)
        }
        return
    }

    // Reset selected option when question changes
    LaunchedEffect(snapshot.question?.id) {
        selectedOptionIndex = null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // TOP ROW: 2D Battle Visualization Stage
            BattleVisualStage(
                playerHp = snapshot.playerHp,
                playerMaxHp = snapshot.playerMaxHp,
                enemyHp = snapshot.enemyHp,
                enemyMaxHp = snapshot.enemyMaxHp,
                enemiesDefeated = snapshot.enemiesDefeated,
                onOpenMenu = { showPauseDialog = true }
            )

            // MIDDLE ROW: Separate Plank HP Bar Panel
            PlankHpPanel(
                playerHp = snapshot.playerHp,
                playerMaxHp = snapshot.playerMaxHp,
                enemyHp = snapshot.enemyHp,
                enemyMaxHp = snapshot.enemyMaxHp
            )

            // BOTTOM ROW: Quiz & Feedback Interface
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(16.dp)
            ) {
                if (snapshot.finished || snapshot.question == null) {
                    BattleResultView(
                        status = snapshot.status,
                        goldReward = snapshot.goldReward,
                        gemsReward = snapshot.gemsReward,
                        xpReward = snapshot.xpReward,
                        total = snapshot.total,
                        correct = snapshot.correct,
                        onComplete = onComplete
                    )
                } else {
                    val question = snapshot.question
                    val feedback = snapshot.feedback

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Soal ${snapshot.answers.size + 1} / ${snapshot.total}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = GoldAccent
                        )

                        Text(
                            text = question.prompt,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextLight,
                            lineHeight = 22.sp
                        )

                        // 4 Option Buttons
                        question.options.forEachIndexed { index, optionText ->
                            val isSelected = selectedOptionIndex == index
                            val optionLetter = ('A' + index).toString()

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        if (isSelected) PlankWood else CardBackground,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) GoldAccent else TextMuted,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable {
                                        if (feedback == null) {
                                            selectedOptionIndex = index
                                        }
                                    }
                                    .padding(14.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "$optionLetter.",
                                        fontWeight = FontWeight.Bold,
                                        color = GoldAccent,
                                        fontSize = 14.sp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = optionText,
                                        color = TextLight,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }

                        // Feedback Box (after question is answered)
                        if (feedback != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        if (feedback.correct) HpGreen.copy(alpha = 0.2f) else HpRed.copy(alpha = 0.2f),
                                        RoundedCornerShape(8.dp)
                                    )
                                    .border(
                                        1.dp,
                                        if (feedback.correct) HpGreen else HpRed,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .padding(12.dp)
                            ) {
                                Column {
                                    Text(
                                        text = if (feedback.correct) "BENAR! +50 Damage ke Musuh" else "SALAH! -50 Damage ke Pemain",
                                        fontWeight = FontWeight.Bold,
                                        color = if (feedback.correct) HpGreen else HpRed,
                                        fontSize = 14.sp
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = feedback.explanation,
                                        color = TextLight,
                                        fontSize = 13.sp
                                    )
                                    if (feedback.sourcePage > 0) {
                                        Text(
                                            text = "Referensi: Halaman ${feedback.sourcePage}",
                                            color = TextMuted,
                                            fontSize = 11.sp,
                                            modifier = Modifier.padding(top = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Submit / Next Button
                        Button(
                            onClick = {
                                if (feedback != null) {
                                    // Next question
                                    selectedOptionIndex = null
                                } else {
                                    selectedOptionIndex?.let { idx ->
                                        onAnswer(question.id, idx)
                                    }
                                }
                            },
                            enabled = selectedOptionIndex != null || feedback != null,
                            colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Text(
                                text = if (feedback != null) "SOAL BERIKUTNYA" else "SUBMIT JAWABAN",
                                color = DarkBackground,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Pause Menu Dialog
        if (showPauseDialog) {
            AlertDialog(
                onDismissRequest = { showPauseDialog = false },
                title = { Text("PAUSE GAME", color = GoldAccent, fontWeight = FontWeight.Bold) },
                text = { Text("Pilih tindakan untuk pertempuran ini:", color = TextLight) },
                confirmButton = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { showPauseDialog = false },
                            colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("LANJUTKAN", color = DarkBackground, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                showPauseDialog = false
                                onRestart()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SilverPanel),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("RESTART (RESET BATTLE)", color = TextLight)
                        }
                        Button(
                            onClick = {
                                showPauseDialog = false
                                onExit()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = HpRed),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("KELUAR (DISCARD ATTEMPT)", color = TextLight, fontWeight = FontWeight.Bold)
                        }
                    }
                },
                containerColor = CardBackground
            )
        }
    }
}

@Composable
fun BattleVisualStage(
    playerHp: Int,
    playerMaxHp: Int,
    enemyHp: Int,
    enemyMaxHp: Int,
    enemiesDefeated: Int,
    onOpenMenu: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp)
            .background(CardBackground)
            .border(2.dp, GoldBorder)
    ) {
        // Pause Hamburger Icon Top Right
        IconButton(
            onClick = onOpenMenu,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
        ) {
            Icon(Icons.Default.Menu, contentDescription = "Menu", tint = GoldAccent)
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Player Character Sprite View
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(PlankWood)
                        .border(2.dp, GoldAccent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("🧙‍♂️", fontSize = 40.sp)
                }
                Text("MC Nerd", color = TextLight, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }

            Text("VS", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = GoldAccent)

            // Enemy Monster Sprite View
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (enemyHp > 0) {
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .clip(CircleShape)
                            .background(PlankWood)
                            .border(2.dp, HpRed, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("👹", fontSize = 40.sp)
                    }
                    Text("Monster (${enemiesDefeated + 1}/5)", color = HpRed, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                } else {
                    Text("Kalah! 💀", color = GoldAccent, fontSize = 16.sp)
                }
            }
        }
    }
}

@Composable
fun PlankHpPanel(
    playerHp: Int,
    playerMaxHp: Int,
    enemyHp: Int,
    enemyMaxHp: Int
) {
    Surface(
        color = SilverPanel,
        tonalElevation = 6.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("❤️", fontSize = 16.sp)

            // Player Green Health Bar
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Player HP: $playerHp / $playerMaxHp",
                    fontSize = 11.sp,
                    color = TextLight,
                    fontWeight = FontWeight.Bold
                )
                val animatedPlayerHp by animateFloatAsState(
                    targetValue = playerHp.toFloat() / playerMaxHp.toFloat(),
                    animationSpec = tween(500), label = "playerHp"
                )
                LinearProgressIndicator(
                    progress = { animatedPlayerHp },
                    color = HpGreen,
                    trackColor = DarkBackground,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            }

            // Enemy Red Health Bar
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Enemy HP: $enemyHp / $enemyMaxHp",
                    fontSize = 11.sp,
                    color = TextLight,
                    fontWeight = FontWeight.Bold
                )
                val animatedEnemyHp by animateFloatAsState(
                    targetValue = enemyHp.toFloat() / enemyMaxHp.toFloat(),
                    animationSpec = tween(500), label = "enemyHp"
                )
                LinearProgressIndicator(
                    progress = { animatedEnemyHp },
                    color = HpRed,
                    trackColor = DarkBackground,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            }
        }
    }
}

@Composable
fun BattleResultView(
    status: String,
    goldReward: Int,
    gemsReward: Int,
    xpReward: Int,
    total: Int,
    correct: Int,
    onComplete: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CardBackground, RoundedCornerShape(16.dp))
            .border(2.dp, GoldBorder, RoundedCornerShape(16.dp))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        val isPassed = status == "passed"

        Text(
            text = if (isPassed) "VICTORY! 🎉" else "DEFEAT 💀",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = if (isPassed) GoldAccent else HpRed
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Skor: $correct / $total Soal Benar",
            fontSize = 18.sp,
            color = TextLight
        )

        Spacer(modifier = Modifier.height(24.dp))

        if (isPassed) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "HADIAH DIPEROLEH:",
                    fontWeight = FontWeight.Bold,
                    color = GoldAccent
                )
                Text(text = "+$goldReward Gold", color = GoldAccent, fontSize = 16.sp)
                Text(text = "+$gemsReward Gems", color = RarityEpic, fontSize = 16.sp)
                Text(text = "+$xpReward XP", color = HpGreen, fontSize = 16.sp)
            }
        } else {
            Text(
                text = "Pemain kalah! Tidak ada reward yang diperoleh.",
                color = TextMuted,
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = onComplete,
            colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text(
                text = "KEMBALI KE HUB",
                color = DarkBackground,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }
    }
}
