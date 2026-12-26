package com.example.worldcup2026.data.model

data class Team(
    val id: Int,
    val name: String,
    val flagUrl: String?,
    val group: String,
    val tournament_id: Int? = null,
    val players: List<Player>? = emptyList()
)

data class Player(
    val id: Int,
    val name: String,
    val photoUrl: String,
    val age: Int,
    val position: String,
    val club: String
)

data class Group(
    val name: String,
    val teams: List<Team>
)

data class PlayoffContext(
    @com.google.gson.annotations.SerializedName("is_knockout") val isKnockout: Boolean = true,
    @com.google.gson.annotations.SerializedName("stage_code") val stageCode: String = "",
    @com.google.gson.annotations.SerializedName("stage_name") val stageName: String = "",
    @com.google.gson.annotations.SerializedName("tie_format") val tieFormat: String = "SINGLE_LEG",
    @com.google.gson.annotations.SerializedName("venue_rule") val venueRule: String = "NEUTRAL",
    @com.google.gson.annotations.SerializedName("away_goals_rule") val awayGoalsRule: Boolean = false,
    @com.google.gson.annotations.SerializedName("sporting_advantage") val sportingAdvantage: Boolean = false,
    @com.google.gson.annotations.SerializedName("extra_time") val extraTime: Boolean = false,
    @com.google.gson.annotations.SerializedName("extra_time_minutes") val extraTimeMinutes: Int = 0,
    @com.google.gson.annotations.SerializedName("extra_time_halves") val extraTimeHalves: Int = 0,
    @com.google.gson.annotations.SerializedName("penalties_enabled") val penaltiesEnabled: Boolean = true,
    @com.google.gson.annotations.SerializedName("penalty_initial_kicks") val penaltyInitialKicks: Int = 5,
    @com.google.gson.annotations.SerializedName("penalty_sudden_death") val penaltySuddenDeath: Boolean = true,
    @com.google.gson.annotations.SerializedName("short_badge") val shortBadge: String = "",
    @com.google.gson.annotations.SerializedName("summary_text") val summaryText: String = "",
    @com.google.gson.annotations.SerializedName("leg_number") val legNumber: Int? = null,
    @com.google.gson.annotations.SerializedName("total_legs") val totalLegs: Int = 1,
    @com.google.gson.annotations.SerializedName("partner_match_id") val partnerMatchId: Int? = null,
    @com.google.gson.annotations.SerializedName("aggregate_home") val aggregateHome: Int? = null,
    @com.google.gson.annotations.SerializedName("aggregate_away") val aggregateAway: Int? = null,
    @com.google.gson.annotations.SerializedName("can_have_extra_time_now") val canHaveExtraTimeNow: Boolean = false,
    @com.google.gson.annotations.SerializedName("can_have_penalties_now") val canHavePenaltiesNow: Boolean = false,
    @com.google.gson.annotations.SerializedName("series_status") val seriesStatus: String = "SINGLE_MATCH",
    @com.google.gson.annotations.SerializedName("qualified_team_id") val qualifiedTeamId: Int? = null,
    @com.google.gson.annotations.SerializedName("qualified_team_name") val qualifiedTeamName: String? = null,
    @com.google.gson.annotations.SerializedName("resolution_method") val resolutionMethod: String? = null
)

data class Match(
    val id: Int,
    val tournament_id: Int? = null,
    val matchday: Int? = null,
    val homeTeam: Team,
    val awayTeam: Team,
    val homeScore: Int?,
    val awayScore: Int?,
    val homePenalties: Int? = null,
    val awayPenalties: Int? = null,
    val date: String?,
    val status: String,
    val stadium: String? = "",
    val city: String? = "",
    // Campos para el Prode
    val predictedWinner: String? = null, // "L", "E", "V"
    val predictedHomeScore: Int? = null,
    val predictedAwayScore: Int? = null,
    val predictedHomePenalties: Int? = null,
    val predictedAwayPenalties: Int? = null,
    // Estadísticas VIP
    val homePossession: Int? = null,
    val awayPossession: Int? = null,
    val homeShots: Int? = null,
    val awayShots: Int? = null,
    val scorers: List<String> = emptyList(),
    val events: List<String> = emptyList(),
    val vipStats: String? = null,
    val clock: String? = null,
    val is_featured: Boolean = false,
    val playoff: PlayoffContext? = null
)


