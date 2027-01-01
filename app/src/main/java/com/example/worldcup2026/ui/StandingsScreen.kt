package com.example.worldcup2026.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.worldcup2026.data.api.NetworkModule
import com.example.worldcup2026.data.api.AnnualBadgeDto
import com.example.worldcup2026.data.api.AnnualStandingDto
import com.example.worldcup2026.data.api.DescensoStandingDto
import com.example.worldcup2026.data.api.GoleadorDto
import com.example.worldcup2026.data.api.QualificationSummaryDto
import com.example.worldcup2026.data.model.Match
import com.example.worldcup2026.data.model.Team
import com.example.worldcup2026.data.model.isFutureMatch
import com.example.worldcup2026.data.model.isMatchLive
import com.example.worldcup2026.data.util.StandingsCalculator
import com.example.worldcup2026.data.util.TeamStats
import kotlinx.coroutines.launch

// Detección del tipo de torneo según rangos de IDs de partidos
enum class TournamentFormat {
    WORLD_CUP,
    ELIMINATORIAS_CONMEBOL,
    LIBERTADORES,
    SUDAMERICANA,
    LIGA_PROFESIONAL,
    PRIMERA_NACIONAL,
    PRIMERA_B,
    PRIMERA_C,
    BRASILEIRAO,
    TORNEO_FEDERAL_A,
    COPA_DIRECTA,
    COPA_INTERCONTINENTAL
}

// Compatibilidad con código previo
typealias TournamentKind = TournamentFormat

val PN_ZONA_A_TEAMS = listOf(
    "Agropecuario",
    "Almagro",
    "Atlanta",
    "Atletico Rafaela",
    "Chacarita Juniors",
    "Colegiales",
    "Deportivo Maipú",
    "Gimnasia y Esgrima (Jujuy)",
    "Gimnasia y Tiro (Salta)",
    "Güemes",
    "Midland",
    "Nueva Chicago",
    "Patronato",
    "Quilmes",
    "San Martín (San Juan)",
    "San Martín (Tucumán)",
    "Temperley",
    "Tristán Suárez"
)

val PN_ZONA_B_TEAMS = listOf(
    "Acassuso",
    "All Boys",
    "Almirante Brown",
    "Central Norte",
    "Chaco For Ever",
    "Ciudad de Bolívar",
    "Colón (Santa Fe)",
    "Defensores de Belgrano",
    "Deportivo Madryn",
    "Deportivo Morón",
    "Estudiantes (Buenos Aires)",
    "Ferro Carril Oeste",
    "Godoy Cruz Antonio Tomba",
    "Los Andes",
    "Mitre (Santiago del Estero)",
    "Racing (Córdoba)",
    "San Miguel",
    "San Telmo"
)

val TFA_CAMPEONATO_A_TEAMS = listOf(
    "San Martín (Formosa)",
    "Gimnasia y Esgrima (Chivilcoy)",
    "Sol de América (Formosa)",
    "Defensores de Belgrano (Villa Ramallo)",
    "Douglas Haig",
    "9 de Julio (Rafaela)",
    "Bartolomé Mitre (Posadas)",
    "Sarmiento (La Banda)",
    "Sportivo Belgrano"
)

val TFA_CAMPEONATO_B_TEAMS = listOf(
    "Alvarado",
    "Cipolletti",
    "Olimpo",
    "Atenas (Río Cuarto)",
    "Kimberley (Mar del Plata)",
    "Argentino (Monte Maíz)",
    "Villa Mitre",
    "Huracán Las Heras",
    "Juventud Antoniana"
)

val TFA_REVALIDA_A_TEAMS = listOf(
    "Boca Unidos",
    "Gimnasia y Esgrima (Concepción del Uruguay)",
    "El Linqueño",
    "Sportivo Las Parejas",
    "Defensores de Vilelas",
    "Independiente (Chivilcoy)",
    "Atlético Escobar",
    "Sarmiento (Resistencia)",
    "Tucumán Central"
)

val TFA_REVALIDA_B_TEAMS = listOf(
    "Costa Brava (General Pico)",
    "San Martín (Mendoza)",
    "Deportivo Rincón",
    "Fundación Amigos por el Deporte",
    "Juventud Unida Universitario",
    "Germinal (Rawson)",
    "Guillermo Brown (Puerto Madryn)",
    "Círculo Deportivo",
    "Sol de Mayo (Viedma)",
    "Ramón Santamarina"
)

val LIGA_2027_TEAMS = listOf(
    "Argentinos Juniors",
    "Atlético Tucumán",
    "Banfield",
    "Barracas Central",
    "Belgrano (Córdoba)",
    "Boca Juniors",
    "Central Córdoba (Santiago del Estero)",
    "Defensa y Justicia",
    "Deportivo Madryn",
    "Deportivo Riestra",
    "Estudiantes de La Plata",
    "Gimnasia La Plata",
    "Gimnasia y Esgrima (Mendoza)",
    "Godoy Cruz Antonio Tomba",
    "Huracán",
    "Independiente",
    "Independiente Rivadavia",
    "Instituto (Córdoba)",
    "Lanús",
    "Newell's Old Boys",
    "Platense",
    "Racing Club",
    "River Plate",
    "Rosario Central",
    "San Lorenzo",
    "Sarmiento (Junín)",
    "Talleres (Córdoba)",
    "Tigre",
    "Unión (Santa Fe)",
    "Vélez Sarsfield"
)

fun getCanonicalLigaTeam(name: String): Pair<String, String>? {
    val norm = normalizeTeamName(name).lowercase().trim()
    val canonical = when {
        norm.contains("independiente rivadavia") || (norm.contains("independiente") && norm.contains("rivadavia")) || norm.contains("rivadavia") ->
            "Independiente Rivadavia"
        norm.contains("godoy cruz") ->
            "Godoy Cruz Antonio Tomba"
        norm.contains("deportivo madryn") || norm == "madryn" ->
            "Deportivo Madryn"
        norm.contains("argentinos") ->
            "Argentinos Juniors"
        norm.contains("belgrano") ->
            "Belgrano (Córdoba)"
        norm.contains("racing") && (norm.contains("club") || !norm.contains("cordoba")) ->
            "Racing Club"
        norm.contains("huracan") ->
            "Huracán"
        norm.contains("barracas") ->
            "Barracas Central"
        norm.contains("atletico tucuman") || (norm.contains("tucuman") && norm.contains("atletico")) ->
            "Atlético Tucumán"
        norm.contains("sarmiento") ->
            "Sarmiento (Junín)"
        norm.contains("rosario central") || norm == "rosario" ->
            "Rosario Central"
        norm.contains("gimnasia") && (norm.contains("plata") || norm.contains("lp") || norm.contains("gelp")) ->
            "Gimnasia La Plata"
        norm.contains("gimnasia") && (norm.contains("mendoza") || norm == "gimnasia y esgrima") ->
            "Gimnasia y Esgrima (Mendoza)"
        norm.contains("river") ->
            "River Plate"
        norm.contains("tigre") ->
            "Tigre"
        norm.contains("banfield") ->
            "Banfield"
        norm.contains("newell") ->
            "Newell's Old Boys"
        norm.contains("velez") ->
            "Vélez Sarsfield"
        norm.contains("lanus") ->
            "Lanús"
        (norm.contains("union") && norm.contains("santa fe")) || norm == "union" ->
            "Unión (Santa Fe)"
        norm.contains("platense") ->
            "Platense"
        norm.contains("defensa") ->
            "Defensa y Justicia"
        norm.contains("boca") ->
            "Boca Juniors"
        norm.contains("riestra") ->
            "Deportivo Riestra"
        norm.contains("estudiantes") && !norm.contains("cuarto") && !norm.contains("caseros") && !norm.contains("buenos aires") ->
            "Estudiantes de La Plata"
        norm.contains("independiente") ->
            "Independiente"
        norm.contains("central cordoba") || norm.contains("santiago del estero") ->
            "Central Córdoba (Santiago del Estero)"
        norm.contains("instituto") ->
            "Instituto (Córdoba)"
        norm.contains("talleres") && !norm.contains("remedios") && !norm.contains("escalada") ->
            "Talleres (Córdoba)"
        norm.contains("san lorenzo") ->
            "San Lorenzo"
        else -> null
    }
    return canonical?.let { it to "Liga Profesional" }
}

