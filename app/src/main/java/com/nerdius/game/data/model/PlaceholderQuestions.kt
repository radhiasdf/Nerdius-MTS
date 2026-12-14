package com.nerdius.game.data.model

import kotlin.random.Random

/**
 * Placeholder battle questions (simple arithmetic) used until the real question bank is wired
 * into the battle scene. Deterministic per expedition + chapter so a retry shows the same set.
 */
object PlaceholderQuestions {
    fun forChapter(expeditionId: String, chapter: Int, count: Int = 10): List<Question> {
        val random = Random(expeditionId.hashCode() * 31 + chapter)
        return List(count) { i ->
            val a = random.nextInt(5, 40)
            val b = random.nextInt(3, 30)
            val subtract = chapter % 2 == 0 && i % 2 == 1 && a > b
            val answer = if (subtract) a - b else a + b
            val distractors = linkedSetOf<Int>()
            for (delta in listOf(-2, 2, -10, 10, 1, -1, 3).shuffled(random)) {
                if (distractors.size == 3) break
                val candidate = answer + delta
                if (candidate >= 0 && candidate != answer) distractors += candidate
            }
            val options = (distractors.toList() + answer).shuffled(random)
            val op = if (subtract) "-" else "+"
            Question(
                id = "$expeditionId-$chapter-${i + 1}",
                prompt = "What is $a $op $b?",
                options = options.map { it.toString() },
                answerIndex = options.indexOf(answer),
                explanation = "$a $op $b = $answer.",
                sourcePage = 1,
            )
        }
    }
}
