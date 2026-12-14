package com.nerdius.game.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nerdius.game.BuildConfig
import com.nerdius.game.audio.SoundManager
import com.nerdius.game.data.local.AccountStore
import com.nerdius.game.data.model.*
import com.nerdius.game.data.remote.GeminiForgeEngine
import com.nerdius.game.data.repository.GameRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed class ForgeUiState {
    object Idle : ForgeUiState()
    data class Forging(val progressMessage: String) : ForgeUiState()
    data class Success(val expeditionTitle: String) : ForgeUiState()
    data class Error(val message: String) : ForgeUiState()
}

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val accounts = AccountStore(application)
    private val repository = GameRepository(application, accounts)
    private val geminiForgeEngine = GeminiForgeEngine()

    /** Music and sound effects; lives as long as the app's screen state. */
    val sound = SoundManager(application)

    val gameData: StateFlow<GameData> = repository.gameData
    val userSettings: StateFlow<UserSettings> = repository.userSettings

    private val _signedIn = MutableStateFlow(accounts.currentSession() != null)
    val signedIn: StateFlow<Boolean> = _signedIn.asStateFlow()

    private val _forgeState = MutableStateFlow<ForgeUiState>(ForgeUiState.Idle)
    val forgeState: StateFlow<ForgeUiState> = _forgeState.asStateFlow()

    private val _summonRewards = MutableStateFlow<List<GameItem>>(emptyList())
    val summonRewards: StateFlow<List<GameItem>> = _summonRewards.asStateFlow()

    /** True when a Gemini key was built into the app, so players don't need to type one. */
    val hasBuiltInApiKey: Boolean = BuildConfig.GEMINI_API_KEY.isNotBlank()

    // ------------------------------------------------------------------ auth

    /** Returns an error message to show, or null when signed in. */
    suspend fun signIn(email: String, password: String): String? =
        finishAuth(withContext(Dispatchers.Default) { accounts.signIn(email, password) })

    suspend fun signUp(name: String, email: String, password: String, confirm: String): String? =
        finishAuth(withContext(Dispatchers.Default) { accounts.signUp(name, email, password, confirm) })

    fun continueAsGuest() {
        val session = accounts.continueAsGuest()
        repository.switchUser(session.key, session.name)
        _signedIn.value = true
    }

    /** "Signed in as ..." line for Settings: the account email, or null for the guest. */
    fun accountEmail(): String? = accounts.currentSession()?.key?.let(accounts::emailFor)

    fun signOut() {
        accounts.signOut()
        _signedIn.value = false
    }

    private fun finishAuth(result: Result<AccountStore.Session>): String? = result.fold(
        onSuccess = { session ->
            repository.switchUser(session.key, session.name)
            _signedIn.value = true
            null
        },
        onFailure = { it.message ?: "Something went wrong." },
    )

    // ------------------------------------------------------------------ battles

    fun markAdventureStarted(expeditionId: String, chapter: Int) = repository.markAdventureStarted(expeditionId, chapter)

    fun recordBattle(expeditionId: String, chapter: Int, correct: Int, total: Int, passed: Boolean): BattleReward =
        repository.recordBattle(expeditionId, chapter, correct, total, passed)

    fun consumeEquippedPotion() = repository.consumeEquippedPotion()

    // ------------------------------------------------------------------ bazaar & bag

    /** Returns false when the player can't afford it. */
    fun performSummon(count: Int): Boolean {
        val rewards = repository.performSummon(count)
        if (rewards.isEmpty()) return false
        _summonRewards.value = rewards
        return true
    }

    fun clearSummonRewards() {
        _summonRewards.value = emptyList()
    }

    fun toggleEquip(item: GameItem) = repository.toggleEquip(item)

    // ------------------------------------------------------------------ PDF forge

    fun uploadPdfForge(pdfUri: Uri, typedApiKey: String) {
        val apiKey = BuildConfig.GEMINI_API_KEY.ifBlank { typedApiKey.trim() }
        if (apiKey.isBlank()) {
            _forgeState.value = ForgeUiState.Error("Please enter a Gemini API key.")
            return
        }

        viewModelScope.launch {
            _forgeState.value = ForgeUiState.Forging("Reading your PDF and writing quiz questions... this can take up to a minute.")
            try {
                val expedition = geminiForgeEngine.generateExpeditionFromPdf(
                    context = getApplication(),
                    pdfUri = pdfUri,
                    apiKey = apiKey
                )
                repository.addExpedition(expedition)
                _forgeState.value = ForgeUiState.Success(expedition.title)
            } catch (e: Exception) {
                _forgeState.value = ForgeUiState.Error(e.message ?: "Couldn't create quests from that PDF.")
            }
        }
    }

    fun resetForgeState() {
        _forgeState.value = ForgeUiState.Idle
    }

    fun updateSettings(transform: (UserSettings) -> UserSettings) = repository.updateSettings(transform)

    override fun onCleared() {
        sound.release()
    }
}
