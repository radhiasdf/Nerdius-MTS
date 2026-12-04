package com.nerdius.game.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nerdius.game.data.model.*
import com.nerdius.game.data.remote.GeminiForgeEngine
import com.nerdius.game.data.repository.GameRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class ForgeUiState {
    object Idle : ForgeUiState()
    data class Forging(val progressMessage: String) : ForgeUiState()
    data class Success(val expeditionTitle: String) : ForgeUiState()
    data class Error(val message: String) : ForgeUiState()
}

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = GameRepository(application)
    private val geminiForgeEngine = GeminiForgeEngine()

    val gameData: StateFlow<GameData> = repository.gameData
    val userSettings: StateFlow<UserSettings> = repository.userSettings

    private val _battleSnapshot = MutableStateFlow<BattleSnapshot?>(null)
    val battleSnapshot: StateFlow<BattleSnapshot?> = _battleSnapshot.asStateFlow()

    private val _forgeState = MutableStateFlow<ForgeUiState>(ForgeUiState.Idle)
    val forgeState: StateFlow<ForgeUiState> = _forgeState.asStateFlow()

    private val _summonRewards = MutableStateFlow<List<SummonRewardItem>>(emptyList())
    val summonRewards: StateFlow<List<SummonRewardItem>> = _summonRewards.asStateFlow()

    init {
        _battleSnapshot.value = repository.getBattleSnapshot()
    }

    fun startBattle(expeditionId: String, chapter: Int) {
        _battleSnapshot.value = repository.startBattle(expeditionId, chapter)
    }

    fun answerQuestion(questionId: String, selectedIndex: Int) {
        _battleSnapshot.value = repository.answerQuestion(questionId, selectedIndex)
    }

    fun restartBattle() {
        _battleSnapshot.value = repository.restartBattle()
    }

    fun exitBattle() {
        repository.exitBattle()
        _battleSnapshot.value = null
    }

    fun completeBattle() {
        _battleSnapshot.value = repository.completeBattle()
    }

    fun performSummon(count: Int): Boolean {
        val rewards = repository.performSummon(count)
        if (rewards.isNotEmpty()) {
            _summonRewards.value = rewards
            return true
        }
        return false
    }

    fun clearSummonRewards() {
        _summonRewards.value = emptyList()
    }

    fun uploadPdfForge(pdfUri: Uri, apiKey: String) {
        if (apiKey.isBlank()) {
            _forgeState.value = ForgeUiState.Error("Please enter a valid Gemini API Key")
            return
        }

        viewModelScope.launch {
            _forgeState.value = ForgeUiState.Forging("Analyzing PDF and generating 10 questions per chapter...")
            try {
                val expedition = geminiForgeEngine.generateExpeditionFromPdf(
                    context = getApplication(),
                    pdfUri = pdfUri,
                    apiKey = apiKey.trim()
                )
                repository.addExpedition(expedition)
                _forgeState.value = ForgeUiState.Success(expedition.title)
            } catch (e: Exception) {
                _forgeState.value = ForgeUiState.Error(e.message ?: "Failed to generate expedition from PDF")
            }
        }
    }

    fun resetForgeState() {
        _forgeState.value = ForgeUiState.Idle
    }

    fun updateSettings(name: String? = null, sfxVolume: Float? = null, sfxMuted: Boolean? = null, reduceMotion: Boolean? = null) {
        repository.updateSettings(name, sfxVolume, sfxMuted, reduceMotion)
    }
}