@Composable
fun StandingsScreen(
    matches: List<Match>,
    initialTournamentId: Int? = null,
    initialTabName: String? = null,
    viewModel: WorldCupViewModel? = null,
    onNavigateToMatch: (Match) -> Unit = {}
) {
    val favTourneys = viewModel?.favoriteTournamentIds?.value ?: emptySet()
    var tournamentId by remember(initialTournamentId, favTourneys) {
        val defaultId = initialTournamentId ?: favTourneys.firstOrNull() ?: 5
        mutableStateOf(defaultId)
    }

    val tournamentFormat = remember(tournamentId) {
        when (tournamentId) {
            1, 30, 31, 32 -> TournamentFormat.WORLD_CUP
            2 -> TournamentFormat.ELIMINATORIAS_CONMEBOL
            3 -> TournamentFormat.LIBERTADORES
            4 -> TournamentFormat.SUDAMERICANA
            5 -> TournamentFormat.LIGA_PROFESIONAL
            6 -> TournamentFormat.COPA_DIRECTA
            7 -> TournamentFormat.PRIMERA_NACIONAL
            8 -> TournamentFormat.PRIMERA_B
            9 -> TournamentFormat.BRASILEIRAO
            10 -> TournamentFormat.PRIMERA_C
            15 -> TournamentFormat.TORNEO_FEDERAL_A
            12 -> TournamentFormat.WORLD_CUP
            13, 18 -> TournamentFormat.COPA_INTERCONTINENTAL
            14, 19, 21, 28, 99 -> TournamentFormat.COPA_DIRECTA
            else -> TournamentFormat.LIGA_PROFESIONAL
        }
    }

    val tabs = when (tournamentFormat) {
        TournamentFormat.WORLD_CUP              -> listOf("GRUPOS", "MEJORES TERCEROS", "GOLEADORES", "FIXTURE")
        TournamentFormat.ELIMINATORIAS_CONMEBOL -> listOf("TABLA ÚNICA", "GOLEADORES", "FIXTURE")
        TournamentFormat.LIBERTADORES           -> listOf("GRUPOS", "FASE FINAL", "GOLEADORES", "FIXTURE", "COPAS Y FINALES")
        TournamentFormat.SUDAMERICANA           -> listOf("GRUPOS", "FASE FINAL", "GOLEADORES", "FIXTURE", "COPAS Y FINALES")
        TournamentFormat.LIGA_PROFESIONAL       -> listOf("POSICIONES", "TABLA ANUAL", "PROMEDIOS", "GOLEADORES", "FIXTURE", "COPAS Y FINALES")
        TournamentFormat.PRIMERA_NACIONAL       -> listOf("ZONA A", "ZONA B", "TABLA GENERAL", "GOLEADORES", "FIXTURE")
        TournamentFormat.TORNEO_FEDERAL_A       -> listOf("CAMPEONATO A", "CAMPEONATO B", "REVÁLIDA A", "REVÁLIDA B", "GOLEADORES", "FIXTURE")
        TournamentFormat.PRIMERA_B              -> listOf("TABLA GENERAL", "REDUCIDO", "GOLEADORES", "FIXTURE")
        TournamentFormat.PRIMERA_C              -> listOf("ZONA A", "ZONA B", "GOLEADORES", "FIXTURE")
        TournamentFormat.BRASILEIRAO            -> listOf("TABLA GENERAL", "GOLEADORES", "FIXTURE")
        TournamentFormat.COPA_DIRECTA,
        TournamentFormat.COPA_INTERCONTINENTAL  -> listOf("FIXTURE", "GOLEADORES")
    }

    var selectedTab by remember(tournamentFormat, initialTabName) {
        val targetIdx = if (initialTabName != null) tabs.indexOf(initialTabName) else -1
        mutableStateOf(if (targetIdx >= 0) targetIdx else 0)
    }

    // Estados para datos dinámicos del backend
    var annualStandings by remember { mutableStateOf<List<AnnualStandingDto>?>(null) }
    var descensoStandings by remember { mutableStateOf<List<DescensoStandingDto>?>(null) }
    var goleadores by remember { mutableStateOf<List<GoleadorDto>?>(null) }
    var qualificationSummary by remember { mutableStateOf<QualificationSummaryDto?>(null) }

    var isLoadingAnnual by remember { mutableStateOf(false) }
    var isLoadingDescenso by remember { mutableStateOf(false) }
    var isLoadingGoleadores by remember { mutableStateOf(false) }

    val currentTournamentMatches = remember(matches, tournamentId) {
        matches.filter { it.tournament_id == tournamentId }
    }

    val teamsByGroup = remember(currentTournamentMatches, tournamentFormat) {
        val rawTeams = currentTournamentMatches.flatMap { listOfNotNull(it.homeTeam, it.awayTeam) }
            .distinctBy { it.name.trim().lowercase() }
        
        when (tournamentFormat) {
            TournamentFormat.LIGA_PROFESIONAL -> {
                val teamsMap = rawTeams.mapNotNull { team ->
                    val canonical = getCanonicalLigaTeam(team.name)
                    if (canonical != null) {
                        canonical.first to team.copy(name = canonical.first, group = "Liga Profesional", players = team.players ?: emptyList())
                    } else null
                }.toMap()

                val liga2027Teams = LIGA_2027_TEAMS.map { name ->
                    teamsMap[name] ?: Team(
                        id = 8300 + Math.abs(name.hashCode() % 1000),
                        name = name,
                        flagUrl = com.example.worldcup2026.data.model.MasterTeamCatalog.findTeamLogo(name) ?: "",
                        group = "Liga Profesional",
                        players = emptyList()
                    )
                }

                mapOf("Liga Profesional" to liga2027Teams)
            }
            TournamentFormat.PRIMERA_NACIONAL -> {
                val teamsMap = rawTeams.associateBy { it.name.trim().lowercase() }
                val catalogTeams = com.example.worldcup2026.data.model.MasterTeamCatalog.PRIMERA_NACIONAL
                val zonaATeams = PN_ZONA_A_TEAMS.map { name ->
                    teamsMap[name.lowercase()] 
                        ?: rawTeams.find { it.name.contains(name, ignoreCase = true) }
                        ?: catalogTeams.find { it.name.contains(name, ignoreCase = true) }?.let {
                            Team(id = 8500 + Math.abs(name.hashCode() % 1000), name = name, flagUrl = it.flagUrl, group = "Zona A", players = emptyList())
                        }
                        ?: Team(id = 8500 + Math.abs(name.hashCode() % 1000), name = name, flagUrl = "", group = "Zona A", players = emptyList())
                }
                val zonaBTeams = PN_ZONA_B_TEAMS.map { name ->
                    teamsMap[name.lowercase()] 
                        ?: rawTeams.find { it.name.contains(name, ignoreCase = true) }
                        ?: catalogTeams.find { it.name.contains(name, ignoreCase = true) }?.let {
                            Team(id = 8500 + Math.abs(name.hashCode() % 1000), name = name, flagUrl = it.flagUrl, group = "Zona B", players = emptyList())
                        }
                        ?: Team(id = 8500 + Math.abs(name.hashCode() % 1000), name = name, flagUrl = "", group = "Zona B", players = emptyList())
                }
                mapOf(
                    "Zona A" to zonaATeams,
                    "Zona B" to zonaBTeams,
                    "Tabla General" to (zonaATeams + zonaBTeams)
                )
            }
            TournamentFormat.TORNEO_FEDERAL_A -> {
                val teamsMap = rawTeams.associateBy { it.name.trim().lowercase() }
                fun buildTfaTeams(names: List<String>, grp: String) = names.map { name ->
                    teamsMap[name.lowercase()]
                        ?: rawTeams.find { it.name.contains(name, ignoreCase = true) }
                        ?: Team(
                            id = 8600 + Math.abs(name.hashCode() % 1000),
                            name = name,
                            flagUrl = com.example.worldcup2026.data.model.MasterTeamCatalog.findTeamLogo(name) ?: "",
                            group = grp,
                            players = emptyList()
                        )
                }

                mapOf(
                    "Campeonato A" to buildTfaTeams(TFA_CAMPEONATO_A_TEAMS, "Campeonato A"),
                    "Campeonato B" to buildTfaTeams(TFA_CAMPEONATO_B_TEAMS, "Campeonato B"),
                    "Reválida A" to buildTfaTeams(TFA_REVALIDA_A_TEAMS, "Reválida A"),
                    "Reválida B" to buildTfaTeams(TFA_REVALIDA_B_TEAMS, "Reválida B")
                )
            }
            TournamentFormat.PRIMERA_B -> {
                val teamsMap = rawTeams.associateBy { it.name.trim().lowercase() }
                val pbTeams = PB_METRO_DATA.map { row ->
                    teamsMap[row.name.lowercase()]
                        ?: rawTeams.find { it.name.contains(row.name, ignoreCase = true) }
                        ?: Team(
                            id = 8700 + Math.abs(row.name.hashCode() % 1000),
                            name = row.name,
                            flagUrl = com.example.worldcup2026.data.model.MasterTeamCatalog.findTeamLogo(row.name) ?: "",
                            group = "Tabla General",
                            players = emptyList()
                        )
                }
                mapOf("Tabla General" to pbTeams)
            }
            TournamentFormat.LIBERTADORES -> {
                val teamsMap = rawTeams.associateBy { it.name.trim().lowercase() }
                LIBERTADORES_GROUPS_DATA.mapValues { (grpName, rows) ->
                    rows.map { row ->
                        teamsMap[row.name.lowercase()]
                            ?: rawTeams.find { it.name.equals(row.name, ignoreCase = true) || it.name.contains(row.name, ignoreCase = true) }
                            ?: Team(
                                id = 8800 + Math.abs(row.name.hashCode() % 1000),
                                name = row.name,
                                flagUrl = com.example.worldcup2026.data.model.MasterTeamCatalog.findTeamLogo(row.name) ?: "",
                                group = grpName,
                                players = emptyList()
                            )
                    }
                }
            }
            TournamentFormat.BRASILEIRAO -> {
                mapOf(
                    "Tabla General" to rawTeams.map {
                        it.copy(group = "Tabla General", players = it.players ?: emptyList())
                    }
                )
            }
            TournamentFormat.SUDAMERICANA -> {
                val teamsMap = rawTeams.associateBy { it.name.trim().lowercase() }
                SUDAMERICANA_GROUPS_DATA.mapValues { (grpName, rows) ->
                    rows.map { row ->
                        teamsMap[row.name.lowercase()]
                            ?: rawTeams.find { it.name.equals(row.name, ignoreCase = true) || it.name.contains(row.name, ignoreCase = true) }
                            ?: Team(
                                id = 8900 + Math.abs(row.name.hashCode() % 1000),
                                name = row.name,
                                flagUrl = com.example.worldcup2026.data.model.MasterTeamCatalog.findTeamLogo(row.name) ?: "",
                                group = grpName,
                                players = emptyList()
                            )
                    }
                }
            }
            else -> {
                val grouped = rawTeams
                    .filter { it.id > 0 && it.group.isNotEmpty() && it.group != "Eliminación" && it.group != "TBD" }
                    .groupBy { it.group }
                    .toSortedMap()
                
                if (grouped.isEmpty() && rawTeams.isNotEmpty()) {
                    mapOf("Tabla General" to rawTeams)
                } else {
                    grouped
                }
            }
        }
    }

    val currentTabTitle = tabs.getOrNull(selectedTab) ?: ""

    // Efecto para cargar datos según la pestaña seleccionada
    LaunchedEffect(currentTabTitle, tournamentId) {
        when (currentTabTitle) {
            "COPAS Y FINALES" -> {
                if (tournamentId == 5 && annualStandings == null) {
                    try { annualStandings = NetworkModule.apiService.getAnnualStandings(tournamentId) }
                    catch (_: Exception) { }
                }
            }
            "TABLA ANUAL" -> {
                isLoadingAnnual = true
                try {
                    annualStandings = NetworkModule.apiService.getAnnualStandings(tournamentId)
                    qualificationSummary = try {
                        NetworkModule.apiService.getQualificationSummary()
                    } catch (_: Exception) {
                        null
                    }
                }
                catch (e: Exception) { annualStandings = emptyList(); e.printStackTrace() }
                finally { isLoadingAnnual = false }
            }
            "PROMEDIOS" -> {
                if (descensoStandings == null) {
                    isLoadingDescenso = true
                    try { descensoStandings = NetworkModule.apiService.getDescensoStandings(tournamentId) }
                    catch (e: Exception) { descensoStandings = emptyList(); e.printStackTrace() }
                    finally { isLoadingDescenso = false }
                }
            }
            "GOLEADORES" -> {
                if (goleadores == null) {
                    isLoadingGoleadores = true
                    try { goleadores = NetworkModule.apiService.getGoleadores(tournamentId) }
                    catch (e: Exception) { goleadores = emptyList(); e.printStackTrace() }
                    finally { isLoadingGoleadores = false }
                }
            }
        }
    }

    val activeTournaments = remember {
        com.example.worldcup2026.data.model.MasterTeamCatalog.ACTIVE_TOURNAMENTS
    }

    Column(modifier = Modifier.fillMaxSize()) {
        val isAdmin = com.example.worldcup2026.data.api.AuthManager.isAdmin()
        var showTournamentSelector by remember { mutableStateOf(false) }
        var editingTournamentId by remember { mutableStateOf<Int?>(null) }
        var updateTrigger by remember { mutableIntStateOf(0) }
        val context = LocalContext.current

        if (isAdmin && editingTournamentId != null) {
            val tId = editingTournamentId!!
            AdminEditTournamentDialog(
                tournamentId = tId,
                initialName = com.example.worldcup2026.data.model.MasterTeamCatalog.getTournamentDisplayName(context, tId),
                initialLogoUrl = com.example.worldcup2026.data.model.MasterTeamCatalog.getTournamentLogo(context, tId),
                onDismiss = { editingTournamentId = null },
                onSuccess = { _, _ ->
                    editingTournamentId = null
                    updateTrigger++
                    viewModel?.loadTournaments()
                }
            )
        }

        if (showTournamentSelector) {
            TournamentSelectorModal(
                selectedTournamentId = tournamentId,
                filterLiveOnly = false,
                includeAllOption = false,
                includeLiveOption = false,
                apiTournaments = viewModel?.apiTournaments?.value ?: emptyList(),
                liveTournamentsMap = viewModel?.liveTournaments?.value ?: emptyMap(),
                favoriteTournamentIds = viewModel?.favoriteTournamentIds?.value ?: emptySet(),
                onToggleFavorite = { tId -> viewModel?.toggleFavoriteTournament(tId) },
                onDismiss = { showTournamentSelector = false },
                onSelectTournament = { newId ->
                    val wasFixture = currentTabTitle == "FIXTURE" || initialTabName == "FIXTURE"
                    tournamentId = newId
                    selectedTab = if (wasFixture) {
                        val newIsCopaDirecta = newId in listOf(6, 13, 14, 18, 19, 21, 28, 99)
                        if (newIsCopaDirecta) 0 else when (newId) {
                            1, 3, 4, 30, 31, 32, 12 -> 3
                            5, 7 -> 4
                            15 -> 5
                            8, 10 -> 3
                            9 -> 2
                            else -> 2
                        }
                    } else 0
                },
                onTournamentUpdated = {
                    updateTrigger++
                    viewModel?.loadTournaments()
                }
            )
        }

        TournamentHeaderButton(
            selectedTournamentId = tournamentId,
            filterLiveOnly = false,
            onOpenSelector = { showTournamentSelector = true },
            onEditTournament = if (isAdmin) { { editingTournamentId = it } } else null,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
        )

        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = Color.Transparent,
            contentColor = Color.White,
            edgePadding = 8.dp,
            divider = {}
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = { 
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (selectedTab == index) Color.White else Color.White.copy(alpha = 0.6f)
                        ) 
                    }
                )
            }
        }

        val filteredMatches = remember(matches, tournamentFormat, tournamentId) {
            matches.filter { match -> match.tournament_id == null || match.tournament_id == tournamentId }
        }

        Box(modifier = Modifier.weight(1f)) {
            when (currentTabTitle) {
                "FIXTURE", "LLAVE ELIMINATORIA" -> {
                    TournamentFixtureView(
                        matches = filteredMatches,
                        tournamentId = tournamentId,
                        isLigaProfesional = tournamentFormat == TournamentFormat.LIGA_PROFESIONAL,
                        teamsByGroup = teamsByGroup,
                        annualStandings = annualStandings ?: emptyList(),
                        allMatches = currentTournamentMatches,
                        globalMatches = matches,
                        onMatchClick = onNavigateToMatch
                    )
                }
                "GRUPOS", "POSICIONES", "ZONAS", "ZONA A", "ZONA B", "TABLA GENERAL", "TABLA ÚNICA", "CAMPEONATO A", "CAMPEONATO B", "REVÁLIDA A", "REVÁLIDA B" -> {
                    if (tournamentFormat == TournamentFormat.LIGA_PROFESIONAL && (currentTabTitle == "POSICIONES" || currentTabTitle == "ZONAS")) {
                        LigaTablaUnicaFullView(
                            teamsByGroup = teamsByGroup,
                            allMatches = currentTournamentMatches
                        )
                    } else {
                        val filterGroup = when (currentTabTitle) {
                            "ZONA A" -> "Zona A"
                            "ZONA B" -> "Zona B"
                            "TABLA GENERAL" -> "Tabla General"
                            "TABLA ÚNICA" -> "Tabla Única"
                            "CAMPEONATO A" -> "Campeonato A"
                            "CAMPEONATO B" -> "Campeonato B"
                            "REVÁLIDA A" -> "Reválida A"
                            "REVÁLIDA B" -> "Reválida B"
                            else -> null
                        }
                        val displayGroups = if (filterGroup != null) {
                            teamsByGroup.filterKeys { it.equals(filterGroup, ignoreCase = true) }
                        } else {
                            teamsByGroup
                        }

                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(8.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            displayGroups.forEach { (groupName, teams) ->
                                item {
                                    GroupStandingsTable(groupName, teams, filteredMatches, tournamentFormat = tournamentFormat)
                                }
                            }
                        }
                    }
                }
                "OCTAVOS", "CUARTOS", "SEMIFINAL", "FINAL" -> {
                    if (tournamentFormat == TournamentFormat.LIGA_PROFESIONAL) {
                        LigaPlayoffsView(
                            ronda = currentTabTitle,
                            teamsByGroup = teamsByGroup,
                            matches = currentTournamentMatches,
                            onMatchClick = onNavigateToMatch
                        )
                    } else {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Fase eliminatoria no disponible para este formato", color = Color.Gray)
                        }
                    }
                }
                "COPAS Y FINALES" -> {
                    if (tournamentFormat == TournamentFormat.LIBERTADORES || tournamentFormat == TournamentFormat.SUDAMERICANA) {
                        ConmebolCopasYFinalesView(
                            allMatches = matches,
                            onMatchClick = onNavigateToMatch
                        )
                    } else {
                        LigaCopasYFinalesView(
                            matches = matches,
                            teamsByGroup = teamsByGroup,
                            annualStandings = annualStandings ?: emptyList(),
                            onMatchClick = onNavigateToMatch
                        )
                    }
                }
                "MEJORES TERCEROS" -> {
                    val thirdPlaceTeams = remember(teamsByGroup, matches) {
                        teamsByGroup.mapNotNull { (_, teams) ->
                            val standings = StandingsCalculator.calculateStandings(teams, matches, isWorldCup = true)
                            standings.getOrNull(2)
                        }.sortedWith(
                            compareByDescending<TeamStats> { it.pts }
                                .thenByDescending { it.gd }
                                .thenByDescending { it.gf }
                        )
                    }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(8.dp)
                    ) {
                        item { BestThirdsTable(thirdPlaceTeams) }
                    }
                }
                "TABLA ANUAL" -> {
                    if (isLoadingAnnual) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(8.dp)
                        ) {
                            item { 
                                AnnualStandingsTable(
                                    standings = annualStandings ?: emptyList(), 
                                    descensoStandings = descensoStandings ?: emptyList(),
                                    allMatches = currentTournamentMatches,
                                    qualificationSummary = qualificationSummary
                                ) 
                            }
                        }
                    }
                }
                "PROMEDIOS" -> {
                    if (isLoadingDescenso) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(8.dp)
                        ) {
                            item { DescensoStandingsTable(descensoStandings ?: emptyList()) }
                        }
                    }
                }
                "GOLEADORES" -> {
                    if (isLoadingGoleadores) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(8.dp)
                        ) {
                            item { 
                                GoleadoresTable(
                                    goleadoresList = goleadores ?: emptyList(),
                                    title = if (tournamentFormat == TournamentFormat.LIGA_PROFESIONAL) "Goleadores · Liga Profesional" else "Goleadores"
                                ) 
                            }
                        }
                    }
                }
                "REDUCIDO" -> {
                    val reducidoMatches = remember(currentTournamentMatches) {
                        currentTournamentMatches.filter { (it.matchday ?: 0) >= 43 }
                    }
                    if (tournamentFormat == TournamentFormat.PRIMERA_B && reducidoMatches.isNotEmpty()) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF1B5E20).copy(alpha = 0.35f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "🏆 1.° ASCENSO DIRECTO (CAMPEÓN): EXCURSIONISTAS (81 PTS)",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF81C784)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Torneo Reducido por el 2.° Ascenso (2.° al 9.° de la Tabla General · Ida y vuelta, sin ventaja deportiva, definición por penales).",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontSize = 11.sp,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                }
                            }
                            TournamentFixtureView(
                                matches = reducidoMatches,
                                tournamentId = tournamentId,
                                isLigaProfesional = false,
                                teamsByGroup = teamsByGroup,
                                annualStandings = emptyList(),
                                allMatches = matches,
                                onMatchClick = onNavigateToMatch
                            )
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "Etapa de $currentTabTitle",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Se habilitará automáticamente al finalizar la fase regular.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.7f),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
                "FASE FINAL" -> {
                    val isSudam = tournamentFormat == TournamentFormat.SUDAMERICANA
                    val knockoutMatches = remember(currentTournamentMatches, isSudam) {
                        if (isSudam) {
                            currentTournamentMatches.filter { (it.matchday ?: 0) in listOf(1, 8, 9, 10, 11, 12) }
                        } else {
                            currentTournamentMatches.filter { (it.matchday ?: 0) in listOf(1, 2, 3, 10, 11, 12, 13) }
                        }
                    }
                    val finalMatch = remember(currentTournamentMatches, isSudam) {
                        val finalMd = if (isSudam) 12 else 13
                        currentTournamentMatches.firstOrNull { it.matchday == finalMd }
                    }
                    val champion = remember(finalMatch) {
                        com.example.worldcup2026.data.util.KnockoutCalculator.getWinner(finalMatch)
                    }
                    val finalTitle = when {
                        champion != null -> "🏆 CAMPEÓN: ${champion.name.uppercase()}"
                        isSudam -> "🏆 FINAL ÚNICA: ATLÉTICO MINEIRO VS BOCA JUNIORS"
                        else -> "🏆 FINAL ÚNICA: PALMEIRAS VS ESTUDIANTES DE LA PLATA"
                    }
                    val finalSubtitle = if (isSudam) {
                        "Sábado 21/11 · 19:30 hs · Final Única en Cancha Neutral · Primera Fase, Play-off de Octavos y Eliminatorias (Octavos a Final)."
                    } else {
                        "Sábado 28/11 · 17:00 hs · Estadio Centenario (Montevideo) · Fases Previas (1 a 3) y Eliminatorias (Octavos a Final)."
                    }
                    Column(modifier = Modifier.fillMaxSize()) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF1B5E20).copy(alpha = 0.35f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = finalTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFFFFD54F)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = finalSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 11.sp,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }
                        TournamentFixtureView(
                            matches = if (knockoutMatches.isNotEmpty()) knockoutMatches else currentTournamentMatches,
                            tournamentId = tournamentId,
                            isLigaProfesional = false,
                            teamsByGroup = teamsByGroup,
                            annualStandings = emptyList(),
                            allMatches = matches,
                            globalMatches = matches,
                            onMatchClick = onNavigateToMatch
                        )
                    }
                }
                else -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Etapa de $currentTabTitle",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Se habilitará automáticamente al finalizar la fase regular.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.7f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

fun getQualificationColor(format: TournamentFormat, position: Int, totalTeams: Int, groupName: String = ""): Color {
    return when (format) {
        TournamentFormat.LIBERTADORES -> when (position) {
            1, 2 -> Color(0xFF4CAF50) // Octavos Libertadores
            3    -> Color(0xFFFFB300) // 16vos Sudamericana
            else -> Color.Transparent
        }
        TournamentFormat.SUDAMERICANA -> when (position) {
            1    -> Color(0xFF4CAF50) // Octavos Sudamericana
            2    -> Color(0xFFFFB300) // Playoff Sudamericana
            else -> Color.Transparent
        }
        TournamentFormat.ELIMINATORIAS_CONMEBOL -> when (position) {
            in 1..6 -> Color(0xFF4CAF50) // Clasificación Directa
            7       -> Color(0xFFFFB300) // Repechaje
            else    -> Color.Transparent
        }
        TournamentFormat.PRIMERA_NACIONAL -> when {
            totalTeams <= 18 && position == 1 -> Color(0xFF4CAF50) // Final 1º Ascenso
            totalTeams <= 18 && position in 2..8 -> Color(0xFF2196F3) // Reducido 2º Ascenso
            totalTeams <= 18 && position == totalTeams -> Color(0xFFF44336) // Descenso directo
            else -> Color.Transparent
        }
        TournamentFormat.TORNEO_FEDERAL_A -> when {
            groupName.contains("Campeonato", ignoreCase = true) -> when (position) {
                in 1..4 -> Color(0xFF4CAF50) // Cuartos de Final 1.º Ascenso
                else    -> Color(0xFF2196F3) // Pasan a Fase Reválida
            }
            groupName.contains("Reválida", ignoreCase = true) || groupName.contains("Revalida", ignoreCase = true) -> when {
                position in 1..6 -> Color(0xFF2196F3) // Clasifica a Playoffs (2.º Ascenso)
                position >= totalTeams - 1 -> Color(0xFFF44336) // Descenso al Torneo Regional
                else -> Color.Transparent
            }
            else -> Color.Transparent
        }
        TournamentFormat.PRIMERA_B -> when (position) {
            1       -> Color(0xFF4CAF50) // Campeón Ascenso Directo
            in 2..9 -> Color(0xFF2196F3) // Reducido
            totalTeams - 1, totalTeams -> Color(0xFFF44336) // Descenso
            else    -> Color.Transparent
        }
        TournamentFormat.PRIMERA_C -> when (position) {
            1       -> Color(0xFF4CAF50) // Final 1º Ascenso
            in 2..7 -> Color(0xFF2196F3) // Reducido 2º Ascenso
            totalTeams -> Color(0xFFF44336) // Desafiliación / Descenso
            else    -> Color.Transparent
        }
        TournamentFormat.BRASILEIRAO -> when {
            position in 1..4 -> Color(0xFF4CAF50) // Libertadores Fase de Grupos
            position in 5..6 -> Color(0xFF2196F3) // Pre-Libertadores
            position in 7..12 -> Color(0xFFFFB300) // Copa Sudamericana
            totalTeams >= 17 && position >= totalTeams - 3 -> Color(0xFFF44336) // Descenso Serie B
            else -> Color.Transparent
        }
        TournamentFormat.WORLD_CUP -> when (position) {
            1, 2 -> Color(0xFF4CAF50)
            3    -> Color(0xFFFFB300)
            else -> Color.Transparent
        }
        TournamentFormat.LIGA_PROFESIONAL -> when (position) {
            in 1..4 -> Color(0xFF4CAF50)
            else    -> Color.Transparent
        }
        else -> Color.Transparent
    }
}

data class PrimeraNacionalFixedRow(
    val pos: Int,
    val name: String,
    val pj: Int,
    val g: Int,
    val e: Int,
    val p: Int,
    val gf: Int,
    val ga: Int,
    val gd: Int,
    val pts: Int
)

val PN_ZONA_A_DATA = listOf(
    PrimeraNacionalFixedRow(1, "Tristán Suárez", 36, 16, 16, 4, 34, 16, 18, 64),
    PrimeraNacionalFixedRow(2, "Atlanta", 36, 19, 5, 12, 42, 34, 8, 62),
    PrimeraNacionalFixedRow(3, "Temperley", 36, 16, 13, 7, 43, 31, 12, 61),
    PrimeraNacionalFixedRow(4, "Gimnasia y Esgrima (Jujuy)", 36, 16, 10, 10, 53, 49, 4, 58),
    PrimeraNacionalFixedRow(5, "Midland", 36, 15, 10, 11, 43, 29, 14, 55),
    PrimeraNacionalFixedRow(6, "Deportivo Maipú", 36, 14, 10, 12, 43, 34, 9, 52),
    PrimeraNacionalFixedRow(7, "Colegiales", 36, 14, 10, 12, 36, 32, 4, 52),
    PrimeraNacionalFixedRow(8, "Gimnasia y Tiro (Salta)", 36, 14, 10, 12, 37, 35, 2, 52),
    PrimeraNacionalFixedRow(9, "San Martín (San Juan)", 36, 13, 12, 11, 42, 36, 6, 51),
    PrimeraNacionalFixedRow(10, "San Martín (Tucumán)", 36, 11, 14, 11, 39, 37, 2, 47),
    PrimeraNacionalFixedRow(11, "Atletico Rafaela", 36, 12, 11, 13, 29, 35, -6, 47),
    PrimeraNacionalFixedRow(12, "Agropecuario", 36, 12, 10, 14, 31, 39, -8, 46),
    PrimeraNacionalFixedRow(13, "Quilmes", 36, 12, 9, 15, 33, 30, 3, 45),
    PrimeraNacionalFixedRow(14, "Chacarita Juniors", 36, 12, 6, 18, 29, 35, -6, 42),
    PrimeraNacionalFixedRow(15, "Almagro", 36, 11, 9, 16, 33, 44, -11, 42),
    PrimeraNacionalFixedRow(16, "Patronato", 36, 7, 17, 12, 29, 35, -6, 38),
    PrimeraNacionalFixedRow(17, "Nueva Chicago", 36, 9, 10, 17, 25, 36, -11, 37),
    PrimeraNacionalFixedRow(18, "Güemes", 36, 6, 9, 21, 28, 62, -34, 27)
)

