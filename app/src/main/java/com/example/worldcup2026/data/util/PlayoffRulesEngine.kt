package com.example.worldcup2026.data.util

import com.example.worldcup2026.data.model.Match
import com.example.worldcup2026.data.model.PlayoffContext
import com.example.worldcup2026.data.model.Team
import java.text.Normalizer

object PlayoffRulesEngine {

    data class SplitPenalties(
        val regular: List<Boolean>,
        val suddenDeath: List<Boolean>
    )

    private val EXTRA_TIME_GOAL_REGEX = Regex("\\b(9[1-9]|1[0-2]\\d)\\s*'(?!\\s*\\+)")

    private fun normalizeTeamName(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        val decomposed = Normalizer.normalize(raw, Normalizer.Form.NFKD)
        return decomposed.replace(Regex("\\p{M}+"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
            .lowercase()
    }

    private fun teamMatchKey(team: Team?): String {
        val norm = normalizeTeamName(team?.name)
        return if (norm.isNotEmpty()) "n:$norm" else "id:${team?.id ?: -1}"
    }

    private fun sameTeam(a: Team?, b: Team?): Boolean {
        if (a == null || b == null) return false
        if (a.id > 0 && b.id > 0 && a.id == b.id) return true
        val na = normalizeTeamName(a.name)
        val nb = normalizeTeamName(b.name)
        return na.isNotEmpty() && na == nb
    }

    private fun isFinished(match: Match): Boolean {
        val st = match.status.trim().uppercase()
        return st in setOf("FINISHED", "FINALIZADO", "FT", "FINAL", "TERMINADO")
    }

    private fun indicatesExtraTime(match: Match): Boolean {
        val clock = (match.clock ?: "").trim().lowercase()
        if (listOf("aet", "extra", "alargue", "prorroga", "prórroga", "overtime", "t.e.").any { clock.contains(it) }) {
            return true
        }
        if (Regex("\\bet\\b").containsMatchIn(clock)) return true
        return match.events.any { EXTRA_TIME_GOAL_REGEX.containsMatchIn(it) }
    }

    private fun rule(
        stageCode: String,
        stageName: String,
        tieFormat: String,
        venueRule: String,
        awayGoalsRule: Boolean = false,
        sportingAdvantage: Boolean = false,
        extraTime: Boolean = false,
        penaltiesEnabled: Boolean = true,
        penaltyInitialKicks: Int = 5,
        penaltySuddenDeath: Boolean = true,
        shortBadge: String,
        summaryText: String
    ): PlayoffContext = PlayoffContext(
        isKnockout = true,
        stageCode = stageCode,
        stageName = stageName,
        tieFormat = tieFormat,
        venueRule = venueRule,
        awayGoalsRule = awayGoalsRule,
        sportingAdvantage = sportingAdvantage,
        extraTime = extraTime,
        extraTimeMinutes = if (extraTime) 30 else 0,
        extraTimeHalves = if (extraTime) 2 else 0,
        penaltiesEnabled = penaltiesEnabled,
        penaltyInitialKicks = penaltyInitialKicks,
        penaltySuddenDeath = penaltySuddenDeath,
        shortBadge = shortBadge,
        summaryText = summaryText,
        totalLegs = if (tieFormat == "TWO_LEGS") 2 else 1,
        seriesStatus = if (tieFormat == "TWO_LEGS") "LEG_1_PENDING" else "SINGLE_MATCH"
    )

    fun getRule(tournamentId: Int?, matchday: Int?, matchId: Int? = null): PlayoffContext? {
        val tId = tournamentId ?: return null
        return when (tId) {
            1 -> { // Mundial 2026 FIFA
                if (matchId != null && matchId <= 72 && (matchday == null || matchday <= 3)) return null
                val (code, name) = when {
                    matchId != null && matchId in 73..88 -> "DIECISEISAVOS" to "Dieciseisavos de Final"
                    matchId != null && matchId in 89..96 -> "OCTAVOS" to "Octavos de Final"
                    matchId != null && matchId in 97..100 -> "CUARTOS" to "Cuartos de Final"
                    matchId == 101 || matchId == 102 -> "SEMIFINAL" to "Semifinal"
                    matchId == 103 -> "TERCER_PUESTO" to "Tercer Puesto"
                    matchId == 104 -> "FINAL" to "Final"
                    matchday == 4 -> "DIECISEISAVOS" to "Dieciseisavos de Final"
                    matchday == 5 -> "OCTAVOS" to "Octavos de Final"
                    matchday == 6 -> "CUARTOS" to "Cuartos de Final"
                    matchday == 7 -> "SEMIFINAL" to "Semifinal"
                    matchday == 8 -> "FINAL" to "Final"
                    (matchId != null && matchId >= 73) || (matchday != null && matchday >= 4) -> "ELIMINATORIA" to "Eliminación Directa"
                    else -> return null
                }
                rule(
                    stageCode = code,
                    stageName = name,
                    tieFormat = "SINGLE_LEG",
                    venueRule = "NEUTRAL",
                    extraTime = true,
                    penaltiesEnabled = true,
                    shortBadge = "Único · Alargue 2×15 + Pen.",
                    summaryText = "Partido único en sede neutral. En caso de empate: alargue de 30 min (2×15') y, si persiste, penales (5 + muerte súbita)."
                )
            }
            3 -> { // Copa Libertadores
                if (matchday == null || matchday in 4..9) return null
                when (matchday) {
                    1 -> "FASE_PREVIA_1" to "Fase Previa 1"
                    2 -> "FASE_PREVIA_2" to "Fase Previa 2"
                    3 -> "FASE_PREVIA_3" to "Fase Previa 3"
                    10 -> "OCTAVOS" to "Octavos de Final"
                    11 -> "CUARTOS" to "Cuartos de Final"
                    12 -> "SEMIFINAL" to "Semifinales"
                    13 -> return rule(
                        stageCode = "FINAL",
                        stageName = "Final Única",
                        tieFormat = "SINGLE_LEG",
                        venueRule = "NEUTRAL",
                        extraTime = true,
                        penaltiesEnabled = true,
                        shortBadge = "Único · Alargue 2×15 + Pen.",
                        summaryText = "Final única en sede neutral. En caso de empate: alargue de 30 min (2×15') y, si persiste, penales (5 + muerte súbita)."
                    )
                    else -> return null
                }.let { (code, name) ->
                    rule(
                        stageCode = code,
                        stageName = name,
                        tieFormat = "TWO_LEGS",
                        venueRule = "HOME_AND_AWAY",
                        awayGoalsRule = false,
                        extraTime = false,
                        penaltiesEnabled = true,
                        shortBadge = "Ida/Vuelta · Penales",
                        summaryText = "Serie ida y vuelta sin gol de visitante. Sin alargue: si empata el global tras la vuelta, penales directos (5 + muerte súbita)."
                    )
                }
            }
            4 -> { // Copa Sudamericana
                if (matchday == null || matchday in 2..7) return null
                if (matchday == 1) {
                    return rule(
                        stageCode = "PRIMERA_FASE",
                        stageName = "Primera Fase",
                        tieFormat = "SINGLE_LEG",
                        venueRule = "DRAW_HOME",
                        extraTime = false,
                        penaltiesEnabled = true,
                        shortBadge = "Único · Penales",
                        summaryText = "Partido único con localía por sorteo. Sin alargue: si termina empatado, penales directos (5 + muerte súbita)."
                    )
                }
                when (matchday) {
                    8 -> "PLAYOFF_OCTAVOS" to "Play-off de Octavos"
                    9 -> "OCTAVOS" to "Octavos de Final"
                    10 -> "CUARTOS" to "Cuartos de Final"
                    11 -> "SEMIFINAL" to "Semifinales"
                    12 -> return rule(
                        stageCode = "FINAL",
                        stageName = "Final Única",
                        tieFormat = "SINGLE_LEG",
                        venueRule = "NEUTRAL",
                        extraTime = true,
                        penaltiesEnabled = true,
                        shortBadge = "Único · Alargue 2×15 + Pen.",
                        summaryText = "Final única en sede neutral. En caso de empate: alargue de 30 min (2×15') y, si persiste, penales (5 + muerte súbita)."
                    )
                    else -> return null
                }.let { (code, name) ->
                    rule(
                        stageCode = code,
                        stageName = name,
                        tieFormat = "TWO_LEGS",
                        venueRule = "HOME_AND_AWAY",
                        awayGoalsRule = false,
                        extraTime = false,
                        penaltiesEnabled = true,
                        shortBadge = "Ida/Vuelta · Penales",
                        summaryText = "Serie ida y vuelta sin gol de visitante. Sin alargue: si empata el global tras la vuelta, penales directos (5 + muerte súbita)."
                    )
                }
            }
            5 -> { // Liga Profesional AFA 2027
                if (matchday == null || matchday <= 30) return null
                when (matchday) {
                    101, 201 -> {
                        val prefix = if (matchday >= 200) "Clausura" else "Apertura"
                        rule(
                            stageCode = "OCTAVOS",
                            stageName = "Playoffs $prefix · Octavos de Final",
                            tieFormat = "SINGLE_LEG",
                            venueRule = "HIGHER_SEED_HOME",
                            extraTime = true,
                            penaltiesEnabled = true,
                            shortBadge = "Único · Alargue 2×15 + Pen.",
                            summaryText = "Partido único en estadio del equipo mejor ubicado en la tabla única (1.° a 16.°). En caso de empate: alargue de 30 min (2×15') y, si persiste, penales (5 + muerte súbita)."
                        )
                    }
                    102, 202 -> {
                        val prefix = if (matchday >= 200) "Clausura" else "Apertura"
                        rule(
                            stageCode = "CUARTOS",
                            stageName = "Playoffs $prefix · Cuartos de Final",
                            tieFormat = "SINGLE_LEG",
                            venueRule = "HIGHER_SEED_HOME",
                            extraTime = true,
                            penaltiesEnabled = true,
                            shortBadge = "Único · Alargue 2×15 + Pen.",
                            summaryText = "Partido único en estadio del equipo mejor ubicado en la tabla única. En caso de empate: alargue de 30 min (2×15') y, si persiste, penales (5 + muerte súbita)."
                        )
                    }
                    103, 203 -> {
                        val prefix = if (matchday >= 200) "Clausura" else "Apertura"
                        rule(
                            stageCode = "SEMIFINAL",
                            stageName = "Playoffs $prefix · Semifinal",
                            tieFormat = "SINGLE_LEG",
                            venueRule = "NEUTRAL",
                            extraTime = true,
                            penaltiesEnabled = true,
                            shortBadge = "Único · Alargue 2×15 + Pen.",
                            summaryText = "Partido único en estadio neutral. En caso de empate: alargue de 30 min (2×15') y, si persiste, penales (5 + muerte súbita)."
                        )
                    }
                    104, 204 -> {
                        val prefix = if (matchday >= 200) "Clausura" else "Apertura"
                        rule(
                            stageCode = "FINAL",
                            stageName = "Playoffs $prefix · Final",
                            tieFormat = "SINGLE_LEG",
                            venueRule = "NEUTRAL",
                            extraTime = true,
                            penaltiesEnabled = true,
                            shortBadge = "Único · Alargue 2×15 + Pen.",
                            summaryText = "Final a partido único en estadio neutral. En caso de empate: alargue de 30 min (2×15') y, si persiste, penales (5 + muerte súbita)."
                        )
                    }
                    105 -> rule(
                        stageCode = "FINAL",
                        stageName = "Supercopa Argentina",
                        tieFormat = "SINGLE_LEG",
                        venueRule = "NEUTRAL",
                        extraTime = true,
                        penaltiesEnabled = true,
                        shortBadge = "Único · Alargue 2×15 + Pen.",
                        summaryText = "Partido único en sede neutral. En caso de empate: alargue de 30 min (2×15') y, si persiste, penales (5 + muerte súbita)."
                    )
                    else -> null
                }
            }
            6 -> { // Copa Argentina
                val (code, name) = when (matchday) {
                    1 -> "32AVOS" to "32avos de Final"
                    2 -> "16AVOS" to "16avos de Final"
                    3 -> "OCTAVOS" to "Octavos de Final"
                    4 -> "CUARTOS" to "Cuartos de Final"
                    5 -> "SEMIFINAL" to "Semifinal"
                    6 -> "FINAL" to "Final"
                    else -> return null
                }
                rule(
                    stageCode = code,
                    stageName = name,
                    tieFormat = "SINGLE_LEG",
                    venueRule = "NEUTRAL",
                    extraTime = false,
                    penaltiesEnabled = true,
                    shortBadge = "Único · Penales",
                    summaryText = "Partido único en sede neutral. Sin alargue: en caso de empate, penales directos (5 + muerte súbita)."
                )
            }
            7 -> { // Primera Nacional (Reducido)
                when (matchday) {
                    101 -> rule(
                        stageCode = "OCTAVOS",
                        stageName = "Reducido · Octavos de Final",
                        tieFormat = "SINGLE_LEG",
                        venueRule = "HIGHER_SEED_HOME",
                        sportingAdvantage = true,
                        extraTime = false,
                        penaltiesEnabled = false,
                        shortBadge = "Único · Ventaja Dep.",
                        summaryText = "Partido único en cancha del mejor ubicado. Ventaja deportiva: en caso de empate avanza el equipo local (mejor clasificado)."
                    )
                    102, 103 -> rule(
                        stageCode = if (matchday == 102) "CUARTOS" else "SEMIFINAL",
                        stageName = if (matchday == 102) "Reducido · Cuartos de Final" else "Reducido · Semifinales",
                        tieFormat = "TWO_LEGS",
                        venueRule = "HOME_AND_AWAY",
                        sportingAdvantage = true,
                        extraTime = false,
                        penaltiesEnabled = false,
                        shortBadge = "Ida/Vuelta · Ventaja Dep.",
                        summaryText = "Serie ida y vuelta con ventaja deportiva: si empata el global avanza el equipo mejor ubicado (local en la vuelta)."
                    )
                    104 -> rule(
                        stageCode = "FINAL",
                        stageName = "Reducido · Final",
                        tieFormat = "SINGLE_LEG",
                        venueRule = "NEUTRAL",
                        extraTime = true,
                        penaltiesEnabled = true,
                        shortBadge = "Único · Alargue 2×15 + Pen.",
                        summaryText = "Final a partido único en sede neutral sin ventaja deportiva. En caso de empate: alargue de 30 min (2×15') y penales (5 + muerte súbita)."
                    )
                    else -> null
                }
            }
            8 -> { // Primera B Metropolitana (Reducido)
                val (code, name) = when (matchday) {
                    43 -> "CUARTOS" to "Reducido · Cuartos de Final"
                    44 -> "SEMIFINAL" to "Reducido · Semifinales"
                    45 -> "FINAL" to "Reducido · Final"
                    else -> return null
                }
                rule(
                    stageCode = code,
                    stageName = name,
                    tieFormat = "TWO_LEGS",
                    venueRule = "HOME_AND_AWAY",
                    sportingAdvantage = false,
                    extraTime = false,
                    penaltiesEnabled = true,
                    shortBadge = "Ida/Vuelta · Penales",
                    summaryText = "Serie ida y vuelta sin ventaja deportiva ni gol de visitante. Sin alargue: si empata el global tras la vuelta, penales directos (5 + muerte súbita)."
                )
            }
            11, 22 -> { // Mundial de Clubes FIFA
                if (matchday != null && matchday >= 4) {
                    rule(
                        stageCode = "ELIMINATORIA",
                        stageName = "Mundial de Clubes · Fase $matchday",
                        tieFormat = "SINGLE_LEG",
                        venueRule = "NEUTRAL",
                        extraTime = true,
                        penaltiesEnabled = true,
                        shortBadge = "Único · Alargue 2×15 + Pen.",
                        summaryText = "Partido único en sede neutral. En caso de empate: alargue de 30 min (2×15') y, si persiste, penales (5 + muerte súbita)."
                    )
                } else null
            }
            12 -> rule(
                stageCode = "FINAL",
                stageName = "Finalissima",
                tieFormat = "SINGLE_LEG",
                venueRule = "NEUTRAL",
                extraTime = false,
                penaltiesEnabled = true,
                shortBadge = "Único · Penales",
                summaryText = "Partido único en sede neutral. Sin alargue: en caso de empate, penales directos (5 + muerte súbita)."
            )
            23 -> rule(
                stageCode = "ELIMINATORIA",
                stageName = "Copa Intercontinental FIFA",
                tieFormat = "SINGLE_LEG",
                venueRule = "NEUTRAL",
                extraTime = true,
                penaltiesEnabled = true,
                shortBadge = "Único · Alargue 2×15 + Pen.",
                summaryText = "Partido único en sede neutral. En caso de empate: alargue de 30 min (2×15') y, si persiste, penales (5 + muerte súbita)."
            )
            15 -> { // Torneo Federal A
                when (matchday) {
                    10, 11, 12, 13, 15, 16 -> {
                        val (code, name) = when (matchday) {
                            10 -> "CUARTOS_1ASC" to "Cuartos (1.° Ascenso)"
                            11 -> "REVALIDA_2" to "Reválida · 2.ª Etapa"
                            12 -> "SEMIFINAL_1ASC" to "Semifinales (1.° Ascenso)"
                            13 -> "REVALIDA_3" to "Reválida · 3.ª Etapa"
                            15 -> "REVALIDA_4" to "Reválida · 4.ª Etapa"
                            else -> "REVALIDA_SEMIS" to "Reválida · Semifinales"
                        }
                        rule(
                            stageCode = code,
                            stageName = name,
                            tieFormat = "TWO_LEGS",
                            venueRule = "HOME_AND_AWAY",
                            sportingAdvantage = true,
                            extraTime = false,
                            penaltiesEnabled = false,
                            shortBadge = "Ida/Vuelta · Ventaja Dep.",
                            summaryText = "Serie ida y vuelta con ventaja deportiva: si empata el global avanza el equipo mejor ubicado (local en la vuelta)."
                        )
                    }
                    14 -> rule(
                        stageCode = "FINAL_1ASC",
                        stageName = "Final 1.° Ascenso",
                        tieFormat = "SINGLE_LEG",
                        venueRule = "NEUTRAL",
                        extraTime = false,
                        penaltiesEnabled = true,
                        shortBadge = "Único · Penales",
                        summaryText = "Final a partido único en sede neutral sin ventaja deportiva. Sin alargue: penales directos (5 + muerte súbita)."
                    )
                    17 -> rule(
                        stageCode = "FINAL_2ASC",
                        stageName = "Final 2.° Ascenso (Reválida)",
                        tieFormat = "TWO_LEGS",
                        venueRule = "HOME_AND_AWAY",
                        awayGoalsRule = false,
                        sportingAdvantage = false,
                        extraTime = false,
                        penaltiesEnabled = true,
                        shortBadge = "Ida/Vuelta · Penales",
                        summaryText = "Final de Reválida ida y vuelta sin ventaja deportiva ni gol de visitante. Sin alargue: si empata el global tras la vuelta, penales directos (5 + muerte súbita)."
                    )
                    else -> null
                }
            }
            24 -> when (matchday) {
                4, 5 -> rule(
                    stageCode = if (matchday == 4) "CUARTOS" else "SEMIFINAL",
                    stageName = if (matchday == 4) "Cuartos de Final" else "Semifinal / 3.° Puesto",
                    tieFormat = "SINGLE_LEG",
                    venueRule = "NEUTRAL",
                    extraTime = false,
                    penaltiesEnabled = true,
                    shortBadge = "Único · Penales",
                    summaryText = "Partido único en sede neutral. Sin alargue: en caso de empate, penales directos (5 + muerte súbita)."
                )
                6 -> rule(
                    stageCode = "FINAL",
                    stageName = "Final",
                    tieFormat = "SINGLE_LEG",
                    venueRule = "NEUTRAL",
                    extraTime = true,
                    penaltiesEnabled = true,
                    shortBadge = "Único · Alargue 2×15 + Pen.",
                    summaryText = "Final a partido único en sede neutral. En caso de empate: alargue de 30 min (2×15') y, si persiste, penales (5 + muerte súbita)."
                )
                else -> null
            }
            25, 34 -> rule(
                stageCode = "FINAL",
                stageName = "Trofeo de Campeones · Final",
                tieFormat = "SINGLE_LEG",
                venueRule = "NEUTRAL",
                extraTime = true,
                penaltiesEnabled = true,
                shortBadge = "Único · Alargue 2×15 + Pen.",
                summaryText = "Partido único en sede neutral. En caso de empate: alargue de 30 min (2×15') y, si persiste, penales (5 + muerte súbita)."
            )
            26 -> rule(
                stageCode = "FINAL",
                stageName = "Supercopa Argentina · Final",
                tieFormat = "SINGLE_LEG",
                venueRule = "NEUTRAL",
                extraTime = true,
                penaltiesEnabled = true,
                shortBadge = "Único · Alargue 2×15 + Pen.",
                summaryText = "Partido único en sede neutral. En caso de empate: alargue de 30 min (2×15') y, si persiste, penales (5 + muerte súbita)."
            )
            27 -> rule(
                stageCode = "FINAL",
                stageName = "Supercopa Internacional · Final",
                tieFormat = "SINGLE_LEG",
                venueRule = "NEUTRAL",
                extraTime = true,
                penaltiesEnabled = true,
                shortBadge = "Único · Alargue 2×15 + Pen.",
                summaryText = "Partido único en sede neutral. En caso de empate: alargue de 30 min (2×15') y, si persiste, penales (5 + muerte súbita)."
            )
            30, 32 -> {
                if (matchday != null && matchday >= 4) {
                    rule(
                        stageCode = "ELIMINATORIA",
                        stageName = "Eliminación Directa · Fase $matchday",
                        tieFormat = "SINGLE_LEG",
                        venueRule = "NEUTRAL",
                        extraTime = true,
                        penaltiesEnabled = true,
                        shortBadge = "Único · Alargue 2×15 + Pen.",
                        summaryText = "Partido único en sede neutral. En caso de empate: alargue de 30 min (2×15') y, si persiste, penales (5 + muerte súbita)."
                    )
                } else null
            }
            33 -> rule(
                stageCode = "FINAL",
                stageName = when (matchday) {
                    1 -> "Recopa Sudamericana · Ida"
                    2 -> "Recopa Sudamericana · Vuelta"
                    else -> "Recopa Sudamericana"
                },
                tieFormat = "TWO_LEGS",
                venueRule = "HOME_AND_AWAY",
                awayGoalsRule = false,
                extraTime = true,
                penaltiesEnabled = true,
                shortBadge = "Ida/Vuelta · Alargue 2×15 + Pen.",
                summaryText = "Final ida y vuelta sin gol de visitante. En caso de empate global tras la vuelta: alargue de 30 min (2×15') y, si persiste, penales (5 + muerte súbita)."
            )
            else -> null
        }
    }

    private fun findPartnerMatch(match: Match, allMatches: List<Match>): Match? {
        if (allMatches.isEmpty()) return null
        val tId = match.tournament_id ?: return null
        if (KnockoutCalculator.isPlaceholderTeam(match.homeTeam) || KnockoutCalculator.isPlaceholderTeam(match.awayTeam)) {
            return null
        }
        val pair = setOf(teamMatchKey(match.homeTeam), teamMatchKey(match.awayTeam))
        if (pair.size < 2) return null

        val matchYear = match.date?.take(4)?.takeIf { it.length == 4 && it.all(Char::isDigit) }
        return allMatches.firstOrNull { candidate ->
            if (candidate.id == match.id) return@firstOrNull false
            if (candidate.tournament_id != tId) return@firstOrNull false
            if (tId == 33) {
                val candYear = candidate.date?.take(4)?.takeIf { it.length == 4 && it.all(Char::isDigit) }
                if (matchYear != null && candYear != null && matchYear != candYear) return@firstOrNull false
            } else {
                if (candidate.matchday != match.matchday) return@firstOrNull false
            }
            if (KnockoutCalculator.isPlaceholderTeam(candidate.homeTeam) || KnockoutCalculator.isPlaceholderTeam(candidate.awayTeam)) {
                return@firstOrNull false
            }
            setOf(teamMatchKey(candidate.homeTeam), teamMatchKey(candidate.awayTeam)) == pair
        }
    }

    private fun computeLeg1ScoresForLeg2Home(leg1: Match, leg2: Match): Pair<Int, Int>? {
        val l1h = leg1.homeScore ?: return null
        val l1a = leg1.awayScore ?: return null
        return if (sameTeam(leg2.homeTeam, leg1.homeTeam)) {
            l1h to l1a
        } else {
            l1a to l1h
        }
    }

    private fun computeAggregateForLeg2(leg1: Match, leg2: Match): Pair<Int, Int>? {
        val l1ForHome = computeLeg1ScoresForLeg2Home(leg1, leg2)
        val hasL2 = leg2.homeScore != null && leg2.awayScore != null
        if (l1ForHome == null && !hasL2) return null
        val aggHome = (l1ForHome?.first ?: 0) + (if (hasL2) leg2.homeScore!! else 0)
        val aggAway = (l1ForHome?.second ?: 0) + (if (hasL2) leg2.awayScore!! else 0)
        return aggHome to aggAway
    }

    fun resolve(match: Match, allMatches: List<Match> = emptyList()): PlayoffContext? {
        val remote = match.playoff
        if (remote != null) {
            return if (remote.tieFormat == "TWO_LEGS" && remote.legNumber == 2 && isFinished(match)) {
                // Permitir reflejar marcadores/penales actualizados localmente en vivo
                val partner = remote.partnerMatchId?.let { pid -> allMatches.find { it.id == pid } }
                    ?: findPartnerMatch(match, allMatches)
                if (partner != null && isFinished(partner)) {
                    val agg = computeAggregateForLeg2(partner, match)
                    if (agg != null) {
                        return applyTwoLegOutcome(remote, match, agg.first, agg.second)
                    }
                }
                remote
            } else {
                remote
            }
        }

        val rule = getRule(match.tournament_id, match.matchday, match.id) ?: return null

        if (rule.tieFormat == "SINGLE_LEG") {
            var ctx = rule.copy(
                canHaveExtraTimeNow = rule.extraTime,
                canHavePenaltiesNow = rule.penaltiesEnabled,
                seriesStatus = "SINGLE_MATCH"
            )
            if (isFinished(match) && match.homeScore != null && match.awayScore != null) {
                val h = match.homeScore
                val a = match.awayScore
                val hp = match.homePenalties
                val ap = match.awayPenalties
                ctx = when {
                    h > a -> ctx.copy(
                        qualifiedTeamId = match.homeTeam.id,
                        qualifiedTeamName = match.homeTeam.name,
                        resolutionMethod = if (rule.extraTime && indicatesExtraTime(match)) "EXTRA_TIME" else "REGULAR_TIME"
                    )
                    a > h -> ctx.copy(
                        qualifiedTeamId = match.awayTeam.id,
                        qualifiedTeamName = match.awayTeam.name,
                        resolutionMethod = if (rule.extraTime && indicatesExtraTime(match)) "EXTRA_TIME" else "REGULAR_TIME"
                    )
                    hp != null && ap != null && hp != ap -> ctx.copy(
                        qualifiedTeamId = if (hp > ap) match.homeTeam.id else match.awayTeam.id,
                        qualifiedTeamName = if (hp > ap) match.homeTeam.name else match.awayTeam.name,
                        resolutionMethod = "PENALTIES"
                    )
                    rule.sportingAdvantage && !rule.penaltiesEnabled -> ctx.copy(
                        qualifiedTeamId = match.homeTeam.id,
                        qualifiedTeamName = match.homeTeam.name,
                        resolutionMethod = "SPORTING_ADVANTAGE"
                    )
                    else -> ctx
                }
            }
            return ctx
        }

        // TWO_LEGS
        val partner = findPartnerMatch(match, allMatches)
        if (partner == null) {
            return if (match.tournament_id == 33 && match.matchday == 2) {
                rule.copy(
                    legNumber = 2,
                    canHaveExtraTimeNow = rule.extraTime,
                    canHavePenaltiesNow = rule.penaltiesEnabled,
                    seriesStatus = if (isFinished(match)) "SERIES_FINISHED" else "LEG_2_PENDING"
                ).let { base ->
                    if (isFinished(match) && match.homeScore != null && match.awayScore != null) {
                        applyTwoLegOutcome(base, match, match.homeScore, match.awayScore)
                    } else base
                }
            } else {
                rule.copy(
                    legNumber = if (match.tournament_id == 33 && match.matchday == 1) 1 else null,
                    canHaveExtraTimeNow = false,
                    canHavePenaltiesNow = false,
                    seriesStatus = if (isFinished(match)) "LEG_1_DONE" else "LEG_1_PENDING"
                )
            }
        }

        val sorted = listOf(match, partner).sortedWith(compareBy({ it.date ?: "" }, { it.id }))
        val isLeg1 = sorted.first().id == match.id
        return if (isLeg1) {
            rule.copy(
                legNumber = 1,
                partnerMatchId = partner.id,
                canHaveExtraTimeNow = false,
                canHavePenaltiesNow = false,
                seriesStatus = if (isFinished(match)) "LEG_1_DONE" else "LEG_1_PENDING"
            )
        } else {
            val l1Done = isFinished(partner)
            val l2Done = isFinished(match)
            val agg = computeAggregateForLeg2(partner, match)
            val base = rule.copy(
                legNumber = 2,
                partnerMatchId = partner.id,
                aggregateHome = agg?.first,
                aggregateAway = agg?.second,
                canHaveExtraTimeNow = rule.extraTime,
                canHavePenaltiesNow = rule.penaltiesEnabled,
                seriesStatus = if (l1Done && l2Done) "SERIES_FINISHED" else "LEG_2_PENDING"
            )
            if (l1Done && l2Done && agg != null) {
                applyTwoLegOutcome(base, match, agg.first, agg.second)
            } else base
        }
    }

    private fun applyTwoLegOutcome(base: PlayoffContext, leg2: Match, aggHome: Int, aggAway: Int): PlayoffContext {
        val hp = leg2.homePenalties
        val ap = leg2.awayPenalties
        return when {
            aggHome > aggAway -> base.copy(
                aggregateHome = aggHome,
                aggregateAway = aggAway,
                qualifiedTeamId = leg2.homeTeam.id,
                qualifiedTeamName = leg2.homeTeam.name,
                resolutionMethod = if (base.extraTime && indicatesExtraTime(leg2)) "EXTRA_TIME" else "AGGREGATE"
            )
            aggAway > aggHome -> base.copy(
                aggregateHome = aggHome,
                aggregateAway = aggAway,
                qualifiedTeamId = leg2.awayTeam.id,
                qualifiedTeamName = leg2.awayTeam.name,
                resolutionMethod = if (base.extraTime && indicatesExtraTime(leg2)) "EXTRA_TIME" else "AGGREGATE"
            )
            hp != null && ap != null && hp != ap -> base.copy(
                aggregateHome = aggHome,
                aggregateAway = aggAway,
                qualifiedTeamId = if (hp > ap) leg2.homeTeam.id else leg2.awayTeam.id,
                qualifiedTeamName = if (hp > ap) leg2.homeTeam.name else leg2.awayTeam.name,
                resolutionMethod = "PENALTIES"
            )
            base.sportingAdvantage -> base.copy(
                aggregateHome = aggHome,
                aggregateAway = aggAway,
                qualifiedTeamId = leg2.homeTeam.id,
                qualifiedTeamName = leg2.homeTeam.name,
                resolutionMethod = "SPORTING_ADVANTAGE"
            )
            else -> base.copy(aggregateHome = aggHome, aggregateAway = aggAway)
        }
    }

    fun isKnockoutMatch(match: Match, allMatches: List<Match> = emptyList()): Boolean {
        return resolve(match, allMatches) != null
    }

    fun shouldShowPenaltyPrediction(match: Match, allMatches: List<Match> = emptyList()): Boolean {
        val ctx = resolve(match, allMatches) ?: return false
        if (!ctx.canHavePenaltiesNow) return false

        val predH = match.predictedHomeScore
        val predA = match.predictedAwayScore
        val isDrawSign = match.predictedWinner?.trim() == "E"

        return if (ctx.tieFormat == "TWO_LEGS" && ctx.legNumber == 2) {
            val partner = ctx.partnerMatchId?.let { pid -> allMatches.find { it.id == pid } }
                ?: findPartnerMatch(match, allMatches)
            val l1ForHome = partner?.let { computeLeg1ScoresForLeg2Home(it, match) }
            if (l1ForHome != null) {
                if (predH != null && predA != null) {
                    (l1ForHome.first + predH) == (l1ForHome.second + predA)
                } else {
                    isDrawSign && l1ForHome.first == l1ForHome.second
                }
            } else {
                isDrawSign || (predH != null && predA != null && predH == predA)
            }
        } else {
            isDrawSign || (predH != null && predA != null && predH == predA)
        }
    }

    fun splitPenaltySequence(sequence: List<Boolean>, initialKicks: Int = 5): SplitPenalties {
        if (sequence.size <= initialKicks) {
            return SplitPenalties(regular = sequence, suddenDeath = emptyList())
        }
        return SplitPenalties(
            regular = sequence.take(initialKicks),
            suddenDeath = sequence.drop(initialKicks)
        )
    }

    fun getLpfRoundExplanation(ronda: String, isClausura: Boolean): String {
        val torneoLabel = if (isClausura) "Clausura 2027" else "Apertura 2027"
        return when (ronda) {
            "OCTAVOS" -> "$torneoLabel · Clasifican los 16 mejores de la tabla única (1° vs 16°, 2° vs 15°…). Partido único en cancha del mejor ubicado. Empate: alargue 30 min (2×15') y penales."
            "CUARTOS" -> "$torneoLabel · Partido único en cancha del mejor ubicado en la tabla única. Empate: alargue 30 min (2×15') y penales."
            "SEMIFINAL" -> "$torneoLabel · Partido único en sede neutral (novedad 2027). Empate: alargue 30 min (2×15') y penales."
            "FINAL" -> "🏆 Final a partido único en sede neutral. Empate: alargue 30 min (2×15') y penales. El campeón clasifica a Libertadores 2028 y Trofeo de Campeones 2027."
            else -> ""
        }
    }
}
