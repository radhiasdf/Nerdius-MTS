package com.nerdius.game.data.repository

import android.content.Context
import com.nerdius.game.data.local.GameLocalDataSource
import com.nerdius.game.data.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID
import kotlin.math.max

class GameRepository(context: Context) {
    private val localDataSource = GameLocalDataSource(context)

    private val _gameData = MutableStateFlow(localDataSource.loadGameData())
    val gameData: StateFlow<GameData> = _gameData.asStateFlow()

    private val _userSettings = MutableStateFlow(localDataSource.loadUserSettings())
    val userSettings: StateFlow<UserSettings> = _userSettings.asStateFlow()

    init {
        // Ensure tutorial expedition exists
        val current = _gameData.value
        if (current.expeditions.none { it.id == "tutorial" }) {
            current.expeditions.add(0, TutorialData.createTutorialExpedition())
            saveState()
        }
    }

    private fun saveState() {
        localDataSource.saveGameData(_gameData.value)
        _gameData.value = _gameData.value.copy()
    }

    private fun saveSettings() {
        localDataSource.saveUserSettings(_userSettings.value)
        _userSettings.value = _userSettings.value.copy()
    }

    fun updateSettings(playerName: String? = null, sfxVolume: Float? = null, sfxMuted: Boolean? = null, reduceMotion: Boolean? = null) {
        val current = _userSettings.value
        _userSettings.value = current.copy(
            playerName = playerName ?: current.playerName,
            sfxVolume = sfxVolume ?: current.sfxVolume,
            sfxMuted = sfxMuted ?: current.sfxMuted,
            reduceMotion = reduceMotion ?: current.reduceMotion
        )
        saveSettings()
    }

    fun computeCombat(battle: Battle, totalQuestions: Int): BattleCombatOutcome {
        val correctCount = battle.answers.count { it.correct }
        val incorrectCount = battle.answers.size - correctCount
        val playerHp = max(0, 500 - incorrectCount * 50)
        val enemiesDefeated = correctCount / 2
        val finished = playerHp == 0 || battle.answers.size == totalQuestions
        val enemyHp = if (finished && correctCount > 0 && correctCount % 2 == 0) 0 else 100 - (correctCount % 2) * 50

        return BattleCombatOutcome(
            playerHp = playerHp,
            playerMaxHp = 500,
            enemyHp = enemyHp,
            enemyMaxHp = 100,
            enemiesDefeated = enemiesDefeated,
            finished = finished
        )
    }

    fun activeRegion(expeditionId: String, chapter: Int): Region? {
        val exp = _gameData.value.expeditions.find { it.id == expeditionId } ?: return null
        return exp.regions.find { it.chapter == chapter }
    }

    fun startBattle(expeditionId: String, chapter: Int): BattleSnapshot? {
        val game = _gameData.value
        val region = activeRegion(expeditionId, chapter) ?: return null
        val questionBank = region.questionBank ?: return null
        if (questionBank.isEmpty()) return null

        val newBattle = Battle(
            id = UUID.randomUUID().toString(),
            expeditionId = expeditionId,
            chapter = chapter,
            answers = mutableListOf(),
            status = "active",
            goldReward = 0,
            gemsReward = 0,
            xpReward = 0
        )
        game.battle = newBattle
        game.lastAdventure = LastAdventure(expeditionId, chapter)
        saveState()

        return getBattleSnapshot()
    }

    fun answerQuestion(questionId: String, selectedIndex: Int): BattleSnapshot? {
        val game = _gameData.value
        val battle = game.battle ?: return null
        if (battle.status != "active") return getBattleSnapshot()

        val region = activeRegion(battle.expeditionId, battle.chapter) ?: return null
        val questions = region.questionBank ?: return null

        // Check if question already answered
        val existing = battle.answers.find { it.questionId == questionId }
        if (existing != null) return getBattleSnapshot()

        val currentQuestionIndex = battle.answers.size
        if (currentQuestionIndex >= questions.size) return getBattleSnapshot()

        val question = questions[currentQuestionIndex]
        if (question.id != questionId) return getBattleSnapshot()

        val isCorrect = selectedIndex == question.answerIndex
        battle.answers.add(Answer(questionId, selectedIndex, isCorrect))

        val outcome = computeCombat(battle, questions.size)
        if (outcome.finished) {
            completeBattleInternal(battle, questions.size, outcome)
        }

        saveState()
        return getBattleSnapshot()
    }

    fun restartBattle(): BattleSnapshot? {
        val battle = _gameData.value.battle ?: return null
        return startBattle(battle.expeditionId, battle.chapter)
    }

    fun exitBattle() {
        val game = _gameData.value
        game.battle = null
        saveState()
    }