val PN_ZONA_B_DATA = listOf(
    PrimeraNacionalFixedRow(1, "Godoy Cruz Antonio Tomba", 36, 19, 9, 8, 53, 33, 20, 66),
    PrimeraNacionalFixedRow(2, "Ferro Carril Oeste", 36, 19, 9, 8, 38, 31, 7, 66),
    PrimeraNacionalFixedRow(3, "Deportivo Morón", 36, 18, 7, 11, 53, 37, 16, 61),
    PrimeraNacionalFixedRow(4, "Deportivo Madryn", 36, 16, 12, 8, 52, 31, 21, 60),
    PrimeraNacionalFixedRow(5, "Colón (Santa Fe)", 36, 16, 12, 8, 45, 27, 18, 60),
    PrimeraNacionalFixedRow(6, "Almirante Brown", 36, 13, 12, 11, 30, 26, 4, 51),
    PrimeraNacionalFixedRow(7, "Ciudad de Bolívar", 36, 13, 12, 11, 30, 33, -3, 51),
    PrimeraNacionalFixedRow(8, "Estudiantes (Buenos Aires)", 36, 13, 10, 13, 35, 35, 0, 49),
    PrimeraNacionalFixedRow(9, "Chaco For Ever", 36, 12, 10, 14, 39, 37, 2, 46),
    PrimeraNacionalFixedRow(10, "Los Andes", 36, 9, 16, 11, 27, 26, 1, 43),
    PrimeraNacionalFixedRow(11, "All Boys", 36, 8, 17, 11, 22, 30, -8, 41),
    PrimeraNacionalFixedRow(12, "San Telmo", 36, 10, 11, 15, 30, 41, -11, 41),
    PrimeraNacionalFixedRow(13, "Mitre (Santiago del Estero)", 36, 8, 16, 12, 31, 42, -11, 40),
    PrimeraNacionalFixedRow(14, "Racing (Córdoba)", 36, 10, 10, 16, 32, 45, -13, 40),
    PrimeraNacionalFixedRow(15, "Defensores de Belgrano", 36, 8, 15, 13, 25, 34, -9, 39),
    PrimeraNacionalFixedRow(16, "Central Norte", 36, 7, 17, 12, 23, 32, -9, 38),
    PrimeraNacionalFixedRow(17, "Acassuso", 36, 8, 11, 17, 25, 35, -10, 35),
    PrimeraNacionalFixedRow(18, "San Miguel", 36, 6, 15, 15, 27, 42, -15, 33)
)

val TFA_CAMPEONATO_A_DATA = listOf(
    PrimeraNacionalFixedRow(1, "San Martín (Formosa)", 8, 5, 2, 1, 14, 5, 9, 17),
    PrimeraNacionalFixedRow(2, "Gimnasia y Esgrima (Chivilcoy)", 8, 4, 3, 1, 6, 2, 4, 15),
    PrimeraNacionalFixedRow(3, "Sol de América (Formosa)", 8, 4, 2, 2, 9, 7, 2, 14),
    PrimeraNacionalFixedRow(4, "Defensores de Belgrano (Villa Ramallo)", 8, 4, 1, 3, 6, 3, 3, 13),
    PrimeraNacionalFixedRow(5, "Douglas Haig", 8, 3, 3, 2, 12, 7, 5, 12),
    PrimeraNacionalFixedRow(6, "9 de Julio (Rafaela)", 8, 3, 3, 2, 9, 6, 3, 12),
    PrimeraNacionalFixedRow(7, "Bartolomé Mitre (Posadas)", 8, 1, 2, 5, 3, 10, -7, 5),
    PrimeraNacionalFixedRow(8, "Sarmiento (La Banda)", 8, 1, 2, 5, 6, 14, -8, 5),
    PrimeraNacionalFixedRow(9, "Sportivo Belgrano", 8, 1, 2, 5, 3, 14, -11, 5)
)

val TFA_CAMPEONATO_B_DATA = listOf(
    PrimeraNacionalFixedRow(1, "Alvarado", 8, 4, 3, 1, 10, 5, 5, 15),
    PrimeraNacionalFixedRow(2, "Cipolletti", 8, 4, 3, 1, 10, 7, 3, 15),
    PrimeraNacionalFixedRow(3, "Olimpo", 8, 3, 4, 1, 7, 4, 3, 13),
    PrimeraNacionalFixedRow(4, "Atenas (Río Cuarto)", 8, 4, 1, 3, 12, 10, 2, 13),
    PrimeraNacionalFixedRow(5, "Kimberley (Mar del Plata)", 8, 3, 2, 3, 8, 6, 2, 11),
    PrimeraNacionalFixedRow(6, "Argentino (Monte Maíz)", 8, 3, 2, 3, 7, 7, 0, 11),
    PrimeraNacionalFixedRow(7, "Villa Mitre", 8, 2, 4, 2, 5, 4, 1, 10),
    PrimeraNacionalFixedRow(8, "Huracán Las Heras", 8, 2, 1, 5, 3, 8, -5, 7),
    PrimeraNacionalFixedRow(9, "Juventud Antoniana", 8, 0, 2, 6, 1, 12, -11, 2)
)

val TFA_REVALIDA_A_DATA = listOf(
    PrimeraNacionalFixedRow(1, "Boca Unidos", 8, 4, 3, 1, 14, 7, 7, 15),
    PrimeraNacionalFixedRow(2, "Gimnasia y Esgrima (Concepción del Uruguay)", 8, 4, 2, 2, 9, 2, 7, 14),
    PrimeraNacionalFixedRow(3, "El Linqueño", 8, 3, 4, 1, 8, 4, 4, 13),
    PrimeraNacionalFixedRow(4, "Sportivo Las Parejas", 8, 3, 3, 2, 8, 3, 5, 12),
    PrimeraNacionalFixedRow(5, "Defensores de Vilelas", 8, 3, 3, 2, 14, 11, 3, 12),
    PrimeraNacionalFixedRow(6, "Independiente (Chivilcoy)", 8, 3, 3, 2, 8, 5, 3, 12),
    PrimeraNacionalFixedRow(7, "Atlético Escobar", 8, 3, 2, 3, 7, 12, -5, 11),
    PrimeraNacionalFixedRow(8, "Sarmiento (Resistencia)", 8, 2, 0, 6, 5, 16, -11, 6),
    PrimeraNacionalFixedRow(9, "Tucumán Central", 8, 0, 2, 6, 8, 21, -13, 2)
)

val TFA_REVALIDA_B_DATA = listOf(
    PrimeraNacionalFixedRow(1, "Costa Brava (General Pico)", 9, 4, 4, 1, 11, 7, 4, 16),
    PrimeraNacionalFixedRow(2, "San Martín (Mendoza)", 9, 4, 4, 1, 9, 6, 3, 16),
    PrimeraNacionalFixedRow(3, "Deportivo Rincón", 9, 4, 3, 2, 11, 5, 6, 15),
    PrimeraNacionalFixedRow(4, "Fundación Amigos por el Deporte", 9, 4, 3, 2, 7, 4, 3, 15),
    PrimeraNacionalFixedRow(5, "Juventud Unida Universitario", 9, 4, 2, 3, 7, 6, 1, 14),
    PrimeraNacionalFixedRow(6, "Germinal (Rawson)", 9, 3, 4, 2, 10, 7, 3, 13),
    PrimeraNacionalFixedRow(7, "Guillermo Brown (Puerto Madryn)", 9, 3, 2, 4, 6, 7, -1, 11),
    PrimeraNacionalFixedRow(8, "Círculo Deportivo", 9, 3, 2, 4, 6, 7, -1, 11),
    PrimeraNacionalFixedRow(9, "Sol de Mayo (Viedma)", 9, 2, 0, 7, 6, 14, -8, 6),
    PrimeraNacionalFixedRow(10, "Ramón Santamarina", 9, 2, 0, 7, 6, 16, -10, 6)
)

val PB_METRO_DATA = listOf(
    PrimeraNacionalFixedRow(1, "Excursionistas", 42, 24, 9, 9, 69, 33, 36, 81),
    PrimeraNacionalFixedRow(2, "Arsenal de Sarandí", 42, 21, 14, 7, 56, 28, 28, 77),
    PrimeraNacionalFixedRow(3, "Sportivo Italiano", 42, 20, 12, 10, 48, 33, 15, 72),
    PrimeraNacionalFixedRow(4, "Talleres de Remedios de Escalada", 42, 20, 11, 11, 46, 27, 19, 71),
    PrimeraNacionalFixedRow(5, "Deportivo Camioneros", 42, 19, 13, 10, 50, 35, 15, 70),
    PrimeraNacionalFixedRow(6, "Villa Dálmine", 42, 18, 14, 10, 40, 28, 12, 68),
    PrimeraNacionalFixedRow(7, "Real Pilar", 42, 18, 12, 12, 45, 41, 4, 66),
    PrimeraNacionalFixedRow(8, "Deportivo Armenio", 42, 17, 12, 13, 43, 40, 3, 63),
    PrimeraNacionalFixedRow(9, "Comunicaciones", 42, 15, 15, 12, 40, 35, 5, 60),
    PrimeraNacionalFixedRow(10, "Deportivo Laferrere", 42, 15, 14, 13, 51, 53, -2, 59),
    PrimeraNacionalFixedRow(11, "Villa San Carlos", 42, 12, 15, 15, 41, 46, -5, 51),
    PrimeraNacionalFixedRow(12, "San Martín de Burzaco", 42, 12, 15, 15, 43, 49, -6, 51),
    PrimeraNacionalFixedRow(13, "Argentino de Merlo", 42, 13, 11, 18, 39, 45, -6, 50),
    PrimeraNacionalFixedRow(14, "Flandria", 42, 13, 10, 19, 40, 50, -10, 49),
    PrimeraNacionalFixedRow(15, "Deportivo Merlo", 42, 11, 16, 15, 40, 55, -15, 49),
    PrimeraNacionalFixedRow(16, "Liniers", 42, 11, 15, 16, 36, 43, -7, 48),
    PrimeraNacionalFixedRow(17, "Argentino de Quilmes", 42, 10, 17, 15, 33, 41, -8, 47),
    PrimeraNacionalFixedRow(18, "Dock Sud", 42, 11, 14, 17, 42, 51, -9, 47),
    PrimeraNacionalFixedRow(19, "Defensores Unidos", 42, 10, 16, 16, 35, 41, -6, 46),
    PrimeraNacionalFixedRow(20, "Brown de Adrogué", 42, 10, 16, 16, 26, 38, -12, 46),
    PrimeraNacionalFixedRow(21, "UAI Urquiza", 42, 8, 21, 13, 28, 38, -10, 45),
    PrimeraNacionalFixedRow(22, "Ituzaingó", 42, 1, 14, 27, 28, 69, -41, 17)
)

val LIBERTADORES_GROUPS_DATA = mapOf(
    "Grupo A" to listOf(
        PrimeraNacionalFixedRow(1, "Flamengo", 6, 5, 1, 0, 14, 2, 12, 16),
        PrimeraNacionalFixedRow(2, "Estudiantes de La Plata", 6, 2, 3, 1, 6, 5, 1, 9),
        PrimeraNacionalFixedRow(3, "Independiente Medellín", 6, 2, 1, 3, 6, 11, -5, 7),
        PrimeraNacionalFixedRow(4, "Cusco FC", 6, 0, 1, 5, 4, 12, -8, 1)
    ),
    "Grupo B" to listOf(
        PrimeraNacionalFixedRow(1, "Coquimbo Unido", 6, 3, 1, 2, 8, 6, 2, 10),
        PrimeraNacionalFixedRow(2, "Deportes Tolima", 6, 2, 2, 2, 7, 6, 1, 8),
        PrimeraNacionalFixedRow(3, "Nacional (Uruguay)", 6, 2, 2, 2, 7, 9, -2, 8),
        PrimeraNacionalFixedRow(4, "Universitario", 6, 1, 3, 2, 5, 6, -1, 6)
    ),
    "Grupo C" to listOf(
        PrimeraNacionalFixedRow(1, "Independiente Rivadavia", 6, 5, 1, 0, 15, 6, 9, 16),
        PrimeraNacionalFixedRow(2, "Fluminense", 6, 2, 2, 2, 7, 7, 0, 8),
        PrimeraNacionalFixedRow(3, "Bolívar", 6, 1, 2, 3, 6, 8, -2, 5),
        PrimeraNacionalFixedRow(4, "Deportivo La Guaira", 6, 0, 3, 3, 6, 13, -7, 3)
    ),
    "Grupo D" to listOf(
        PrimeraNacionalFixedRow(1, "Universidad Católica", 6, 4, 1, 1, 8, 4, 4, 13),
        PrimeraNacionalFixedRow(2, "Cruzeiro", 6, 3, 2, 1, 8, 3, 5, 11),
        PrimeraNacionalFixedRow(3, "Boca Juniors", 6, 2, 1, 3, 6, 5, 1, 7),
        PrimeraNacionalFixedRow(4, "Barcelona SC", 6, 1, 0, 5, 2, 12, -10, 3)
    ),
    "Grupo E" to listOf(
        PrimeraNacionalFixedRow(1, "Corinthians", 6, 3, 2, 1, 8, 4, 4, 11),
        PrimeraNacionalFixedRow(2, "Platense", 6, 3, 1, 2, 8, 7, 1, 10),
        PrimeraNacionalFixedRow(3, "Independiente Santa Fe", 6, 2, 2, 2, 6, 7, -1, 8),
        PrimeraNacionalFixedRow(4, "Peñarol", 6, 0, 3, 3, 4, 8, -4, 3)
    ),
    "Grupo F" to listOf(
        PrimeraNacionalFixedRow(1, "Cerro Porteño", 6, 4, 1, 1, 6, 2, 4, 13),
        PrimeraNacionalFixedRow(2, "Palmeiras", 6, 3, 2, 1, 10, 5, 5, 11),
        PrimeraNacionalFixedRow(3, "Sporting Cristal", 6, 2, 0, 4, 6, 9, -3, 6),
        PrimeraNacionalFixedRow(4, "Junior", 6, 1, 1, 4, 5, 11, -6, 4)
    ),
    "Grupo G" to listOf(
        PrimeraNacionalFixedRow(1, "Liga de Quito", 6, 4, 0, 2, 8, 5, 3, 12),
        PrimeraNacionalFixedRow(2, "Mirassol", 6, 4, 0, 2, 7, 4, 3, 12),
        PrimeraNacionalFixedRow(3, "Lanús", 6, 3, 0, 3, 3, 7, -4, 9),
        PrimeraNacionalFixedRow(4, "Always Ready", 6, 1, 0, 5, 7, 9, -2, 3)
    ),
    "Grupo H" to listOf(
        PrimeraNacionalFixedRow(1, "Independiente del Valle", 6, 4, 1, 1, 11, 6, 5, 13),
        PrimeraNacionalFixedRow(2, "Rosario Central", 6, 4, 1, 1, 9, 1, 8, 13),
        PrimeraNacionalFixedRow(3, "Universidad Central de Venezuela (UCV)", 6, 3, 0, 3, 7, 11, -4, 9),
        PrimeraNacionalFixedRow(4, "Libertad", 6, 0, 0, 6, 4, 13, -9, 0)
    )
)

val SUDAMERICANA_GROUPS_DATA = mapOf(
    "Grupo A" to listOf(
        PrimeraNacionalFixedRow(1, "Macará", 6, 2, 4, 0, 6, 3, 3, 10),
        PrimeraNacionalFixedRow(2, "Tigre", 6, 2, 3, 1, 8, 5, 3, 9),
        PrimeraNacionalFixedRow(3, "América de Cali", 6, 2, 3, 1, 6, 5, 1, 9),
        PrimeraNacionalFixedRow(4, "Alianza Atlético", 6, 0, 2, 4, 2, 9, -7, 2)
    ),
    "Grupo B" to listOf(
        PrimeraNacionalFixedRow(1, "Atlético Mineiro", 6, 3, 1, 2, 8, 6, 2, 10),
        PrimeraNacionalFixedRow(2, "Cienciano", 6, 2, 2, 2, 5, 7, -2, 8),
        PrimeraNacionalFixedRow(3, "Juventud de Las Piedras", 6, 1, 4, 1, 10, 7, 3, 7),
        PrimeraNacionalFixedRow(4, "Academia Puerto Cabello", 6, 2, 1, 3, 6, 9, -3, 7)
    ),
    "Grupo C" to listOf(
        PrimeraNacionalFixedRow(1, "São Paulo", 6, 3, 3, 0, 6, 1, 5, 12),
        PrimeraNacionalFixedRow(2, "O'Higgins", 6, 3, 1, 2, 8, 6, 2, 10),
        PrimeraNacionalFixedRow(3, "Millonarios", 6, 2, 2, 2, 7, 7, 0, 8),
        PrimeraNacionalFixedRow(4, "Boston River", 6, 1, 0, 5, 5, 12, -7, 3)
    ),
    "Grupo D" to listOf(
        PrimeraNacionalFixedRow(1, "Deportivo Recoleta", 6, 1, 5, 0, 6, 5, 1, 8),
        PrimeraNacionalFixedRow(2, "Santos", 6, 1, 4, 1, 8, 6, 2, 7),
        PrimeraNacionalFixedRow(3, "San Lorenzo", 6, 1, 4, 1, 6, 5, 1, 7),
        PrimeraNacionalFixedRow(4, "Deportivo Cuenca", 6, 1, 3, 2, 3, 7, -4, 6)
    ),
    "Grupo E" to listOf(
        PrimeraNacionalFixedRow(1, "Botafogo", 6, 5, 1, 0, 15, 5, 10, 16),
        PrimeraNacionalFixedRow(2, "Caracas FC", 6, 2, 3, 1, 9, 9, 0, 9),
        PrimeraNacionalFixedRow(3, "Racing Club", 6, 2, 2, 2, 11, 9, 2, 8),
        PrimeraNacionalFixedRow(4, "Independiente Petrolero", 6, 0, 0, 6, 3, 15, -12, 0)
    ),
    "Grupo F" to listOf(
        PrimeraNacionalFixedRow(1, "Montevideo City Torque", 6, 4, 1, 1, 11, 5, 6, 13),
        PrimeraNacionalFixedRow(2, "Grêmio", 6, 3, 2, 1, 8, 3, 5, 11),
        PrimeraNacionalFixedRow(3, "Deportivo Riestra", 6, 1, 2, 3, 4, 10, -6, 5),
        PrimeraNacionalFixedRow(4, "Palestino", 6, 0, 3, 3, 1, 6, -5, 3)
    ),
    "Grupo G" to listOf(
        PrimeraNacionalFixedRow(1, "Olimpia", 6, 4, 1, 1, 10, 6, 4, 13),
        PrimeraNacionalFixedRow(2, "Vasco da Gama", 6, 3, 1, 2, 10, 6, 4, 10),
        PrimeraNacionalFixedRow(3, "Audax Italiano", 6, 2, 1, 3, 7, 9, -2, 7),
        PrimeraNacionalFixedRow(4, "Barracas Central", 6, 0, 3, 3, 2, 8, -6, 3)
    ),
    "Grupo H" to listOf(
        PrimeraNacionalFixedRow(1, "River Plate", 6, 4, 2, 0, 9, 3, 6, 14),
        PrimeraNacionalFixedRow(2, "Red Bull Bragantino", 6, 3, 1, 2, 12, 5, 7, 10),
        PrimeraNacionalFixedRow(3, "Carabobo", 6, 3, 0, 3, 6, 5, 1, 9),
        PrimeraNacionalFixedRow(4, "Blooming", 6, 0, 1, 5, 3, 17, -14, 1)
    )
)

