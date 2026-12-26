package com.example.worldcup2026

import com.example.worldcup2026.data.model.Match
import com.example.worldcup2026.data.model.Team
import com.example.worldcup2026.data.util.KnockoutCalculator
import com.example.worldcup2026.data.util.PlayoffRulesEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayoffRulesEngineTest {

    private fun team(id: Int, name: String, group: String = "Eliminación"): Team =
        Team(id = id, name = name, flagUrl = "", group = group)

    private fun match(
        id: Int,
        tournamentId: Int,
        matchday: Int?,
        home: Team,
        away: Team,
        homeScore: Int? = null,
        awayScore: Int? = null,
        homePen: Int? = null,
        awayPen: Int? = null,
        status: String = "Scheduled",
        date: String = "2027-05-10 21:00",
        predictedWinner: String? = null,
        predictedHomeScore: Int? = null,
        predictedAwayScore: Int? = null,
        clock: String? = null
    ): Match = Match(
        id = id,
        tournament_id = tournamentId,
        matchday = matchday,
        homeTeam = home,
        awayTeam = away,
        homeScore = homeScore,
        awayScore = awayScore,
        homePenalties = homePen,
        awayPenalties = awayPen,
        date = date,
        status = status,
        predictedWinner = predictedWinner,
        predictedHomeScore = predictedHomeScore,
        predictedAwayScore = predictedAwayScore,
        clock = clock
    )

    @Test
    fun lpf2027RulesMatchConfirmedRegulation() {
        assertNull(PlayoffRulesEngine.getRule(5, 1))
        assertNull(PlayoffRulesEngine.getRule(5, 15))
        assertNull(PlayoffRulesEngine.getRule(5, 16))
        assertNull(PlayoffRulesEngine.getRule(5, 30))

        listOf(101, 201, 102, 202).forEach { md ->
            val rule = PlayoffRulesEngine.getRule(5, md)
            assertNotNull(rule)
            assertEquals("SINGLE_LEG", rule!!.tieFormat)
            assertEquals("HIGHER_SEED_HOME", rule.venueRule)
            assertTrue(rule.extraTime)
            assertEquals(30, rule.extraTimeMinutes)
            assertEquals(2, rule.extraTimeHalves)
            assertTrue(rule.penaltiesEnabled)
        }

        listOf(103, 203, 104, 204).forEach { md ->
            val rule = PlayoffRulesEngine.getRule(5, md)
            assertNotNull(rule)
            assertEquals("SINGLE_LEG", rule!!.tieFormat)
            assertEquals("NEUTRAL", rule.venueRule)
            assertTrue(rule.extraTime)
            assertTrue(rule.penaltiesEnabled)
        }
    }

    @Test
    fun conmebolAndCopaArgentinaRulesAreExact() {
        // Libertadores
        (4..9).forEach { assertNull(PlayoffRulesEngine.getRule(3, it)) }
        listOf(1, 2, 3, 10, 11, 12).forEach { md ->
            val r = PlayoffRulesEngine.getRule(3, md)
            assertNotNull(r)
            assertEquals("TWO_LEGS", r!!.tieFormat)
            assertFalse(r.extraTime)
            assertTrue(r.penaltiesEnabled)
        }
        val libFinal = PlayoffRulesEngine.getRule(3, 13)
        assertNotNull(libFinal)
        assertEquals("SINGLE_LEG", libFinal!!.tieFormat)
        assertTrue(libFinal.extraTime)

        // Sudamericana
        val sudF1 = PlayoffRulesEngine.getRule(4, 1)
        assertNotNull(sudF1)
        assertEquals("SINGLE_LEG", sudF1!!.tieFormat)
        assertFalse(sudF1.extraTime)
        (2..7).forEach { assertNull(PlayoffRulesEngine.getRule(4, it)) }
        (8..11).forEach { md ->
            val r = PlayoffRulesEngine.getRule(4, md)
            assertNotNull(r)
            assertEquals("TWO_LEGS", r!!.tieFormat)
            assertFalse(r.extraTime)
            assertTrue(r.penaltiesEnabled)
        }
        val sudFinal = PlayoffRulesEngine.getRule(4, 12)
        assertNotNull(sudFinal)
        assertEquals("SINGLE_LEG", sudFinal!!.tieFormat)
        assertTrue(sudFinal.extraTime)

        // Copa Argentina
        (1..6).forEach { md ->
            val r = PlayoffRulesEngine.getRule(6, md)
            assertNotNull(r)
            assertEquals("SINGLE_LEG", r!!.tieFormat)
            assertEquals("NEUTRAL", r.venueRule)
            assertFalse(r.extraTime)
            assertTrue(r.penaltiesEnabled)
        }
    }

    @Test
    fun recopaCrossMatchdayPairingAndAggregateWork() {
        val boca = team(10, "Boca Juniors", "Recopa Sudamericana")
        val flamengo = team(20, "Flamengo", "Recopa Sudamericana")

        val leg1 = match(2001, 33, 1, boca, flamengo, homeScore = 1, awayScore = 0, status = "Finished", date = "2027-02-18 21:30")
        val leg2 = match(2002, 33, 2, flamengo, boca, homeScore = 1, awayScore = 0, homePen = 6, awayPen = 5, status = "Finished", date = "2027-02-25 21:30", clock = "FT-Pens")
        val all = listOf(leg1, leg2)

        val ctx1 = PlayoffRulesEngine.resolve(leg1, all)!!
        assertEquals(1, ctx1.legNumber)
        assertFalse(ctx1.canHaveExtraTimeNow)
        assertFalse(ctx1.canHavePenaltiesNow)
        assertNull(ctx1.qualifiedTeamId)

        val ctx2 = PlayoffRulesEngine.resolve(leg2, all)!!
        assertEquals(2, ctx2.legNumber)
        assertTrue(ctx2.canHaveExtraTimeNow)
        assertTrue(ctx2.canHavePenaltiesNow)
        assertEquals(1, ctx2.aggregateHome)
        assertEquals(1, ctx2.aggregateAway)
        assertEquals(flamengo.id, ctx2.qualifiedTeamId)
        assertEquals("PENALTIES", ctx2.resolutionMethod)
    }

    @Test
    fun shouldShowPenaltyPredictionRespectsPhaseAndAggregate() {
        val river = team(1, "River Plate")
        val ind = team(2, "Independiente")

        // LPF Fecha 5 con ID alto (>= 73): NO debe pedir penales
        val lpfRegular = match(
            id = 401841465, tournamentId = 5, matchday = 5, home = river, away = ind,
            predictedWinner = "E", predictedHomeScore = 1, predictedAwayScore = 1
        )
        assertFalse(PlayoffRulesEngine.shouldShowPenaltyPrediction(lpfRegular))

        // Copa Argentina empatado: SÍ debe pedir penales
        val copaArg = match(
            id = 5001, tournamentId = 6, matchday = 3, home = river, away = ind,
            predictedWinner = "E", predictedHomeScore = 0, predictedAwayScore = 0
        )
        assertTrue(PlayoffRulesEngine.shouldShowPenaltyPrediction(copaArg))

        // LPF Playoff empatado: SÍ debe pedir penales
        val lpfPlayoff = match(
            id = 5002, tournamentId = 5, matchday = 101, home = river, away = ind,
            predictedWinner = "E", predictedHomeScore = 1, predictedAwayScore = 1
        )
        assertTrue(PlayoffRulesEngine.shouldShowPenaltyPrediction(lpfPlayoff))

        // Libertadores Octavos Ida empatado: NO debe pedir penales
        val libLeg1 = match(
            id = 6001, tournamentId = 3, matchday = 10, home = river, away = ind,
            homeScore = 2, awayScore = 0, status = "Finished", date = "2027-08-12 21:30",
            predictedWinner = "E", predictedHomeScore = 1, predictedAwayScore = 1
        )
        // Libertadores Octavos Vuelta: pronóstico 2-0 empata global 2-2 -> SÍ debe pedir penales
        val libLeg2TieAgg = match(
            id = 6002, tournamentId = 3, matchday = 10, home = ind, away = river,
            status = "Scheduled", date = "2027-08-19 21:30",
            predictedWinner = "L", predictedHomeScore = 2, predictedAwayScore = 0
        )
        assertFalse(PlayoffRulesEngine.shouldShowPenaltyPrediction(libLeg1, listOf(libLeg1, libLeg2TieAgg)))
        assertTrue(PlayoffRulesEngine.shouldShowPenaltyPrediction(libLeg2TieAgg, listOf(libLeg1, libLeg2TieAgg)))

        // Libertadores Octavos Vuelta: pronóstico 1-0 deja global 1-2 -> NO debe pedir penales
        val libLeg2NoTie = libLeg2TieAgg.copy(predictedHomeScore = 1, predictedAwayScore = 0)
        assertFalse(PlayoffRulesEngine.shouldShowPenaltyPrediction(libLeg2NoTie, listOf(libLeg1, libLeg2NoTie)))
    }

    @Test
    fun splitPenaltySequenceSeparatesRegularAndSuddenDeath() {
        val shortSeq = listOf(true, true, false, true, true)
        val splitShort = PlayoffRulesEngine.splitPenaltySequence(shortSeq, 5)
        assertEquals(5, splitShort.regular.size)
        assertTrue(splitShort.suddenDeath.isEmpty())

        val longSeq = listOf(true, true, true, true, false, true, true)
        val splitLong = PlayoffRulesEngine.splitPenaltySequence(longSeq, 5)
        assertEquals(5, splitLong.regular.size)
        assertEquals(listOf(true, true), splitLong.suddenDeath)
    }

    @Test
    fun updatedAfaFifaRulesAndPrimeraCExcluded() {
        // Supercopa Argentina (26 y legacy 5/105): alargue 2x15 + penales
        val sa = PlayoffRulesEngine.getRule(26, 1)
        assertNotNull(sa)
        assertEquals("SINGLE_LEG", sa!!.tieFormat)
        assertTrue(sa.extraTime)
        assertTrue(sa.penaltiesEnabled)

        val saLegacy = PlayoffRulesEngine.getRule(5, 105)
        assertNotNull(saLegacy)
        assertEquals("SINGLE_LEG", saLegacy!!.tieFormat)
        assertTrue(saLegacy.extraTime)
        assertTrue(saLegacy.penaltiesEnabled)

        // Federal A: 14 único neutral penales directo; 17 ida y vuelta sin ventaja dep. penales directo
        val fa14 = PlayoffRulesEngine.getRule(15, 14)
        assertNotNull(fa14)
        assertEquals("SINGLE_LEG", fa14!!.tieFormat)
        assertFalse(fa14.extraTime)
        assertTrue(fa14.penaltiesEnabled)

        val fa17 = PlayoffRulesEngine.getRule(15, 17)
        assertNotNull(fa17)
        assertEquals("TWO_LEGS", fa17!!.tieFormat)
        assertFalse(fa17.sportingAdvantage)
        assertFalse(fa17.extraTime)
        assertTrue(fa17.penaltiesEnabled)

        // Mundial de Clubes FIFA (11, 22) y Copa Intercontinental (23)
        listOf(11, 22).forEach { tid ->
            assertNull(PlayoffRulesEngine.getRule(tid, 2))
            val r = PlayoffRulesEngine.getRule(tid, 4)
            assertNotNull(r)
            assertEquals("SINGLE_LEG", r!!.tieFormat)
            assertTrue(r.extraTime)
            assertTrue(r.penaltiesEnabled)
        }
        val inter = PlayoffRulesEngine.getRule(23, 1)
        assertNotNull(inter)
        assertEquals("SINGLE_LEG", inter!!.tieFormat)
        assertTrue(inter.extraTime)
        assertTrue(inter.penaltiesEnabled)

        // Primera C excluida explícitamente
        listOf(9, 10).forEach { tid ->
            listOf(1, 4, 10, 43, 101, 104).forEach { md ->
                assertNull(PlayoffRulesEngine.getRule(tid, md))
            }
        }
    }

    @Test
    fun knockoutCalculatorReturnsNullOnDrawWithoutPenalties() {
        val a = team(1, "Boca Juniors")
        val b = team(2, "River Plate")
        val drawMatch = match(
            id = 7001, tournamentId = 5, matchday = 101, home = a, away = b,
            homeScore = 1, awayScore = 1, homePen = null, awayPen = null, status = "Finished"
        )
        assertNull(KnockoutCalculator.getWinner(drawMatch))

        val penMatch = drawMatch.copy(homePenalties = 4, awayPenalties = 5)
        assertEquals(b.id, KnockoutCalculator.getWinner(penMatch)?.id)
    }
}