    private fun completeBattleInternal(battle: Battle, totalQuestions: Int, outcome: BattleCombatOutcome) {
        val game = _gameData.value
        val correctCount = battle.answers.count { it.correct }
        battle.status = if (outcome.playerHp > 0) "passed" else "failed"

        val expedition = game.expeditions.find { it.id == battle.expeditionId }
        if (expedition != null && battle.status == "passed") {
            val progressPercent = (battle.chapter * 100) / expedition.regions.size
            if (progressPercent > expedition.progress) {
                expedition.progress = progressPercent
                battle.goldReward = 450
                battle.xpReward = 100
                game.gold += battle.goldReward
                game.xp += battle.xpReward
            }
            val dropGold = outcome.enemiesDefeated * 100
            val dropGems = outcome.enemiesDefeated * 50
            battle.goldReward += dropGold
            battle.gemsReward = dropGems
            game.gold += dropGold
            game.gems += dropGems
        }

        val result = BattleResult(
            id = battle.id,
            expeditionId = battle.expeditionId,
            chapter = battle.chapter,
            answers = battle.answers.toList(),
            status = battle.status,
            goldReward = battle.goldReward,
            gemsReward = battle.gemsReward,
            xpReward = battle.xpReward,
            total = totalQuestions,
            correct = correctCount,
            completedAt = System.currentTimeMillis().toString()
        )

        game.battleHistory.add(result)
        if (game.battleHistory.size > 20) {
            game.battleHistory.removeAt(0)
        }
    }

    fun completeBattle(): BattleSnapshot? {
        val game = _gameData.value
        val battle = game.battle ?: return null
        val region = activeRegion(battle.expeditionId, battle.chapter) ?: return null
        val questions = region.questionBank ?: return null
        val outcome = computeCombat(battle, questions.size)

        if (battle.status == "active") {
            completeBattleInternal(battle, questions.size, outcome)
            saveState()
        }

        return getBattleSnapshot()
    }

    fun getBattleSnapshot(): BattleSnapshot? {
        val game = _gameData.value
        val battle = game.battle ?: return null
        val region = activeRegion(battle.expeditionId, battle.chapter) ?: return null
        val questions = region.questionBank ?: return null

        val outcome = computeCombat(battle, questions.size)
        val nextQuestion = if (battle.status == "active" && !outcome.finished && battle.answers.size < questions.size) {
            questions[battle.answers.size]
        } else null

        val previousAnswer = battle.answers.lastOrNull()
        val answeredQuestion = previousAnswer?.let { ans -> questions.find { it.id == ans.questionId } }

        val questionPublic = nextQuestion?.let {
            QuestionPublic(it.id, it.prompt, it.options, it.sourcePage)
        }

        val feedback = if (previousAnswer != null && answeredQuestion != null) {
            QuestionFeedback(
                id = answeredQuestion.id,
                prompt = answeredQuestion.prompt,
                options = answeredQuestion.options,
                sourcePage = answeredQuestion.sourcePage,
                selectedIndex = previousAnswer.selectedIndex,
                correct = previousAnswer.correct,
                answerIndex = answeredQuestion.answerIndex,
                explanation = answeredQuestion.explanation
            )
        } else null

        return BattleSnapshot(
            id = battle.id,
            expeditionId = battle.expeditionId,
            chapter = battle.chapter,
            answers = battle.answers.toList(),
            status = battle.status,
            goldReward = battle.goldReward,
            gemsReward = battle.gemsReward,
            xpReward = battle.xpReward,
            total = questions.size,
            correct = battle.answers.count { it.correct },
            playerHp = outcome.playerHp,
            playerMaxHp = outcome.playerMaxHp,
            enemyHp = outcome.enemyHp,
            enemyMaxHp = outcome.enemyMaxHp,
            enemiesDefeated = outcome.enemiesDefeated,
            finished = outcome.finished,
            pendingGold = if (battle.status == "active") outcome.enemiesDefeated * 100 else 0,
            pendingGems = if (battle.status == "active") outcome.enemiesDefeated * 50 else 0,
            question = questionPublic,
            feedback = feedback
        )
    }

    fun performSummon(count: Int): List<SummonRewardItem> {
        val game = _gameData.value
        val cost = if (count == 10) 900 else 100
        if (game.gems < cost) return emptyList()

        game.gems -= cost

        val availablePool = listOf(
            SummonRewardItem("Blue Mage Robe", "Equipment", "Common", "blue_mage_robe"),
            SummonRewardItem("Flame Mage Robe", "Equipment", "Rare", "flame_mage_robe"),
            SummonRewardItem("Forest Mage Robe", "Equipment", "Rare", "forest_mage_robe"),
            SummonRewardItem("Royal Armor", "Equipment", "Epic", "royal_armor"),
            SummonRewardItem("Scholar Sword", "Equipment", "Common", "scholar_sword"),
            SummonRewardItem("Crystal Staff", "Equipment", "Rare", "crystal_staff"),
            SummonRewardItem("Astral Staff", "Equipment", "Legendary", "astral_staff"),
            SummonRewardItem("Quill Staff", "Equipment", "Common", "quill_staff"),
            SummonRewardItem("Spectacles", "Equipment", "Common", "spectacles"),
            SummonRewardItem("Star Gem", "Equipment", "Rare", "star_gem"),
            SummonRewardItem("Clock Amulet", "Equipment", "Rare", "clock_amulet"),
            SummonRewardItem("HP Elixir", "Potions", "Common", "hp_elixir"),
            SummonRewardItem("MP Elixir", "Potions", "Common", "mp_elixir"),
            SummonRewardItem("Gold Elixir", "Potions", "Rare", "gold_elixir"),
            SummonRewardItem("Mind Elixir", "Potions", "Rare", "mind_elixir")
        )

        val rewards = mutableListOf<SummonRewardItem>()
        repeat(count) {
            val rolled = availablePool.random()
            rewards.add(rolled)
            game.inventory.add(rolled.name)
        }

        saveState()
        return rewards
    }

    fun addExpedition(expedition: Expedition) {
        val game = _gameData.value
        game.expeditions.add(expedition)
        saveState()
    }
}