@Composable
fun GroupStandingsTable(
    groupName: String, 
    teams: List<Team>, 
    matches: List<Match>, 
    tournamentFormat: TournamentFormat = TournamentFormat.WORLD_CUP
) {
    val isWorldCup = tournamentFormat == TournamentFormat.WORLD_CUP
    val standings = remember(groupName, teams, matches, tournamentFormat) {
        if (tournamentFormat == TournamentFormat.PRIMERA_NACIONAL) {
            val fixedList = when {
                groupName.equals("Zona A", ignoreCase = true) -> PN_ZONA_A_DATA
                groupName.equals("Zona B", ignoreCase = true) -> PN_ZONA_B_DATA
                groupName.equals("Tabla General", ignoreCase = true) -> (PN_ZONA_A_DATA + PN_ZONA_B_DATA).sortedWith(
                    compareByDescending<PrimeraNacionalFixedRow> { it.pts }
                        .thenByDescending { it.gd }
                        .thenByDescending { it.gf }
                )
                else -> null
            }
            if (fixedList != null) {
                val catalogTeams = com.example.worldcup2026.data.model.MasterTeamCatalog.PRIMERA_NACIONAL
                fixedList.map { row ->
                    val matchedTeam = teams.find { it.name.trim().equals(row.name.trim(), ignoreCase = true) || it.name.contains(row.name, ignoreCase = true) || row.name.contains(it.name, ignoreCase = true) }
                        ?: catalogTeams.find { it.name.trim().equals(row.name.trim(), ignoreCase = true) || it.name.contains(row.name, ignoreCase = true) || row.name.contains(it.name, ignoreCase = true) }?.let {
                            Team(id = 8500 + Math.abs(it.name.hashCode() % 1000), name = it.name, flagUrl = it.flagUrl, group = groupName, players = emptyList())
                        }
                        ?: Team(id = 8500 + Math.abs(row.name.hashCode() % 1000), name = row.name, flagUrl = "", group = groupName, players = emptyList())
                    TeamStats(
                        team = matchedTeam,
                        pj = row.pj,
                        g = row.g,
                        e = row.e,
                        p = row.p,
                        gf = row.gf,
                        ga = row.ga,
                        gd = row.gd,
                        pts = row.pts
                    )
                }
            } else {
                StandingsCalculator.calculateStandings(teams, matches, isWorldCup)
            }
        } else if (tournamentFormat == TournamentFormat.TORNEO_FEDERAL_A) {
            val fixedList = when {
                groupName.contains("Campeonato A", ignoreCase = true) -> TFA_CAMPEONATO_A_DATA
                groupName.contains("Campeonato B", ignoreCase = true) -> TFA_CAMPEONATO_B_DATA
                groupName.contains("Reválida A", ignoreCase = true) || groupName.contains("Revalida A", ignoreCase = true) -> TFA_REVALIDA_A_DATA
                groupName.contains("Reválida B", ignoreCase = true) || groupName.contains("Revalida B", ignoreCase = true) -> TFA_REVALIDA_B_DATA
                else -> null
            }
            if (fixedList != null) {
                fixedList.map { row ->
                    val matchedTeam = teams.find { it.name.trim().equals(row.name.trim(), ignoreCase = true) || it.name.contains(row.name, ignoreCase = true) || row.name.contains(it.name, ignoreCase = true) }
                        ?: Team(
                            id = 8600 + Math.abs(row.name.hashCode() % 1000),
                            name = row.name,
                            flagUrl = com.example.worldcup2026.data.model.MasterTeamCatalog.findTeamLogo(row.name) ?: "",
                            group = groupName,
                            players = emptyList()
                        )
                    TeamStats(
                        team = matchedTeam,
                        pj = row.pj,
                        g = row.g,
                        e = row.e,
                        p = row.p,
                        gf = row.gf,
                        ga = row.ga,
                        gd = row.gd,
                        pts = row.pts
                    )
                }
            } else {
                StandingsCalculator.calculateStandings(teams, matches, isWorldCup)
            }
        } else if (tournamentFormat == TournamentFormat.PRIMERA_B) {
            PB_METRO_DATA.map { row ->
                val matchedTeam = teams.find { it.name.trim().equals(row.name.trim(), ignoreCase = true) || it.name.contains(row.name, ignoreCase = true) || row.name.contains(it.name, ignoreCase = true) }
                    ?: Team(
                        id = 8700 + Math.abs(row.name.hashCode() % 1000),
                        name = row.name,
                        flagUrl = com.example.worldcup2026.data.model.MasterTeamCatalog.findTeamLogo(row.name) ?: "",
                        group = groupName,
                        players = emptyList()
                    )
                TeamStats(
                    team = matchedTeam,
                    pj = row.pj,
                    g = row.g,
                    e = row.e,
                    p = row.p,
                    gf = row.gf,
                    ga = row.ga,
                    gd = row.gd,
                    pts = row.pts
                )
            }
        } else if (tournamentFormat == TournamentFormat.LIBERTADORES) {
            val grpKey = if (groupName.startsWith("Grupo")) groupName else "Grupo $groupName"
            val fixedList = LIBERTADORES_GROUPS_DATA[grpKey]
            if (fixedList != null) {
                fixedList.map { row ->
                    val matchedTeam = teams.find { it.name.trim().equals(row.name.trim(), ignoreCase = true) || it.name.contains(row.name, ignoreCase = true) || row.name.contains(it.name, ignoreCase = true) }
                        ?: Team(
                            id = 8800 + Math.abs(row.name.hashCode() % 1000),
                            name = row.name,
                            flagUrl = com.example.worldcup2026.data.model.MasterTeamCatalog.findTeamLogo(row.name) ?: "",
                            group = grpKey,
                            players = emptyList()
                        )
                    TeamStats(
                        team = matchedTeam,
                        pj = row.pj,
                        g = row.g,
                        e = row.e,
                        p = row.p,
                        gf = row.gf,
                        ga = row.ga,
                        gd = row.gd,
                        pts = row.pts
                    )
                }
            } else {
                StandingsCalculator.calculateStandings(teams, matches, isWorldCup)
            }
        } else if (tournamentFormat == TournamentFormat.SUDAMERICANA) {
            val grpKey = if (groupName.startsWith("Grupo")) groupName else "Grupo $groupName"
            val fixedList = SUDAMERICANA_GROUPS_DATA[grpKey]
            if (fixedList != null) {
                fixedList.map { row ->
                    val matchedTeam = teams.find { it.name.trim().equals(row.name.trim(), ignoreCase = true) || it.name.contains(row.name, ignoreCase = true) || row.name.contains(it.name, ignoreCase = true) }
                        ?: Team(
                            id = 8900 + Math.abs(row.name.hashCode() % 1000),
                            name = row.name,
                            flagUrl = com.example.worldcup2026.data.model.MasterTeamCatalog.findTeamLogo(row.name) ?: "",
                            group = grpKey,
                            players = emptyList()
                        )
                    TeamStats(
                        team = matchedTeam,
                        pj = row.pj,
                        g = row.g,
                        e = row.e,
                        p = row.p,
                        gf = row.gf,
                        ga = row.ga,
                        gd = row.gd,
                        pts = row.pts
                    )
                }
            } else {
                StandingsCalculator.calculateStandings(teams, matches, isWorldCup)
            }
        } else {
            StandingsCalculator.calculateStandings(teams, matches, isWorldCup)
        }
    }
    val title = if (groupName.startsWith("Grupo") || groupName.startsWith("Zona") || groupName.startsWith("Tabla") || groupName.startsWith("Campeonato") || groupName.startsWith("Reválida")) groupName else "Grupo $groupName"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
            .padding(8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 8.dp, bottom = 8.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Pos", modifier = Modifier.width(30.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
            Text("Equipo", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
            Text("PJ", modifier = Modifier.width(24.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall)
            Text("G", modifier = Modifier.width(22.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall)
            Text("E", modifier = Modifier.width(22.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall)
            Text("P", modifier = Modifier.width(22.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall)
            Text("GF", modifier = Modifier.width(24.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall)
            Text("GC", modifier = Modifier.width(24.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall)
            Text("DG", modifier = Modifier.width(24.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall)
            Text("Pts", modifier = Modifier.width(30.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        }

        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

        standings.forEachIndexed { index, stats ->
            val pos = index + 1
            val totalTeams = standings.size
            val rowBgColor = getQualificationColor(tournamentFormat, pos, totalTeams, groupName)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (rowBgColor != Color.Transparent) rowBgColor.copy(alpha = 0.08f) else Color.Transparent, RoundedCornerShape(4.dp))
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$pos", 
                    modifier = Modifier.width(30.dp), 
                    textAlign = TextAlign.Center, 
                    style = MaterialTheme.typography.bodySmall, 
                    fontWeight = FontWeight.Bold,
                    color = if (rowBgColor != Color.Transparent) rowBgColor else Color.White
                )
                
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(stats.team.flagUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp).clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
                
                Text(
                    text = stats.team.name,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 8.dp),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (rowBgColor != Color.Transparent) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                
                Text("${stats.pj}", modifier = Modifier.width(24.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall)
                Text("${stats.g}", modifier = Modifier.width(22.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall)
                Text("${stats.e}", modifier = Modifier.width(22.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall)
                Text("${stats.p}", modifier = Modifier.width(22.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall)
                Text("${stats.gf}", modifier = Modifier.width(24.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall)
                Text("${stats.ga}", modifier = Modifier.width(24.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall)
                Text("${stats.gd}", modifier = Modifier.width(24.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall, color = if (stats.gd > 0) Color(0xFF81C784) else if (stats.gd < 0) Color(0xFFE57373) else Color.White)
                Text("${stats.pts}", modifier = Modifier.width(30.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Black)
            }
            if (index < standings.size - 1) {
                HorizontalDivider(thickness = 0.2.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            }
        }

        if (tournamentFormat == TournamentFormat.PRIMERA_NACIONAL) {
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(8.dp))
            if (groupName.equals("Tabla General", ignoreCase = true)) {
                Text(
                    text = "Tabla acumulada de ambas zonas (36 fechas). Los ascensos y descensos se definen por las posiciones en cada zona.",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 11.sp,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(9.dp).background(Color(0xFF4CAF50), CircleShape))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "1.°: Final por el 1.º Ascenso (Campeón)",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 11.sp
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(9.dp).background(Color(0xFF2196F3), CircleShape))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "2.°-8.°: Clasifica al Reducido (2.º Ascenso)",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 11.sp
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(9.dp).background(Color(0xFFF44336), CircleShape))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "18.°: Descenso de categoría",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        if (tournamentFormat == TournamentFormat.TORNEO_FEDERAL_A) {
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(8.dp))
            if (groupName.contains("Campeonato", ignoreCase = true)) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(9.dp).background(Color(0xFF4CAF50), CircleShape))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "1.°-4.°: Clasifica a Cuartos de Final por el 1.º Ascenso",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 11.sp
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(9.dp).background(Color(0xFF2196F3), CircleShape))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "5.°-9.°: Pasan a disputar la Fase Reválida",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 11.sp
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(9.dp).background(Color(0xFF2196F3), CircleShape))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "1.°-6.°: Clasifica a Playoffs (2.º Ascenso)",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 11.sp
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(9.dp).background(Color(0xFFF44336), CircleShape))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Zona de Descenso al Torneo Regional Amateur",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        if (tournamentFormat == TournamentFormat.PRIMERA_B) {
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(8.dp))
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(9.dp).background(Color(0xFF4CAF50), CircleShape))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "1.°: Campeón (Ascenso Directo a Primera Nacional)",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 11.sp
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(9.dp).background(Color(0xFF2196F3), CircleShape))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "2.°-9.°: Clasifica al Torneo Reducido (2.º Ascenso)",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 11.sp
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(9.dp).background(Color(0xFFF44336), CircleShape))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "21.°-22.°: Descenso a Primera C Metropolitana",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 11.sp
                    )
                }
            }
        }

        if (tournamentFormat == TournamentFormat.BRASILEIRAO) {
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(8.dp))
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(9.dp).background(Color(0xFF4CAF50), CircleShape))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "1.°-4.°: Copa Libertadores (Fase de Grupos)",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 11.sp
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(9.dp).background(Color(0xFF2196F3), CircleShape))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "5.°-6.°: Pre-Libertadores",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 11.sp
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(9.dp).background(Color(0xFFFFB300), CircleShape))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "7.°-12.°: Copa Sudamericana",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 11.sp
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(9.dp).background(Color(0xFFF44336), CircleShape))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "17.°-20.°: Descenso a Serie B",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 11.sp
                    )
                }
            }
        }

        if (tournamentFormat == TournamentFormat.LIBERTADORES) {
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(8.dp))
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(9.dp).background(Color(0xFF4CAF50), CircleShape))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "1.°-2.°: Clasifica a Octavos de Final (Copa Libertadores)",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 11.sp
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(9.dp).background(Color(0xFFFFB300), CircleShape))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "3.°: Clasifica al Play-off de Octavos (Copa Sudamericana)",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 11.sp
                    )
                }
            }
        }

        if (tournamentFormat == TournamentFormat.SUDAMERICANA) {
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(8.dp))
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(9.dp).background(Color(0xFF4CAF50), CircleShape))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "1.°: Clasifica a Octavos de Final (Copa Sudamericana)",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 11.sp
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(9.dp).background(Color(0xFFFFB300), CircleShape))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "2.°: Clasifica al Play-off de Octavos (vs 3.° de Copa Libertadores)",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

fun getTeamRecentForm(teamName: String, matches: List<Match>): List<Char> {
    val norm = normalizeTeamName(teamName).lowercase().trim()
    val finished = matches.filter { m ->
        (m.status.equals("Finished", ignoreCase = true) || m.status.contains("Termin", ignoreCase = true)) &&
        m.homeScore != null && m.awayScore != null &&
        (normalizeTeamName(m.homeTeam?.name ?: "").lowercase().contains(norm) ||
         normalizeTeamName(m.awayTeam?.name ?: "").lowercase().contains(norm))
    }.sortedByDescending { it.date ?: "" }.take(5).reversed()

    return finished.map { m ->
        val isHome = normalizeTeamName(m.homeTeam?.name ?: "").lowercase().contains(norm)
        val teamGoals = if (isHome) m.homeScore!! else m.awayScore!!
        val oppGoals = if (isHome) m.awayScore!! else m.homeScore!!
        when {
            teamGoals > oppGoals -> 'V'
            teamGoals < oppGoals -> 'D'
            else -> 'E'
        }
    }
}


