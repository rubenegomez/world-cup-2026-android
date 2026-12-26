package com.example.worldcup2026.ui

import android.app.Application
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.worldcup2026.data.local.WorldCupDatabase
import com.example.worldcup2026.data.model.Match
import com.example.worldcup2026.data.model.Team
import com.example.worldcup2026.data.repository.WorldCupRepository
import com.example.worldcup2026.data.util.KnockoutCalculator
import com.example.worldcup2026.data.util.AnalyticsManager
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

sealed class WorldCupUiState {
    object Loading : WorldCupUiState()
    data class Success(val matches: List<Match>, val champion: Team? = null) : WorldCupUiState()
    data class Error(val message: String) : WorldCupUiState()
}

class WorldCupViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: WorldCupRepository
    private val _uiState = mutableStateOf<WorldCupUiState>(WorldCupUiState.Loading)
    val uiState: State<WorldCupUiState> = _uiState

    val currentTournamentId = mutableStateOf(1)

    private val _isServerConnected = mutableStateOf(true)
    val isServerConnected: State<Boolean> = _isServerConnected

    private val _adFreeUntil = mutableStateOf(0L)
    val adFreeUntil: State<Long> = _adFreeUntil

    private val _claimedAdFreePoints = mutableStateOf(0)
    val claimedAdFreePoints: State<Int> = _claimedAdFreePoints
    
    private val _isVip = mutableStateOf(false)
    val isVip: State<Boolean> = _isVip

    private val _pendingClaimableRounds = mutableStateOf<List<String>>(emptyList())
    val pendingClaimableRounds: State<List<String>> = _pendingClaimableRounds

    // Estado para registrar torneos en vivo (ID del torneo -> si tiene partidos en vivo)
    private val _liveTournaments = mutableStateOf<Map<Int, Boolean>>(emptyMap())
    val liveTournaments: State<Map<Int, Boolean>> = _liveTournaments

    private val _apiTournaments = mutableStateOf<List<com.example.worldcup2026.data.api.ApiTournament>>(emptyList())
    val apiTournaments: State<List<com.example.worldcup2026.data.api.ApiTournament>> = _apiTournaments

    data class RewardDialogInfo(val round: String, val points: Int, val hours: Int)
    private val _pendingRewardDialog = mutableStateOf<RewardDialogInfo?>(null)
    val pendingRewardDialog: State<RewardDialogInfo?> = _pendingRewardDialog

    data class BetaLifecycleState(
        val isBeta: Boolean = com.example.worldcup2026.BuildConfig.IS_BETA,
        val isExpired: Boolean = false,
        val isRemoteClosed: Boolean = false,
        val daysRemaining: Int = com.example.worldcup2026.BuildConfig.BETA_TRIAL_DAYS,
        val officialUpgradeUrl: String = "https://ellocodelpedal.duckdns.org/api/ai/go/arena-apk?src=beta_upgrade",
        val closedMessage: String? = null
    )
    private val _betaLifecycleState = mutableStateOf(BetaLifecycleState())
    val betaLifecycleState: State<BetaLifecycleState> = _betaLifecycleState

    private val _isAdBlockerDetected = mutableStateOf(false)
    val isAdBlockerDetected: State<Boolean> = _isAdBlockerDetected
    
    private val _celebrationMatch = mutableStateOf<Match?>(null)
    val celebrationMatch: State<Match?> = _celebrationMatch
    
    private var autoSyncJob: kotlinx.coroutines.Job? = null

    private val _favoriteTournamentIds = mutableStateOf<Set<Int>>(emptySet())
    val favoriteTournamentIds: State<Set<Int>> = _favoriteTournamentIds

    private val _favoriteTeamNames = mutableStateOf<Set<String>>(emptySet())
    val favoriteTeamNames: State<Set<String>> = _favoriteTeamNames

    private val _allTeamsState = mutableStateOf<List<Team>>(emptyList())
    val allTeamsState: State<List<Team>> = _allTeamsState

    private val _appThemeMode = mutableStateOf("DARK")
    val appThemeMode: State<String> = _appThemeMode

    init {
        val database = WorldCupDatabase.getDatabase(application)
        repository = WorldCupRepository(database.matchDao())
        val prefs = application.getSharedPreferences("world_cup_prefs", android.content.Context.MODE_PRIVATE)
        _adFreeUntil.value = prefs.getLong("ad_free_until", 0L)
        _claimedAdFreePoints.value = prefs.getInt("claimed_ad_free_points", 0)
        _isVip.value = prefs.getBoolean("is_vip_status", false)
        _appThemeMode.value = prefs.getString("app_theme_mode", "DARK") ?: "DARK"
        
        val favTournamentsSaved = prefs.getStringSet("favorite_tournament_ids", null)
        if (favTournamentsSaved != null) {
            _favoriteTournamentIds.value = favTournamentsSaved.mapNotNull { it.toIntOrNull() }.toSet()
        } else {
            val singleFav = prefs.getInt("favorite_tournament_id", -1)
            if (singleFav > 0) {
                _favoriteTournamentIds.value = setOf(singleFav)
            } else {
                _favoriteTournamentIds.value = emptySet()
            }
        }
        
        val favTeamsSaved = prefs.getStringSet("favorite_team_names", null)
        if (favTeamsSaved != null) {
            _favoriteTeamNames.value = favTeamsSaved
        }
        
        val primaryFav = _favoriteTournamentIds.value.firstOrNull() ?: 5
        currentTournamentId.value = primaryFav
        loadData()
        loadTournaments()
        checkPendingRewardDialog()
        checkClaimableRounds()
        startLiveTournamentsChecker()
        recomputeBetaLifecycle()
        checkForUpdates()
        restoreUserPredictionsSession()
        checkAdBlocker()
    }

    fun checkAdBlocker() {
        if (com.example.worldcup2026.BuildConfig.IS_BETA || System.currentTimeMillis() <= _adFreeUntil.value) {
            _isAdBlockerDetected.value = false
            return
        }
        viewModelScope.launch {
            val isBlocked = AdBlockerDetector.isAdBlockerActive(getApplication())
            _isAdBlockerDetected.value = isBlocked && System.currentTimeMillis() > _adFreeUntil.value
        }
    }

    fun refreshAdFreeFromPrefs() {
        val prefs = getApplication<Application>().getSharedPreferences("world_cup_prefs", android.content.Context.MODE_PRIVATE)
        val until = prefs.getLong("ad_free_until", 0L)
        _adFreeUntil.value = until
        if (System.currentTimeMillis() <= until) {
            _isAdBlockerDetected.value = false
        }
    }

    private fun restoreUserPredictionsSession() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                val firebaseUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
                if (firebaseUser != null) {
                    firebaseUser.getIdToken(false).addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            val token = task.result?.token
                            if (token != null) {
                                viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                                    try {
                                        val database = WorldCupDatabase.getDatabase(getApplication())
                                        val prodeRepo = com.example.worldcup2026.data.repository.ProdeRepository(database.leagueDao())
                                        val authed = prodeRepo.authenticateWithFirebase(token)
                                        if (authed) {
                                            val restored = prodeRepo.fetchMyPredictions(repository, getApplication())
                                            if (restored) {
                                                loadData()
        loadTournaments()
                                            }
                                            
                                            // Restaurar / sincronizar favoritos con la cuenta en la nube
                                            val user = prodeRepo.currentUser
                                            val prefs = getApplication<Application>().getSharedPreferences("world_cup_prefs", android.content.Context.MODE_PRIVATE)
                                            if (user != null) {
                                                val cloudTournaments = user.favoriteTournaments
                                                val cloudTeams = user.favoriteTeams
                                                if (!cloudTournaments.isNullOrEmpty()) {
                                                    _favoriteTournamentIds.value = cloudTournaments.toSet()
                                                    prefs.edit().putStringSet("favorite_tournament_ids", cloudTournaments.map { it.toString() }.toSet()).apply()
                                                }
                                                if (!cloudTeams.isNullOrEmpty()) {
                                                    _favoriteTeamNames.value = cloudTeams.toSet()
                                                    prefs.edit().putStringSet("favorite_team_names", cloudTeams.toSet()).apply()
                                                }
                                                // Si la nube estaba vacía pero el dispositivo tiene favoritos locales, subirlos
                                                if ((cloudTournaments.isNullOrEmpty() && _favoriteTournamentIds.value.isNotEmpty()) ||
                                                    (cloudTeams.isNullOrEmpty() && _favoriteTeamNames.value.isNotEmpty())) {
                                                    prodeRepo.syncFavorites(_favoriteTournamentIds.value.toList(), _favoriteTeamNames.value.toList())
                                                }
                                            }
                                        }
                                    } catch (e: Exception) {
                                        e.printStackTrace()
                                    }
                                }
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    data class AppUpdateInfo(
        val versionCode: Int,
        val versionName: String,
        val downloadUrl: String,
        val releaseNotes: String?,
        val isMandatory: Boolean
    )

    private val _appUpdateInfo = mutableStateOf<AppUpdateInfo?>(null)
    val appUpdateInfo: State<AppUpdateInfo?> = _appUpdateInfo

    fun dismissUpdateDialog() {
        _appUpdateInfo.value = null
    }

    data class ChangelogInfo(
        val versionName: String,
        val versionCode: Int,
        val releaseNotes: String
    )

    private val _changelogInfo = mutableStateOf<ChangelogInfo?>(null)
    val changelogInfo: State<ChangelogInfo?> = _changelogInfo

    fun dismissChangelogDialog() {
        val prefs = getApplication<Application>().getSharedPreferences("world_cup_prefs", android.content.Context.MODE_PRIVATE)
        prefs.edit().putInt("last_seen_version_code", com.example.worldcup2026.BuildConfig.VERSION_CODE).apply()
        _changelogInfo.value = null
    }

    private fun checkFirstTimeSeenVersion(releaseNotes: String?) {
        val prefs = getApplication<Application>().getSharedPreferences("world_cup_prefs", android.content.Context.MODE_PRIVATE)
        val lastSeen = prefs.getInt("last_seen_version_code", 0)
        val currentCode = com.example.worldcup2026.BuildConfig.VERSION_CODE
        if (currentCode > lastSeen && lastSeen > 0) {
            _changelogInfo.value = ChangelogInfo(
                versionName = com.example.worldcup2026.BuildConfig.VERSION_NAME,
                versionCode = currentCode,
                releaseNotes = releaseNotes ?: "¡Bienvenido a la nueva versión de Arena Prode y Torneos! Disfruta de las últimas mejoras y optimizaciones."
            )
        } else if (lastSeen == 0) {
            prefs.edit().putInt("last_seen_version_code", currentCode).apply()
        }
    }

    private fun recomputeBetaLifecycle(
        remoteClosed: Boolean? = null,
        remoteExpiresAt: Long? = null,
        remoteUrl: String? = null,
        remoteMessage: String? = null
    ) {
        if (!com.example.worldcup2026.BuildConfig.IS_BETA) return
        val prefs = getApplication<Application>().getSharedPreferences("world_cup_prefs", android.content.Context.MODE_PRIVATE)
        val vCode = com.example.worldcup2026.BuildConfig.VERSION_CODE
        val closedKey = "beta_closed_$vCode"
        val expKey = "beta_expires_at_$vCode"
        val editor = prefs.edit()
        if (remoteClosed != null) editor.putBoolean(closedKey, remoteClosed)
        if (remoteExpiresAt != null) editor.putLong(expKey, remoteExpiresAt)
        if (!remoteUrl.isNullOrBlank()) editor.putString("beta_upgrade_url", remoteUrl)
        if (remoteMessage != null) {
            if (remoteMessage.isBlank()) editor.remove("beta_closed_msg")
            else editor.putString("beta_closed_msg", remoteMessage)
        }
        editor.apply()

        val savedRemoteClosed = prefs.getBoolean(closedKey, false)
        val savedRemoteExpiresAt = prefs.getLong(expKey, 0L)
        val savedUpgradeUrl = prefs.getString("beta_upgrade_url", null)
            ?.takeIf { it.isNotBlank() }
            ?: "https://ellocodelpedal.duckdns.org/api/ai/go/arena-apk?src=beta_upgrade"
        val savedMessage = prefs.getString("beta_closed_msg", null)?.takeIf { it.isNotBlank() }

        val buildExpiresAt = com.example.worldcup2026.BuildConfig.BETA_BUILD_TIME_MS +
            com.example.worldcup2026.BuildConfig.BETA_TRIAL_DAYS * 86_400_000L
        val effectiveExpiresAt = if (savedRemoteExpiresAt > 0L) minOf(buildExpiresAt, savedRemoteExpiresAt) else buildExpiresAt
        val remainingMs = effectiveExpiresAt - System.currentTimeMillis()
        val daysRemaining = kotlin.math.ceil(remainingMs / 86_400_000.0).toInt().coerceAtLeast(0)
        val isExpired = savedRemoteClosed || remainingMs <= 0L

        val nextState = BetaLifecycleState(
            isBeta = true,
            isExpired = isExpired,
            isRemoteClosed = savedRemoteClosed,
            daysRemaining = daysRemaining,
            officialUpgradeUrl = savedUpgradeUrl,
            closedMessage = savedMessage
        )
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            _betaLifecycleState.value = nextState
        }
    }

    fun checkForUpdates() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                val url = java.net.URL("https://ellocodelpedal.duckdns.org/versions/updates.json")
                val conn = url.openConnection() as java.net.HttpURLConnection
                conn.connectTimeout = 5000
                conn.readTimeout = 5000
                if (conn.responseCode == 200) {
                    val json = conn.inputStream.bufferedReader().use { it.readText() }
                    val root = org.json.JSONObject(json)
                    val channelKey = if (com.example.worldcup2026.BuildConfig.IS_BETA) "arena_prode_beta" else "arena_prode"
                    val obj = root.optJSONObject(channelKey) ?: return@launch
                    val serverVersionCode = obj.optInt("versionCode", 0)
                    val notes = obj.optString("releaseNotes", "Nuevas mejoras y correcciones disponibles.")

                    if (com.example.worldcup2026.BuildConfig.IS_BETA) {
                        val betaClosed = obj.optBoolean("betaClosed", false)
                        val betaExpiresAt = obj.optLong("betaExpiresAt", 0L)
                        val betaOfficialUpgradeUrl = obj.optString("betaOfficialUpgradeUrl", "").ifBlank { null }
                        val betaClosedMessage = obj.optString("betaClosedMessage", "")
                        recomputeBetaLifecycle(
                            remoteClosed = betaClosed,
                            remoteExpiresAt = betaExpiresAt,
                            remoteUrl = betaOfficialUpgradeUrl,
                            remoteMessage = betaClosedMessage
                        )
                    }
                    
                    checkFirstTimeSeenVersion(notes)

                    if (serverVersionCode > com.example.worldcup2026.BuildConfig.VERSION_CODE) {
                        val rawUrl = obj.optString("downloadUrl", "")
                        val fullUrl = if (rawUrl.startsWith("http")) rawUrl else "https://ellocodelpedal.duckdns.org$rawUrl"
                        val update = AppUpdateInfo(
                            versionCode = serverVersionCode,
                            versionName = obj.optString("versionName", ""),
                            downloadUrl = fullUrl,
                            releaseNotes = notes,
                            isMandatory = obj.optBoolean("isMandatory", false)
                        )
                        
                        _appUpdateInfo.value = update
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun toggleFavoriteTournament(tournamentId: Int) {
        val prefs = getApplication<Application>().getSharedPreferences("world_cup_prefs", android.content.Context.MODE_PRIVATE)
        val currentSet = _favoriteTournamentIds.value.toMutableSet()
        if (currentSet.contains(tournamentId)) {
            currentSet.remove(tournamentId)
        } else {
            currentSet.add(tournamentId)
        }
        _favoriteTournamentIds.value = currentSet
        prefs.edit().putStringSet("favorite_tournament_ids", currentSet.map { it.toString() }.toSet()).apply()
        
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                val database = WorldCupDatabase.getDatabase(getApplication())
                val prodeRepo = com.example.worldcup2026.data.repository.ProdeRepository(database.leagueDao())
                prodeRepo.syncFavorites(currentSet.toList(), _favoriteTeamNames.value.toList())
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun toggleFavoriteTeam(teamName: String) {
        val prefs = getApplication<Application>().getSharedPreferences("world_cup_prefs", android.content.Context.MODE_PRIVATE)
        val currentSet = _favoriteTeamNames.value.toMutableSet()
        if (currentSet.contains(teamName)) {
            currentSet.remove(teamName)
        } else {
            currentSet.add(teamName)
        }
        _favoriteTeamNames.value = currentSet
        prefs.edit().putStringSet("favorite_team_names", currentSet).apply()
        
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                val database = WorldCupDatabase.getDatabase(getApplication())
                val prodeRepo = com.example.worldcup2026.data.repository.ProdeRepository(database.leagueDao())
                prodeRepo.syncFavorites(_favoriteTournamentIds.value.toList(), currentSet.toList())
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private var cachedGlobalMatches: List<Match> = emptyList()

    fun getMaxMatchdayForTournament(tournamentId: Int): Int {
        return when (tournamentId) {
            5 -> 30  // Liga Profesional 2027 (Apertura 1..15 + Clausura 16..30)
            7 -> 38  // Primera Nacional (38 fechas)
            8 -> 42  // Primera B Metropolitana (42 fechas)
            9 -> 38  // Primera C (38 fechas)
            15 -> 18 // Torneo Federal A (18 fechas)
            13 -> 14 // Promocional Amateur (14 fechas)
            3 -> 13  // Copa Libertadores (13 fases/fechas)
            4 -> 13  // Copa Sudamericana (13 fases/fechas)
            6 -> 6   // Copa Argentina (6 fases)
            2 -> 18  // Eliminatorias Conmebol (18 fechas)
            1 -> 7   // Mundial (7 fases)
            else -> 20
        }
    }

    fun getCurrentMatchdayForTournament(tournamentId: Int): Int {
        val matches = if (cachedGlobalMatches.isNotEmpty()) {
            cachedGlobalMatches
        } else {
            val state = _uiState.value
            if (state is WorldCupUiState.Success) state.matches else emptyList()
        }

        val tournamentMatches = matches.filter { it.tournament_id == tournamentId }

        val upcoming = tournamentMatches
            .filter { it.status == "Scheduled" || it.status == "LIVE" }
            .sortedBy { it.date }
        
        val firstUpcoming = upcoming.firstOrNull()
        val maxMatchday = getMaxMatchdayForTournament(tournamentId)
        if (firstUpcoming != null && firstUpcoming.matchday != null && firstUpcoming.matchday > 0) {
            return firstUpcoming.matchday.coerceIn(1, maxMatchday)
        }

        // Defaults actualizados con las fechas activas reales por torneo:
        return when (tournamentId) {
            5 -> 1   // Liga Profesional 2027 (Apertura Fecha 1)
            7 -> 28  // Primera Nacional (Fecha 28)
            8 -> 32  // Primera B Metropolitana (Fecha 32)
            9 -> 25  // Primera C (Fecha 25)
            15 -> 7  // Torneo Federal A (Fecha 7)
            13 -> 12 // Promocional Amateur (Fecha 12)
            3 -> 9   // Copa Libertadores (Cuartos de Final)
            4 -> 9   // Copa Sudamericana (Cuartos de Final)
            6 -> 3   // Copa Argentina (Octavos de Final)
            2 -> 7   // Eliminatorias Conmebol
            else -> 1
        }
    }

    fun loadTournaments() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                val list = com.example.worldcup2026.data.api.NetworkModule.apiService.getTournaments()
                if (list.isNotEmpty()) {
                    _apiTournaments.value = list
                    com.example.worldcup2026.data.model.MasterTeamCatalog.syncFromApi(list, getApplication())
                }
            } catch (e: Exception) {
                // Fallback to local
            }
        }
    }

    fun setTournament(id: Int) {
        currentTournamentId.value = id
        _uiState.value = WorldCupUiState.Loading
        loadData()
        loadTournaments()
    }

    private fun loadData() {
        viewModelScope.launch {
            try {
                launch(kotlinx.coroutines.Dispatchers.IO) {
                    try {
                        val remoteTeams = com.example.worldcup2026.data.api.NetworkModule.apiService.getTeams(null)
                        _allTeamsState.value = remoteTeams
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }

                // Carga inicial inmediata de todos los partidos
                val initialGlobal = repository.getAllMatchesGlobal()
                if (initialGlobal.isNotEmpty()) {
                    cachedGlobalMatches = initialGlobal
                    val worldCupMatches = initialGlobal.filter { it.tournament_id == currentTournamentId.value }
                    val finalMatches = KnockoutCalculator.calculateKnockoutMatches(worldCupMatches, currentTournamentId.value)
                    val allMatches = groupMatchesPlusKnockout(initialGlobal, finalMatches, currentTournamentId.value)
                    _uiState.value = WorldCupUiState.Success(allMatches, getChampion(allMatches))
                    checkRoundRewards(allMatches)
                    com.example.worldcup2026.data.util.MatchReminderScheduler.scheduleRemindersForMatches(getApplication(), allMatches)
                    startAutoSync(allMatches)
                } else {
                    // Fallback para no bloquear la app en el splash si no hay internet o falla el primer inicio
                    _uiState.value = WorldCupUiState.Success(emptyList(), null)
                }

                // Sincronización en segundo plano con actualización de estado
                launch {
                    val success = repository.syncMatchesWithLiveJson(getApplication(), currentTournamentId.value)
                    _isServerConnected.value = success
                    val updatedGlobal = repository.getAllMatchesGlobal()
                    if (updatedGlobal.isNotEmpty()) {
                        cachedGlobalMatches = updatedGlobal
                        val worldCupMatches = updatedGlobal.filter { it.tournament_id == currentTournamentId.value }
                        val finalMatches = KnockoutCalculator.calculateKnockoutMatches(worldCupMatches, currentTournamentId.value)
                        val allMatches = groupMatchesPlusKnockout(updatedGlobal, finalMatches, currentTournamentId.value)
                        _uiState.value = WorldCupUiState.Success(allMatches, getChampion(allMatches))
                        checkRoundRewards(allMatches)
                        com.example.worldcup2026.data.util.MatchReminderScheduler.scheduleRemindersForMatches(getApplication(), allMatches)
                        startAutoSync(allMatches)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                _isServerConnected.value = false
                if (_uiState.value !is WorldCupUiState.Success) {
                    _uiState.value = WorldCupUiState.Success(emptyList(), null)
                }
            }
        }
    }

    fun syncLiveResults(onComplete: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            try {
                val success = repository.syncMatchesWithLiveJson(getApplication(), currentTournamentId.value)
                _isServerConnected.value = success
                if (success) {
                    val globalMatches = repository.getAllMatchesGlobal()
                    val worldCupMatches = globalMatches.filter { it.tournament_id == currentTournamentId.value }
                    val finalMatches = KnockoutCalculator.calculateKnockoutMatches(worldCupMatches, currentTournamentId.value)
                    val allMatches = groupMatchesPlusKnockout(globalMatches, finalMatches, currentTournamentId.value)
                    _uiState.value = WorldCupUiState.Success(allMatches, getChampion(allMatches))
                    checkRoundRewards(allMatches)
                    com.example.worldcup2026.data.util.MatchReminderScheduler.scheduleRemindersForMatches(getApplication(), allMatches)
                    startAutoSync(allMatches)
                }
                onComplete(success)
            } catch (e: Exception) {
                e.printStackTrace()

                _isServerConnected.value = false
                onComplete(false)
            }
        }
    }

    private fun getChampion(matches: List<Match>): Team? {
        val currentT = currentTournamentId.value
        // El festejo de Campeón a pantalla completa es EXCLUSIVO para la Final del Mundial o Libertadores
        if (currentT != 1 && currentT != 2) return null

        val finalRound = com.example.worldcup2026.data.util.TournamentConfig.KNOCKOUT_ROUNDS.find { it.name.equals("FINAL", ignoreCase = true) }
        val finalMatchId = finalRound?.endId ?: return null
        val finalMatch = matches.find { it.id == finalMatchId && it.tournament_id == currentT }
        if (finalMatch == null || finalMatch.status != "Finished") return null
        val h = finalMatch.homeScore ?: 0
        val a = finalMatch.awayScore ?: 0
        return if (h > a) finalMatch.homeTeam 
               else if (a > h) finalMatch.awayTeam 
               else if ((finalMatch.homePenalties ?: 0) > (finalMatch.awayPenalties ?: 0)) finalMatch.homeTeam 
               else finalMatch.awayTeam
    }

    fun updateMatchScore(matchId: Int, homeScore: Int?, awayScore: Int?) {
        if (!com.example.worldcup2026.data.api.AuthManager.isAdmin()) return
        viewModelScope.launch {
            val currentState = _uiState.value as? WorldCupUiState.Success ?: return@launch
            val match = currentState.matches.find { it.id == matchId } ?: return@launch
            
            AnalyticsManager.logMatchAction("score_updated", matchId, "$homeScore-$awayScore")
            
            val isClearing = homeScore == null && awayScore == null
            val newStatus = if (isClearing) "Scheduled" else match.status
            
            if (isClearing) {
                repository.saveMatchPrediction(matchId, null, null, null)
            }
            
            repository.saveMatchScore(matchId, homeScore, awayScore, match.homePenalties, match.awayPenalties, newStatus)
            syncAdminMatchToBackend(matchId, homeScore, awayScore, newStatus)
            
            val updatedList = currentState.matches.map {
                if (it.id == matchId) {
                    it.copy(
                        homeScore = homeScore, 
                        awayScore = awayScore, 
                        status = newStatus,
                        predictedWinner = if (isClearing) null else it.predictedWinner,
                        predictedHomeScore = if (isClearing) null else it.predictedHomeScore,
                        predictedAwayScore = if (isClearing) null else it.predictedAwayScore
                    )
                } else it
            }
            val worldCupMatches = updatedList.filter { it.tournament_id == currentTournamentId.value }
            val finalKnockout = KnockoutCalculator.calculateKnockoutMatches(worldCupMatches, currentTournamentId.value)
            val allMatches = groupMatchesPlusKnockout(updatedList, finalKnockout, currentTournamentId.value)
            _uiState.value = currentState.copy(matches = allMatches, champion = getChampion(allMatches))
            checkRoundRewards(allMatches)
        }
    }

    fun updateMatchStatus(matchId: Int, status: String) {
        if (!com.example.worldcup2026.data.api.AuthManager.isAdmin()) return
        viewModelScope.launch {
            val currentState = _uiState.value as? WorldCupUiState.Success ?: return@launch
            val match = currentState.matches.find { it.id == matchId }
            val home = if (status == "Finished") (match?.homeScore ?: 0) else match?.homeScore
            val away = if (status == "Finished") (match?.awayScore ?: 0) else match?.awayScore
            
            AnalyticsManager.logMatchAction("status_updated", matchId, status)
            repository.saveMatchStatus(matchId, status)
            syncAdminMatchToBackend(matchId, home, away, status)
            
            val updatedList = currentState.matches.map {
                if (it.id == matchId) {
                    it.copy(status = status, homeScore = home, awayScore = away)
                } else it
            }
            val worldCupMatches = updatedList.filter { it.tournament_id == currentTournamentId.value }
            val finalKnockout = KnockoutCalculator.calculateKnockoutMatches(worldCupMatches, currentTournamentId.value)
            val allMatches = groupMatchesPlusKnockout(updatedList, finalKnockout, currentTournamentId.value)
            _uiState.value = currentState.copy(matches = allMatches, champion = getChampion(allMatches))
            checkRoundRewards(allMatches)
        }
    }

    private fun syncAdminMatchToBackend(matchId: Int, homeScore: Int?, awayScore: Int?, status: String) {
        if (!com.example.worldcup2026.data.api.AuthManager.isAdmin()) return
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                com.example.worldcup2026.data.api.NetworkModule.apiService.updateMatchAdmin(
                    com.example.worldcup2026.data.api.AdminMatchUpdateRequest(
                        matchId = matchId,
                        homeScore = homeScore,
                        awayScore = awayScore,
                        status = status
                    )
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun getMatchRound(matchId: Int): Int {
        if (matchId <= 0) return 0
        
        val config = com.example.worldcup2026.data.util.TournamentConfig.KNOCKOUT_ROUNDS
        val roundIndex = config.indexOfFirst { matchId in it.startId..it.endId }
        
        if (roundIndex != -1) {
            return if (com.example.worldcup2026.data.util.TournamentConfig.IS_WORLD_CUP) {
                4 + roundIndex
            } else {
                10 + roundIndex
            }
        }

        val groupMatchesEnd = config.firstOrNull()?.startId?.minus(1) ?: 72
        if (matchId <= groupMatchesEnd) {
            val perRound = groupMatchesEnd / 3
            return when {
                matchId <= perRound -> 1
                matchId <= perRound * 2 -> 2
                else -> 3
            }
        }
        return 9
    }    private fun calculatePointsForMatch(match: Match): Int {
        if (match.status != "Finished") return 0
        val h = match.homeScore ?: 0
        val a = match.awayScore ?: 0
        val realWinner = when {
            match.id > 116 && h == a -> {
                val hp = match.homePenalties ?: 0
                val ap = match.awayPenalties ?: 0
                if (hp > ap) "L" else if (hp < ap) "V" else "E"
            }
            h > a -> "L"
            h < a -> "V"
            else -> "E"
        }
        var points = 0
        var isWinnerHit = false
        val predW = match.predictedWinner ?: ""
        if (predW.isNotEmpty()) {
            if (predW.contains(",")) {
                val choices = predW.split(",").map { it.trim() }
                if (choices.contains(realWinner)) {
                    points += 1 // 1 punto por acierto en apuesta doble
                    isWinnerHit = true
                }
            } else if (predW.trim() == realWinner) {
                points += 2 // 2 puntos por acierto en apuesta simple
                isWinnerHit = true
            }
        }

        if (match.predictedHomeScore != null && match.predictedAwayScore != null) {
            if (match.homeScore == match.predictedHomeScore && match.awayScore == match.predictedAwayScore) {
                points += 3 // 3 puntos por resultado de marcador exacto
            } else if (isWinnerHit) {
                // +2 puntos por misma diferencia de gol al acertar el ganador o empate
                val diffReal = h - a
                val diffPred = match.predictedHomeScore!! - match.predictedAwayScore!!
                if (diffReal == diffPred) {
                    points += 2
                }
            }
        }

        if (match.is_featured) {
            points *= 2
        }

        return points
    }

    private fun checkRoundRewards(matches: List<Match>) {
        val prefs = getApplication<Application>().getSharedPreferences("world_cup_prefs", android.content.Context.MODE_PRIVATE)
        // Agrupar por día calendario (YYYY-MM-DD) para unificar todas las ligas jugadas en la fecha
        val matchesByDay = matches.filter { !it.date.isNullOrBlank() }.groupBy { it.date!!.take(10) }
        val editor = prefs.edit()
        var hasChanges = false
        
        matchesByDay.forEach { (dayKey, dayMatches) ->
            if (dayKey.isBlank() || dayMatches.isEmpty()) return@forEach
            val keyRewarded = "day_rewarded_$dayKey"
            
            // Ya fue procesado y acreditado automáticamente
            if (prefs.getBoolean(keyRewarded, false)) return@forEach

            val allFinished = dayMatches.all { it.status == "Finished" }
            if (allFinished) {
                var dayPoints = 0
                dayMatches.forEach { match ->
                    dayPoints += calculatePointsForMatch(match)
                }
                
                // Acreditación AUTOMÁTICA INMEDIATA del tiempo ganado (22 min por punto)
                val adFreeTimeToAdd = if (dayPoints > 0) dayPoints * 22 * 60 * 1000L else 0L
                if (adFreeTimeToAdd > 0L) {
                    val currentAdFreeUntil = prefs.getLong("ad_free_until", System.currentTimeMillis())
                    val baseTime = if (currentAdFreeUntil > System.currentTimeMillis()) currentAdFreeUntil else System.currentTimeMillis()
                    editor.putLong("ad_free_until", baseTime + adFreeTimeToAdd)
                }
                
                // Guardar la clave en el registro de días con recompensas
                val existingDayKeys = prefs.getStringSet("reward_day_keys", emptySet()) ?: emptySet()
                val updatedKeys = existingDayKeys.toMutableSet().apply { add(dayKey) }
                editor.putStringSet("reward_day_keys", updatedKeys)

                editor.putBoolean(keyRewarded, true)
                editor.putBoolean("day_reward_shown_$dayKey", false)
                editor.putInt("day_points_$dayKey", dayPoints)
                hasChanges = true
            }
        }
        
        if (hasChanges) {
            editor.apply()
            _adFreeUntil.value = prefs.getLong("ad_free_until", 0L)
            _pendingClaimableRounds.value = emptyList()
            checkPendingRewardDialog()
        }
    }

    private fun checkClaimableRounds() {
        _pendingClaimableRounds.value = emptyList()
    }
    
    fun claimReward(dayKey: String) {
        val prefs = getApplication<Application>().getSharedPreferences("world_cup_prefs", android.content.Context.MODE_PRIVATE)
        val points = prefs.getInt("day_points_$dayKey", 0)
        
        val editor = prefs.edit()
        var adFreeTimeToAdd = 0L
        if (points > 0) {
            adFreeTimeToAdd = points * 22 * 60 * 1000L // 22 minutos sin publicidad por cada punto obtenido
        }
        
        editor.putBoolean("day_rewarded_$dayKey", true)
        editor.putBoolean("day_reward_shown_$dayKey", false)
        
        if (adFreeTimeToAdd > 0L) {
            val currentAdFreeUntil = prefs.getLong("ad_free_until", System.currentTimeMillis())
            val baseTime = if (currentAdFreeUntil > System.currentTimeMillis()) currentAdFreeUntil else System.currentTimeMillis()
            editor.putLong("ad_free_until", baseTime + adFreeTimeToAdd)
        }
        editor.apply()
        
        _adFreeUntil.value = prefs.getLong("ad_free_until", 0L)
        checkClaimableRounds()
        checkPendingRewardDialog()
    }

    fun claimPointsForAdFree(totalUserPoints: Int) {
        val prefs = getApplication<Application>().getSharedPreferences("world_cup_prefs", android.content.Context.MODE_PRIVATE)
        val alreadyClaimed = _claimedAdFreePoints.value
        val availablePointsToClaim = (totalUserPoints - alreadyClaimed).coerceAtLeast(0)
        if (availablePointsToClaim > 0) {
            val adFreeTimeToAdd = availablePointsToClaim * 12 * 60 * 60 * 1000L
            val currentAdFreeUntil = prefs.getLong("ad_free_until", System.currentTimeMillis())
            val baseTime = if (currentAdFreeUntil > System.currentTimeMillis()) currentAdFreeUntil else System.currentTimeMillis()
            val newUntil = baseTime + adFreeTimeToAdd
            
            val newClaimed = maxOf(alreadyClaimed + availablePointsToClaim, totalUserPoints)
            prefs.edit()
                .putInt("claimed_ad_free_points", newClaimed)
                .putBoolean("is_claimed_initialized", true)
                .putLong("ad_free_until", newUntil)
                .apply()
                
            _claimedAdFreePoints.value = newClaimed
            _adFreeUntil.value = newUntil
        }
    }

    fun addAdFreeTime(ms: Long) {
        val prefs = getApplication<Application>().getSharedPreferences("world_cup_prefs", android.content.Context.MODE_PRIVATE)
        val currentAdFreeUntil = prefs.getLong("ad_free_until", System.currentTimeMillis())
        val baseTime = if (currentAdFreeUntil > System.currentTimeMillis()) currentAdFreeUntil else System.currentTimeMillis()
        val newUntil = baseTime + ms
        prefs.edit().putLong("ad_free_until", newUntil).apply()
        _adFreeUntil.value = newUntil
    }

    fun resetAdFreeTime() {
        val prefs = getApplication<Application>().getSharedPreferences("world_cup_prefs", android.content.Context.MODE_PRIVATE)
        prefs.edit().putLong("ad_free_until", 0L).apply()
        _adFreeUntil.value = 0L
    }

    fun getAvailablePointsToClaim(totalUserPoints: Int): Int {
        val prefs = getApplication<Application>().getSharedPreferences("world_cup_prefs", android.content.Context.MODE_PRIVATE)
        val isInit = prefs.getBoolean("is_claimed_initialized", false)
        if (!isInit && totalUserPoints > 0) {
            prefs.edit()
                .putInt("claimed_ad_free_points", totalUserPoints)
                .putBoolean("is_claimed_initialized", true)
                .apply()
            _claimedAdFreePoints.value = totalUserPoints
            return 0
        }
        val alreadyClaimed = _claimedAdFreePoints.value
        return (totalUserPoints - alreadyClaimed).coerceAtLeast(0)
    }
    
    fun toggleVipStatus() {
        val prefs = getApplication<Application>().getSharedPreferences("world_cup_prefs", android.content.Context.MODE_PRIVATE)
        val newVipStatus = !_isVip.value
        prefs.edit().putBoolean("is_vip_status", newVipStatus).apply()
        _isVip.value = newVipStatus
    }

    private fun checkPendingRewardDialog() {
        val prefs = getApplication<Application>().getSharedPreferences("world_cup_prefs", android.content.Context.MODE_PRIVATE)
        val dayKeys = prefs.getStringSet("reward_day_keys", emptySet()) ?: emptySet()
        for (dayKey in dayKeys) {
            val rewarded = prefs.getBoolean("day_rewarded_$dayKey", false)
            val shown = prefs.getBoolean("day_reward_shown_$dayKey", true)
            if (rewarded && !shown) {
                val points = prefs.getInt("day_points_$dayKey", 0)
                val hours = (points * 22) / 60
                _pendingRewardDialog.value = RewardDialogInfo(dayKey, points, if (hours == 0 && points > 0) 1 else hours)
                break
            }
        }
    }

    fun dismissRewardDialog(dayKey: String) {
        val prefs = getApplication<Application>().getSharedPreferences("world_cup_prefs", android.content.Context.MODE_PRIVATE)
        prefs.edit().putBoolean("day_reward_shown_$dayKey", true).apply()
        _pendingRewardDialog.value = null
        checkPendingRewardDialog()
    }

    fun updateMatchPenalties(matchId: Int, homePenalties: Int?, awayPenalties: Int?) {
        viewModelScope.launch {
            val currentState = _uiState.value as? WorldCupUiState.Success ?: return@launch
            val match = currentState.matches.find { it.id == matchId } ?: return@launch
            
            repository.saveMatchScore(matchId, match.homeScore, match.awayScore, homePenalties, awayPenalties, match.status)
            
            val updatedList = currentState.matches.map {
                if (it.id == matchId) it.copy(homePenalties = homePenalties, awayPenalties = awayPenalties) else it
            }
            val worldCupMatches = updatedList.filter { it.tournament_id == currentTournamentId.value }
            val finalKnockout = KnockoutCalculator.calculateKnockoutMatches(worldCupMatches, currentTournamentId.value)
            val allMatches = groupMatchesPlusKnockout(updatedList, finalKnockout, currentTournamentId.value)
            _uiState.value = currentState.copy(matches = allMatches, champion = getChampion(allMatches))
            checkRoundRewards(allMatches)
        }
    }

    fun toggleComodin(matchId: Int) {
        viewModelScope.launch {
            val currentState = _uiState.value as? WorldCupUiState.Success ?: return@launch
            val targetMatch = currentState.matches.find { it.id == matchId } ?: return@launch
            val targetMatchday = targetMatch.matchday ?: 1
            val targetTournament = targetMatch.tournament_id ?: currentTournamentId.value

            val willBeFeatured = !targetMatch.is_featured

            // Persistir comodín en SharedPreferences
            val prefs = getApplication<Application>().getSharedPreferences("world_cup_prefs", android.content.Context.MODE_PRIVATE)
            val keyDate = "comodin_${targetTournament}_${targetMatchday}"
            if (willBeFeatured) {
                prefs.edit()
                    .putInt(keyDate, matchId)
                    .putBoolean("comodin_match_${matchId}", true)
                    .apply()
            } else {
                prefs.edit()
                    .remove(keyDate)
                    .remove("comodin_match_${matchId}")
                    .apply()
            }

            val updatedList = currentState.matches.map { m ->
                val mDay = m.matchday ?: 1
                val mT = m.tournament_id ?: currentTournamentId.value
                if (mT == targetTournament && mDay == targetMatchday) {
                    if (m.id == matchId) {
                        m.copy(is_featured = willBeFeatured)
                    } else {
                        if (willBeFeatured && m.is_featured) {
                            prefs.edit().remove("comodin_match_${m.id}").apply()
                        }
                        m.copy(is_featured = false)
                    }
                } else m
            }

            _uiState.value = currentState.copy(matches = updatedList)

            val matchToSync = updatedList.find { it.id == matchId } ?: targetMatch
            syncPredictionToCloud(
                com.example.worldcup2026.data.api.SubmitPredictionRequest(
                    matchId = matchId,
                    predictedHomeScore = matchToSync.predictedHomeScore ?: 0,
                    predictedAwayScore = matchToSync.predictedAwayScore ?: 0,
                    predictedHomePenalties = matchToSync.predictedHomePenalties,
                    predictedAwayPenalties = matchToSync.predictedAwayPenalties,
                    predictedWinner = matchToSync.predictedWinner,
                    isDoublePointsMultiplier = willBeFeatured
                )
            )
        }
    }

    private fun syncPredictionToCloud(request: com.example.worldcup2026.data.api.SubmitPredictionRequest) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                val database = WorldCupDatabase.getDatabase(getApplication())
                val prodeRepo = com.example.worldcup2026.data.repository.ProdeRepository(database.leagueDao())
                if (com.example.worldcup2026.data.repository.ProdeRepository.authToken == null) {
                    val firebaseUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
                    if (firebaseUser != null) {
                        firebaseUser.getIdToken(false).addOnCompleteListener { task ->
                            if (task.isSuccessful) {
                                val token = task.result?.token
                                if (token != null) {
                                    viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                                        prodeRepo.authenticateWithFirebase(token)
                                        prodeRepo.submitPredictions(listOf(request))
                                    }
                                }
                            }
                        }
                        return@launch
                    }
                }
                if (com.example.worldcup2026.data.repository.ProdeRepository.authToken != null) {
                    prodeRepo.submitPredictions(listOf(request))
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun updateMatchPrediction(matchId: Int, winner: String?, homePredict: Int?, awayPredict: Int?, homePenaltiesPredict: Int? = null, awayPenaltiesPredict: Int? = null) {
        viewModelScope.launch {
            val currentState = _uiState.value as? WorldCupUiState.Success ?: return@launch
            val currentMatch = currentState.matches.find { it.id == matchId }
            val isFeatured = currentMatch?.is_featured ?: false
            
            AnalyticsManager.logMatchAction("prediction_updated", matchId, "winner=$winner, score=$homePredict-$awayPredict, pens=$homePenaltiesPredict-$awayPenaltiesPredict")
            repository.saveMatchPrediction(matchId, winner, homePredict, awayPredict, homePenaltiesPredict, awayPenaltiesPredict)
            
            syncPredictionToCloud(
                com.example.worldcup2026.data.api.SubmitPredictionRequest(
                    matchId = matchId,
                    predictedHomeScore = homePredict ?: 0,
                    predictedAwayScore = awayPredict ?: 0,
                    predictedHomePenalties = homePenaltiesPredict,
                    predictedAwayPenalties = awayPenaltiesPredict,
                    predictedWinner = winner,
                    isDoublePointsMultiplier = isFeatured
                )
            )

            val updatedList = currentState.matches.map {
                if (it.id == matchId) it.copy(
                    predictedWinner = winner, 
                    predictedHomeScore = homePredict, 
                    predictedAwayScore = awayPredict, 
                    predictedHomePenalties = homePenaltiesPredict, 
                    predictedAwayPenalties = awayPenaltiesPredict, 
                    is_featured = isFeatured
                ) else it
            }
            _uiState.value = currentState.copy(matches = updatedList)
        }
    }

    fun downloadVipStats(matchId: Int) {
        viewModelScope.launch {
            AnalyticsManager.logMatchAction("vip_stats_opened", matchId)
            loadData()
        loadTournaments()
        }
    }
    
    private val celebratedGoalKeys = mutableSetOf<String>()

    fun triggerCelebration(matchId: Int, fallbackMatch: Match? = null) {
        viewModelScope.launch {
            val currentState = _uiState.value as? WorldCupUiState.Success
            val currentMatches = currentState?.matches ?: emptyList()
            var match = currentMatches.find { it.id == matchId }
            if (match == null) {
                val global = repository.getAllMatchesGlobal()
                match = global.find { it.id == matchId }
            }
            if (match == null) {
                match = fallbackMatch
            }
            if (match != null) {
                // Validación para evitar popups fantasmas de partidos de fechas pasadas:
                // Solo celebrar si el partido es de hoy o dentro de las últimas 4 horas
                try {
                    val sdf = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault())
                    val matchDate = match.date?.let { sdf.parse(it) }
                    if (matchDate != null) {
                        val diff = System.currentTimeMillis() - matchDate.time
                        // Si el partido comenzó hace más de 5 horas o es de un día anterior, no mostrar popup invasivo
                        if (diff > 5 * 3600 * 1000L || diff < -3600 * 1000L) {
                            return@launch
                        }
                    }
                } catch (e: Exception) {
                    // Si falla el parseo, continuar con precaución
                }

                // Si el fallbackMatch trae marcador más reciente que el local, priorizar el actualizado
                if (fallbackMatch != null) {
                    val fbH = fallbackMatch.homeScore ?: 0
                    val fbA = fallbackMatch.awayScore ?: 0
                    val mH = match.homeScore ?: 0
                    val mA = match.awayScore ?: 0
                    if (fbH > mH || fbA > mA) {
                        match = match.copy(homeScore = fbH, awayScore = fbA)
                    }
                }

                val h = match.homeScore ?: 0
                val a = match.awayScore ?: 0
                val key = "${match.id}_${h}_${a}"

                // Evitar doble festejo si ya hay un festejo mostrándose o si este gol exacto ya fue celebrado
                if (_celebrationMatch.value != null || celebratedGoalKeys.contains(key)) {
                    return@launch
                }

                celebratedGoalKeys.add(key)
                _celebrationMatch.value = match
            }
        }
    }
    
    fun dismissCelebration() {
        _celebrationMatch.value = null
    }

    private fun applyComodinPersistence(matches: List<Match>): List<Match> {
        val prefs = getApplication<Application>().getSharedPreferences("world_cup_prefs", android.content.Context.MODE_PRIVATE)
        return matches.map { match ->
            val tId = match.tournament_id ?: currentTournamentId.value
            val mDay = match.matchday ?: 1
            val savedComodinMatchId = prefs.getInt("comodin_${tId}_${mDay}", -1)
            val isMatchComodin = prefs.getBoolean("comodin_match_${match.id}", false)
            if (savedComodinMatchId == match.id || isMatchComodin) {
                match.copy(is_featured = true)
            } else if (savedComodinMatchId != -1 && match.is_featured) {
                match.copy(is_featured = false)
            } else {
                match
            }
        }
    }

    private fun groupMatchesPlusKnockout(all: List<Match>, knockout: List<Match>, tournamentId: Int): List<Match> {
        val combined = if (tournamentId == 1) {
            val nonWorldCupKnockouts = all.filter { it.tournament_id != 1 || it.id <= 72 }
            nonWorldCupKnockouts + knockout
        } else {
            all
        }
        val propagated = KnockoutCalculator.propagateTournamentKnockouts(combined.distinctBy { it.id })
        return applyComodinPersistence(propagated)
    }

    private fun startAutoSync(matches: List<Match>) {
        autoSyncJob?.cancel()
        val hasLiveMatches = matches.any { it.status.equals("LIVE", ignoreCase = true) }
        val hasUnfinishedMatches = matches.any { !it.status.equals("Finished", ignoreCase = true) }
        
        if (hasUnfinishedMatches) {
            autoSyncJob = viewModelScope.launch {
                var consecutiveFailures = 0
                while (true) {
                    delay(if (hasLiveMatches) 15000L else 120000L) 
                    try {
                        val oldList = (_uiState.value as? WorldCupUiState.Success)?.matches ?: emptyList()
                        val success = repository.syncMatchesWithLiveJson(getApplication(), currentTournamentId.value)
                        if (success) {
                            consecutiveFailures = 0
                            _isServerConnected.value = true
                            val globalMatches = repository.getAllMatchesGlobal()
                            val worldCupMatches = globalMatches.filter { it.tournament_id == currentTournamentId.value }
                            val finalMatches = KnockoutCalculator.calculateKnockoutMatches(worldCupMatches, currentTournamentId.value)
                            val allMatches = groupMatchesPlusKnockout(globalMatches, finalMatches, currentTournamentId.value)
                            _uiState.value = WorldCupUiState.Success(allMatches, getChampion(allMatches))
                            checkRoundRewards(allMatches)
                            
                            for (newM in allMatches) {
                                val oldM = oldList.find { it.id == newM.id } ?: continue
                                val oldH = oldM.homeScore ?: 0
                                val oldA = oldM.awayScore ?: 0
                                val newH = newM.homeScore ?: 0
                                val newA = newM.awayScore ?: 0
                                val goalScored = newH > oldH || newA > oldA
                                val matchJustFinished = oldM.status != "Finished" && newM.status == "Finished"
                                if (goalScored || matchJustFinished) {
                                    triggerCelebration(newM.id)
                                }
                            }

                            startAutoSync(allMatches)
                            break
                        } else {
                            consecutiveFailures++
                            if (consecutiveFailures >= 3) {
                                _isServerConnected.value = false
                            }
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                        consecutiveFailures++
                        if (consecutiveFailures >= 3) {
                            _isServerConnected.value = false
                        }
                    }
                }
            }
        }
    }

    private fun startLiveTournamentsChecker() {
        viewModelScope.launch {
            val database = WorldCupDatabase.getDatabase(getApplication())
            // Escuchar cambios de todos los partidos para actualizar los indicadores "EN VIVO" de los torneos
            database.matchDao().getAllMatches().collect { allEntities ->
                val liveMap = mutableMapOf<Int, Boolean>()
                // Clasificamos si hay algún partido LIVE en los torneos
                val grouped = allEntities.groupBy { it.tournamentId }
                for (tourneyId in listOf(1, 3, 5, 6, 8)) {
                    val hasLive = grouped[tourneyId]?.any { it.status.equals("LIVE", ignoreCase = true) } ?: false
                    liveMap[tourneyId] = hasLive
                }
                _liveTournaments.value = liveMap
            }
        }
    }

    fun setAppThemeMode(mode: String) {
        _appThemeMode.value = mode
        val prefs = getApplication<android.app.Application>().getSharedPreferences("world_cup_prefs", android.content.Context.MODE_PRIVATE)
        prefs.edit().putString("app_theme_mode", mode).apply()
    }

    override fun onCleared() {
        super.onCleared()
        autoSyncJob?.cancel()
    }
}

