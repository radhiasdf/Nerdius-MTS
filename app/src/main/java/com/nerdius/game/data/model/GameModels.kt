package com.nerdius.game.data.model

import kotlinx.serialization.Serializable

@Serializable
data class Question(
    val id: String,
    val prompt: String,
    val options: List<String>,
    val answerIndex: Int,
    val explanation: String,
    val sourcePage: Int
)

@Serializable
data class Region(
    val chapter: Int,
    val title: String,
    val summary: String,
    val topics: List<String>,
    val questions: Int,
    val enemies: Int = 5,
    val material: String? = null,
    val sourcePages: List<Int>? = null,
    val questionBank: List<Question>? = null
)

@Serializable
data class Expedition(
    val id: String,
    val title: String,
    val file: String,
    var progress: Int = 0,
    val regions: List<Region>
)

@Serializable
data class Answer(
    val questionId: String,
    val selectedIndex: Int,
    val correct: Boolean
)

@Serializable
data class Battle(
    val id: String,
    val expeditionId: String,
    val chapter: Int,
    val answers: MutableList<Answer> = mutableListOf(),
    var status: String = "active", // active, passed, failed
    var goldReward: Int = 0,
    var gemsReward: Int = 0,
    var xpReward: Int = 0
)

@Serializable
data class BattleResult(
    val id: String,
    val expeditionId: String,
    val chapter: Int,
    val answers: List<Answer>,
    val status: String,
    val goldReward: Int,
    val gemsReward: Int = 0,
    val xpReward: Int,
    val total: Int,
    val correct: Int,
    val completedAt: String
)

@Serializable
data class LastAdventure(
    val expeditionId: String,
    val chapter: Int
)

@Serializable
data class GameData(
    var gold: Int = 1000,
    var gems: Int = 200,
    var xp: Int = 0,
    var favor: Int = 0,
    val inventory: MutableList<String> = mutableListOf(
        "Blue Mage Robe", "Quill Staff", "Spectacles", "HP Elixir"
    ),
    val expeditions: MutableList<Expedition> = mutableListOf(),
    var lastAdventure: LastAdventure? = null,
    var battle: Battle? = null,
    var battleHistory: MutableList<BattleResult> = mutableListOf()
)

@Serializable
data class UserSettings(
    val playerName: String = "Nerd Adventurer",
    val sfxVolume: Float = 0.8f,
    val sfxMuted: Boolean = false,
    val reduceMotion: Boolean = false,
    val plan: String = "Free"
)

@Serializable
data class BattleCombatOutcome(
    val playerHp: Int,
    val playerMaxHp: Int = 500,
    val enemyHp: Int,
    val enemyMaxHp: Int = 100,
    val enemiesDefeated: Int,
    val finished: Boolean
)

@Serializable
data class QuestionPublic(
    val id: String,
    val prompt: String,
    val options: List<String>,
    val sourcePage: Int
)

@Serializable
data class QuestionFeedback(
    val id: String,
    val prompt: String,
    val options: List<String>,
    val sourcePage: Int,
    val selectedIndex: Int,
    val correct: Boolean,
    val answerIndex: Int,
    val explanation: String
)

@Serializable
data class BattleSnapshot(
    val id: String,
    val expeditionId: String,
    val chapter: Int,
    val answers: List<Answer>,
    val status: String,
    val goldReward: Int,
    val gemsReward: Int,
    val xpReward: Int,
    val total: Int,
    val correct: Int,
    val playerHp: Int,
    val playerMaxHp: Int,
    val enemyHp: Int,
    val enemyMaxHp: Int,
    val enemiesDefeated: Int,
    val finished: Boolean,
    val pendingGold: Int,
    val pendingGems: Int,
    val question: QuestionPublic? = null,
    val feedback: QuestionFeedback? = null
)

data class SummonRewardItem(
    val name: String,
    val category: String, // Equipment or Potions
    val rarity: String,   // Common, Rare, Epic, Legendary
    val iconName: String
)