fun Match.isFutureMatch(): Boolean {
    val rawDate = date?.trim() ?: return false
    if (rawDate.length < 10) return false
    return try {
        val now = java.time.LocalDateTime.now()
        val matchDate = java.time.LocalDate.parse(rawDate.take(10))
        if (matchDate.isAfter(now.toLocalDate())) return true
        if (rawDate.length >= 16) {
            val dt = if (rawDate.contains("T")) {
                java.time.LocalDateTime.parse(rawDate.take(19))
            } else {
                java.time.LocalDateTime.parse(rawDate.take(16), java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
            }
            if (dt.toLocalTime() != java.time.LocalTime.MIDNIGHT && dt.isAfter(now)) return true
        }
        false
    } catch (e: Exception) {
        false
    }
}

fun Match.getDisplayHomeScore(): Int? {
    if (isFutureMatch() || status.equals("Scheduled", ignoreCase = true)) return null
    val base = homeScore
    val eventGoals = countGoalsFromEvents(isHome = true)
    val otherEventGoals = countGoalsFromEvents(isHome = false)
    val hasClockOrLive = !clock.isNullOrBlank() || status.uppercase() in listOf("LIVE", "HALFTIME", "ENTREETIEMPO", "PAUSA", "PAUSE", "1T", "2T", "ET", "PENALES", "FINISHED", "FINALIZADO", "FT")

    if (base != null) {
        return maxOf(base, eventGoals)
    }
    if (eventGoals > 0) {
        return eventGoals
    }
    if (otherEventGoals > 0 || hasClockOrLive) {
        return 0
    }
    return if (status.equals("Scheduled", ignoreCase = true)) null else 0
}

fun Match.getDisplayAwayScore(): Int? {
    if (isFutureMatch() || status.equals("Scheduled", ignoreCase = true)) return null
    val base = awayScore
    val eventGoals = countGoalsFromEvents(isHome = false)
    val otherEventGoals = countGoalsFromEvents(isHome = true)
    val hasClockOrLive = !clock.isNullOrBlank() || status.uppercase() in listOf("LIVE", "HALFTIME", "ENTREETIEMPO", "PAUSA", "PAUSE", "1T", "2T", "ET", "PENALES", "FINISHED", "FINALIZADO", "FT")

    if (base != null) {
        return maxOf(base, eventGoals)
    }
    if (eventGoals > 0) {
        return eventGoals
    }
    if (otherEventGoals > 0 || hasClockOrLive) {
        return 0
    }
    return if (status.equals("Scheduled", ignoreCase = true)) null else 0
}

fun Match.countGoalsFromEvents(isHome: Boolean): Int {
    val targetTeam = if (isHome) homeTeam.name.lowercase().trim() else awayTeam.name.lowercase().trim()
    var count = 0
    if (scorers.isNotEmpty()) {
        scorers.forEach { s ->
            val sLow = s.lowercase()
            if ((sLow.contains("⚽") || sLow.contains("gol")) &&
                !sLow.contains("anulado") && !sLow.contains("disallowed") && !sLow.contains("var")
            ) {
                val colonIdx = s.indexOf(':')
                val teamPart = if (colonIdx != -1) s.substring(0, colonIdx).lowercase() else sLow
                if (teamPart.contains(targetTeam) || targetTeam.contains(teamPart.replace("⚽", "").trim())) {
                    count++
                }
            }
        }
        if (count > 0) return count
    }
    if (events.isNotEmpty()) {
        events.forEach { ev ->
            val evLow = ev.lowercase()
            if ((evLow.contains("⚽") || evLow.contains("gol")) &&
                !evLow.contains("anulado") && !evLow.contains("disallowed") && !evLow.contains("var") &&
                !evLow.contains("tanda de penales") && !evLow.contains("[penales]")
            ) {
                val colonIdx = ev.indexOf(':')
                val endBracket = ev.indexOf(']')
                val teamPart = if (endBracket != -1 && colonIdx != -1 && colonIdx > endBracket) {
                    ev.substring(endBracket + 1, colonIdx).lowercase().trim()
                } else if (colonIdx != -1) {
                    ev.substring(0, colonIdx).lowercase().trim()
                } else ""

                if (teamPart.isNotEmpty() && (teamPart.contains(targetTeam) || targetTeam.contains(teamPart))) {
                    count++
                }
            }
        }
    }
    return count
}

fun Match.isMatchLive(): Boolean {
    if (isFutureMatch()) return false
    val rawStatus = status.uppercase().trim()
    val isCancelledOrPostponed = rawStatus.contains("POSTP") || rawStatus.contains("SUSPEND") || rawStatus.contains("CANC")
    if (isCancelledOrPostponed) return false

    if (rawStatus in listOf("FINISHED", "FINALIZADO", "FT", "FINAL", "TERMINADO")) return false

    val isExplicitLive = rawStatus in listOf("LIVE", "HALFTIME", "ENTREETIEMPO", "PAUSA", "PAUSE", "EN VIVO", "1T", "2T", "ET", "PENALES") ||
            rawStatus.contains("LIVE") || rawStatus.contains("VIVO")

    val parsedStartDate: java.time.LocalDateTime? = try {
        val rawDate = date ?: ""
        if (rawDate.length >= 16) {
            if (rawDate.contains("T")) java.time.LocalDateTime.parse(rawDate.take(19))
            else java.time.LocalDateTime.parse(rawDate.take(16), java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
        } else null
    } catch (e: Exception) { null }

    val now = java.time.LocalDateTime.now()
    val isMatchFinishedByTime = parsedStartDate != null && parsedStartDate.plusMinutes(135).isBefore(now)
    if (isMatchFinishedByTime) {
        return isExplicitLive
    }

    val isMatchStartedByTime = parsedStartDate != null && parsedStartDate.isBefore(now)
    if (isExplicitLive) return true
    if (!clock.isNullOrBlank()) return true
    if (isMatchStartedByTime) return true

    return false
}