@Composable
fun AnnualStandingsTable(
    standings: List<AnnualStandingDto>, 
    descensoStandings: List<DescensoStandingDto> = emptyList(),
    allMatches: List<Match> = emptyList(),
    qualificationSummary: QualificationSummaryDto? = null
) {
    if (standings.isEmpty()) {
        Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
            Text("No hay datos de la Tabla Anual disponibles aún.", color = Color.Gray, fontSize = 13.sp)
        }
        return
    }

    val adjustedStandings = standings

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
            .padding(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Tabla Anual 2027",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = "Apertura + Clausura (30 fechas)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline
            )
        }

        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

        val leader = adjustedStandings.firstOrNull()
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFD700).copy(alpha = 0.12f)),
            border = androidx.compose.foundation.BorderStroke(0.5.dp, Color(0xFFFFD700).copy(alpha = 0.5f)),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                if (leader != null && leader.pts > 0) {
                    Text(
                        text = "🏆 CAMPEONATO DE LIGA (TABLA ANUAL): ${leader.team_name}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFFD700)
                    )
                    Text(
                        text = "Sin final · Lo gana el 1.° de Apertura + Clausura (${leader.pts} pts) · Clasifica a Supercopa Internacional",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                } else {
                    Text(
                        text = "🏆 CAMPEONATO DE LIGA 2027 (TABLA ANUAL)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFFD700)
                    )
                    Text(
                        text = "Temporada 2027 · El 1.° tras las 30 fechas se consagra Campeón de Liga y clasifica a Supercopa Internacional.",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
        }

        val badgesByName = remember(qualificationSummary) {
            qualificationSummary?.annual_badges?.associateBy {
                normalizeTeamName(it.team_name).lowercase().trim()
            } ?: emptyMap()
        }

        // Contenedor con scroll horizontal para mantener la alineación exacta sin comprimir
        Box(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
            Column(modifier = Modifier.width(675.dp)) {
                // Header de columnas
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("#", modifier = Modifier.width(32.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                    Text("EQUIPO", modifier = Modifier.width(205.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                    Text("PTS", modifier = Modifier.width(38.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline, fontWeight = FontWeight.Bold)
                    Text("PJ", modifier = Modifier.width(32.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                    Text("GOLES", modifier = Modifier.width(52.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                    Text("DIF", modifier = Modifier.width(34.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                    Text("G", modifier = Modifier.width(28.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                    Text("E", modifier = Modifier.width(28.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                    Text("P", modifier = Modifier.width(28.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                    Text("ÚLTIMOS 5", modifier = Modifier.width(140.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                }

                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

                adjustedStandings.forEachIndexed { index, dto ->
                    val pos = index + 1
                    val teamBadge = badgesByName[normalizeTeamName(dto.team_name).lowercase().trim()]
                        ?: qualificationSummary?.annual_badges?.firstOrNull {
                            it.team_name.equals(dto.team_name, ignoreCase = true)
                        }
                    
                    // Franjas de clasificación reglamentarias oficiales (borde izquierdo)
                    val classificationColor = if (teamBadge != null) {
                        try {
                            Color(android.graphics.Color.parseColor(teamBadge.color_hex))
                        } catch (_: Exception) {
                            Color.Transparent
                        }
                    } else {
                        when (pos) {
                            1 -> Color(0xFF00E676) // Verde fluo: Campeón / Libertadores 2027
                            2, 3 -> Color(0xFFFFD600) // Amarillo: Libertadores
                            in 4..9 -> Color(0xFF00B0FF) // Celeste: Sudamericana
                            29, 30 -> Color(0xFFFF1744) // Rojo: Descenso
                            else -> Color.Transparent
                        }
                    }

                    val formList = remember(dto.team_name, allMatches) {
                        val recent = getTeamRecentForm(dto.team_name, allMatches)
                        if (recent.isNotEmpty()) recent else listOf('V', 'E', 'V', 'V', 'E') // Fallback visual
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Indicador de franja lateral
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(22.dp)
                                .background(classificationColor, RoundedCornerShape(1.5.dp))
                        )

                        Text(
                            text = "$pos",
                            modifier = Modifier.width(29.dp),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )

                        // Escudo + Nombre + Badge
                        Row(
                            modifier = Modifier.width(205.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!dto.logo_url.isNullOrBlank()) {
                                AsyncImage(
                                    model = ImageRequest.Builder(LocalContext.current)
                                        .data(dto.logo_url)
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp).clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text(
                                text = dto.team_name,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            if (teamBadge != null && teamBadge.short_label.isNotBlank()) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Box(
                                    modifier = Modifier
                                        .background(classificationColor.copy(alpha = 0.18f), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = teamBadge.short_label,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Black,
                                        color = classificationColor,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        // PTS
                        Text(
                            text = "${dto.pts}",
                            modifier = Modifier.width(38.dp),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Black,
                            color = Color.White
                        )

                        // PJ
                        Text(
                            text = "${dto.pj}",
                            modifier = Modifier.width(32.dp),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )

                        // GOLES (GF:GC)
                        Text(
                            text = "${dto.gf}:${dto.gc}",
                            modifier = Modifier.width(52.dp),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )

                        // DIF
                        val difText = if (dto.dg > 0) "${dto.dg}" else "${dto.dg}"
                        Text(
                            text = difText,
                            modifier = Modifier.width(34.dp),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (dto.dg > 0) Color(0xFF81C784) else if (dto.dg < 0) Color(0xFFE57373) else Color.White
                        )

                        // G
                        Text(
                            text = "${dto.g}",
                            modifier = Modifier.width(28.dp),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )

                        // E
                        Text(
                            text = "${dto.e}",
                            modifier = Modifier.width(28.dp),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )

                        // P
                        Text(
                            text = "${dto.p}",
                            modifier = Modifier.width(28.dp),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )

                        // ÚLTIMOS 5 (badges V/E/D)
                        Row(
                            modifier = Modifier.width(140.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            formList.takeLast(5).forEach { result ->
                                val (badgeBg, badgeText) = when (result) {
                                    'V' -> Color(0xFF2E7D32) to "V"
                                    'D' -> Color(0xFFC62828) to "D"
                                    else -> Color(0xFFF9A825) to "E"
                                }
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 2.dp)
                                        .size(18.dp)
                                        .background(badgeBg, RoundedCornerShape(3.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = badgeText,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }

                    if (index < standings.size - 1) {
                        HorizontalDivider(thickness = 0.2.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Leyenda al pie exacta al diseño de Anulo Mufo
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(9.dp).background(Color(0xFF00E676), CircleShape))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Libertadores 2027 (Campeón / Cupo Extra CONMEBOL)",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 11.sp
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(9.dp).background(Color(0xFFFFD600), CircleShape))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "CONMEBOL Libertadores (Tabla Anual · Grupos y Fase Previa 2)",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 11.sp
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(9.dp).background(Color(0xFF00B0FF), CircleShape))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "CONMEBOL Sudamericana (6 plazas Tabla Anual con corrimiento)",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 11.sp
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(9.dp).background(Color(0xFFFF1744), CircleShape))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Descenso (Promedios 30.° + Último Tabla Anual no repetido)",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 11.sp
                )
            }
            qualificationSummary?.liberated_spots?.forEach { spot ->
                Text(
                    text = "↻ $spot",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFFFD54F),
                    fontSize = 10.sp
                )
            }
        }
    }
}

@Composable
fun DescensoStandingsTable(standings: List<DescensoStandingDto>) {
    if (standings.isEmpty()) {
        Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
            Text("No hay datos de Promedios disponibles aún.", color = Color.Gray, fontSize = 13.sp)
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
            .padding(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("#", modifier = Modifier.width(32.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
            Text("Equipo", modifier = Modifier.weight(1f).padding(start = 4.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
            Text("Pts", modifier = Modifier.width(44.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
            Text("PJ", modifier = Modifier.width(36.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
            Text("Prom.", modifier = Modifier.width(58.dp), textAlign = TextAlign.End, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline, fontWeight = FontWeight.Bold)
        }

        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

        standings.forEachIndexed { index, stats ->
            val pos = stats.pos
            val isDescenso = pos == 30 || index == standings.size - 1

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 7.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Barra roja lateral en el puesto 30
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(20.dp)
                        .background(if (isDescenso) Color(0xFFFF1744) else Color.Transparent, RoundedCornerShape(1.5.dp))
                )

                Text(
                    text = "$pos",
                    modifier = Modifier.width(29.dp),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Row(
                    modifier = Modifier.weight(1f).padding(start = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!stats.logo_url.isNullOrBlank()) {
                        AsyncImage(
                            model = ImageRequest.Builder(LocalContext.current)
                                .data(stats.logo_url)
                                .crossfade(true)
                                .build(),
                            contentDescription = null,
                            modifier = Modifier.size(20.dp).clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = stats.team_name,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = if (isDescenso) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = Color.White
                    )
                }

                Text(
                    text = "${stats.total_pts}",
                    modifier = Modifier.width(44.dp),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White
                )

                Text(
                    text = "${stats.total_pj}",
                    modifier = Modifier.width(36.dp),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f)
                )

                val formattedPromedio = String.format(java.util.Locale.US, "%.3f", stats.promedio)
                Text(
                    text = formattedPromedio,
                    modifier = Modifier.width(58.dp),
                    textAlign = TextAlign.End,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )
            }

            if (index < standings.size - 1) {
                HorizontalDivider(thickness = 0.2.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Pie de tabla con leyenda
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(9.dp).background(Color(0xFFFF1744), CircleShape))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "30.°: Descenso",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 11.sp
            )
        }
    }
}

@Composable
fun GoleadoresTable(goleadoresList: List<GoleadorDto>, title: String = "Goleadores Primera División") {
    if (goleadoresList.isEmpty()) {
        Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
            Text("No hay registros de goleadores aún.", color = Color.Gray, fontSize = 13.sp)
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
            .padding(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("#", modifier = Modifier.width(32.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
            Text("Jugador", modifier = Modifier.weight(1.1f), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
            Text("Equipo", modifier = Modifier.weight(1.1f), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
            Text("Goles", modifier = Modifier.width(48.dp), textAlign = TextAlign.End, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline, fontWeight = FontWeight.Bold)
        }

        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

        goleadoresList.forEachIndexed { index, goleador ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 7.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${goleador.pos}",
                    modifier = Modifier.width(32.dp),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Text(
                    text = goleador.player_name,
                    modifier = Modifier.weight(1.1f).padding(end = 4.dp),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = Color.White
                )

                Row(
                    modifier = Modifier.weight(1.1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!goleador.logo_url.isNullOrBlank()) {
                        AsyncImage(
                            model = ImageRequest.Builder(LocalContext.current)
                                .data(goleador.logo_url)
                                .crossfade(true)
                                .build(),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp).clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = goleador.team_name,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }

                Text(
                    text = "${goleador.goals}",
                    modifier = Modifier.width(48.dp),
                    textAlign = TextAlign.End,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )
            }

            if (index < goleadoresList.size - 1) {
                HorizontalDivider(thickness = 0.2.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            }
        }
    }
}

@Composable
fun BestThirdsTable(thirds: List<TeamStats>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
            .padding(8.dp)
    ) {
        Text(
            text = "Ranking de Mejores Terceros",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 8.dp, bottom = 4.dp)
        )
        Text(
            text = "Clasifican a 16avos los 8 mejores de los 12 grupos",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.outline,
            modifier = Modifier.padding(start = 8.dp, bottom = 12.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Pos", modifier = Modifier.width(30.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
            Text("Equipo", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
            Text("Grupo", modifier = Modifier.width(45.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
            Text("PJ", modifier = Modifier.width(24.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall)
            Text("GF", modifier = Modifier.width(24.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall)
            Text("GC", modifier = Modifier.width(24.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall)
            Text("DG", modifier = Modifier.width(24.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall)
            Text("Pts", modifier = Modifier.width(30.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        }

        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

        thirds.forEachIndexed { index, stats ->
            val isQualified = index < 8
            val rowBgColor = if (isQualified) Color(0xFF4CAF50).copy(alpha = 0.08f) else Color.Transparent

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(rowBgColor, RoundedCornerShape(4.dp))
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${index + 1}", 
                    modifier = Modifier.width(30.dp), 
                    textAlign = TextAlign.Center, 
                    style = MaterialTheme.typography.bodySmall, 
                    fontWeight = FontWeight.Bold,
                    color = if (isQualified) Color(0xFF81C784) else Color.White
                )
                
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(stats.team.flagUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp).clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
                
                Text(
                    text = stats.team.name,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 8.dp),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (isQualified) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = stats.team.group,
                    modifier = Modifier.width(45.dp),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                
                Text("${stats.pj}", modifier = Modifier.width(24.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall)
                Text("${stats.gf}", modifier = Modifier.width(24.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall)
                Text("${stats.ga}", modifier = Modifier.width(24.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall)
                Text("${stats.gd}", modifier = Modifier.width(24.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall)
                Text(
                    text = "${stats.pts}", 
                    modifier = Modifier.width(30.dp), 
                    textAlign = TextAlign.Center, 
                    style = MaterialTheme.typography.bodySmall, 
                    fontWeight = FontWeight.Black,
                    color = if (isQualified) Color(0xFF81C784) else Color.White
                )
            }
            if (index < thirds.size - 1) {
                HorizontalDivider(thickness = 0.2.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            }
        }
    }
}

private fun filterLpfAperturaMatches(matches: List<Match>): List<Match> =
    matches.filter {
        (it.tournament_id == null || it.tournament_id == 5) &&
            (it.matchday in 1..15)
    }

private fun filterLpfClausuraMatches(matches: List<Match>): List<Match> =
    matches.filter {
        (it.tournament_id == null || it.tournament_id == 5) &&
            (it.matchday in 16..30)
    }

@Composable
fun LigaTablaUnicaFullView(
    teamsByGroup: Map<String, List<Team>>,
    allMatches: List<Match>
) {
    val matchesApertura = remember(allMatches) {
        filterLpfAperturaMatches(allMatches)
    }
    val matchesClausura = remember(allMatches) {
        filterLpfClausuraMatches(allMatches)
    }
    val allLigaTeams = remember(teamsByGroup) {
        teamsByGroup["Liga Profesional"] ?: teamsByGroup.values.flatten().distinctBy { it.name.trim().lowercase() }
    }
    val isClausuraActive = remember(matchesClausura) {
        val today = java.time.LocalDate.now()
        today.monthValue >= 7 || matchesClausura.any { it.status.equals("Finished", ignoreCase = true) || it.status.equals("LIVE", ignoreCase = true) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (isClausuraActive) {
            item {
                LigaTablaUnicaCard(
                    title = "Torneo Clausura 2027",
                    subtitle = "Fechas 16 a 30 · 30 equipos",
                    isEnCurso = true,
                    teams = allLigaTeams,
                    matches = matchesClausura
                )
            }
            item {
                LigaTablaUnicaCard(
                    title = "Torneo Apertura 2027",
                    subtitle = "Fechas 1 a 15 · 30 equipos",
                    isEnCurso = false,
                    teams = allLigaTeams,
                    matches = matchesApertura
                )
            }
        } else {
            item {
                LigaTablaUnicaCard(
                    title = "Torneo Apertura 2027",
                    subtitle = "Fechas 1 a 15 · Tabla Única (30 equipos)",
                    isEnCurso = true,
                    teams = allLigaTeams,
                    matches = matchesApertura
                )
            }
            item {
                LigaTablaUnicaCard(
                    title = "Torneo Clausura 2027",
                    subtitle = "Fechas 16 a 30 · Tabla arranca desde 0",
                    isEnCurso = false,
                    teams = allLigaTeams,
                    matches = matchesClausura
                )
            }
        }
    }
}

@Composable
fun LigaTablaUnicaCard(
    title: String,
    subtitle: String,
    isEnCurso: Boolean,
    teams: List<Team>,
    matches: List<Match> = emptyList()
) {
    val standings = remember(teams, matches) {
        StandingsCalculator.calculateStandings(teams, matches, isWorldCup = false)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    if (isEnCurso) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .background(Color(0xFF76FF03), RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "EN CURSO",
                                color = Color.Black,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("#", modifier = Modifier.width(30.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
            Text("EQUIPO", modifier = Modifier.weight(1f).padding(start = 4.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
            Text("PJ", modifier = Modifier.width(30.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
            Text("DG", modifier = Modifier.width(36.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
            Text("PTS", modifier = Modifier.width(38.dp), textAlign = TextAlign.End, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline, fontWeight = FontWeight.Bold)
        }

        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

        standings.forEachIndexed { index, stats ->
            val pos = index + 1
            val isQualified = pos in 1..16

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 7.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(20.dp)
                        .background(if (isQualified) Color(0xFF00B0FF) else Color.Transparent, RoundedCornerShape(1.5.dp))
                )

                Text(
                    text = "$pos",
                    modifier = Modifier.width(27.dp),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!stats.team.flagUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = ImageRequest.Builder(LocalContext.current)
                                .data(stats.team.flagUrl)
                                .crossfade(true)
                                .build(),
                            contentDescription = null,
                            modifier = Modifier.size(20.dp).clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = stats.team.name,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = if (isQualified) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = Color.White
                    )
                }

                Text(
                    text = "${stats.pj}",
                    modifier = Modifier.width(30.dp),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.8f)
                )

                Text(
                    text = if (stats.gd > 0) "+${stats.gd}" else "${stats.gd}",
                    modifier = Modifier.width(36.dp),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodySmall,
                    color = when {
                        stats.gd > 0 -> Color(0xFF81C784)
                        stats.gd < 0 -> Color(0xFFE57373)
                        else -> Color.White.copy(alpha = 0.7f)
                    }
                )

                Text(
                    text = "${stats.pts}",
                    modifier = Modifier.width(38.dp),
                    textAlign = TextAlign.End,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )
            }

            if (index < standings.size - 1) {
                HorizontalDivider(thickness = 0.2.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(9.dp).background(Color(0xFF00B0FF), CircleShape))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "1.°-16.°: Clasifican a Octavos de Final (Playoffs)",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 11.sp
                )
            }
            Text(
                text = "Octavos y Cuartos en cancha del mejor ubicado · Semis y Final en cancha neutral.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline,
                fontSize = 10.sp
            )
        }
    }
}

data class PlayoffLlaveItem(
    val numero: Int,
    val titulo: String,
    val localSeedText: String,
    val visitSeedText: String,
    val localTeam: Team?,
    val visitTeam: Team?,
    val match: Match? = null,
    val venueText: String = "Cancha del mejor clasificado",
    val winnerTeam: Team? = null
)

private fun isSamePlayoffTeam(candidate: Team?, matchTeam: Team?): Boolean {
    if (candidate == null || matchTeam == null) return false
    if (candidate.id > 0 && matchTeam.id > 0 && candidate.id == matchTeam.id) return true
    val c = normalizeTeamName(candidate.name).lowercase().trim()
    val m = normalizeTeamName(matchTeam.name).lowercase().trim()
    if (c == m) return true

    if (c.contains("rivadavia") != m.contains("rivadavia")) return false

    val cCordoba = c.contains("cordoba") || c.contains("córdoba")
    val mCordoba = m.contains("cordoba") || m.contains("córdoba")
    if (cCordoba != mCordoba) return false

    if (c.contains("rosario") != m.contains("rosario")) return false
    if (c.contains("barracas") != m.contains("barracas")) return false

    val cRioCuarto = c.contains("río cuarto") || c.contains("rio cuarto")
    val mRioCuarto = m.contains("río cuarto") || m.contains("rio cuarto")
    if (cRioCuarto != mRioCuarto) return false

    if (c.contains("mendoza") != m.contains("mendoza")) return false
    if (c.contains("defensores") != m.contains("defensores")) return false

    return c.contains(m) || m.contains(c)
}

private fun isFinishedPlayoffMatch(m: Match?): Boolean {
    if (m == null || m.isFutureMatch()) return false
    val st = m.status.trim().uppercase()
    return st in setOf("FINISHED", "FT", "FINALIZADO", "FINAL") || st.contains("TERMIN")
}

private fun extractPlayoffWinner(m: Match?, team1: Team? = null, team2: Team? = null): Team? {
    if (!isFinishedPlayoffMatch(m) || m == null) return null
    val hScore = m.homeScore ?: return null
    val aScore = m.awayScore ?: return null
    val winHome = when {
        hScore > aScore -> true
        aScore > hScore -> false
        else -> {
            val hPen = m.homePenalties ?: 0
            val aPen = m.awayPenalties ?: 0
            if (hPen > aPen) true
            else if (aPen > hPen) false
            else return null
        }
    }
    val matchWinner = if (winHome) m.homeTeam else m.awayTeam
    if (team1 != null && isSamePlayoffTeam(team1, matchWinner)) return team1
    if (team2 != null && isSamePlayoffTeam(team2, matchWinner)) return team2
    return matchWinner
}

private data class OctavosSeed(
    val numero: Int,
    val titulo: String,
    val localLabel: String,
    val visitLabel: String,
    val seedLocal: Team?,
    val seedVisit: Team?
)

private fun scoreOctavosMatch(seed: OctavosSeed, m: Match): Int {
    val lHome = isSamePlayoffTeam(seed.seedLocal, m.homeTeam)
    val lAway = isSamePlayoffTeam(seed.seedLocal, m.awayTeam)
    val vHome = isSamePlayoffTeam(seed.seedVisit, m.homeTeam)
    val vAway = isSamePlayoffTeam(seed.seedVisit, m.awayTeam)
    return when {
        (lHome && vAway) || (lAway && vHome) -> 1000
        lHome || vAway -> 110
        lAway || vHome -> 105
        else -> -1
    }
}

private fun reconcileOctavosMatches(
    seeds: List<OctavosSeed>,
    realMatches: List<Match>
): List<Match?> {
    val result = MutableList<Match?>(seeds.size) { null }
    if (realMatches.isEmpty()) return result

    val usedMatches = BooleanArray(realMatches.size)
    for (i in seeds.indices) {
        val exactIdx = realMatches.indices.firstOrNull { j ->
            !usedMatches[j] && scoreOctavosMatch(seeds[i], realMatches[j]) >= 1000
        }
        if (exactIdx != null) {
            result[i] = realMatches[exactIdx]
            usedMatches[exactIdx] = true
        }
    }

    val remSlots = seeds.indices.filter { result[it] == null }
    val remMatchIdx = realMatches.indices.filter { !usedMatches[it] }
    if (remSlots.isEmpty() || remMatchIdx.isEmpty()) return result

    var bestScore = -1
    var bestAssign = IntArray(remSlots.size) { -1 }
    val curAssign = IntArray(remSlots.size) { -1 }
    val localUsed = BooleanArray(remMatchIdx.size)

    fun dfs(pos: Int, accScore: Int) {
        if (pos == remSlots.size) {
            if (accScore > bestScore) {
                bestScore = accScore
                bestAssign = curAssign.copyOf()
            }
            return
        }
        val slot = seeds[remSlots[pos]]
        for (k in remMatchIdx.indices) {
            if (localUsed[k]) continue
            val sc = scoreOctavosMatch(slot, realMatches[remMatchIdx[k]])
            if (sc > 0) {
                localUsed[k] = true
                curAssign[pos] = remMatchIdx[k]
                dfs(pos + 1, accScore + sc)
                localUsed[k] = false
                curAssign[pos] = -1
            }
        }
        dfs(pos + 1, accScore)
    }

    dfs(0, 0)
    for (pos in remSlots.indices) {
        val mIdx = bestAssign[pos]
        if (mIdx >= 0) {
            result[remSlots[pos]] = realMatches[mIdx]
        }
    }
    return result
}

@Composable
fun LigaPlayoffsView(
    ronda: String, // "OCTAVOS", "CUARTOS", "SEMIFINAL", "FINAL"
    teamsByGroup: Map<String, List<Team>>,
    matches: List<Match>,
    isClausuraPlayoffs: Boolean = false,
    onMatchClick: (Match) -> Unit = {}
) {
    val poBase = if (isClausuraPlayoffs) 200 else 100
    val matchesRegular = remember(matches, isClausuraPlayoffs) {
        if (isClausuraPlayoffs) filterLpfClausuraMatches(matches) else filterLpfAperturaMatches(matches)
    }
    val allLigaTeams = remember(teamsByGroup) {
        teamsByGroup["Liga Profesional"] ?: teamsByGroup.values.flatten().distinctBy { it.name.trim().lowercase() }
    }
    val standingsUnica = remember(allLigaTeams, matchesRegular) {
        StandingsCalculator.calculateStandings(allLigaTeams, matchesRegular, isWorldCup = false)
    }

    fun seedTeam(pos1Based: Int): Team? = standingsUnica.getOrNull(pos1Based - 1)?.team

    fun regularRankKey(team: Team?): Long {
        if (team == null) return Long.MAX_VALUE
        val idx = standingsUnica.indexOfFirst { isSamePlayoffTeam(it.team, team) }
        if (idx >= 0) return idx.toLong()
        return Long.MAX_VALUE
    }

    fun resolveMatch(team1: Team?, team2: Team?, expectedMatchday: Int? = null): Pair<Match?, Team?> {
        if (team1 == null || team2 == null) return null to null
        val m = matches.firstOrNull { match ->
            val validTournament = match.tournament_id == null || match.tournament_id == 5
            val md = match.matchday ?: 0
            val validRound = if (expectedMatchday != null) {
                md == expectedMatchday
            } else {
                md in (poBase + 1)..(poBase + 4)
            }
            val teamsMatch = (isSamePlayoffTeam(team1, match.homeTeam) && isSamePlayoffTeam(team2, match.awayTeam)) ||
                (isSamePlayoffTeam(team2, match.homeTeam) && isSamePlayoffTeam(team1, match.awayTeam))
            validTournament && validRound && teamsMatch
        }
        return m to extractPlayoffWinner(m, team1, team2)
    }

    // 8 Llaves Oficiales de Octavos (Top 16 Tabla Única: 1v16, 8v9, 4v13, 5v12, 2v15, 7v10, 3v14, 6v11)
    val octavosLlaves = remember(standingsUnica, matches, poBase) {
        val seeds = listOf(
            OctavosSeed(1, "LLAVE 1 · CUADRO SUPERIOR", "1.° Tabla Única", "16.° Tabla Única", seedTeam(1), seedTeam(16)),
            OctavosSeed(2, "LLAVE 2 · CUADRO SUPERIOR", "8.° Tabla Única", "9.° Tabla Única", seedTeam(8), seedTeam(9)),
            OctavosSeed(3, "LLAVE 3 · CUADRO SUPERIOR", "4.° Tabla Única", "13.° Tabla Única", seedTeam(4), seedTeam(13)),
            OctavosSeed(4, "LLAVE 4 · CUADRO SUPERIOR", "5.° Tabla Única", "12.° Tabla Única", seedTeam(5), seedTeam(12)),
            OctavosSeed(5, "LLAVE 5 · CUADRO INFERIOR", "2.° Tabla Única", "15.° Tabla Única", seedTeam(2), seedTeam(15)),
            OctavosSeed(6, "LLAVE 6 · CUADRO INFERIOR", "7.° Tabla Única", "10.° Tabla Única", seedTeam(7), seedTeam(10)),
            OctavosSeed(7, "LLAVE 7 · CUADRO INFERIOR", "3.° Tabla Única", "14.° Tabla Única", seedTeam(3), seedTeam(14)),
            OctavosSeed(8, "LLAVE 8 · CUADRO INFERIOR", "6.° Tabla Única", "11.° Tabla Única", seedTeam(6), seedTeam(11))
        )
        val octavosReales = matches
            .filter { (it.tournament_id == null || it.tournament_id == 5) && it.matchday == poBase + 1 }
            .sortedWith(compareBy({ it.date ?: "" }, { it.id }))
        val assigned = reconcileOctavosMatches(seeds, octavosReales)

        seeds.mapIndexed { idx, seed ->
            val realMatch = assigned[idx]
            val local = realMatch?.homeTeam ?: seed.seedLocal
            val visit = realMatch?.awayTeam ?: seed.seedVisit
            val winner = extractPlayoffWinner(realMatch, local, visit)
            val fallbackVenue = seed.seedLocal?.let { "Estadio de ${it.name}" }
                ?: "Cancha ${seed.localLabel}"
            val venue = realMatch?.stadium?.takeIf { it.isNotBlank() }
                ?: local?.let { "Estadio de ${it.name}" }
                ?: fallbackVenue
            PlayoffLlaveItem(
                numero = seed.numero,
                titulo = seed.titulo,
                localSeedText = seed.localLabel,
                visitSeedText = seed.visitLabel,
                localTeam = local,
                visitTeam = visit,
                match = realMatch,
                venueText = venue,
                winnerTeam = winner
            )
        }
    }

    // Cuartos de Final
    val cuartosLlaves = remember(octavosLlaves, matches, poBase) {
        val pairs = listOf(
            Triple(1, "CUARTO 1", ("Ganador Llave 1" to "Ganador Llave 2") to (octavosLlaves[0].winnerTeam to octavosLlaves[1].winnerTeam)),
            Triple(2, "CUARTO 2", ("Ganador Llave 3" to "Ganador Llave 4") to (octavosLlaves[2].winnerTeam to octavosLlaves[3].winnerTeam)),
            Triple(3, "CUARTO 3", ("Ganador Llave 5" to "Ganador Llave 6") to (octavosLlaves[4].winnerTeam to octavosLlaves[5].winnerTeam)),
            Triple(4, "CUARTO 4", ("Ganador Llave 7" to "Ganador Llave 8") to (octavosLlaves[6].winnerTeam to octavosLlaves[7].winnerTeam))
        )
        pairs.map { (num, titulo, data) ->
            val (labels, teamsPair) = data
            val (label1, label2) = labels
            val (rawT1, rawT2) = teamsPair
            val (m, w) = resolveMatch(rawT1, rawT2, expectedMatchday = poBase + 2)
            val (local, visit, localLbl, visitLbl) = when {
                m != null -> {
                    val mHomeIsT1 = isSamePlayoffTeam(rawT1, m.homeTeam)
                    if (mHomeIsT1) listOf(m.homeTeam, m.awayTeam, label1, label2)
                    else listOf(m.homeTeam, m.awayTeam, label2, label1)
                }
                rawT1 != null && rawT2 != null -> {
                    if (regularRankKey(rawT2) < regularRankKey(rawT1)) {
                        listOf(rawT2, rawT1, label2, label1)
                    } else {
                        listOf(rawT1, rawT2, label1, label2)
                    }
                }
                else -> listOf(rawT1, rawT2, label1, label2)
            }
            val resolvedLocal = local as? Team
            val resolvedVisit = visit as? Team
            val venue = m?.stadium?.takeIf { it.isNotBlank() }
                ?: resolvedLocal?.let { "Estadio de ${it.name}" }
                ?: "Estadio del mejor posicionado"
            PlayoffLlaveItem(
                numero = num,
                titulo = titulo,
                localSeedText = localLbl as String,
                visitSeedText = visitLbl as String,
                localTeam = resolvedLocal,
                visitTeam = resolvedVisit,
                match = m,
                venueText = venue,
                winnerTeam = w
            )
        }
    }

    // Semifinales
    val semiLlaves = remember(cuartosLlaves, matches, poBase) {
        val c1 = cuartosLlaves[0]
        val c2 = cuartosLlaves[1]
        val c3 = cuartosLlaves[2]
        val c4 = cuartosLlaves[3]

        listOf(
            run {
                val t1 = c1.winnerTeam
                val t2 = c2.winnerTeam
                val (m, w) = resolveMatch(t1, t2, expectedMatchday = poBase + 3)
                val local = m?.homeTeam ?: t1
                val visit = m?.awayTeam ?: t2
                val lLbl = if (m != null && isSamePlayoffTeam(t2, m.homeTeam)) "Ganador Cuarto 2" else "Ganador Cuarto 1"
                val vLbl = if (m != null && isSamePlayoffTeam(t2, m.homeTeam)) "Ganador Cuarto 1" else "Ganador Cuarto 2"
                PlayoffLlaveItem(1, "SEMIFINAL 1", lLbl, vLbl, local, visit, m, m?.stadium?.takeIf { it.isNotBlank() } ?: "Sede Neutral", w)
            },
            run {
                val t1 = c3.winnerTeam
                val t2 = c4.winnerTeam
                val (m, w) = resolveMatch(t1, t2, expectedMatchday = poBase + 3)
                val local = m?.homeTeam ?: t1
                val visit = m?.awayTeam ?: t2
                val lLbl = if (m != null && isSamePlayoffTeam(t2, m.homeTeam)) "Ganador Cuarto 4" else "Ganador Cuarto 3"
                val vLbl = if (m != null && isSamePlayoffTeam(t2, m.homeTeam)) "Ganador Cuarto 3" else "Ganador Cuarto 4"
                PlayoffLlaveItem(2, "SEMIFINAL 2", lLbl, vLbl, local, visit, m, m?.stadium?.takeIf { it.isNotBlank() } ?: "Sede Neutral", w)
            }
        )
    }

    // Final
    val finalLlave = remember(semiLlaves, matches, poBase) {
        val s1 = semiLlaves[0]
        val s2 = semiLlaves[1]
        val t1 = s1.winnerTeam
        val t2 = s2.winnerTeam
        val (m, w) = resolveMatch(t1, t2, expectedMatchday = poBase + 4)
        val local = m?.homeTeam ?: t1
        val visit = m?.awayTeam ?: t2
        val lLbl = if (m != null && isSamePlayoffTeam(t2, m.homeTeam)) "Ganador Semifinal 2" else "Ganador Semifinal 1"
        val vLbl = if (m != null && isSamePlayoffTeam(t2, m.homeTeam)) "Ganador Semifinal 1" else "Ganador Semifinal 2"
        listOf(
            PlayoffLlaveItem(1, "GRAN FINAL", lLbl, vLbl, local, visit, m, m?.stadium?.takeIf { it.isNotBlank() } ?: "Sede Neutral (Ambas Hinchadas)", w)
        )
    }

    val displayLlaves = when (ronda) {
        "OCTAVOS" -> octavosLlaves
        "CUARTOS" -> cuartosLlaves
        "SEMIFINAL" -> semiLlaves
        "FINAL" -> finalLlave
        else -> octavosLlaves
    }

    val explicacionRonda = com.example.worldcup2026.data.util.PlayoffRulesEngine.getLpfRoundExplanation(ronda, isClausuraPlayoffs)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)
            ) {
                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "⚡ $ronda DE FINAL",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFFD54F)
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "Actualizado en vivo",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
                Text(
                    text = explicacionRonda,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
            }
        }

        items(displayLlaves) { llave ->
            PlayoffCard(
                llave = llave,
                onClick = { if (llave.match != null) onMatchClick(llave.match) }
            )
        }
    }
}

@Composable
fun PlayoffCard(
    llave: PlayoffLlaveItem,
    onClick: () -> Unit = {}
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = llave.match != null, onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
            val m = llave.match
            val llaveRule = remember(m) {
                if (m != null) {
                    com.example.worldcup2026.data.util.PlayoffRulesEngine.resolve(m)
                } else {
                    val mdFallback = when {
                        llave.titulo.contains("CUARTO", ignoreCase = true) -> 102
                        llave.titulo.contains("SEMI", ignoreCase = true) -> 103
                        llave.titulo.contains("FINAL", ignoreCase = true) -> 104
                        else -> 101
                    }
                    com.example.worldcup2026.data.util.PlayoffRulesEngine.getRule(5, mdFallback)
                }
            }
            val matchHomeIsLocal = m != null && (
                isSamePlayoffTeam(llave.localTeam, m.homeTeam) ||
                    (!isSamePlayoffTeam(llave.visitTeam, m.homeTeam) && isSamePlayoffTeam(llave.visitTeam, m.awayTeam))
                )
            val displayLocalScore = if (m == null) null else if (matchHomeIsLocal) m.homeScore else m.awayScore
            val displayVisitScore = if (m == null) null else if (matchHomeIsLocal) m.awayScore else m.homeScore
            val displayLocalPen = if (m == null) null else if (matchHomeIsLocal) m.homePenalties else m.awayPenalties
            val displayVisitPen = if (m == null) null else if (matchHomeIsLocal) m.awayPenalties else m.homePenalties

            // Header del cruce
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = llave.titulo,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                val statusText = when {
                    m == null -> "POR DISPUTARSE"
                    m.isFutureMatch() -> "POR DISPUTARSE"
                    isFinishedPlayoffMatch(m) -> "FINALIZADO"
                    m.status.contains("Live", ignoreCase = true) || m.status.equals("HALFTIME", ignoreCase = true) -> "EN VIVO"
                    else -> "POR DISPUTARSE"
                }
                val statusColor = when {
                    statusText == "EN VIVO" -> Color(0xFF00E676)
                    statusText == "FINALIZADO" -> Color(0xFF64B5F6)
                    else -> Color.White.copy(alpha = 0.5f)
                }
                Text(
                    text = statusText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = statusColor
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Equipo 1 (Local o mejor ubicado)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!llave.localTeam?.flagUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(llave.localTeam?.flagUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = null,
                        modifier = Modifier.size(24.dp).clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = llave.localTeam?.name ?: llave.localSeedText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (llave.winnerTeam != null && isSamePlayoffTeam(llave.winnerTeam, llave.localTeam)) FontWeight.Black else FontWeight.SemiBold,
                        color = Color.White
                    )
                    Text(
                        text = llave.localSeedText,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
                val localScore = displayLocalScore?.let { sc ->
                    if (displayLocalPen != null && displayVisitPen != null) "$sc ($displayLocalPen)" else "$sc"
                } ?: "-"
                Text(
                    text = localScore,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            // Equipo 2 (Visitante)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!llave.visitTeam?.flagUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(llave.visitTeam?.flagUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = null,
                        modifier = Modifier.size(24.dp).clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = llave.visitTeam?.name ?: llave.visitSeedText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (llave.winnerTeam != null && isSamePlayoffTeam(llave.winnerTeam, llave.visitTeam)) FontWeight.Black else FontWeight.SemiBold,
                        color = Color.White
                    )
                    Text(
                        text = llave.visitSeedText,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
                val visitScore = displayVisitScore?.let { sc ->
                    if (displayLocalPen != null && displayVisitPen != null) "$sc ($displayVisitPen)" else "$sc"
                } ?: "-"
                Text(
                    text = visitScore,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Sede / Estadio
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "📍 ${llave.venueText}",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.outline
                )
                if (displayLocalPen != null && displayVisitPen != null) {
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "Penales: $displayLocalPen - $displayVisitPen",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFFD54F)
                    )
                } else if (llaveRule != null && llaveRule.shortBadge.isNotBlank()) {
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = llaveRule.shortBadge,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFCE93D8)
                    )
                }
            }
        }
    }
}

@Composable
fun LigaCopasYFinalesView(
    matches: List<Match>,
    teamsByGroup: Map<String, List<Team>>,
    annualStandings: List<AnnualStandingDto>,
    onMatchClick: (Match) -> Unit = {}
) {
    val allTeams = remember(teamsByGroup, matches) {
        (teamsByGroup["Liga Profesional"].orEmpty() +
            teamsByGroup.values.flatten() +
            matches.flatMap { listOf(it.homeTeam, it.awayTeam) })
            .distinctBy { it.name.trim().lowercase() }
    }

    val belgranoTeam = remember(allTeams) {
        allTeams.find { it.name.contains("Belgrano", ignoreCase = true) }
            ?: Team(id = 8304, name = "Belgrano (Córdoba)", flagUrl = "https://a.espncdn.com/i/teamlogos/soccer/500/4.png", group = "Liga Profesional")
    }

    val riverTeam = remember(allTeams) {
        allTeams.find { it.name.contains("River Plate", ignoreCase = true) }
            ?: Team(id = 8321, name = "River Plate", flagUrl = "https://a.espncdn.com/i/teamlogos/soccer/500/16.png", group = "Liga Profesional")
    }

    // Boca Juniors cerró 2026 como Campeón de Liga (1.° Tabla Anual 2026) y Campeón Copa Argentina 2026
    val bocaTeam = remember(allTeams) {
        allTeams.find { it.name.contains("Boca Juniors", ignoreCase = true) }
            ?: allTeams.find { it.name.contains("Boca", ignoreCase = true) && !it.name.contains("Unidos", ignoreCase = true) }
            ?: Team(id = 8305, name = "Boca Juniors", flagUrl = "https://a.espncdn.com/i/teamlogos/soccer/500/5.png", group = "Liga Profesional")
    }

    val copaArgChampion = bocaTeam
    val bestAnnual2026Team = bocaTeam

    val estudiantesTeam = remember(allTeams) {
        allTeams.find {
            it.name.contains("Estudiantes", ignoreCase = true) &&
                !it.name.contains("Río Cuarto", ignoreCase = true) &&
                !it.name.contains("Rio Cuarto", ignoreCase = true) &&
                !it.name.contains("Buenos Aires", ignoreCase = true)
        } ?: Team(id = 8310, name = "Estudiantes de La Plata", flagUrl = "https://a.espncdn.com/i/teamlogos/soccer/500/8.png", group = "Liga Profesional")
    }

    val rosarioCentralTeam = remember(allTeams) {
        allTeams.find { it.name.contains("Rosario Central", ignoreCase = true) }
            ?: Team(id = 8322, name = "Rosario Central", flagUrl = "https://a.espncdn.com/i/teamlogos/soccer/500/17.png", group = "Liga Profesional")
    }

    val trofeoCampeonesMatch = remember(matches) {
        matches.filter {
            it.tournament_id in listOf(34, 25, 28) ||
                it.city?.contains("Trofeo de Campeones", ignoreCase = true) == true ||
                it.stadium?.contains("Trofeo de Campeones", ignoreCase = true) == true
        }.maxByOrNull { it.date ?: "" }
    }

    val trofeoCampeonesWinner = remember(trofeoCampeonesMatch, riverTeam) {
        com.example.worldcup2026.data.util.KnockoutCalculator.getWinner(trofeoCampeonesMatch) ?: riverTeam
    }

    val supercopaInt2027Match = remember(matches) {
        matches.filter {
            (it.tournament_id == 27 || it.city?.contains("Supercopa Internacional", ignoreCase = true) == true) &&
                (it.date ?: "") >= "2026-12-20"
        }.maxByOrNull { it.date ?: "" }
    }

    val supercopaArg2027Match = remember(matches) {
        matches.filter {
            (it.tournament_id == 26 || it.city?.contains("Supercopa Argentina", ignoreCase = true) == true) &&
                (it.date ?: "") >= "2026-12-20"
        }.maxByOrNull { it.date ?: "" }
    }

    val supercopaArg2025Match = remember(matches) {
        matches.filter {
            (it.tournament_id in listOf(5, 5026) && it.matchday == 105) ||
                ((it.city?.contains("Supercopa Argentina", ignoreCase = true) == true ||
                    it.stadium?.contains("Supercopa Argentina", ignoreCase = true) == true) &&
                    (it.date ?: "") < "2026-12-20")
        }.maxByOrNull { it.date ?: "" }
    }

    val supercopa2025Winner = remember(supercopaArg2025Match, estudiantesTeam) {
        com.example.worldcup2026.data.util.KnockoutCalculator.getWinner(supercopaArg2025Match) ?: estudiantesTeam
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "🏆 COPAS Y FINALES NACIONALES",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFFD54F)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Todos los títulos y supercopas oficiales de la Liga Profesional y el fútbol argentino.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
        }

        // Resumen de los 4 Superclásicos de 2027
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFF6F00).copy(alpha = 0.14f)),
                border = androidx.compose.foundation.BorderStroke(0.8.dp, Color(0xFFFFB300).copy(alpha = 0.55f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "🔥 SUPERCLÁSICOS 2027 (BOCA vs. RIVER)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFFFD54F)
                    )
                    Text("• Apertura Fecha 10 (04/04/2027) · La Bombonera", fontSize = 11.sp, color = Color.White.copy(alpha = 0.9f))
                    Text("• Clausura Fecha 10 (12/09/2027) · Monumental", fontSize = 11.sp, color = Color.White.copy(alpha = 0.9f))
                    Text("• Supercopa Argentina 2026/27 · Fecha y sede a confirmar", fontSize = 11.sp, color = Color.White.copy(alpha = 0.9f))
                    Text("• Supercopa Internacional 2026/27 · Fecha y sede a confirmar", fontSize = 11.sp, color = Color.White.copy(alpha = 0.9f))
                }
            }
        }

        // 1. Trofeo de Campeones 2026
        item {
            val tcTeam1 = trofeoCampeonesMatch?.homeTeam ?: riverTeam
            val tcTeam2 = trofeoCampeonesMatch?.awayTeam ?: belgranoTeam
            val tcVenue = listOfNotNull(
                trofeoCampeonesMatch?.stadium?.takeIf { it.isNotBlank() },
                "Córdoba"
            ).distinct().joinToString(" · ").ifBlank { "Estadio Mario Alberto Kempes · Córdoba" }
            val tcBadge = if (trofeoCampeonesMatch?.status?.equals("Finished", ignoreCase = true) == true) {
                "🏆 Finalizada · Campeón: ${trofeoCampeonesWinner.name}"
            } else {
                "Título Oficial de Liga · 19/12/2026"
            }

            CopaFinalCard(
                title = "TROFEO DE CAMPEONES 2026",
                subTitle = "Campeón Apertura vs. Campeón Clausura",
                team1 = tcTeam1,
                team1Seed = if (tcTeam1.name.contains("Belgrano", ignoreCase = true)) "Campeón Torneo Apertura 2026" else "Campeón Torneo Clausura 2026",
                team2 = tcTeam2,
                team2Seed = if (tcTeam2.name.contains("Belgrano", ignoreCase = true)) "Campeón Torneo Apertura 2026" else "Campeón Torneo Clausura 2026",
                venue = tcVenue,
                officialBadge = tcBadge,
                match = trofeoCampeonesMatch,
                onClick = { if (trofeoCampeonesMatch != null) onMatchClick(trofeoCampeonesMatch) }
            )
        }

        // 2. Supercopa Argentina 2026/27 (SUPERCLÁSICO)
        item {
            CopaFinalCard(
                title = "SUPERCOPA ARGENTINA 2026/27",
                subTitle = "Ganador del Trofeo de Campeones vs. Campeón de la Copa Argentina",
                team1 = supercopaArg2027Match?.homeTeam ?: copaArgChampion,
                team1Seed = "Campeón Copa Argentina 2026",
                team2 = supercopaArg2027Match?.awayTeam ?: trofeoCampeonesWinner,
                team2Seed = "Campeón Trofeo de Campeones 2026",
                venue = supercopaArg2027Match?.stadium?.takeIf { it.isNotBlank() } ?: "A confirmar por AFA · 2027",
                officialBadge = "🔥 SUPERCLÁSICO · Copa AFA",
                match = supercopaArg2027Match,
                onClick = { if (supercopaArg2027Match != null) onMatchClick(supercopaArg2027Match) }
            )
        }

        // 3. Supercopa Internacional 2026/27 (SUPERCLÁSICO)
        item {
            CopaFinalCard(
                title = "SUPERCOPA INTERNACIONAL 2026/27",
                subTitle = "Ganador del Trofeo de Campeones vs. Campeón de Liga (Tabla Anual 2026)",
                team1 = supercopaInt2027Match?.homeTeam ?: bestAnnual2026Team,
                team1Seed = "Campeón de Liga (1.° Tabla Anual 2026)",
                team2 = supercopaInt2027Match?.awayTeam ?: trofeoCampeonesWinner,
                team2Seed = "Campeón Trofeo de Campeones 2026",
                venue = supercopaInt2027Match?.stadium?.takeIf { it.isNotBlank() } ?: "A confirmar por AFA · 2027",
                officialBadge = "🔥 SUPERCLÁSICO · Anual vs Trofeo",
                match = supercopaInt2027Match,
                onClick = { if (supercopaInt2027Match != null) onMatchClick(supercopaInt2027Match) }
            )
        }

        // 4. Recopa de Campeones (Triangular Oficial AFA)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "🏆 RECOPA DE CAMPEONES · TRIANGULAR AFA",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFFD54F)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Estreno postergado para 2027 · Triangular entre campeones de Copa Argentina (${copaArgChampion.name}), Supercopa Argentina (${supercopa2025Winner.name}) y Supercopa Internacional (${rosarioCentralTeam.name}). 1 rueda neutral, sin empates (3 pts victoria / 2 pts penales / 1 pt derrota penales).",
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
        }

        item {
            CopaFinalCard(
                title = "RECOPA DE CAMPEONES · PARTIDO 1",
                subTitle = "Triangular Oficial AFA · Fecha 1",
                team1 = copaArgChampion,
                team1Seed = "Campeón Copa Argentina 2026",
                team2 = supercopa2025Winner,
                team2Seed = "Campeón Supercopa Argentina",
                venue = "Sede Neutral Designada por AFA · 2027",
                officialBadge = "Triangular AFA",
                match = null,
                onClick = {}
            )
        }

        item {
            CopaFinalCard(
                title = "RECOPA DE CAMPEONES · PARTIDO 2",
                subTitle = "Triangular Oficial AFA · Fecha 2",
                team1 = copaArgChampion,
                team1Seed = "Campeón Copa Argentina 2026",
                team2 = rosarioCentralTeam,
                team2Seed = "Campeón Supercopa Internacional",
                venue = "Sede Neutral Designada por AFA · 2027",
                officialBadge = "Triangular AFA",
                match = null,
                onClick = {}
            )
        }

        item {
            CopaFinalCard(
                title = "RECOPA DE CAMPEONES · PARTIDO 3",
                subTitle = "Triangular Oficial AFA · Fecha 3",
                team1 = supercopa2025Winner,
                team1Seed = "Campeón Supercopa Argentina",
                team2 = rosarioCentralTeam,
                team2Seed = "Campeón Supercopa Internacional",
                venue = "Sede Neutral Designada por AFA · 2027",
                officialBadge = "Triangular AFA",
                match = null,
                onClick = {}
            )
        }

        // 5. Supercopa Argentina (Edición Disputada · 12/11/2026)
        if (supercopaArg2025Match != null) {
            item {
                CopaFinalCard(
                    title = "SUPERCOPA ARGENTINA (DISPUTADA · 12/11/2026)",
                    subTitle = "Edición 2025 · Clasificatorio a Recopa de Campeones",
                    team1 = supercopaArg2025Match.homeTeam,
                    team1Seed = "Campeón",
                    team2 = supercopaArg2025Match.awayTeam,
                    team2Seed = "Subcampeón",
                    venue = supercopaArg2025Match.stadium?.takeIf { it.isNotBlank() } ?: "Estadio Julio César Villagra (Córdoba)",
                    officialBadge = "Disputada · Pase a Recopa",
                    match = supercopaArg2025Match,
                    onClick = { onMatchClick(supercopaArg2025Match) }
                )
            }
        }
    }
}

@Composable
fun CopaFinalCard(
    title: String,
    subTitle: String,
    team1: Team?,
    team1Seed: String,
    team2: Team?,
    team2Seed: String,
    venue: String,
    officialBadge: String,
    match: Match? = null,
    onClick: () -> Unit = {}
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = match != null, onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFFD54F)
                )
                Box(
                    modifier = Modifier
                        .background(Color(0xFF00B0FF).copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = officialBadge,
                        color = Color(0xFF00B0FF),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Text(
                text = subTitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline,
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 2.dp, bottom = 10.dp)
            )

            // Equipo 1
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!team1?.flagUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(team1?.flagUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = null,
                        modifier = Modifier.size(26.dp).clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = team1?.name ?: team1Seed,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = team1Seed,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
                val score1 = match?.homeScore?.let { sc ->
                    if (match.homePenalties != null && match.awayPenalties != null) "$sc (${match.homePenalties})" else "$sc"
                } ?: "-"
                Text(
                    text = score1,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            // Equipo 2
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!team2?.flagUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(team2?.flagUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = null,
                        modifier = Modifier.size(26.dp).clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = team2?.name ?: team2Seed,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = team2Seed,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
                val score2 = match?.awayScore?.let { sc ->
                    if (match.homePenalties != null && match.awayPenalties != null) "$sc (${match.awayPenalties})" else "$sc"
                } ?: "-"
                Text(
                    text = score2,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Sede / Estadio + Fecha
            val displayDateShort = match?.date?.takeIf { it.isNotBlank() }?.let { raw ->
                try {
                    val datePart = raw.take(10)
                    val parts = datePart.split("-")
                    val formatted = if (parts.size == 3) "${parts[2]}/${parts[1]}/${parts[0]}" else datePart
                    val timePart = if (raw.length >= 16) raw.substring(11, 16) else ""
                    if (timePart.isNotBlank()) "$formatted $timePart hs" else formatted
                } catch (_: Exception) {
                    raw
                }
            }
            val footerText = listOfNotNull(displayDateShort, venue.takeIf { it.isNotBlank() }).joinToString(" · ")
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "🏟️ $footerText",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(8.dp))
                val statusText = when {
                    match == null -> "A CONFIRMAR"
                    match.status.uppercase() in listOf("LIVE", "HALFTIME", "ENTRETIEMPO", "PAUSA", "PAUSE", "IN_PROGRESS") -> "EN VIVO"
                    match.status.equals("Finished", ignoreCase = true) || match.status.uppercase() in listOf("FT", "FINALIZADO") -> "FINALIZADO"
                    else -> "PROGRAMADA"
                }
                Text(
                    text = statusText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = when (statusText) {
                        "EN VIVO" -> Color(0xFF00E676)
                        "A CONFIRMAR" -> Color(0xFFFFB74D)
                        else -> Color.White.copy(alpha = 0.6f)
                    }
                )
            }
        }
    }
}

private fun isClausuraMatch(dateStr: String?): Boolean {
    if (dateStr.isNullOrBlank()) return true
    val isApertura = dateStr.contains("-01-") || dateStr.contains("-02-") || dateStr.contains("-03-") ||
                     dateStr.contains("-04-") || dateStr.contains("-05-") || dateStr.contains("-06-") ||
                     dateStr.contains("/01/") || dateStr.contains("/02/") || dateStr.contains("/03/") ||
                     dateStr.contains("/04/") || dateStr.contains("/05/") || dateStr.contains("/06/") ||
                     dateStr.startsWith("2026-01") || dateStr.startsWith("2026-02") || dateStr.startsWith("2026-03") ||
                     dateStr.startsWith("2026-04") || dateStr.startsWith("2026-05") || dateStr.startsWith("2026-06")
    return !isApertura
}

fun assignInferredMatchdays(matches: List<Match>): List<Match> {
    if (matches.isEmpty()) return matches
    
    // Si ya tienen matchdays válidos asignados (> 0) y cubren la gran mayoría, los usamos
    val countWithMatchdays = matches.count { (it.matchday ?: 0) > 0 }
    if (countWithMatchdays >= (matches.size * 0.7)) {
        return matches.map { if ((it.matchday ?: 0) <= 0) it.copy(matchday = 1) else it }
    }

    val tournamentId = matches.firstOrNull()?.tournament_id ?: 5
    val sorted = matches.sortedWith(compareBy({ it.date ?: "" }, { it.id }))

    // Si los partidos ya traen su jornada/matchday asignada desde el backend, respetarla
    if (sorted.any { it.matchday != null && it.matchday > 0 }) {
        return sorted.map { m ->
            m.copy(matchday = m.matchday ?: 1)
        }
    }

    // Cantidad exacta de partidos por fecha según estructura de cada torneo:
    val matchesPerRound = when (tournamentId) {
        5 -> 15     // Liga Profesional (30 equipos = 15 partidos por fecha)
        7 -> 19     // Primera Nacional (38 equipos = 19 partidos por fecha)
        8 -> 11     // Primera B Metropolitana (22 equipos = 11 partidos por fecha)
        9, 10 -> 12 // Primera C (25 equipos = 12 partidos por fecha)
        15 -> 18    // Torneo Federal A (~18 partidos por jornada)
        else -> null
    }

    if (matchesPerRound != null && matchesPerRound > 0) {
        return sorted.mapIndexed { index, m ->
            m.copy(matchday = (index / matchesPerRound) + 1)
        }
    }
    
    // Algoritmo adaptativo para copas o torneos sin estructura fija
    var currentMatchday = 1
    val teamsInCurrent = mutableSetOf<String>()
    var matchesInCurrent = 0
    val result = mutableListOf<Match>()
    
    for (m in sorted) {
        val home = m.homeTeam.name.trim()
        val away = m.awayTeam.name.trim()
        
        val teamCollision = (home.isNotBlank() && home in teamsInCurrent) || (away.isNotBlank() && away in teamsInCurrent)
        
        if (teamCollision && matchesInCurrent >= 4) {
            currentMatchday++
            teamsInCurrent.clear()
            matchesInCurrent = 0
        }
        
        if (home.isNotBlank()) teamsInCurrent.add(home)
        if (away.isNotBlank()) teamsInCurrent.add(away)
        matchesInCurrent++
        
        result.add(m.copy(matchday = currentMatchday))
    }
    
    return result
}

fun getCopaArgentinaStageName(md: Int): String = when (md) {
    1 -> "32avos de Final"
    2 -> "16avos de Final"
    3 -> "Octavos de Final"
    4 -> "Cuartos de Final"
    5 -> "Semifinal"
    6 -> "Final"
    else -> "Fase $md"
}

fun getFederalAStageName(md: Int): String = when (md) {
    in 1..9 -> "2.ª Fase - Fecha $md"
    10 -> "Cuartos (1.° Ascenso)"
    11 -> "Reválida - 2.ª Etapa"
    12 -> "Semifinales (1.° Asc.)"
    13 -> "Reválida - 3.ª Etapa"
    14 -> "Final 1.° Ascenso"
    15 -> "Reválida - 4.ª Etapa"
    16 -> "Reválida - Semis"
    17 -> "Final 2.° Ascenso"
    else -> "Fase $md"
}

fun getPrimeraBStageName(md: Int): String = when (md) {
    in 1..42 -> "Fecha $md"
    43 -> "Reducido - Cuartos"
    44 -> "Reducido - Semifinales"
    45 -> "Reducido - Final"
    else -> "Fecha $md"
}

fun getPrimeraNacionalStageName(md: Int): String = when (md) {
    101 -> "Reducido - Octavos"
    102 -> "Reducido - Cuartos"
    103 -> "Reducido - Semifinales"
    104 -> "Reducido - Final"
    else -> "Fecha $md"
}

fun getLibertadoresStageName(md: Int): String = when (md) {
    1 -> "Fase Previa 1"
    2 -> "Fase Previa 2"
    3 -> "Fase Previa 3"
    in 4..9 -> "Grupos - Fecha ${md - 3}"
    10 -> "Octavos de Final"
    11 -> "Cuartos de Final"
    12 -> "Semifinales"
    13 -> "Final"
    else -> "Fase $md"
}

fun getSudamericanaStageName(md: Int): String = when (md) {
    1 -> "Primera Fase"
    in 2..7 -> "Grupos - Fecha ${md - 1}"
    8 -> "Play-off Octavos"
    9 -> "Octavos de Final"
    10 -> "Cuartos de Final"
    11 -> "Semifinales"
    12 -> "Final"
    else -> "Fase $md"
}

fun getLigaProfesionalStageName(md: Int): String = when (md) {
    in 1..15 -> "Ap. Fecha $md"
    in 16..30 -> "Cl. Fecha ${md - 15}"
    101 -> "Ap. · Octavos"
    102 -> "Ap. · Cuartos"
    103 -> "Ap. · Semis"
    104 -> "Ap. · Final"
    201 -> "Cl. · Octavos"
    202 -> "Cl. · Cuartos"
    203 -> "Cl. · Semis"
    204 -> "Cl. · Final"
    105 -> "Supercopa"
    else -> "Fecha $md"
}

@Composable
fun ConmebolCopasYFinalesView(
    allMatches: List<Match>,
    onMatchClick: (Match) -> Unit = {}
) {
    val sudamFinalMatch = remember(allMatches) {
        allMatches.filter { it.tournament_id == 4 && it.matchday == 12 }
            .maxByOrNull { it.date ?: "" }
    }
    val sudamChampion = remember(sudamFinalMatch, allMatches) {
        com.example.worldcup2026.data.util.KnockoutCalculator.getWinner(sudamFinalMatch)
            ?: allMatches.flatMap { listOf(it.homeTeam, it.awayTeam) }
                .firstOrNull { it.name.contains("Boca", ignoreCase = true) }
            ?: Team(
                id = 8305,
                name = "Boca Juniors",
                flagUrl = "https://a.espncdn.com/i/teamlogos/soccer/500/5.png",
                group = "CONMEBOL"
            )
    }

    val libFinalMatch = remember(allMatches) {
        allMatches.filter { it.tournament_id == 3 && it.matchday == 13 }
            .maxByOrNull { it.date ?: "" }
    }
    val libChampion = remember(libFinalMatch) {
        com.example.worldcup2026.data.util.KnockoutCalculator.getWinner(libFinalMatch)
    }
    val libPendingSeed = remember(libFinalMatch) {
        val h = libFinalMatch?.homeTeam
        val a = libFinalMatch?.awayTeam
        if (h != null && a != null &&
            !com.example.worldcup2026.data.util.KnockoutCalculator.isPlaceholderTeam(h) &&
            !com.example.worldcup2026.data.util.KnockoutCalculator.isPlaceholderTeam(a)
        ) {
            "Campeón Libertadores (${h.name} vs. ${a.name})"
        } else {
            "Campeón Copa Libertadores 2026 (A definir)"
        }
    }

    val recopaMatches = remember(allMatches) {
        val allRecopa = allMatches.filter {
            it.tournament_id == 33 ||
                (it.tournament_id != 5 && (
                    it.stadium?.contains("Recopa", ignoreCase = true) == true ||
                    it.city?.contains("Recopa", ignoreCase = true) == true
                ))
        }.sortedBy { it.date ?: "" }
        val latestYear = allRecopa.mapNotNull { it.date?.take(4)?.takeIf { y -> y.length == 4 && y.all(Char::isDigit) } }.maxOrNull()
        if (latestYear != null) allRecopa.filter { it.date?.startsWith(latestYear) == true } else allRecopa
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "🏆 COPAS Y FINALES CONMEBOL",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFFD54F)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Supercopa continental oficial entre el campeón de la Copa Sudamericana y el campeón de la Copa Libertadores.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
        }

        if (recopaMatches.size >= 2) {
            itemsIndexed(recopaMatches) { idx, m ->
                val legTitle = when (idx) {
                    0 -> "RECOPA SUDAMERICANA · IDA"
                    1 -> "RECOPA SUDAMERICANA · VUELTA"
                    else -> "RECOPA SUDAMERICANA"
                }
                val venueStr = listOfNotNull(
                    m.stadium?.takeIf { it.isNotBlank() },
                    m.city?.takeIf { it.isNotBlank() }
                ).joinToString(" · ").ifBlank { "Sede por confirmar" }
                CopaFinalCard(
                    title = legTitle,
                    subTitle = "Campeón Copa Sudamericana vs. Campeón Copa Libertadores",
                    team1 = m.homeTeam,
                    team1Seed = if (m.homeTeam.id == sudamChampion.id) "Campeón Copa Sudamericana 2026" else "Campeón Copa Libertadores 2026",
                    team2 = m.awayTeam,
                    team2Seed = if (m.awayTeam.id == sudamChampion.id) "Campeón Copa Sudamericana 2026" else "Campeón Copa Libertadores 2026",
                    venue = venueStr,
                    officialBadge = "Supercopa CONMEBOL",
                    match = m,
                    onClick = { onMatchClick(m) }
                )
            }
        } else {
            val singleRecopa = recopaMatches.firstOrNull()
            val team1 = singleRecopa?.homeTeam?.takeIf { !com.example.worldcup2026.data.util.KnockoutCalculator.isPlaceholderTeam(it) } ?: sudamChampion
            val team2 = singleRecopa?.awayTeam?.takeIf { !com.example.worldcup2026.data.util.KnockoutCalculator.isPlaceholderTeam(it) } ?: libChampion
            val venueText = listOfNotNull(
                singleRecopa?.stadium?.takeIf { it.isNotBlank() },
                singleRecopa?.city?.takeIf { it.isNotBlank() }
            ).joinToString(" · ").ifBlank { "Ida y Vuelta · Estadios de ambos campeones" }
            item {
                CopaFinalCard(
                    title = "RECOPA SUDAMERICANA",
                    subTitle = "Campeón Copa Sudamericana vs. Campeón Copa Libertadores",
                    team1 = team1,
                    team1Seed = "Campeón Copa Sudamericana 2026",
                    team2 = team2,
                    team2Seed = if (libChampion != null) "Campeón Copa Libertadores 2026" else libPendingSeed,
                    venue = venueText,
                    officialBadge = "Supercopa CONMEBOL",
                    match = singleRecopa,
                    onClick = { if (singleRecopa != null) onMatchClick(singleRecopa) }
                )
            }
        }
    }
}

@Composable
fun TournamentFixtureView(
    matches: List<Match>,
    tournamentId: Int = 5,
    isLigaProfesional: Boolean = false,
    teamsByGroup: Map<String, List<Team>> = emptyMap(),
    annualStandings: List<AnnualStandingDto> = emptyList(),
    allMatches: List<Match> = emptyList(),
    globalMatches: List<Match> = allMatches,
    onMatchClick: (Match) -> Unit = {}
) {
    if (matches.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = "No hay partidos registrados para este torneo",
                color = Color.White.copy(alpha = 0.6f),
                style = MaterialTheme.typography.bodyMedium
            )
        }
        return
    }

    val isCopaArgentina = remember(tournamentId, matches) {
        tournamentId == 6 || (matches.isNotEmpty() && matches.all { (it.tournament_id ?: 6) == 6 })
    }

    val isFederalA = remember(tournamentId, matches) {
        tournamentId == 15 || (matches.isNotEmpty() && matches.all { (it.tournament_id ?: 0) == 15 })
    }

    val isPrimeraB = remember(tournamentId, matches) {
        tournamentId == 8 || (matches.isNotEmpty() && matches.all { (it.tournament_id ?: 0) == 8 })
    }

    val isLibertadores = remember(tournamentId, matches) {
        tournamentId == 3 || (matches.isNotEmpty() && matches.all { (it.tournament_id ?: 0) == 3 })
    }

    val isSudamericana = remember(tournamentId, matches) {
        tournamentId == 4 || (matches.isNotEmpty() && matches.all { (it.tournament_id ?: 0) == 4 })
    }

    val isAmistosos = remember(tournamentId, matches) {
        tournamentId in listOf(14, 19, 21) || (matches.isNotEmpty() && matches.all { (it.tournament_id ?: 0) in listOf(14, 19, 21) })
    }

    // Procesamos e inferimos las fechas reales de los partidos
    val processedMatches = remember(matches) {
        assignInferredMatchdays(matches)
    }

    // Agrupamos por Matchday / Fecha ordenado
    val matchdaysGrouped = remember(processedMatches) {
        processedMatches.groupBy { it.matchday ?: 1 }.toSortedMap()
    }

    val isClausuraPeriod = remember(matchdaysGrouped) {
        java.time.LocalDate.now().monthValue >= 7 ||
            matchdaysGrouped.keys.any { it in 16..30 && matchdaysGrouped[it]?.any { m -> m.status.equals("Finished", ignoreCase = true) || m.status.equals("LIVE", ignoreCase = true) } == true }
    }
    val poBase = if (isClausuraPeriod) 200 else 100

    val hasCompleteOctavos = remember(matchdaysGrouped, isLigaProfesional, poBase) {
        isLigaProfesional && (matchdaysGrouped[poBase + 1]?.size ?: 0) >= 8
    }
    val hasCompleteCuartos = remember(matchdaysGrouped, isLigaProfesional, poBase) {
        isLigaProfesional && (matchdaysGrouped[poBase + 2]?.size ?: 0) >= 4
    }
    val hasCompleteSemis = remember(matchdaysGrouped, isLigaProfesional, poBase) {
        isLigaProfesional && (matchdaysGrouped[poBase + 3]?.size ?: 0) >= 2
    }
    val hasCompleteFinal = remember(matchdaysGrouped, isLigaProfesional, poBase) {
        isLigaProfesional && matchdaysGrouped[poBase + 4]?.any {
            !com.example.worldcup2026.data.util.KnockoutCalculator.isPlaceholderTeam(it.homeTeam) &&
                !com.example.worldcup2026.data.util.KnockoutCalculator.isPlaceholderTeam(it.awayTeam)
        } == true
    }

    val matchdaysList = remember(
        matchdaysGrouped,
        isCopaArgentina,
        isLigaProfesional,
        hasCompleteOctavos,
        hasCompleteCuartos,
        hasCompleteSemis,
        hasCompleteFinal
    ) {
        when {
            isCopaArgentina -> listOf(1, 2, 3, 4, 5, 6)
            isLigaProfesional -> matchdaysGrouped.keys.filter { md ->
                when (md) {
                    in 1..30 -> true
                    101, 201 -> (matchdaysGrouped[md]?.size ?: 0) >= 8
                    102, 202 -> (matchdaysGrouped[md]?.size ?: 0) >= 4
                    103, 203 -> (matchdaysGrouped[md]?.size ?: 0) >= 2
                    104, 204 -> matchdaysGrouped[md]?.any {
                        !com.example.worldcup2026.data.util.KnockoutCalculator.isPlaceholderTeam(it.homeTeam) &&
                            !com.example.worldcup2026.data.util.KnockoutCalculator.isPlaceholderTeam(it.awayTeam)
                    } == true
                    else -> false
                }
            }
            else -> matchdaysGrouped.keys.toList()
        }
    }
    val knockoutTabs = remember(
        isLigaProfesional,
        isLibertadores,
        isSudamericana,
        hasCompleteOctavos,
        hasCompleteCuartos,
        hasCompleteSemis,
        hasCompleteFinal
    ) {
        // Códigos UI 901..906 para evitar colisión con matchdays reales de Playoffs Apertura (101..104)
        when {
            isLigaProfesional -> listOfNotNull(
                if (!hasCompleteOctavos) 901 to "OCTAVOS" else null,
                if (!hasCompleteCuartos) 902 to "CUARTOS" else null,
                if (!hasCompleteSemis) 903 to "SEMIFINAL" else null,
                if (!hasCompleteFinal) 904 to "FINAL" else null,
                905 to "COPAS Y FINALES"
            )
            isLibertadores || isSudamericana -> listOf(
                906 to "COPAS Y FINALES"
            )
            else -> emptyList()
        }
    }
    
    // Auto-detectar la fecha actual o próxima más relevante según fecha real de calendario
    val defaultMatchday = remember(processedMatches, matchdaysList) {
        val todayStr = java.time.LocalDate.now().toString()
        // 1. Partido en vivo
        val liveMatch = processedMatches.firstOrNull { 
            it.status.uppercase() in listOf("LIVE", "HALFTIME", "ENTREETIEMPO", "PAUSA", "PAUSE") 
        }
        if (liveMatch?.matchday != null && liveMatch.matchday in matchdaysList) {
            return@remember liveMatch.matchday
        }
        // 2. Buscar por fecha: encontrar el primer matchday que tenga partidos con fecha >= hoy (ej: septiembre 2026 -> Fecha 8)
        val upcomingMatch = processedMatches.filter {
            val d = it.date ?: ""
            d.length >= 10 && d.substring(0, 10) >= todayStr
        }.minByOrNull { it.date ?: "9999" }
        
        if (upcomingMatch?.matchday != null && upcomingMatch.matchday in matchdaysList) {
            return@remember upcomingMatch.matchday
        }
        
        // 3. Si no hay partidos futuros, buscar la fecha más reciente jugada
        val latestPastMatch = processedMatches.filter {
            val d = it.date ?: ""
            d.length >= 10
        }.maxByOrNull { it.date ?: "" }
        
        if (latestPastMatch?.matchday != null && latestPastMatch.matchday in matchdaysList) {
            return@remember latestPastMatch.matchday
        }

        matchdaysList.firstOrNull() ?: 1
    }

    var selectedMatchday by remember(processedMatches, defaultMatchday) {
        mutableStateOf(defaultMatchday)
    }

    LaunchedEffect(defaultMatchday) {
        selectedMatchday = defaultMatchday
    }

    val listState = rememberLazyListState()

    // Auto-scroll del selector horizontal al chip de la fecha actual
    LaunchedEffect(selectedMatchday, matchdaysList) {
        val index = matchdaysList.indexOf(selectedMatchday)
        if (index >= 0) {
            try {
                listState.animateScrollToItem((index - 1).coerceAtLeast(0))
            } catch (e: Exception) {
                // Ignore scroll exceptions
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Selector horizontal de Fechas / Jornadas
        if (matchdaysList.size > 1 || knockoutTabs.isNotEmpty()) {
            LazyRow(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(matchdaysList) { md ->
                    val isSelected = md == selectedMatchday
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            com.example.worldcup2026.data.util.SoundManager.playTic()
                            selectedMatchday = md
                        },
                        label = {
                            Text(
                                text = when {
                                    isCopaArgentina -> getCopaArgentinaStageName(md)
                                    isFederalA -> getFederalAStageName(md)
                                    isPrimeraB -> getPrimeraBStageName(md)
                                    isLibertadores -> getLibertadoresStageName(md)
                                    isSudamericana -> getSudamericanaStageName(md)
                                    isLigaProfesional -> getLigaProfesionalStageName(md)
                                    isAmistosos -> "Jornada $md"
                                    else -> "Fecha $md"
                                },
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Black else FontWeight.Normal,
                                color = if (isSelected) Color.Black else Color.White.copy(alpha = 0.8f)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFFFFC107),
                            containerColor = Color.White.copy(alpha = 0.08f)
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.height(28.dp)
                    )
                }

                if (knockoutTabs.isNotEmpty()) {
                    items(knockoutTabs) { (code, label) ->
                        val isSelected = selectedMatchday == code
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                com.example.worldcup2026.data.util.SoundManager.playTic()
                                selectedMatchday = code
                            },
                            label = {
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Black else FontWeight.Bold,
                                    color = if (isSelected) Color.Black else Color(0xFF00E5FF)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFF00E5FF),
                                containerColor = Color(0xFF00E5FF).copy(alpha = 0.12f)
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(28.dp)
                        )
                    }
                }
            }
        }

        if (selectedMatchday in 901..904) {
            val rondaName = when (selectedMatchday) {
                901 -> "OCTAVOS"
                902 -> "CUARTOS"
                903 -> "SEMIFINAL"
                904 -> "FINAL"
                else -> "OCTAVOS"
            }
            LigaPlayoffsView(
                ronda = rondaName,
                teamsByGroup = teamsByGroup,
                matches = allMatches,
                isClausuraPlayoffs = isClausuraPeriod,
                onMatchClick = onMatchClick
            )
        } else if (selectedMatchday == 905) {
            LigaCopasYFinalesView(
                matches = globalMatches,
                teamsByGroup = teamsByGroup,
                annualStandings = annualStandings,
                onMatchClick = onMatchClick
            )
        } else if (selectedMatchday == 906) {
            ConmebolCopasYFinalesView(
                allMatches = globalMatches,
                onMatchClick = onMatchClick
            )
        } else {
            // Barra de navegación de Fecha y estado
            val currentIndex = matchdaysList.indexOf(selectedMatchday)
            val matchesForSelectedMatchday = remember(processedMatches, selectedMatchday, matchdaysGrouped, isCopaArgentina) {
                val baseList = matchdaysGrouped[selectedMatchday] ?: if (isCopaArgentina) emptyList() else processedMatches
                baseList.sortedBy { it.date ?: "" }
            }

            val hasLiveInMatchday = matchesForSelectedMatchday.any { 
                it.status.uppercase() in listOf("LIVE", "HALFTIME", "PAUSA", "PAUSE") 
            }
            val allFinished = matchesForSelectedMatchday.isNotEmpty() && matchesForSelectedMatchday.all { 
                !it.isFutureMatch() && it.status.uppercase() in listOf("FINISHED", "FT", "FINALIZADO") 
            }
            val stageBaseTitle = when {
                isCopaArgentina -> getCopaArgentinaStageName(selectedMatchday).uppercase()
                isFederalA -> getFederalAStageName(selectedMatchday).uppercase()
                isPrimeraB -> getPrimeraBStageName(selectedMatchday).uppercase()
                isLibertadores -> getLibertadoresStageName(selectedMatchday).uppercase()
                isSudamericana -> getSudamericanaStageName(selectedMatchday).uppercase()
                isLigaProfesional -> getLigaProfesionalStageName(selectedMatchday).uppercase()
                isAmistosos -> "AMISTOSOS · JORNADA $selectedMatchday"
                else -> "FECHA $selectedMatchday"
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            if (currentIndex > 0) {
                                com.example.worldcup2026.data.util.SoundManager.playTic()
                                selectedMatchday = matchdaysList[currentIndex - 1]
                            }
                        },
                        enabled = currentIndex > 0,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChevronLeft,
                            contentDescription = "Fecha anterior",
                            tint = if (currentIndex > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Text(
                        text = when {
                            hasLiveInMatchday -> "🔴 $stageBaseTitle · EN JUEGO"
                            allFinished -> "🏁 $stageBaseTitle · FINALIZADA"
                            selectedMatchday == defaultMatchday -> "⭐ $stageBaseTitle · ACTUAL"
                            else -> stageBaseTitle
                        },
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        color = when {
                            hasLiveInMatchday -> Color(0xFFE53935)
                            selectedMatchday == defaultMatchday -> Color(0xFFFFD700)
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                    )

                    IconButton(
                        onClick = {
                            if (currentIndex < matchdaysList.size - 1) {
                                com.example.worldcup2026.data.util.SoundManager.playTic()
                                selectedMatchday = matchdaysList[currentIndex + 1]
                            }
                        },
                        enabled = currentIndex < matchdaysList.size - 1,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "Fecha siguiente",
                            tint = if (currentIndex < matchdaysList.size - 1) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if ((matchesForSelectedMatchday.isEmpty() || selectedMatchday == 6) && isCopaArgentina) {
                val semiMatches = matches.filter { it.matchday == 5 }.sortedWith(compareBy({ it.date ?: "" }, { it.id }))
                val semiWinners = semiMatches.mapNotNull { com.example.worldcup2026.data.util.KnockoutCalculator.getWinner(it) }
                val finalMatch = matchesForSelectedMatchday.firstOrNull()
                val rawHome = finalMatch?.homeTeam?.takeIf { !com.example.worldcup2026.data.util.KnockoutCalculator.isPlaceholderTeam(it) }
                val rawAway = finalMatch?.awayTeam?.takeIf { !com.example.worldcup2026.data.util.KnockoutCalculator.isPlaceholderTeam(it) }
                val team1 = rawHome ?: semiWinners.getOrNull(0)
                val team2 = rawAway ?: semiWinners.firstOrNull { it.id != team1?.id } ?: semiWinners.getOrNull(1)
                val team1Seed = semiMatches.getOrNull(0)?.let { "Ganador Semifinal 1 (${it.homeTeam.name} vs. ${it.awayTeam.name})" } ?: "Ganador Semifinal 1"
                val team2Seed = semiMatches.getOrNull(1)?.let { "Ganador Semifinal 2 (${it.homeTeam.name} vs. ${it.awayTeam.name})" } ?: "Ganador Semifinal 2"
                val venueText = listOfNotNull(
                    finalMatch?.stadium?.takeIf { it.isNotBlank() },
                    finalMatch?.city?.takeIf { it.isNotBlank() }
                ).joinToString(" · ").ifBlank { "Sede Neutral (A confirmar)" }
                val dateSuffix = finalMatch?.date?.take(10)?.takeIf { it.isNotBlank() }?.let { " - $it" } ?: ""

                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    contentPadding = PaddingValues(bottom = 80.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        val caYear = finalMatch?.date?.take(4)?.takeIf { it.length == 4 && it.all(Char::isDigit) } ?: "2027"
                        CopaFinalCard(
                            title = "GRAN FINAL · COPA ARGENTINA $caYear",
                            subTitle = "Definición a partido único en sede neutral",
                            team1 = team1,
                            team1Seed = team1?.name ?: team1Seed,
                            team2 = team2,
                            team2Seed = team2?.name ?: team2Seed,
                            venue = venueText + dateSuffix,
                            officialBadge = "Final Copa Argentina",
                            match = finalMatch,
                            onClick = { finalMatch?.let(onMatchClick) }
                        )
                    }
                    if (finalMatch != null) {
                        item {
                            FixtureMatchCard(
                                match = finalMatch,
                                allMatches = matches,
                                onClick = { onMatchClick(finalMatch) }
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 80.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(matchesForSelectedMatchday) { match ->
                        FixtureMatchCard(
                            match = match,
                            allMatches = matches,
                            onClick = { onMatchClick(match) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FixtureMatchCard(
    match: Match,
    allMatches: List<Match> = emptyList(),
    onClick: () -> Unit = {}
) {
    val isLive = match.isMatchLive()
    val isFinished = !match.isFutureMatch() && match.status.uppercase() in listOf("FINISHED", "FT", "FINALIZADO")
    val playoffCtx = remember(match, allMatches) {
        com.example.worldcup2026.data.util.PlayoffRulesEngine.resolve(match, allMatches)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                com.example.worldcup2026.data.util.SoundManager.playTic()
                onClick()
            },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = if (isLive) androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE53935)) else androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            // Cabecera: Fecha / Estado
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = match.date ?: "",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium
                )
                
                Surface(
                    color = when {
                        isLive -> Color(0xFFE53935).copy(alpha = 0.2f)
                        isFinished -> MaterialTheme.colorScheme.surfaceVariant
                        else -> Color(0xFFFFC107).copy(alpha = 0.15f)
                    },
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = when {
                            isLive -> "🔴 EN VIVO"
                            isFinished -> "FINALIZADO"
                            else -> "PROGRAMADO"
                        },
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            isLive -> Color(0xFFE53935)
                            isFinished -> MaterialTheme.colorScheme.onSurfaceVariant
                            else -> Color(0xFFFFC107)
                        },
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Fila de Partido (Local vs Visitante)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Local
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        text = match.homeTeam.name,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    if (!match.homeTeam.flagUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = match.homeTeam.flagUrl,
                            contentDescription = match.homeTeam.name,
                            modifier = Modifier.size(24.dp),
                            contentScale = ContentScale.Fit
                        )
                    }
                }

                // Resultado / Marcador
                Box(
                    modifier = Modifier
                        .padding(horizontal = 10.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isFinished || isLive) {
                        val scoreText = if (match.homePenalties != null && match.awayPenalties != null) {
                            "${match.homeScore ?: 0} - ${match.awayScore ?: 0} (${match.homePenalties}-${match.awayPenalties} pen.)"
                        } else {
                            "${match.homeScore ?: 0} - ${match.awayScore ?: 0}"
                        }
                        Text(
                            text = scoreText,
                            fontSize = if (match.homePenalties != null && match.awayPenalties != null) 11.sp else 13.sp,
                            fontWeight = FontWeight.Black,
                            color = if (isLive) Color(0xFFE53935) else Color(0xFFFFC107)
                        )
                    } else {
                        Text(
                            text = "vs",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Visitante
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Start
                ) {
                    if (!match.awayTeam.flagUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = match.awayTeam.flagUrl,
                            contentDescription = match.awayTeam.name,
                            modifier = Modifier.size(24.dp),
                            contentScale = ContentScale.Fit
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = match.awayTeam.name,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Start,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (playoffCtx != null) {
                val legTag = when {
                    playoffCtx.tieFormat == "TWO_LEGS" && playoffCtx.legNumber == 1 -> "IDA"
                    playoffCtx.tieFormat == "TWO_LEGS" && playoffCtx.legNumber == 2 -> "VUELTA"
                    playoffCtx.tieFormat == "TWO_LEGS" -> "IDA/VUELTA"
                    else -> "ÚNICO"
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color(0xFFFFD700).copy(alpha = 0.14f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = legTag,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFFFFD700),
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                    if (playoffCtx.shortBadge.isNotBlank()) {
                        Text(
                            text = playoffCtx.shortBadge,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFCE93D8),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    if (playoffCtx.legNumber == 2 && playoffCtx.aggregateHome != null && playoffCtx.aggregateAway != null) {
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            text = "Global ${playoffCtx.aggregateHome} - ${playoffCtx.aggregateAway}",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF80DEEA)
                        )
                    }
                }
            }

            if (!isFinished) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFFFD700).copy(alpha = 0.12f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "⚡ Toca acá para cargar pronóstico / votar en el Prode",
                        color = Color(0xFFFFD700),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
