package com.nerdius.game

import com.nerdius.game.data.model.Expedition
import com.nerdius.game.data.model.GameData
import com.nerdius.game.data.model.Question
import com.nerdius.game.data.model.Region
import com.nerdius.game.data.model.Rewards
import com.nerdius.game.data.model.UserSettings
import com.nerdius.game.data.model.gradeArt
import com.nerdius.game.data.model.gradeForPercent
import com.nerdius.game.data.model.questionCount
import com.nerdius.game.data.model.scoreKey
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class GameRepositoryTest {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private fun question(id: Int) = Question(
        id = "q$id", prompt = "Q$id?", options = listOf("A", "B", "C", "D"),
        answerIndex = 0, explanation = "", sourcePage = 1
    )

    @Test
    fun gradesMatchScoreBands() {
        assertEquals("A+", gradeForPercent(100))
        assertEquals("A", gradeForPercent(95))
        assertEquals("B", gradeForPercent(80))
        assertEquals("C", gradeForPercent(79))
        assertEquals("D", gradeForPercent(60))
        assertEquals("F", gradeForPercent(59))
        assertEquals("icon/grade/A-plus-grade.webp", gradeArt("A+"))
        assertEquals("icon/grade/Grade B.webp", gradeArt("B"))
    }

    @Test
    fun questionCountPrefersRealQuestionBank() {
        val planned = Region(chapter = 1, title = "Intro", summary = "", topics = emptyList(), questions = 8)
        val generated = planned.copy(questionBank = (1..3).map(::question))
        assertEquals(8, planned.questionCount())
        assertEquals(3, generated.questionCount())
    }

    @Test
    fun maxRewardsAddUpEveryRegion() {
        val expedition = Expedition(
            id = "bio", title = "Biology", file = "bio.pdf",
            regions = listOf(
                Region(1, "Cells", "", emptyList(), questions = 5),
                Region(2, "DNA", "", emptyList(), questions = 10),
            )
        )
        val questions = 15
        assertEquals(questions * Rewards.GOLD_PER_CORRECT + 2 * Rewards.FIRST_CLEAR_GOLD, Rewards.maxGold(expedition))
        assertEquals(questions * Rewards.GEMS_PER_CORRECT, Rewards.maxGems(expedition))
    }

    @Test
    fun scoreKeyCombinesExpeditionAndChapter() {
        assertEquals("tutorial:2", scoreKey("tutorial", 2))
    }

    @Test
    fun saveRoundTripsAndOldSavesStillLoad() {
        val data = GameData(gold = 42).apply { bestScores[scoreKey("tutorial", 1)] = 90 }
        val restored = json.decodeFromString<GameData>(json.encodeToString(data))
        assertEquals(42, restored.gold)
        assertEquals(90, restored.bestScores["tutorial:1"])

        // A settings file from before the music options existed, plus an unknown field.
        val old = json.decodeFromString<UserSettings>("""{"playerName":"Olan","sfxVolume":0.5,"legacy":1}""")
        assertEquals("Olan", old.playerName)
        assertEquals(0.6f, old.musicVolume)
        assertFalse(old.musicMuted)
    }
}
