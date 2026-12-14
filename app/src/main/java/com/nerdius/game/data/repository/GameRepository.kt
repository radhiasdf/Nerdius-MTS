package com.nerdius.game.data.repository

import android.content.Context
import com.nerdius.game.data.local.AccountStore
import com.nerdius.game.data.local.GameLocalDataSource
import com.nerdius.game.data.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Single source of truth for one player's save. [switchUser] swaps to another account's files.
 * Every mutation saves to disk and re-emits a copy so Compose sees the change.
 */
class GameRepository(private val context: Context, userKey: String) {
    private var localDataSource = GameLocalDataSource(context, userKey)

    private val _gameData = MutableStateFlow(loadGame())
    val gameData: StateFlow<GameData> = _gameData.asStateFlow()

    private val _userSettings = MutableStateFlow(localDataSource.loadUserSettings())
    val userSettings: StateFlow<UserSettings> = _userSettings.asStateFlow()

    fun switchUser(userKey: String, displayName: String?) {
        localDataSource = GameLocalDataSource(context, userKey)
        _gameData.value = loadGame()
        _userSettings.value = localDataSource.loadUserSettings()
        if (displayName != null && _userSettings.value.playerName == UserSettings().playerName) {
            updateSettings(playerName = displayName)
        }
    }

    private fun loadGame(): GameData {
        val game = localDataSource.loadGameData()
        if (game.expeditions.none { it.id == "tutorial" }) {
            game.expeditions.add(0, TutorialData.createTutorialExpedition())
            localDataSource.saveGameData(game)
        }
        return game
    }

    private fun saveState() {
        localDataSource.saveGameData(_gameData.value)
        _gameData.value = _gameData.value.copy()
    }

    private fun saveSettings() {
        localDataSource.saveUserSettings(_userSettings.value)
        _userSettings.value = _userSettings.value.copy()
    }

    fun updateSettings(transform: (UserSettings) -> UserSettings) {
        _userSettings.value = transform(_userSettings.value)
        saveSettings()
    }

    private fun updateSettings(playerName: String) = updateSettings { it.copy(playerName = playerName) }

    // ------------------------------------------------------------------ battles

    fun markAdventureStarted(expeditionId: String, chapter: Int) {
        _gameData.value.lastAdventure = LastAdventure(expeditionId, chapter)
        saveState()
    }

    /**
     * Pays out a finished battle and records progress. Clearing a chapter for the first time gives a
     * bonus and unlocks progress; every correct answer earns gold, gems and XP.
     */
    fun recordBattle(expeditionId: String, chapter: Int, correct: Int, total: Int, passed: Boolean): BattleReward {
        val game = _gameData.value
        val expedition = game.expeditions.firstOrNull { it.id == expeditionId }
        val key = scoreKey(expeditionId, chapter)
        val percent = if (total > 0) correct * 100 / total else 0
        val firstClear = passed && key !in game.bestScores

        var gold = correct * Rewards.GOLD_PER_CORRECT
        val gems = correct * Rewards.GEMS_PER_CORRECT
        var xp = correct * Rewards.XP_PER_CORRECT
        if (firstClear) {
            gold += Rewards.FIRST_CLEAR_GOLD
            xp += Rewards.FIRST_CLEAR_XP
        }
        game.gold += gold
        game.gems += gems
        game.xp += xp

        if (passed) game.bestScores[key] = maxOf(game.bestScores[key] ?: 0, percent)
        if (passed && expedition != null) {
            val index = expedition.regions.indexOfFirst { it.chapter == chapter }
            val progress = ((index + 1) * 100) / expedition.regions.size.coerceAtLeast(1)
            if (progress > expedition.progress) expedition.progress = progress
        }

        game.results.add(BattleResult(expeditionId, chapter, passed, correct, total, gold, gems, xp, System.currentTimeMillis()))
        if (game.results.size > 50) game.results.removeAt(0)
        saveState()
        return BattleReward(gold, gems, xp, firstClear)
    }

    /** Uses up one of the equipped potion. Unequips it once the last one is gone. */
    fun consumeEquippedPotion() {
        val game = _gameData.value
        val name = game.equipped[ItemSlot.Potion.name] ?: return
        game.inventory.remove(name)
        if (name !in game.inventory) game.equipped.remove(ItemSlot.Potion.name)
        saveState()
    }

    // ------------------------------------------------------------------ bazaar & bag

    fun performSummon(count: Int): List<GameItem> {
        val game = _gameData.value
        val cost = summonCost(count)
        if (game.gems < cost) return emptyList()
        game.gems -= cost
        val rewards = List(count) { ItemCatalog.roll() }
        rewards.forEach { game.inventory.add(it.name) }
        saveState()
        return rewards
    }

    fun toggleEquip(item: GameItem) {
        val game = _gameData.value
        if (item.name !in game.inventory) return
        val slot = item.slot.name
        if (game.equipped[slot] == item.name) game.equipped.remove(slot) else game.equipped[slot] = item.name
        saveState()
    }

    fun addExpedition(expedition: Expedition) {
        _gameData.value.expeditions.add(expedition)
        saveState()
    }

    companion object {
        fun summonCost(count: Int) = if (count >= 10) 900 else 100 * count
    }
}

/** Builds the repository for whoever is signed in (or the guest save when nobody is). */
fun GameRepository(context: Context, accounts: AccountStore) =
    GameRepository(context, accounts.currentSession()?.key ?: AccountStore.GUEST)
