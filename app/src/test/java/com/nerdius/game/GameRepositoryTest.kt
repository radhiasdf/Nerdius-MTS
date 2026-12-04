package com.nerdius.game

import com.nerdius.game.data.model.Battle
import com.nerdius.game.data.model.Answer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max

class GameRepositoryTest {

    private fun computeCombat(battle: Battle, totalQuestions: Int): Triple<Int, Int, Boolean> {
        val correctCount = battle.answers.count { it.correct }
        val incorrectCount = battle.answers.size - correctCount
        val playerHp = max(0, 500 - incorrectCount * 50)
        val enemiesDefeated = correctCount / 2
        val finished = playerHp == 0 || battle.answers.size == totalQuestions
        return Triple(playerHp, enemiesDefeated, finished)
    }

    @Test
    fun testCombatFullHealthWin() {
        val battle = Battle(
            id = "test-1",
            expeditionId = "tutorial",
            chapter = 1,
            answers = (1..10).map { Answer("q-$it", 0, true) }.toMutableList()
        )
        val (playerHp, enemiesDefeated, finished) = computeCombat(battle, 10)

        assertEquals(500, playerHp)
        assertEquals(5, enemiesDefeated)
        assertTrue(finished)
    }

    @Test
    fun testCombatDamageAndDefeat() {
        val battle = Battle(
            id = "test-2",
            expeditionId = "tutorial",
            chapter = 1,
            answers = (1..10).map { Answer("q-$it", 1, false) }.toMutableList()
        )
        val (playerHp, enemiesDefeated, finished) = computeCombat(battle, 10)

        assertEquals(0, playerHp)
        assertEquals(0, enemiesDefeated)
        assertTrue(finished)
    }
}
