package com.somatrem.app

import com.somatrem.app.data.model.ScoreCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScoreCalculatorTest {

    @Test
    fun subTotal_sumsOnlyRounds12To7() {
        val scores = mapOf(
            12 to 10,
            11 to 20,
            10 to 0,
            9 to 5,
            8 to 15,
            7 to 30,
            6 to 99,
            0 to 50
        )
        assertEquals(80, ScoreCalculator.subTotal(scores))
    }

    @Test
    fun gameTotal_sumsAllRoundsIncludingNullsAsZero() {
        val scores = mapOf<Int, Int?>(
            12 to 12,
            11 to null,
            7 to 8,
            6 to 10,
            0 to 0
        )
        assertEquals(20, ScoreCalculator.subTotal(scores))
        assertEquals(30, ScoreCalculator.gameTotal(scores))
    }

    @Test
    fun leaderPlayerIds_returnsLowestTotalIgnoringPlayersWithoutScores() {
        val scoresByPlayer = mapOf(
            1L to mapOf(12 to 25),
            2L to mapOf(12 to 10),
            3L to emptyMap(),
            4L to mapOf(12 to 10)
        )
        val leaders = ScoreCalculator.leaderPlayerIds(listOf(1L, 2L, 3L, 4L), scoresByPlayer)
        assertEquals(setOf(2L, 4L), leaders)
    }

    @Test
    fun leaderPlayerIds_returnsEmptyWhenNoScoresEntered() {
        val leaders = ScoreCalculator.leaderPlayerIds(
            listOf(1L, 2L),
            mapOf(1L to emptyMap(), 2L to emptyMap())
        )
        assertTrue(leaders.isEmpty())
    }

    @Test
    fun parseScoreSafely_handlesEmptyInvalidAndBounds() {
        assertNull(ScoreCalculator.parseScoreSafely(""))
        assertNull(ScoreCalculator.parseScoreSafely("   "))
        assertNull(ScoreCalculator.parseScoreSafely("abc"))
        assertEquals(0, ScoreCalculator.parseScoreSafely("-5"))
        assertEquals(0, ScoreCalculator.parseScoreSafely("0"))
        assertEquals(42, ScoreCalculator.parseScoreSafely(" 42 "))
        assertEquals(999, ScoreCalculator.parseScoreSafely("1500"))
    }

    @Test
    fun defaultNameAndCapitalization_workCorrectly() {
        assertTrue(ScoreCalculator.isDefaultPlayerName("Jogador 1"))
        assertTrue(ScoreCalculator.isDefaultPlayerName("Player 8"))
        assertTrue(ScoreCalculator.isDefaultPlayerName("Jugador 12"))
        assertEquals(false, ScoreCalculator.isDefaultPlayerName("Carlos"))
        assertEquals("Carlos", ScoreCalculator.capitalizeFirst("carlos"))
        assertEquals("Ana Maria", ScoreCalculator.capitalizeFirst("ana Maria"))
    }

    @Test
    fun consensusScore_detectsRepeatedReadingsAcrossCaptures() {
        assertNull(ScoreCalculator.consensusScore(listOf(24)))
        assertNull(ScoreCalculator.consensusScore(listOf(22, 24, 25)))
        assertEquals(24 to 2, ScoreCalculator.consensusScore(listOf(24, 23, 24)))
        assertEquals(19 to 3, ScoreCalculator.consensusScore(listOf(19, 19, 19)))
    }
}
