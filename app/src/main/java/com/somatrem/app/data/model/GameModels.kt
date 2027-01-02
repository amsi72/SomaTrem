package com.somatrem.app.data.model

object GameConstants {
    val UPPER_ROUNDS: List<Int> = listOf(12, 11, 10, 9, 8, 7)
    val LOWER_ROUNDS: List<Int> = listOf(6, 5, 4, 3, 2, 1, 0)
    val ALL_ROUNDS: List<Int> = UPPER_ROUNDS + LOWER_ROUNDS

    const val MIN_PLAYERS = 2
    const val MAX_PLAYERS = 12
    const val DEFAULT_PLAYERS = 8
    const val MIN_SCORE = 0
    const val MAX_SCORE = 999
}

object ScoreCalculator {
    /**
     * Calcula o Sub Total (soma das rodadas de 12 a 7). Células nulas contam como 0.
     */
    fun subTotal(scoresByRound: Map<Int, Int?>): Int {
        return GameConstants.UPPER_ROUNDS.sumOf { round ->
            scoresByRound[round] ?: 0
        }
    }

    /**
     * Calcula o Game Total (Sub Total + soma das rodadas de 6 a 0). Células nulas contam como 0.
     */
    fun gameTotal(scoresByRound: Map<Int, Int?>): Int {
        val lower = GameConstants.LOWER_ROUNDS.sumOf { round ->
            scoresByRound[round] ?: 0
        }
        return subTotal(scoresByRound) + lower
    }

    /**
     * Identifica o menor Game Total apenas entre jogadores que possuem ao menos 1 pontuação registrada.
     */
    fun leaderPlayerIds(
        playerIds: List<Long>,
        scoresByPlayer: Map<Long, Map<Int, Int?>>
    ): Set<Long> {
        val withScores = playerIds.filter { pid ->
            scoresByPlayer[pid]?.values?.any { it != null } == true
        }
        if (withScores.isEmpty()) return emptySet()
        val totals = withScores.associateWith { pid ->
            gameTotal(scoresByPlayer[pid].orEmpty())
        }
        val minTotal = totals.values.minOrNull() ?: return emptySet()
        return totals.filterValues { it == minTotal }.keys
    }

    fun parseScoreSafely(raw: String): Int? {
        val cleaned = raw.trim()
        if (cleaned.isEmpty()) return null
        val parsed = cleaned.toIntOrNull() ?: return null
        return parsed.coerceIn(GameConstants.MIN_SCORE, GameConstants.MAX_SCORE)
    }

    private val defaultPlayerRegex = Regex("^(jogador|player|jugador)\\s+(\\d+)$", RegexOption.IGNORE_CASE)

    fun isDefaultPlayerName(rawName: String): Boolean {
        return defaultPlayerRegex.matches(rawName.trim())
    }

    fun capitalizeFirst(rawName: String): String {
        if (rawName.isEmpty()) return rawName
        val first = rawName[0]
        return if (first.isLowerCase()) {
            first.titlecaseChar() + rawName.substring(1)
        } else {
            rawName
        }
    }

    /**
     * Retorna o placar confirmado por repetição (moda com pelo menos 2 ocorrências) e sua contagem,
     * ou null caso ainda não haja número repetido entre as capturas.
     */
    fun consensusScore(readings: List<Int>): Pair<Int, Int>? {
        if (readings.size < 2) return null
        val counts = readings.groupingBy { it }.eachCount()
        val best = counts.entries
            .filter { it.value >= 2 }
            .maxWithOrNull(compareBy<Map.Entry<Int, Int>> { it.value }.thenBy { readings.lastIndexOf(it.key) })
            ?: return null
        return best.key to best.value
    }

    fun localizedPlayerName(rawName: String, language: AppLanguage): String {
        val match = defaultPlayerRegex.matchEntire(rawName.trim()) ?: return rawName
        val number = match.groupValues[2]
        val prefix = when (language) {
            AppLanguage.PT -> "Jogador"
            AppLanguage.EN -> "Player"
            AppLanguage.ES -> "Jugador"
        }
        return "$prefix $number"
    }
}

data class PlayerUiModel(
    val id: Long,
    val name: String,
    val trainColorArgb: Long,
    val position: Int,
    val scores: Map<Int, Int>,
    val subTotal: Int,
    val gameTotal: Int,
    val isLeader: Boolean
)

data class GameHistoryItem(
    val gameId: Long,
    val createdAt: Long,
    val updatedAt: Long,
    val isFinished: Boolean,
    val isCurrent: Boolean,
    val playerCount: Int,
    val winnerName: String,
    val winnerColorArgb: Long,
    val winnerScore: Int,
    val hasAnyScore: Boolean
)

data class SavedPlayerItem(
    val name: String,
    val lastColorArgb: Long
)

data class ChampionItem(
    val id: Long,
    val gameId: Long,
    val playerName: String,
    val trainColorArgb: Long,
    val score: Int,
    val wonAt: Long
)
