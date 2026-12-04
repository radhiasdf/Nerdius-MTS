package com.nerdius.game

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.nerdius.game.ui.screens.*
import com.nerdius.game.ui.theme.DarkBackground
import com.nerdius.game.ui.theme.NerdiusTheme
import com.nerdius.game.ui.viewmodel.ForgeUiState
import com.nerdius.game.ui.viewmodel.GameViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            NerdiusTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = DarkBackground
                ) {
                    NerdiusApp(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
fun NerdiusApp(viewModel: GameViewModel) {
    val navController = rememberNavController()
    val gameData by viewModel.gameData.collectAsState()
    val userSettings by viewModel.userSettings.collectAsState()
    val battleSnapshot by viewModel.battleSnapshot.collectAsState()
    val forgeState by viewModel.forgeState.collectAsState()
    val summonRewards by viewModel.summonRewards.collectAsState()

    var showForgeDialog by remember { mutableStateOf(false) }

    NavHost(navController = navController, startDestination = "auth") {
        composable("auth") {
            AuthScreen(
                onSignInSuccess = {
                    navController.navigate("home") {
                        popUpTo("auth") { inclusive = true }
                    }
                }
            )
        }

        composable("home") {
            HomeScreen(
                gameData = gameData,
                userSettings = userSettings,
                forgeState = forgeState,
                onNavigateToAdventure = { navController.navigate("adventure") },
                onNavigateToBazaar = { navController.navigate("bazaar") },
                onNavigateToInventory = { navController.navigate("inventory") },
                onNavigateToSettings = { navController.navigate("settings") },
                onOpenForgeDialog = { showForgeDialog = true }
            )
        }

        composable("adventure") {
            AdventureScreen(
                expeditions = gameData.expeditions,
                onStartBattle = { expId, chapter ->
                    viewModel.startBattle(expId, chapter)
                    navController.navigate("battle")
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable("battle") {
            BattleScreen(
                snapshot = battleSnapshot,
                onAnswer = { qId, selectedIdx ->
                    viewModel.answerQuestion(qId, selectedIdx)
                },
                onRestart = { viewModel.restartBattle() },
                onExit = {
                    viewModel.exitBattle()
                    navController.popBackStack()
                },
                onComplete = {
                    viewModel.completeBattle()
                    viewModel.exitBattle()
                    navController.popBackStack("home", false)
                }
            )
        }

        composable("bazaar") {
            BazaarScreen(
                gems = gameData.gems,
                summonRewards = summonRewards,
                onPerformSummon = { count -> viewModel.performSummon(count) },
                onClearRewards = { viewModel.clearSummonRewards() },
                onBack = { navController.popBackStack() }
            )
        }

        composable("inventory") {
            InventoryScreen(
                inventory = gameData.inventory,
                onBack = { navController.popBackStack() }
            )
        }

        composable("settings") {
            SettingsScreen(
                settings = userSettings,
                onUpdateSettings = { name, sfxVolume, sfxMuted, reduceMotion ->
                    viewModel.updateSettings(name, sfxVolume, sfxMuted, reduceMotion)
                },
                onBack = { navController.popBackStack() }
            )
        }
    }

    if (showForgeDialog) {
        ForgeDialog(
            forgeState = forgeState,
            onUploadPdf = { pdfUri, apiKey ->
                viewModel.uploadPdfForge(pdfUri, apiKey)
            },
            onDismiss = {
                showForgeDialog = false
                if (forgeState is ForgeUiState.Success || forgeState is ForgeUiState.Error) {
                    viewModel.resetForgeState()
                }
            }
        )
    }
}
