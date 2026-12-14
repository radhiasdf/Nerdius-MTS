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
data class BattleResult(
    val expeditionId: String,
    val chapter: Int,
    val passed: Boolean,
    val correct: Int,
    val total: Int,
    val goldReward: Int,
    val gemsReward: Int,
    val xpReward: Int,
    val completedAt: Long,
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
    val inventory: MutableList<String> = mutableListOf(
        "Blue Mage Robe", "Quill Staff", "Spectacles", "HP Elixir", "HP Elixir"
    ),
    /** Equipped item name per [ItemSlot] name. */
    val equipped: MutableMap<String, String> = mutableMapOf(),
    val expeditions: MutableList<Expedition> = mutableListOf(),
    var lastAdventure: LastAdventure? = null,
    /** Best score (0-100 %) per "expeditionId:chapter". */
    val bestScores: MutableMap<String, Int> = mutableMapOf(),
    // New name so saves holding the old battle history format still load.
    val results: MutableList<BattleResult> = mutableListOf()
)

@Serializable
data class UserSettings(
    val playerName: String = "Nerd Adventurer",
    val sfxVolume: Float = 0.8f,
    val sfxMuted: Boolean = false,
    val musicVolume: Float = 0.6f,
    val musicMuted: Boolean = false,
    val reduceMotion: Boolean = false,
    val plan: String = "Free"
)

/** What a finished battle paid out (shown on the result panel). */
data class BattleReward(val gold: Int, val gems: Int, val xp: Int, val firstClear: Boolean)

fun scoreKey(expeditionId: String, chapter: Int) = "$expeditionId:$chapter"

fun gradeForPercent(percent: Int): String = when {
    percent >= 100 -> "A+"
    percent >= 90 -> "A"
    percent >= 80 -> "B"
    percent >= 70 -> "C"
    percent >= 60 -> "D"
    else -> "F"
}

fun gradeArt(grade: String) = if (grade == "A+") "icon/grade/A-plus-grade.webp" else "icon/grade/Grade $grade.webp"

/** Reward formulas, shared by the battle payout and the "Up to" numbers on scroll cards. */
object Rewards {
    const val GOLD_PER_CORRECT = 40
    const val GEMS_PER_CORRECT = 6
    const val XP_PER_CORRECT = 10
    const val FIRST_CLEAR_GOLD = 300
    const val FIRST_CLEAR_XP = 100

    fun maxGold(expedition: Expedition) =
        expedition.regions.sumOf { it.questionCount() * GOLD_PER_CORRECT + FIRST_CLEAR_GOLD }

    fun maxGems(expedition: Expedition) = expedition.regions.sumOf { it.questionCount() * GEMS_PER_CORRECT }
}

fun Region.questionCount() = questionBank?.size ?: questions
