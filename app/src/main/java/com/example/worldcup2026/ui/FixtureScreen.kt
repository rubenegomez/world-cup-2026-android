package com.example.worldcup2026.ui

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.worldcup2026.data.model.*
import com.example.worldcup2026.data.model.Team
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.ExperimentalFoundationApi
import kotlinx.coroutines.launch

private var savedPredictionsCount = 0

fun isKnockoutMatch(match: Match): Boolean {
    return com.example.worldcup2026.data.util.PlayoffRulesEngine.isKnockoutMatch(match)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FixtureScreen(
    matches: List<Match>,
    onScoreChange: (Int, Int?, Int?) -> Unit,
    onPenaltiesChange: (Int, Int?, Int?) -> Unit = { _, _, _ -> },
    onStatusChange: (Int, String) -> Unit = { _, _ -> },
    onShowVipStats: (Match) -> Unit = {},
    onPredictionChange: (Int, String?, Int?, Int?, Int?, Int?) -> Unit = { _, _, _, _, _, _ -> },
    showAds: Boolean = true,
    onToggleComodin: ((Int) -> Unit)? = null,
    favoriteTeamNames: Set<String> = emptySet(),
    onTeamUpdated: (() -> Unit)? = null
) {
    val isWorldCup = remember(matches) { matches.any { it.id <= 104 } }
    val tabs = remember(isWorldCup) {
        if (isWorldCup) {
            listOf("POR DÍA", "POR GRUPO", "ELIMINACIÓN")
        } else {
            listOf("POR DÍA", "POR GRUPO")
        }
    }
    
    // Determinar la pestaña inicial según la fecha del sistema
    val initialPage = remember(matches, isWorldCup) {
        try {
            if (isWorldCup) {
                val today = java.time.LocalDate.now()
                val startOfKnockouts = java.time.LocalDate.of(2026, 6, 27) // Primer partido de eliminación directa
                if (today.isAfter(startOfKnockouts) || today.isEqual(startOfKnockouts)) {
                    2 // Pestaña ELIMINACIÓN
                } else {
                    0 // Pestaña POR DÍA
                }
            } else {
                0
            }
        } catch (e: Exception) {
            0
        }
    }
    
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { tabs.size })
    val coroutineScope = rememberCoroutineScope()
    val selectedTab = pagerState.currentPage

    Column(modifier = Modifier.fillMaxSize()) {
        CountdownBanner(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = Color.Transparent,
            contentColor = Color.White,
            indicator = { tabPositions ->
                if (selectedTab < tabPositions.size) {
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            divider = {}
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { 
                        com.example.worldcup2026.data.util.SoundManager.playTic()
                        coroutineScope.launch { pagerState.animateScrollToPage(index) } 
                    },
                    text = { 
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal,
                            color = if (selectedTab == index) Color.White else Color.White.copy(alpha = 0.6f)
                        ) 
                    }
                )
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f)
        ) { page ->
            when (page) {
                0 -> DayFilteredFixture(matches, onScoreChange, onPenaltiesChange, onStatusChange, onShowVipStats, onPredictionChange, showAds, onToggleComodin, favoriteTeamNames, onTeamUpdated = onTeamUpdated)
                1 -> GroupFilteredFixture(matches, onScoreChange, onPenaltiesChange, onStatusChange, onShowVipStats, onPredictionChange, showAds, onToggleComodin, onTeamUpdated = onTeamUpdated)
                2 -> if (isWorldCup) {
                    KnockoutBracket(matches, onScoreChange, onPenaltiesChange, onStatusChange, onShowVipStats, onPredictionChange, showAds, onToggleComodin, onTeamUpdated = onTeamUpdated)
                }
            }
        }
    }
}

@Composable
fun KnockoutBracket(
    matches: List<Match>,
    onScoreChange: (Int, Int?, Int?) -> Unit,
    onPenaltiesChange: (Int, Int?, Int?) -> Unit,
    onStatusChange: (Int, String) -> Unit,
    onShowVipStats: (Match) -> Unit,
    onPredictionChange: (Int, String?, Int?, Int?, Int?, Int?) -> Unit,
    showAds: Boolean,
    onToggleComodin: ((Int) -> Unit)? = null,
    onTeamUpdated: (() -> Unit)? = null
) {
    val rounds = remember { com.example.worldcup2026.data.util.TournamentConfig.KNOCKOUT_ROUNDS.map { it.name } }
    var selectedRound by remember(rounds) { mutableStateOf(rounds.firstOrNull() ?: "") }
    
    val roundMatches = remember(matches, selectedRound) {
        matches.filter { match ->
            val config = com.example.worldcup2026.data.util.TournamentConfig.KNOCKOUT_ROUNDS.find { it.name == selectedRound }
            if (config != null) {
                match.id in config.startId..config.endId
            } else {
                false
            }
        }.sortedBy { it.date ?: "" }
    }

    val roundDates = remember(roundMatches) {
        roundMatches.map { match ->
            val safeDate = match.date ?: ""
            val parts = safeDate.split(" ")
            if (parts.isNotEmpty()) parts[0] else safeDate
        }.distinct().sortedBy { it }
    }

    var selectedRoundDate by remember(roundDates) { 
        mutableStateOf(roundDates.firstOrNull() ?: "") 
    }

    val filteredMatches = remember(roundMatches, selectedRoundDate) {
        roundMatches.filter { (it.date ?: "").startsWith(selectedRoundDate) }
    }

    Column {
        ScrollableTabRow(
            selectedTabIndex = rounds.indexOf(selectedRound),
            edgePadding = 16.dp,
            containerColor = Color.White.copy(alpha = 0.05f),
            divider = {},
            indicator = {}
        ) {
            rounds.forEach { round ->
                Tab(
                    selected = selectedRound == round,
                    onClick = { selectedRound = round },
                    text = {
                        Text(
                            text = round, 
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selectedRound == round) Color.White else Color.White.copy(alpha = 0.5f)
                        )
                    }
                )
            }
        }

        if (roundDates.size > 1) {
            val subListState = rememberLazyListState()
            
            LaunchedEffect(roundDates) {
                val todayStr = try {
                    java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd"))
                } catch (e: Exception) {
                    ""
                }
                val index = roundDates.indexOf(todayStr)
                if (index >= 0) {
                    selectedRoundDate = todayStr
                    subListState.scrollToItem(index)
                }
            }

            LazyRow(
                state = subListState,
                modifier = Modifier.padding(vertical = 12.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(roundDates) { date ->
                    val (formattedDate, dayName) = remember(date) { formatChipDate(date) }
                    FilterChip(
                        selected = selectedRoundDate == date,
                        onClick = { selectedRoundDate = date },
                        label = {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(vertical = 2.dp)) {
                                Text(text = formattedDate, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                if (dayName.isNotEmpty()) {
                                    Text(text = dayName, color = Color.White.copy(alpha = 0.6f), fontSize = 9.sp)
                                }
                            }
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            containerColor = Color.White.copy(alpha = 0.08f)
                        ),
                        border = null,
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }
        } else {
            Spacer(modifier = Modifier.height(8.dp))
        }

        if (filteredMatches.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No hay partidos programados para esta fecha", color = Color.White.copy(alpha = 0.5f))
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemsIndexed(filteredMatches) { index, match ->
                    MatchCard(match, onScoreChange, onPenaltiesChange, onStatusChange, onShowVipStats, onPredictionChange, allMatches = matches, onToggleComodin = onToggleComodin, onTeamUpdated = onTeamUpdated, showAds = showAds)
                }
            }
        }
    }
}

fun formatChipDate(dateStr: String): Pair<String, String> {
    try {
        val localDate = java.time.LocalDate.parse(dateStr)
        val dayFormatter = java.time.format.DateTimeFormatter.ofPattern("dd/MM")
        val formattedDate = localDate.format(dayFormatter)
        
        val dayOfWeek = localDate.dayOfWeek
        val dayName = when (dayOfWeek) {
            java.time.DayOfWeek.MONDAY -> "Lunes"
            java.time.DayOfWeek.TUESDAY -> "Martes"
            java.time.DayOfWeek.WEDNESDAY -> "Miércoles"
            java.time.DayOfWeek.THURSDAY -> "Jueves"
            java.time.DayOfWeek.FRIDAY -> "Viernes"
            java.time.DayOfWeek.SATURDAY -> "Sábado"
            java.time.DayOfWeek.SUNDAY -> "Domingo"
        }
        return Pair(formattedDate, dayName)
    } catch (e: Exception) {
        return Pair(dateStr, "")
    }
}

@Composable
fun DayFilteredFixture(
    matches: List<Match>, 
    onScoreChange: (Int, Int?, Int?) -> Unit, 
    onPenaltiesChange: (Int, Int?, Int?) -> Unit,
    onStatusChange: (Int, String) -> Unit,
    onShowVipStats: (Match) -> Unit,
    onPredictionChange: (Int, String?, Int?, Int?, Int?, Int?) -> Unit,
    showAds: Boolean,
    onToggleComodin: ((Int) -> Unit)? = null,
    favoriteTeamNames: Set<String> = emptySet(),
    onTeamUpdated: (() -> Unit)? = null
) {
    val isWorldCup = remember(matches) { matches.any { it.id <= 104 } }
    val isCopaArgentinaOnly = remember(matches) {
        matches.isNotEmpty() && matches.all { it.tournament_id == 6 }
    }
    val isFederalAOnly = remember(matches) {
        matches.isNotEmpty() && matches.all { it.tournament_id == 15 }
    }
    val isPrimeraBOnly = remember(matches) {
        matches.isNotEmpty() && matches.all { it.tournament_id == 8 }
    }
    val isPrimeraNacionalOnly = remember(matches) {
        matches.isNotEmpty() && matches.all { it.tournament_id == 7 }
    }
    val isLibertadoresOnly = remember(matches) {
        matches.isNotEmpty() && matches.all { it.tournament_id == 3 }
    }
    val isSudamericanaOnly = remember(matches) {
        matches.isNotEmpty() && matches.all { it.tournament_id == 4 }
    }
    val isLigaProfesionalOnly = remember(matches) {
        matches.isNotEmpty() && matches.all { it.tournament_id == 5 }
    }
    val isCupOrFriendly = remember(matches, isCopaArgentinaOnly, isLibertadoresOnly, isSudamericanaOnly) { 
        !isCopaArgentinaOnly && !isLibertadoresOnly && !isSudamericanaOnly && matches.any { it.tournament_id in listOf(6, 14, 27) } 
    }
    val matchdays = remember(matches, isCupOrFriendly, isCopaArgentinaOnly, isLigaProfesionalOnly) {
        if (isCopaArgentinaOnly) listOf(1, 2, 3, 4, 5, 6)
        else if (isLigaProfesionalOnly) {
            // LPF 2027: 1..15 Apertura, 16..30 Clausura, 101..104 Playoffs Ap., 201..204 Playoffs Cl.
            matches.mapNotNull { it.matchday }.filter { it in 1..30 || it in 101..104 || it in 201..204 }.distinct().sorted()
        }
        else if (isCupOrFriendly) emptyList()
        else matches.mapNotNull { it.matchday }.filter { it > 0 && it < 100 }.distinct().sorted()
    }
    
    val defaultMatchday = remember(matchdays, matches) {
        val active = matches.firstOrNull { 
            val st = it.status.uppercase()
            val hasScores = it.homeScore != null && it.awayScore != null
            (st == "LIVE" || (st == "SCHEDULED" && !hasScores) || st == "HALFTIME") && it.matchday != null && it.matchday in matchdays
        }?.matchday
        active ?: matchdays.lastOrNull()
    }

    var selectedMatchday by remember(matchdays) { mutableStateOf<Int?>(if (matchdays.size > 1) defaultMatchday else null) }

    val dates = matches.filter { if (isWorldCup) it.id <= 72 else true }
        .map { 
            val safeDate = it.date ?: ""
            val parts = safeDate.split(" ")
            if (parts.isNotEmpty()) parts[0] else safeDate
        }
        .distinct()
        .sortedBy { it }
    
    val todayStr = remember {
        try {
            val localDate = java.time.LocalDate.now()
            val formatter = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd")
            localDate.format(formatter)
        } catch (e: Exception) {
            ""
        }
    }

    val initialDate = remember(dates, matches) {
        val todayMatch = dates.find { it == todayStr }
        if (todayMatch != null) {
            todayMatch
        } else {
            // Buscar el partido más cercano a hoy (próximo partido programado o último jugado)
            val upcomingDate = dates.firstOrNull { it >= todayStr }
            upcomingDate ?: (dates.lastOrNull() ?: "")
        }
    }
    
    var selectedDate by remember { mutableStateOf(initialDate) }
    var searchQuery by remember { mutableStateOf("") }
    var filterLiveOnly by remember { mutableStateOf(false) }

    val filteredMatches = matches
        .filter { match ->
            if (selectedMatchday != null) {
                match.matchday == selectedMatchday
            } else {
                (match.date ?: "").startsWith(selectedDate) && (if (isWorldCup) match.id <= 72 else true)
            }
        }
        .filter { match ->
            val statusUpper = match.status.uppercase()
            val isLive = statusUpper in listOf("LIVE", "HALFTIME", "ENTREETIEMPO", "PAUSA", "PAUSE")
            val matchesLive = if (filterLiveOnly) isLive else true
            val matchesSearch = if (searchQuery.isNotBlank()) {
                match.homeTeam.name.contains(searchQuery, ignoreCase = true) ||
                match.awayTeam.name.contains(searchQuery, ignoreCase = true)
            } else true
            matchesLive && matchesSearch
        }
        .sortedWith(
            compareByDescending<Match> { it.status != "Scheduled" }
                .thenByDescending { (it.homeScore ?: -1) + (it.awayScore ?: -1) }
        )
        .distinctBy { "${normalizeTeamName(it.homeTeam.name).lowercase()}_vs_${normalizeTeamName(it.awayTeam.name).lowercase()}" }
        .sortedWith(
            compareByDescending<Match> { it.homeTeam.name in favoriteTeamNames || it.awayTeam.name in favoriteTeamNames }
                .thenByDescending { it.status.uppercase() in listOf("LIVE", "HALFTIME", "ENTREETIEMPO", "PAUSA", "PAUSE") }
                .thenBy { it.status.uppercase() == "FINISHED" }
                .thenBy { it.date ?: "" }
        )

    val listState = rememberLazyListState()

    LaunchedEffect(initialDate, dates) {
        val index = dates.indexOf(initialDate)
        if (index >= 0) {
            listState.scrollToItem(index)
        }
    }

    Column {
        // Barra de Búsqueda y Filtro En Vivo
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Buscar equipo...", fontSize = 12.sp, color = Color.White.copy(alpha = 0.5f)) },
                modifier = Modifier.weight(1f).height(46.dp),
                shape = RoundedCornerShape(12.dp),
                singleLine = true,
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color.White.copy(alpha = 0.5f), modifier = Modifier.size(18.dp)) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                    focusedContainerColor = Color.White.copy(alpha = 0.05f),
                    unfocusedContainerColor = Color.White.copy(alpha = 0.05f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                )
            )

            FilterChip(
                selected = filterLiveOnly,
                onClick = { filterLiveOnly = !filterLiveOnly },
                label = { Text("🔴 En Vivo", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (filterLiveOnly) Color.White else Color.White.copy(alpha = 0.7f)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Color(0xFFE53935),
                    containerColor = Color.White.copy(alpha = 0.1f)
                ),
                border = null,
                shape = RoundedCornerShape(12.dp)
            )
        }

        // Carrusel de Fechas / Jornadas si el torneo tiene fechas numeradas
        if (matchdays.size > 1) {
            LazyRow(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item {
                    FilterChip(
                        selected = selectedMatchday == null,
                        onClick = { 
                            com.example.worldcup2026.data.util.SoundManager.playTic()
                            selectedMatchday = null 
                        },
                        label = { Text("Por Día", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (selectedMatchday == null) Color.White else Color.White.copy(alpha = 0.7f)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            containerColor = Color(0xFF1E2536)
                        ),
                        border = androidx.compose.foundation.BorderStroke(0.5.dp, Color.White.copy(alpha = 0.15f)),
                        shape = RoundedCornerShape(10.dp)
                    )
                }
                items(matchdays) { mDay ->
                    val isSelected = selectedMatchday == mDay
                    val hasLive = matches.any { it.matchday == mDay && it.status.uppercase() in listOf("LIVE", "HALFTIME", "PAUSA") }
                    FilterChip(
                        selected = isSelected,
                        onClick = { 
                            com.example.worldcup2026.data.util.SoundManager.playTic()
                            selectedMatchday = mDay 
                        },
                        label = { 
                            val chipLabel = when {
                                matches.isNotEmpty() && matches.all { it.tournament_id == 99 } -> when (mDay) {
                                    1 -> "Final · Ida"
                                    2 -> "Final · Vuelta"
                                    3 -> "Desempate"
                                    else -> "Partido $mDay"
                                }
                                isCopaArgentinaOnly -> getCopaArgentinaStageName(mDay)
                                isFederalAOnly -> getFederalAStageName(mDay)
                                isPrimeraBOnly -> getPrimeraBStageName(mDay)
                                isPrimeraNacionalOnly -> getPrimeraNacionalStageName(mDay)
                                isLibertadoresOnly -> getLibertadoresStageName(mDay)
                                isSudamericanaOnly -> getSudamericanaStageName(mDay)
                                isLigaProfesionalOnly || matches.any { it.tournament_id == 5 && it.matchday == mDay } -> when (mDay) {
                                    in 1..15 -> "Ap. F$mDay"
                                    in 16..30 -> "Cl. F${mDay - 15}"
                                    101 -> "Ap. Octavos"
                                    102 -> "Ap. Cuartos"
                                    103 -> "Ap. Semi"
                                    104 -> "Ap. Final"
                                    201 -> "Cl. Octavos"
                                    202 -> "Cl. Cuartos"
                                    203 -> "Cl. Semi"
                                    204 -> "Cl. Final"
                                    105 -> "Supercopa"
                                    else -> "Fecha $mDay"
                                }
                                else -> "Fecha $mDay"
                            }
                            Text(
                                text = chipLabel + (if (hasLive) " 🔴" else ""), 
                                fontSize = 11.sp, 
                                fontWeight = if (isSelected) FontWeight.Black else FontWeight.Bold,
                                color = if (isSelected) Color(0xFF10141E) else Color.White
                            ) 
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFFFFD700),
                            containerColor = Color(0xFF1E2536)
                        ),
                        border = androidx.compose.foundation.BorderStroke(
                            0.5.dp, 
                            if (isSelected) Color(0xFFFFD700) else Color.White.copy(alpha = 0.15f)
                        ),
                        shape = RoundedCornerShape(10.dp)
                    )
                }
            }
        }

        // Si se eligió la vista Por Día (o si no hay matchdays)
        if (selectedMatchday == null) {
            LazyRow(
                state = listState,
                modifier = Modifier.padding(vertical = 8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(dates) { date ->
                    val (formattedDate, dayName) = remember(date) { formatChipDate(date) }
                    FilterChip(
                        selected = selectedDate == date, 
                        onClick = { 
                            com.example.worldcup2026.data.util.SoundManager.playTic()
                            selectedDate = date 
                        }, 
                        label = { 
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(vertical = 2.dp)) {
                                Text(text = formattedDate, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                if (dayName.isNotEmpty()) {
                                    Text(text = dayName, color = Color.White.copy(alpha = 0.6f), fontSize = 9.sp)
                                }
                            }
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            containerColor = Color.White.copy(alpha = 0.1f)
                        ),
                        border = FilterChipDefaults.filterChipBorder(borderColor = Color.White.copy(alpha = 0.2f), enabled = true, selected = selectedDate == date)
                    )
                }
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(filteredMatches) { index, match ->
                MatchCard(match, onScoreChange, onPenaltiesChange, onStatusChange, onShowVipStats, onPredictionChange, allMatches = matches, onToggleComodin = onToggleComodin, favoriteTeamNames = favoriteTeamNames, onTeamUpdated = onTeamUpdated, showAds = showAds)
            }
        }
    }
}

@Composable
fun GroupFilteredFixture(
    matches: List<Match>, 
    onScoreChange: (Int, Int?, Int?) -> Unit, 
    onPenaltiesChange: (Int, Int?, Int?) -> Unit,
    onStatusChange: (Int, String) -> Unit,
    onShowVipStats: (Match) -> Unit,
    onPredictionChange: (Int, String?, Int?, Int?, Int?, Int?) -> Unit,
    showAds: Boolean,
    onToggleComodin: ((Int) -> Unit)? = null,
    onTeamUpdated: (() -> Unit)? = null
) {
    val isWorldCup = remember(matches) { matches.any { it.id <= 104 } }
    val groups = matches.filter { if (isWorldCup) it.id <= 72 else true }.map { it.homeTeam.group }.distinct().sorted()
    var selectedGroup by remember { mutableStateOf(if (groups.isNotEmpty()) groups.first() else "") }
    val filteredMatches = matches.filter { it.homeTeam.group == selectedGroup && (if (isWorldCup) it.id <= 72 else true) }

    Column {
        LazyRow(
            modifier = Modifier.padding(vertical = 12.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(groups) { group ->
                FilterChip(
                    selected = selectedGroup == group, 
                    onClick = { selectedGroup = group }, 
                    label = { Text("GRUPO $group", color = if (selectedGroup == group) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    border = FilterChipDefaults.filterChipBorder(borderColor = MaterialTheme.colorScheme.outlineVariant, enabled = true, selected = selectedGroup == group)
                )
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(filteredMatches) { match ->
                MatchCard(match, onScoreChange, onPenaltiesChange, onStatusChange, onShowVipStats, onPredictionChange, allMatches = matches, onToggleComodin = onToggleComodin, onTeamUpdated = onTeamUpdated, showAds = showAds)
            }
        }
    }
}

@Composable
fun MatchCard(
    match: Match, 
    onScoreChange: (Int, Int?, Int?) -> Unit, 
    onPenaltiesChange: (Int, Int?, Int?) -> Unit,
    onStatusChange: (Int, String) -> Unit,
    onShowVipStats: (Match) -> Unit,
    onPredictionChange: (Int, String?, Int?, Int?, Int?, Int?) -> Unit,
    onNavigateToTournament: ((Int) -> Unit)? = null,
    tournamentName: String? = null,
    allMatches: List<Match> = emptyList(),
    onToggleComodin: ((Int) -> Unit)? = null,
    favoriteTeamNames: Set<String> = emptySet(),
    onTeamUpdated: (() -> Unit)? = null,
    onDeleteMatch: (() -> Unit)? = null,
    showAds: Boolean = true
) {
    var showTeamStats by remember { mutableStateOf(false) }
    var showGameRules by remember { mutableStateOf(false) }
    var showPlayoffRuleDetail by remember { mutableStateOf(false) }
    var isEditingProde by remember { mutableStateOf(false) }
    var editingTeamTarget by remember { mutableStateOf<Team?>(null) }
    val isAdmin = com.example.worldcup2026.data.api.AuthManager.isAdmin()

    val rawStatusUpper = match.status.uppercase()
    val hasFav = match.homeTeam.name in favoriteTeamNames || match.awayTeam.name in favoriteTeamNames

    val parsedStartDate = remember(match.date) {
        try {
            if (!match.date.isNullOrBlank()) {
                if (match.date.contains("T")) {
                    java.time.LocalDateTime.parse(match.date.take(19))
                } else if (match.date.length >= 16) {
                    java.time.LocalDateTime.parse(match.date.take(16), java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
                } else null
            } else null
        } catch (e: Exception) {
            null
        }
    }

    val isFutureMatch = remember(match.date) {
        match.isFutureMatch()
    }

    val isMatchStartedByTime = remember(parsedStartDate, isFutureMatch) {
        !isFutureMatch && parsedStartDate != null && parsedStartDate.isBefore(java.time.LocalDateTime.now())
    }

    val isMatchFinishedByTime = remember(parsedStartDate, isFutureMatch) {
        !isFutureMatch && parsedStartDate != null && parsedStartDate.plusMinutes(135).isBefore(java.time.LocalDateTime.now())
    }

    val hasScores = !isFutureMatch && match.homeScore != null && match.awayScore != null

    // Estado respetando la base de datos o dinámico
    val statusUpper = remember(rawStatusUpper, isFutureMatch, isMatchStartedByTime, isMatchFinishedByTime, match.homeScore, match.awayScore) {
        when {
            rawStatusUpper in listOf("POSTP", "POSTERGADO", "SUSPENDED", "SUSPENDIDO", "CANCELLED", "CANCELADO") -> "SUSPENDED"
            isFutureMatch -> "SCHEDULED"
            rawStatusUpper in listOf("FINISHED", "FINALIZADO", "FT", "FINAL", "TERMINADO") -> "FINISHED"
            rawStatusUpper in listOf("LIVE", "HALFTIME", "ENTREETIEMPO", "PAUSA", "PAUSE", "EN VIVO", "1T", "2T", "ET", "PENALES") -> "LIVE"
            isMatchFinishedByTime -> "FINISHED"
            isMatchStartedByTime -> "LIVE"
            hasScores -> "FINISHED"
            else -> "SCHEDULED"
        }
    }

    val isLive = statusUpper == "LIVE"
    val matchHasStarted = statusUpper != "SCHEDULED"
    
    val infiniteTransition = rememberInfiniteTransition()
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.15f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    // Motor centralizado de reglas de playoffs (backend + fallback offline)
    val playoffCtx = remember(match, allMatches) {
        com.example.worldcup2026.data.util.PlayoffRulesEngine.resolve(match, allMatches)
    }
    val isKnockout = playoffCtx != null
    val isFinished = statusUpper == "FINISHED"
    val homePen = match.homePenalties
    val awayPen = match.awayPenalties
    val homeSc = match.homeScore
    val awaySc = match.awayScore

    val isHomeQualified = isFinished && isKnockout && playoffCtx?.qualifiedTeamId != null && playoffCtx.qualifiedTeamId == match.homeTeam.id
    val isAwayQualified = isFinished && isKnockout && playoffCtx?.qualifiedTeamId != null && playoffCtx.qualifiedTeamId == match.awayTeam.id
    val hasPenalties = homePen != null || awayPen != null

    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(
            width = if (isLive) 1.5.dp else if (hasFav) 1.2.dp else 1.dp,
            color = if (isLive) Color.Red.copy(alpha = pulseAlpha) else if (hasFav) Color(0xFFFFD700).copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val stageLabel = when (match.tournament_id) {
                6 -> { // Copa Argentina
                    val mDay = match.matchday
                    if (mDay != null && mDay in 1..6) {
                        when (mDay) {
                            1 -> "32avos"
                            2 -> "16avos"
                            3 -> "Octavos"
                            4 -> "Cuartos"
                            5 -> "Semifinal"
                            6 -> "Final"
                            else -> "Cuartos"
                        }
                    } else if (!match.date.isNullOrBlank()) {
                        val dtStr = match.date.take(10)
                        when {
                            dtStr <= "2026-05-31" -> "32avos"
                            dtStr <= "2026-07-31" -> "16avos"
                            dtStr <= "2026-09-07" -> "Octavos"
                            dtStr <= "2026-10-15" -> "Cuartos"
                            dtStr <= "2026-11-15" -> "Semifinal"
                            else -> "Final"
                        }
                    } else "Cuartos"
                }
                3 -> { // Copa Libertadores
                    val mDay = match.matchday
                    if (mDay != null && mDay > 0) {
                        when (mDay) {
                            1 -> "Fase Previa 1"
                            2 -> "Fase Previa 2"
                            3 -> "Fase Previa 3"
                            in 4..9 -> "Grupos · F${mDay - 3}"
                            10 -> "Octavos"
                            11 -> "Cuartos"
                            12 -> "Semifinal"
                            13 -> "Final"
                            else -> getLibertadoresStageName(mDay)
                        }
                    } else if (!match.date.isNullOrBlank()) {
                        val dtStr = match.date.take(10)
                        when {
                            dtStr <= "2026-06-30" -> "Fase de Grupos"
                            dtStr <= "2026-08-31" -> "Octavos"
                            dtStr <= "2026-09-30" -> "Cuartos"
                            dtStr <= "2026-10-31" -> "Semifinal"
                            else -> "Final"
                        }
                    } else "Cuartos"
                }
                4 -> { // Copa Sudamericana
                    val mDay = match.matchday
                    if (mDay != null && mDay > 0) {
                        when (mDay) {
                            1 -> "Primera Fase"
                            in 2..7 -> "Grupos · F${mDay - 1}"
                            8 -> "Play-off Octavos"
                            9 -> "Octavos"
                            10 -> "Cuartos"
                            11 -> "Semifinal"
                            12 -> "Final"
                            else -> getSudamericanaStageName(mDay)
                        }
                    } else if (!match.date.isNullOrBlank()) {
                        val dtStr = match.date.take(10)
                        when {
                            dtStr <= "2026-06-30" -> "Fase de Grupos"
                            dtStr <= "2026-08-31" -> "Octavos"
                            dtStr <= "2026-09-30" -> "Cuartos"
                            dtStr <= "2026-10-31" -> "Semifinal"
                            else -> "Final"
                        }
                    } else "Cuartos"
                }
                33 -> { // Recopa Sudamericana
                    when (match.matchday) {
                        1 -> "Final · Ida"
                        2 -> "Final · Vuelta"
                        else -> "Final · Recopa"
                    }
                }
                1 -> { // Mundial 2026
                    when (match.id) {
                        in 73..88 -> "Dieciseisavos"
                        in 89..96 -> "Octavos"
                        in 97..100 -> "Cuartos"
                        101, 102 -> "Semifinal"
                        103 -> "3º Puesto"
                        104 -> "Final"
                        else -> {
                            val f = if (match.id in 1..72) ((match.id - 1) / 16 + 1) else (match.matchday ?: 1)
                            val g = if (match.homeTeam.group.isNotBlank() && match.homeTeam.group.length <= 2) " · Gr. ${match.homeTeam.group}" else ""
                            "Fecha $f$g"
                        }
                    }
                }
                5 -> { // Liga Profesional 2027
                    val isSupercopa = match.matchday == 105 || match.city?.contains("Supercopa", ignoreCase = true) == true || match.stadium?.contains("Supercopa", ignoreCase = true) == true
                    when {
                        isSupercopa -> "Final"
                        match.matchday in 1..15 -> "Apertura · Fecha ${match.matchday}"
                        match.matchday in 16..30 -> "Clausura · Fecha ${(match.matchday ?: 16) - 15}"
                        match.matchday == 101 -> "Playoffs Ap. · Octavos"
                        match.matchday == 102 -> "Playoffs Ap. · Cuartos"
                        match.matchday == 103 -> "Playoffs Ap. · Semifinal"
                        match.matchday == 104 -> "Playoffs Ap. · Final"
                        match.matchday == 201 -> "Playoffs Cl. · Octavos"
                        match.matchday == 202 -> "Playoffs Cl. · Cuartos"
                        match.matchday == 203 -> "Playoffs Cl. · Semifinal"
                        match.matchday == 204 -> "Playoffs Cl. · Final"
                        match.matchday != null && match.matchday > 0 -> "Fecha ${match.matchday}"
                        else -> ""
                    }
                }
                7 -> { // Primera Nacional
                    if (match.matchday != null && match.matchday > 0) {
                        getPrimeraNacionalStageName(match.matchday)
                    } else if (!match.date.isNullOrBlank() && match.date.length >= 10) {
                        val dtStr = match.date.substring(0, 10)
                        when {
                            dtStr <= "2026-08-16" -> "Fecha 26"
                            dtStr in "2026-08-17".."2026-08-24" -> "Fecha 27"
                            dtStr in "2026-08-25".."2026-08-31" -> "Fecha 28"
                            dtStr in "2026-09-01".."2026-09-07" -> "Fecha 29"
                            dtStr in "2026-09-08".."2026-09-14" -> "Fecha 30"
                            dtStr in "2026-09-15".."2026-09-21" -> "Fecha 31"
                            dtStr in "2026-09-22".."2026-09-28" -> "Fecha 32"
                            dtStr in "2026-09-29".."2026-10-05" -> "Fecha 33"
                            dtStr in "2026-10-06".."2026-10-12" -> "Fecha 34"
                            dtStr >= "2026-11-20" -> "Reducido"
                            else -> "Fecha 30"
                        }
                    } else "Fecha 30"
                }
                8 -> { // Primera B Metropolitana
                    if (match.matchday != null && match.matchday > 0) {
                        getPrimeraBStageName(match.matchday)
                    } else if (!match.date.isNullOrBlank() && match.date.length >= 10) {
                        val dtStr = match.date.substring(0, 10)
                        when {
                            dtStr <= "2026-08-20" -> "Fecha 33"
                            dtStr in "2026-08-21".."2026-08-31" -> "Fecha 34"
                            dtStr in "2026-09-01".."2026-09-08" -> "Fecha 35"
                            dtStr in "2026-09-09".."2026-09-22" -> "Fecha 36"
                            dtStr in "2026-09-23".."2026-09-30" -> "Fecha 37"
                            dtStr in "2026-10-01".."2026-10-08" -> "Fecha 38"
                            else -> "Fecha 36"
                        }
                    } else "Fecha 36"
                }
                15 -> { // Torneo Federal A
                    if (match.matchday != null && match.matchday > 0) {
                        getFederalAStageName(match.matchday)
                    } else if (!match.date.isNullOrBlank() && match.date.length >= 10) {
                        val dtStr = match.date.substring(0, 10)
                        when {
                            dtStr <= "2026-08-24" -> "Fecha 6"
                            dtStr in "2026-08-25".."2026-08-31" -> "Fecha 7"
                            dtStr in "2026-09-01".."2026-09-08" -> "Fecha 8"
                            dtStr in "2026-09-09".."2026-09-22" -> "Fecha 9"
                            dtStr in "2026-09-23".."2026-09-30" -> "Fecha 10"
                            else -> "Fecha 9"
                        }
                    } else "Fecha 9"
                }
                27 -> "Final · Supercopa Internacional"
                99 -> {
                    val grp = match.homeTeam.group.ifBlank { match.awayTeam.group }.trim()
                    val leg = when (match.matchday) {
                        1 -> "Ida"
                        2 -> "Vuelta"
                        3 -> "Desempate"
                        else -> ""
                    }
                    when {
                        grp.isNotBlank() && leg.isNotBlank() -> "$grp · $leg"
                        leg.isNotBlank() -> "Final · $leg"
                        grp.isNotBlank() -> grp
                        else -> ""
                    }
                }
                13 -> { // Promocional Amateur
                    val isZonaB = match.homeTeam.group.contains("B", ignoreCase = true) || match.awayTeam.group.contains("B", ignoreCase = true)
                    if (match.matchday != null && match.matchday > 0) {
                        "Fecha ${match.matchday} · ${if (isZonaB) "Zona B" else "Zona A"}"
                    } else if (!match.date.isNullOrBlank() && match.date.length >= 10) {
                        val dtStr = match.date.substring(0, 10)
                        if (isZonaB) {
                            val f = if (dtStr <= "2026-08-20") 15 else 16
                            "Fecha $f · Zona B"
                        } else {
                            val f = if (dtStr <= "2026-08-20") 12 else 13
                            "Fecha $f · Zona A"
                        }
                    } else "Fecha 12"
                }
                else -> {
                    if (match.matchday != null && match.matchday > 0) "Fecha ${match.matchday}" else ""
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    if (!tournamentName.isNullOrBlank()) {
                        val isSupercopa = match.matchday == 105 || match.city?.contains("Supercopa", ignoreCase = true) == true || match.stadium?.contains("Supercopa", ignoreCase = true) == true
                        val cleanTournamentName = when {
                            isSupercopa -> "Supercopa Argentina"
                            match.tournament_id == 33 || tournamentName.contains("Recopa", ignoreCase = true) -> "Recopa Sudamericana"
                            tournamentName.contains("B Metropolitana", ignoreCase = true) -> "B Metropolitana"
                            tournamentName.contains("Liga Profesional", ignoreCase = true) -> "Liga Profesional"
                            tournamentName.contains("Primera Nacional", ignoreCase = true) -> "Primera Nacional"
                            tournamentName.contains("Federal A", ignoreCase = true) -> "Federal A"
                            tournamentName.contains("Libertadores", ignoreCase = true) -> "Libertadores"
                            tournamentName.contains("Sudamericana", ignoreCase = true) -> "Sudamericana"
                            tournamentName.contains("Copa Argentina", ignoreCase = true) -> "Copa Argentina"
                            tournamentName.contains("Supercopa", ignoreCase = true) -> "Supercopa Inter."
                            else -> tournamentName
                        }
                        Text(
                            text = cleanTournamentName.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFFD700),
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (stageLabel.isNotBlank()) {
                            Text(
                                text = " · ${stageLabel.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Medium,
                                fontSize = 9.sp,
                                maxLines = 1
                            )
                        }

                    } else if (stageLabel.isNotBlank()) {
                        Text(
                            text = stageLabel.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium,
                            fontSize = 9.sp,
                            maxLines = 1
                        )
                    }
                }

                val isComodin = match.is_featured
                val canToggleComodin = !matchHasStarted && onToggleComodin != null

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    var showAdminDialog by remember { mutableStateOf(false) }

                    if (isAdmin) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                            modifier = Modifier.clickable {
                                com.example.worldcup2026.data.util.SoundManager.playTic()
                                showAdminDialog = true
                            }
                        ) {
                            Box(modifier = Modifier.padding(4.dp)) {
                                Icon(
                                    Icons.Default.Settings,
                                    contentDescription = "Ajustar Partido",
                                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }

                        if (showAdminDialog) {
                            AdminMatchDialog(
                                match = match,
                                onDismiss = { showAdminDialog = false },
                                onSave = { hScore, aScore, newStatus ->
                                    showAdminDialog = false
                                    onScoreChange(match.id, hScore, aScore)
                                    onStatusChange(match.id, newStatus)
                                },
                                onDeleteMatch = {
                                    showAdminDialog = false
                                    onDeleteMatch?.invoke()
                                },
                                onTeamUpdated = {
                                    onTeamUpdated?.invoke()
                                }
                            )
                        }

                        if (isAdmin && editingTeamTarget != null) {
                            AdminEditTeamDialog(
                                team = editingTeamTarget!!,
                                onDismiss = { editingTeamTarget = null },
                                onSuccess = {
                                    editingTeamTarget = null
                                    onTeamUpdated?.invoke()
                                }
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isComodin) Color(0xFFFFD700) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp, 
                            if (isComodin) Color(0xFFFFD700) else Color(0xFFFFD700).copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.clickable(enabled = canToggleComodin) {
                            com.example.worldcup2026.data.util.SoundManager.playTic()
                            onToggleComodin?.invoke(match.id)
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Star, 
                                contentDescription = "Comodín", 
                                tint = if (isComodin) Color.Black else Color(0xFFFFD700), 
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = if (isComodin) "COMODÍN x2" else "x2", 
                                color = if (isComodin) Color.Black else Color(0xFFFFD700), 
                                fontWeight = FontWeight.Black, 
                                fontSize = 9.sp
                            )
                        }
                    }
                }
            }

            if (playoffCtx != null) {
                val legPillLabel = when {
                    playoffCtx.tieFormat == "TWO_LEGS" && playoffCtx.legNumber == 1 -> "IDA"
                    playoffCtx.tieFormat == "TWO_LEGS" && playoffCtx.legNumber == 2 -> "VUELTA"
                    playoffCtx.tieFormat == "TWO_LEGS" -> "IDA Y VUELTA"
                    else -> "PARTIDO ÚNICO"
                }
                val ruleColor = when {
                    playoffCtx.extraTime -> Color(0xFFCE93D8)
                    playoffCtx.sportingAdvantage && !playoffCtx.penaltiesEnabled -> Color(0xFF81D4FA)
                    else -> Color(0xFFF48FB1)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.Start
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showPlayoffRuleDetail = !showPlayoffRuleDetail },
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFFFFD700).copy(alpha = 0.14f),
                            border = androidx.compose.foundation.BorderStroke(0.5.dp, Color(0xFFFFD700).copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = legPillLabel,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFFFFD700),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        if (playoffCtx.shortBadge.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = ruleColor.copy(alpha = 0.16f),
                                border = androidx.compose.foundation.BorderStroke(0.5.dp, ruleColor.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = playoffCtx.shortBadge,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ruleColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    if (showPlayoffRuleDetail && playoffCtx.summaryText.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.White.copy(alpha = 0.06f),
                            border = androidx.compose.foundation.BorderStroke(0.5.dp, ruleColor.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = playoffCtx.summaryText,
                                fontSize = 10.sp,
                                color = Color.White.copy(alpha = 0.85f),
                                lineHeight = 14.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                TeamMatchInfo(
                    team = match.homeTeam,
                    score = match.getDisplayHomeScore(),
                    penalties = if (hasPenalties) match.homePenalties else null,
                    isFavorite = match.homeTeam.name in favoriteTeamNames,
                    isQualified = isHomeQualified,
                    onEditTeam = if (isAdmin) { { editingTeamTarget = match.homeTeam } } else null
                )
                
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    when {
                        statusUpper == "SUSPENDED" || statusUpper.contains("POSTP") || statusUpper.contains("SUSPEND") || statusUpper.contains("CANCEL") -> {
                            Text(
                                text = "POSTERGADO / SUSPENDIDO",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFF9800),
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                            Text(
                                text = "VS",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)
                            )
                        }
                        statusUpper == "FINISHED" -> {
                            val finLabel = when {
                                playoffCtx?.resolutionMethod == "PENALTIES" || hasPenalties -> "FINALIZADO (PEN.)"
                                playoffCtx?.resolutionMethod == "EXTRA_TIME" -> "FINALIZADO (T.E.)"
                                else -> "FINALIZADO"
                            }
                            Text(
                                text = finLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF4CAF50),
                                fontWeight = FontWeight.Black,
                                fontSize = 10.5.sp,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                            Text(
                                text = "VS",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)
                            )
                        }
                        isLive -> {
                            Text(
                                text = "EN VIVO",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF4CAF50),
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                            MatchLiveStatusBadge(
                                statusUpper = rawStatusUpper,
                                clock = match.clock,
                                parsedStartDate = parsedStartDate,
                                allowExtraTime = playoffCtx?.canHaveExtraTimeNow == true
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "VS",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)
                            )
                        }
                        else -> {
                            MatchCountdownBadge(
                                parsedStartDate = parsedStartDate,
                                rawDate = match.date ?: ""
                            )
                            Text(
                                text = "VS",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)
                            )
                        }
                    }
                }
                
                TeamMatchInfo(
                    team = match.awayTeam,
                    score = match.getDisplayAwayScore(),
                    penalties = if (hasPenalties) match.awayPenalties else null,
                    isFavorite = match.awayTeam.name in favoriteTeamNames,
                    isQualified = isAwayQualified,
                    onEditTeam = if (isAdmin) { { editingTeamTarget = match.awayTeam } } else null
                )
            }

            if (playoffCtx?.tieFormat == "TWO_LEGS") {
                Spacer(modifier = Modifier.height(8.dp))
                when {
                    playoffCtx.legNumber == 2 && playoffCtx.aggregateHome != null && playoffCtx.aggregateAway != null -> {
                        val aggH = playoffCtx.aggregateHome
                        val aggA = playoffCtx.aggregateAway
                        val tieSuffix = if (aggH == aggA && !hasPenalties) {
                            when {
                                playoffCtx.canHaveExtraTimeNow -> " · Empate → Alargue 2×15'"
                                playoffCtx.canHavePenaltiesNow -> " · Empate → Penales"
                                playoffCtx.sportingAdvantage -> " · Empate → Ventaja Dep."
                                else -> ""
                            }
                        } else ""
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFF00E5FF).copy(alpha = 0.12f),
                            border = androidx.compose.foundation.BorderStroke(0.6.dp, Color(0xFF00E5FF).copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "GLOBAL: $aggH - $aggA$tieSuffix",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF80DEEA),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }
                    playoffCtx.legNumber == 1 -> {
                        Text(
                            text = "Partido de Ida · Define en la vuelta",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.6f)
                        )
                    }
                }
            }
 
            val hasLiveEvents = remember(match.events, match.scorers) {
                match.events.any { 
                    !it.contains("tanda de penales", ignoreCase = true) && 
                    !it.contains("[Penales]", ignoreCase = true) &&
                    !it.contains("upcoming", ignoreCase = true) &&
                    !it.contains("notification", ignoreCase = true)
                } || match.scorers.isNotEmpty()
            }

            if (hasLiveEvents) {
                // Tanto en vivo como finalizado: línea de tiempo completa con goles, tarjetas y cambios
                Spacer(modifier = Modifier.height(12.dp))
                MatchTimelineView(match = match)
            } else if (isFinished && match.scorers.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    match.scorers.forEach { scorerStr ->
                        val parsed = remember(scorerStr) { parseScorerString(scorerStr, match.homeTeam.name, match.awayTeam.name) }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Lado Local
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (parsed.isHome) {
                                    Text(
                                        text = parsed.detail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            
                            // Centro (Emoji Pelota)
                            Box(
                                modifier = Modifier.width(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("⚽", fontSize = 12.sp)
                            }
                            
                            // Lado Visitante
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                if (!parsed.isHome) {
                                    Text(
                                        text = parsed.detail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 11.sp,
                                        textAlign = TextAlign.End,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (isFinished || isLive) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = { onShowVipStats(match) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isLive) Color(0xFFE53935).copy(alpha = 0.35f) else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        contentColor = if (isLive) Color(0xFFFFD700) else MaterialTheme.colorScheme.onPrimaryContainer
                    )
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isLive) "ESTADÍSTICAS VIP (EN VIVO)" else "VER ESTADÍSTICAS VIP", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            }

            val hasPenaltiesData = match.homePenalties != null || match.awayPenalties != null || match.events.any { it.contains("penal", ignoreCase = true) }
            val isLivePenalties = match.status.uppercase() != "FINISHED" && 
                (match.clock?.lowercase()?.contains("penal") == true || match.status.uppercase() == "PENALES" || match.status.uppercase().contains("PENAL") || hasPenaltiesData)

            val showPenaltyShootout = (match.status.uppercase() == "FINISHED" && hasPenaltiesData) || isLivePenalties

            if (showPenaltyShootout) {
                val initialKicks = playoffCtx?.penaltyInitialKicks ?: 5
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.1f))
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "TANDA DE PENALES · $initialKicks + MUERTE SÚBITA",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFFFFD700),
                    letterSpacing = 0.8.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                
                val homeSequence = remember(match.events, match.homePenalties) {
                    val list = mutableListOf<Boolean>()
                    val penEvents = match.events.filter { it.contains("tanda de penales", ignoreCase = true) || it.contains("penales", ignoreCase = true) }
                    if (penEvents.isNotEmpty()) {
                        penEvents.forEach { ev ->
                            val cleanEv = ev.replace("[Penales]", "", ignoreCase = true)
                                .replace("[Tanda de penales]", "", ignoreCase = true)
                                .trim()
                            val firstAlphaIndex = cleanEv.indexOfFirst { it.isLetterOrDigit() }
                            val cleanPrefix = if (firstAlphaIndex != -1) cleanEv.substring(firstAlphaIndex) else cleanEv
                            val colonIdx = cleanPrefix.indexOf(':')
                            if (colonIdx != -1) {
                                val teamPart = cleanPrefix.substring(0, colonIdx).trim()
                                val isHome = teamPart.lowercase().contains(match.homeTeam.name.lowercase())
                                if (isHome) {
                                    list.add(!ev.contains("❌") && !ev.contains("errado", ignoreCase = true) && !ev.contains("fallado", ignoreCase = true))
                                }
                            }
                        }
                    }
                    if (list.isEmpty() && match.homePenalties != null) {
                        val scored = match.homePenalties
                        val total = if (scored >= initialKicks) scored + 1 else initialKicks
                        repeat(scored) { list.add(true) }
                        repeat(total - scored) { list.add(false) }
                        val seedRandom = java.util.Random(match.id.toLong() + 200)
                        list.shuffle(seedRandom)
                    }
                    list
                }

                val awaySequence = remember(match.events, match.awayPenalties) {
                    val list = mutableListOf<Boolean>()
                    val penEvents = match.events.filter { it.contains("tanda de penales", ignoreCase = true) || it.contains("penales", ignoreCase = true) }
                    if (penEvents.isNotEmpty()) {
                        penEvents.forEach { ev ->
                            val cleanEv = ev.replace("[Penales]", "", ignoreCase = true)
                                .replace("[Tanda de penales]", "", ignoreCase = true)
                                .trim()
                            val firstAlphaIndex = cleanEv.indexOfFirst { it.isLetterOrDigit() }
                            val cleanPrefix = if (firstAlphaIndex != -1) cleanEv.substring(firstAlphaIndex) else cleanEv
                            val colonIdx = cleanPrefix.indexOf(':')
                            if (colonIdx != -1) {
                                val teamPart = cleanPrefix.substring(0, colonIdx).trim()
                                val isAway = teamPart.lowercase().contains(match.awayTeam.name.lowercase())
                                if (isAway) {
                                    list.add(!ev.contains("❌") && !ev.contains("errado", ignoreCase = true) && !ev.contains("fallado", ignoreCase = true))
                                }
                            }
                        }
                    }
                    if (list.isEmpty() && match.awayPenalties != null) {
                        val scored = match.awayPenalties
                        val total = if (scored >= initialKicks) scored + 1 else initialKicks
                        repeat(scored) { list.add(true) }
                        repeat(total - scored) { list.add(false) }
                        val seedRandom = java.util.Random(match.id.toLong() + 300)
                        list.shuffle(seedRandom)
                    }
                    list
                }

                val homeSplit = remember(homeSequence, initialKicks) {
                    com.example.worldcup2026.data.util.PlayoffRulesEngine.splitPenaltySequence(homeSequence, initialKicks)
                }
                val awaySplit = remember(awaySequence, initialKicks) {
                    com.example.worldcup2026.data.util.PlayoffRulesEngine.splitPenaltySequence(awaySequence, initialKicks)
                }
                val hasSuddenDeath = homeSplit.suddenDeath.isNotEmpty() || awaySplit.suddenDeath.isNotEmpty()
                val penScrollState = androidx.compose.foundation.rememberScrollState()

                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    @Composable
                    fun PenaltyTeamRow(teamName: String, split: com.example.worldcup2026.data.util.PlayoffRulesEngine.SplitPenalties) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = teamName,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 12.sp,
                                modifier = Modifier.width(100.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .horizontalScroll(penScrollState),
                                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                split.regular.forEach { isGoal ->
                                    PenaltyBall(isGoal = isGoal)
                                }
                                repeat((initialKicks - split.regular.size).coerceAtLeast(0)) {
                                    PenaltyBall(isGoal = null)
                                }
                                if (hasSuddenDeath) {
                                    Box(
                                        modifier = Modifier
                                            .padding(horizontal = 3.dp)
                                            .width(1.dp)
                                            .height(18.dp)
                                            .background(Color(0xFFFFD700).copy(alpha = 0.5f))
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = Color(0xFFFFD700).copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = "MS",
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Black,
                                            color = Color(0xFFFFD700),
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                        )
                                    }
                                    split.suddenDeath.forEach { isGoal ->
                                        PenaltyBall(isGoal = isGoal)
                                    }
                                }
                            }
                        }
                    }

                    PenaltyTeamRow(match.homeTeam.name, homeSplit)
                    PenaltyTeamRow(match.awayTeam.name, awaySplit)
                }
            }

            // SECCIÓN PRODE (Predicción)
            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), thickness = 0.5.dp)
            Spacer(modifier = Modifier.height(12.dp))
            
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFFD700), modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("PRODE", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface)
                        
                        if (!matchHasStarted && isDoubleBet(match.predictedWinner, match.predictedHomeScore, match.predictedAwayScore)) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = Color(0xFFFFD700).copy(alpha = 0.2f)
                            ) {
                                Text(
                                    "DOBLE",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFFFFD700),
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    if (!matchHasStarted) {
                        Spacer(modifier = Modifier.width(8.dp))
                        if (!isEditingProde) {
                            Button(
                                onClick = { 
                                    com.example.worldcup2026.data.util.SoundManager.playTic()
                                    isEditingProde = true 
                                },
                                modifier = Modifier.height(28.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f), contentColor = MaterialTheme.colorScheme.onPrimaryContainer)
                            ) {
                                Text("EDITAR", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            val context = LocalContext.current
                            Button(
                                onClick = { 
                                    com.example.worldcup2026.data.util.SoundManager.playTic()
                                    isEditingProde = false
                                    onPredictionChange(
                                        match.id,
                                        match.predictedWinner,
                                        match.predictedHomeScore,
                                        match.predictedAwayScore,
                                        match.predictedHomePenalties,
                                        match.predictedAwayPenalties
                                    )

                                    // Lógica de Video Intercalado Adaptativo
                                    savedPredictionsCount++
                                    val totalInList = allMatches.size
                                    val shouldShowAd = if (totalInList <= 4) {
                                        savedPredictionsCount % 2 == 0
                                    } else {
                                        savedPredictionsCount % 3 == 0
                                    }

                                    if (showAds && shouldShowAd) {
                                        AdManager.showInterstitialAd(context) {}
                                    }
                                },
                                modifier = Modifier.height(28.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50), contentColor = Color.White)
                            ) {
                                Text("GUARDAR", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                
                if (!matchHasStarted) {
                    val currentPred = match.predictedWinner ?: ""
                    val isLSelected = currentPred.split(",").contains("L")
                    val isESelected = currentPred.split(",").contains("E")
                    val isVSelected = currentPred.split(",").contains("V")

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Fila 1: Pronóstico 1X2 y Ayuda
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PredictionChip(label = "L", selected = isLSelected, enabled = isEditingProde) {
                                    val nextWinner = toggleWinnerChip(match.predictedWinner, "L")
                                    onPredictionChange(match.id, nextWinner, match.predictedHomeScore, match.predictedAwayScore, match.predictedHomePenalties, match.predictedAwayPenalties)
                                }
                                PredictionChip(label = "E", selected = isESelected, enabled = isEditingProde) {
                                    val nextWinner = toggleWinnerChip(match.predictedWinner, "E")
                                    onPredictionChange(match.id, nextWinner, match.predictedHomeScore, match.predictedAwayScore, match.predictedHomePenalties, match.predictedAwayPenalties)
                                }
                                PredictionChip(label = "V", selected = isVSelected, enabled = isEditingProde) {
                                    val nextWinner = toggleWinnerChip(match.predictedWinner, "V")
                                    onPredictionChange(match.id, nextWinner, match.predictedHomeScore, match.predictedAwayScore, match.predictedHomePenalties, match.predictedAwayPenalties)
                                }
                            }
                            
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { 
                                        com.example.worldcup2026.data.util.SoundManager.playTic()
                                        showTeamStats = !showTeamStats 
                                        if (showTeamStats) showGameRules = false
                                    }, 
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Info, 
                                        contentDescription = "Estadísticas", 
                                        tint = if (showTeamStats) Color(0xFF64B5F6) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                    )
                                }
                                IconButton(
                                    onClick = { 
                                        com.example.worldcup2026.data.util.SoundManager.playTic()
                                        showGameRules = !showGameRules 
                                        if (showGameRules) showTeamStats = false
                                    }, 
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        Icons.Default.HelpOutline, 
                                        contentDescription = "Reglas", 
                                        tint = if (showGameRules) Color(0xFFFFC107) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                    )
                                }
                            }
                        }

                        // Fila 2: Selector de Goles (+ / -)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Goles:",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(end = 12.dp)
                            )
                            PredictionInput(
                                value = match.predictedHomeScore, 
                                enabled = isEditingProde,
                                onValueChange = { h -> 
                                    val a = if (h != null && match.predictedAwayScore == null) 0 else match.predictedAwayScore
                                    onPredictionChange(match.id, match.predictedWinner, h, a, match.predictedHomePenalties, match.predictedAwayPenalties) 
                                }
                            )
                            Text("   -   ", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            PredictionInput(
                                value = match.predictedAwayScore, 
                                enabled = isEditingProde,
                                onValueChange = { a -> 
                                    val h = if (a != null && match.predictedHomeScore == null) 0 else match.predictedHomeScore
                                    onPredictionChange(match.id, match.predictedWinner, h, a, match.predictedHomePenalties, match.predictedAwayPenalties) 
                                }
                            )
                        }
                    }
                    
                    if (showTeamStats) {
                        Spacer(modifier = Modifier.height(16.dp))
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                        MatchTeamStatsView(
                            match = match,
                            allMatches = allMatches,
                            isEditing = isEditingProde,
                            onApplyPrediction = { suggestedWinner, suggestedHomeScore, suggestedAwayScore ->
                                onPredictionChange(
                                    match.id,
                                    suggestedWinner,
                                    suggestedHomeScore ?: match.predictedHomeScore,
                                    suggestedAwayScore ?: match.predictedAwayScore,
                                    match.predictedHomePenalties,
                                    match.predictedAwayPenalties
                                )
                            }
                        )
                    }
                    if (showGameRules) {
                        Spacer(modifier = Modifier.height(16.dp))
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                        MatchRulesHelpView()
                    }
                } else {
                    val pointsData = remember(match.homeScore, match.awayScore, match.predictedWinner, match.predictedHomeScore, match.predictedAwayScore, match.homePenalties, match.awayPenalties) {
                        if (match.predictedWinner == null && match.predictedHomeScore == null && match.predictedAwayScore == null) {
                            0
                        } else {
                            val h = match.homeScore ?: 0
                            val a = match.awayScore ?: 0
                            
                            val realWinner = when {
                                isKnockoutMatch(match) && h == a -> {
                                    val hp = match.homePenalties ?: 0
                                    val ap = match.awayPenalties ?: 0
                                    if (hp > ap) "L" else if (hp < ap) "V" else "E"
                                }
                                h > a -> "L"
                                h < a -> "V"
                                else -> "E"
                            }
                            
                            val isDouble = (match.predictedWinner ?: "").split(",").filter { it.isNotBlank() }.size >= 2
                            val predictedSigns = (match.predictedWinner ?: "").split(",").map { s ->
                                when (s.trim()) {
                                    "home" -> "L"
                                    "away" -> "V"
                                    "draw" -> "E"
                                    else -> s.trim()
                                }
                            }.filter { it.isNotBlank() }.toSet()

                            val isWinnerHit = predictedSigns.contains(realWinner)
                            val signPoints = if (isWinnerHit) {
                                if (isDouble) 1 else 2
                            } else 0

                            val scorePoints = if (match.predictedHomeScore != null && match.predictedAwayScore != null &&
                                h == match.predictedHomeScore && a == match.predictedAwayScore) 3 else 0

                            val diffPoints = if (scorePoints == 0 && isWinnerHit && match.predictedHomeScore != null && match.predictedAwayScore != null) {
                                val diffReal = h - a
                                val diffPred = match.predictedHomeScore!! - match.predictedAwayScore!!
                                if (diffReal == diffPred) 2 else 0
                            } else 0

                            val rawTotal = signPoints + scorePoints + diffPoints
                            if (match.is_featured) rawTotal * 2 else rawTotal
                        }
                    }
                    
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (pointsData > 0) Color(0xFF4CAF50).copy(alpha = 0.15f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                RoundedCornerShape(12.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val displayWinner = when (match.predictedWinner) {
                                "home" -> "L"
                                "away" -> "V"
                                "draw" -> "E"
                                else -> match.predictedWinner ?: "-"
                            }
                            Text(
                                text = "Tu Pronóstico: $displayWinner (${match.predictedHomeScore ?: 0}-${match.predictedAwayScore ?: 0})",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f, fill = false).padding(end = 4.dp),
                                maxLines = 1
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (pointsData > 0) Color(0xFF4CAF50) else Color.Gray.copy(alpha = 0.3f)
                            ) {
                                Text(
                                    text = if (isLive) "⚡ EN VIVO: +$pointsData PTS" else if (pointsData > 0) "🏆 ¡+$pointsData PTS!" else "❌ 0 PTS",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            val showPredictionPenalties = !matchHasStarted &&
                com.example.worldcup2026.data.util.PlayoffRulesEngine.shouldShowPenaltyPrediction(match, allMatches)

            if (showPredictionPenalties) {
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "PRONÓSTICO TANDA DE PENALES (${playoffCtx?.penaltyInitialKicks ?: 5} + MUERTE SÚBITA)",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PredictionInput(
                        value = match.predictedHomePenalties,
                        enabled = isEditingProde,
                        onValueChange = { hp ->
                            onPredictionChange(match.id, match.predictedWinner, match.predictedHomeScore, match.predictedAwayScore, hp, match.predictedAwayPenalties)
                        }
                    )
                    Text("-", fontWeight = FontWeight.Bold, color = Color.White)
                    PredictionInput(
                        value = match.predictedAwayPenalties,
                        enabled = isEditingProde,
                        onValueChange = { ap ->
                            onPredictionChange(match.id, match.predictedWinner, match.predictedHomeScore, match.predictedAwayScore, match.predictedHomePenalties, ap)
                        }
                    )
                }
            }

            // Referencia sutil del Estadio / Sede Neutral al final de la tarjeta
            val safeStadium = match.stadium ?: ""
            val safeCity = match.city ?: ""
            val venueText = if (safeStadium.isNotEmpty() && safeCity.isNotEmpty()) {
                "$safeStadium - $safeCity"
            } else safeStadium.ifEmpty { safeCity }

            if (venueText.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "📍 ${venueText.uppercase()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (isHomeQualified || isAwayQualified) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF2196F3),
                        modifier = Modifier.size(6.dp)
                    ) {}
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Clasificado a la siguiente fase",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF90CAF9),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Botón Compartir Historia desde la Tarjeta
            var showStoryModal by remember { mutableStateOf(false) }

            if (showStoryModal) {
                val defaultEventType = when {
                    match.status.uppercase() == "FINISHED" -> StoryEventType.FINAL_PARTIDO
                    isLive -> StoryEventType.INICIO_PARTIDO
                    else -> StoryEventType.PREVIA
                }
                MatchStoryShareModal(
                    storyData = MatchStoryData(
                        match = match,
                        eventType = defaultEventType,
                        selectedTeam = match.homeTeam
                    ),
                    onDismiss = { showStoryModal = false }
                )
            }

            OutlinedButton(
                onClick = { showStoryModal = true },
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFFD700).copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFFD700)),
                modifier = Modifier.fillMaxWidth().height(36.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "PUBLICAR EN HISTORIAS",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.5.sp
                )
            }
        }
    }
}

@Composable
fun PenaltyCounter(score: Int, onScoreChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { if (score > 0) onScoreChange(score - 1) }, modifier = Modifier.size(24.dp)) {
            Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
        }
        Text(text = score.toString(), fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp), color = Color.White)
        IconButton(onClick = { onScoreChange(score + 1) }, modifier = Modifier.size(24.dp)) {
            Icon(Icons.Default.KeyboardArrowUp, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun TeamMatchInfo(
    team: Team, 
    score: Int?, 
    penalties: Int? = null, 
    isFavorite: Boolean = false,
    isQualified: Boolean = false,
    onEditTeam: (() -> Unit)? = null
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(100.dp)
            .clip(RoundedCornerShape(12.dp))
            .then(
                if (onEditTeam != null && com.example.worldcup2026.data.api.AuthManager.isAdmin()) {
                    Modifier.combinedClickable(
                        onClick = { onEditTeam() },
                        onLongClick = { onEditTeam() }
                    )
                } else Modifier
            )
            .padding(vertical = 4.dp)
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            val resolvedLogo = team.flagUrl.takeIf { !it.isNullOrBlank() }
                ?: com.example.worldcup2026.data.model.MasterTeamCatalog.findTeamLogo(team.name)
                ?: ""
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(resolvedLogo)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                modifier = Modifier.size(54.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant),
                contentScale = ContentScale.Crop
            )
            if (isFavorite) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFFFFD700),
                    modifier = Modifier.size(16.dp).offset(x = 2.dp, y = (-2).dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("⭐", fontSize = 8.sp)
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (isQualified) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF2196F3),
                    modifier = Modifier.size(7.dp).padding(end = 1.dp)
                ) {}
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = team.name, 
                style = MaterialTheme.typography.labelMedium, 
                fontWeight = if (isFavorite || isQualified) FontWeight.Black else FontWeight.ExtraBold, 
                maxLines = 1, 
                overflow = TextOverflow.Ellipsis, 
                color = if (isFavorite) Color(0xFFFFD700) else if (isQualified) Color(0xFF2196F3) else MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        val displayText = (score?.toString() ?: "0") + (if (penalties != null) " ($penalties)" else "")
        Text(text = displayText, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, modifier = Modifier.padding(horizontal = 8.dp), color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun PredictionInput(value: Int?, enabled: Boolean = true, onValueChange: (Int?) -> Unit) {
    val current = value ?: 0
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier
            .background(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(10.dp)
            )
            .border(
                width = 1.dp,
                color = if (value != null) Color(0xFFFFD700).copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                shape = RoundedCornerShape(10.dp)
            )
            .padding(horizontal = 4.dp, vertical = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled && value != null) 0.08f else 0.02f))
                .clickable(enabled = enabled && value != null) {
                    com.example.worldcup2026.data.util.SoundManager.playTic()
                    if (current > 0) {
                        onValueChange(current - 1)
                    } else {
                        onValueChange(null)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Remove,
                contentDescription = "Menos",
                tint = if (enabled && value != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f),
                modifier = Modifier.size(16.dp)
            )
        }

        Box(
            modifier = Modifier
                .widthIn(min = 28.dp)
                .padding(horizontal = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = value?.toString() ?: "-",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                fontSize = 17.sp,
                color = if (value != null) Color(0xFFFFD700) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                textAlign = TextAlign.Center
            )
        }

        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 0.08f else 0.02f))
                .clickable(enabled = enabled && (value == null || current < 20)) {
                    com.example.worldcup2026.data.util.SoundManager.playTic()
                    if (value == null) {
                        onValueChange(1)
                    } else if (current < 20) {
                        onValueChange(current + 1)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Más",
                tint = if (enabled && (value == null || current < 20)) Color(0xFFFFD700) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
fun PredictionChip(label: String, selected: Boolean, enabled: Boolean = true, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .size(36.dp)
            .clickable(enabled = enabled) { 
                com.example.worldcup2026.data.util.SoundManager.playTic()
                onClick() 
            },
        shape = CircleShape,
        color = if (selected) Color(0xFFFFD700) else MaterialTheme.colorScheme.surfaceVariant,
        border = androidx.compose.foundation.BorderStroke(
            1.dp, 
            if (selected) Color(0xFFFFD700) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
        ),
        shadowElevation = if (selected) 4.dp else 0.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Black,
                fontSize = 14.sp,
                color = if (selected) Color(0xFF10141E) else (if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
            )
        }
    }
}

fun isDoubleBet(predictedWinner: String?, homeScore: Int?, awayScore: Int?): Boolean {
    if (predictedWinner.isNullOrBlank()) {
        return false
    }
    val signs = predictedWinner.split(",").map { s ->
        when (s.trim()) {
            "home" -> "L"
            "away" -> "V"
            "draw" -> "E"
            else -> s.trim()
        }
    }.filter { it.isNotBlank() }
    
    // Apuesta Doble: Exclusivamente cuando se seleccionan 2 fichas (ej: L+V, L+E, E+V)
    return signs.size >= 2
}

fun toggleWinnerChip(currentWinner: String?, clickedOption: String): String? {
    if (currentWinner == null || currentWinner.isBlank()) return clickedOption
    val currentList = currentWinner.split(",").map { it.trim() }.filter { it.isNotBlank() }.toMutableList()
    if (currentList.contains(clickedOption)) {
        currentList.remove(clickedOption)
    } else {
        if (currentList.size < 2) {
            currentList.add(clickedOption)
        } else {
            currentList.removeAt(0)
            currentList.add(clickedOption)
        }
    }
    return if (currentList.isEmpty()) null else currentList.sorted().joinToString(",")
}

data class ParsedScorer(
    val team: String,
    val detail: String,
    val isHome: Boolean
)

fun parseScorerString(scorerStr: String, homeTeamName: String, awayTeamName: String = ""): ParsedScorer {
    try {
        var cleanStr = scorerStr.trim()
        if (cleanStr.startsWith("⚽")) {
            cleanStr = cleanStr.substring(1).trim()
        }
        val colonIdx = cleanStr.indexOf(':')
        if (colonIdx != -1) {
            val team = cleanStr.substring(0, colonIdx).trim()
            val detail = cleanStr.substring(colonIdx + 1).trim()
            val teamNorm = team.lowercase()
            val homeNorm = homeTeamName.lowercase()
            val awayNorm = awayTeamName.lowercase()
            
            val isHome = if (awayNorm.isNotEmpty() && (awayNorm == teamNorm || awayNorm.contains(teamNorm) || teamNorm.contains(awayNorm))) {
                false
            } else {
                homeNorm == teamNorm || homeNorm.contains(teamNorm) || teamNorm.contains(homeNorm)
            }
            return ParsedScorer(team, detail, isHome)
        }
    } catch (e: Exception) {
        // Fallback
    }
    return ParsedScorer("", scorerStr, true)
}

@Composable
fun MatchRulesHelpView() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text("Reglas del Prode y Puntos", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(2.dp))
        
        Text("• Apuesta de Signo (L, E, V):", style = MaterialTheme.typography.labelMedium, color = Color(0xFFFFC107), fontWeight = FontWeight.Bold)
        Text("   - Apuesta Simple: +2 PUNTOS al acertar (ej: L, E o V)", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f))
        Text("   - Apuesta Doble: +1 PUNTO al acertar (ej: L+E, E+V, L+V)", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f))
        
        Spacer(modifier = Modifier.height(2.dp))
        Text("• Goles y Diferencia de Gol:", style = MaterialTheme.typography.labelMedium, color = Color(0xFFFFC107), fontWeight = FontWeight.Bold)
        Text("   - Marcador Exacto: +3 PUNTOS al acertar los goles exactos (ej: 0-2)", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f))
        Text("   - Misma Diferencia de Gol: +2 PUNTOS al acertar ganador/empate si coincide la diferencia de goles pero no el marcador exacto (ej: pusiste 0-2 y terminó 1-3)", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f))
        
        Spacer(modifier = Modifier.height(2.dp))
        Text("• Comodín de la Fecha (⭐ x2):", style = MaterialTheme.typography.labelMedium, color = Color(0xFFFFD700), fontWeight = FontWeight.Bold)
        Text("   - ¡DUPLICA todo el puntaje obtenido en ese partido (hasta 10 pts)!", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f))
        Text("   - Se activa tocando la estrella ⭐ en la esquina superior del partido.", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f))

        Spacer(modifier = Modifier.height(2.dp))
        Text("• Totales Máximos Posibles por Partido:", style = MaterialTheme.typography.labelMedium, color = Color(0xFF4CAF50), fontWeight = FontWeight.Bold)
        Text("   - Simple (+2) + Misma Diferencia (+2): 4 PUNTOS (x2 Comodín = 8 Pts)", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f))
        Text("   - Simple (+2) + Marcador Exacto (+3): 5 PUNTOS (x2 Comodín = 10 Pts)", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f))
    }
}

private data class Tuple5<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)

data class FormMatchItem(
    val result: String, // "V", "E", "D"
    val isHome: Boolean,
    val opponentName: String,
    val scoreText: String,
    val date: String?
)

data class H2HMatchItem(
    val id: Int,
    val homeTeamName: String,
    val awayTeamName: String,
    val homeScore: Int,
    val awayScore: Int,
    val date: String?,
    val tournamentName: String?
)

data class TeamStandingOverview(
    val position: Int,
    val points: Int,
    val played: Int,
    val goalDifference: Int,
    val group: String? = null,
    val tournamentName: String = ""
)

data class SmartPredictionAnalysis(
    val homeProb: Int,
    val drawProb: Int,
    val awayProb: Int,
    val suggestedWinner: String,
    val suggestedLabel: String,
    val suggestedHomeScore: Int?,
    val suggestedAwayScore: Int?,
    val homeGeneralForm: List<String>,
    val awayGeneralForm: List<String>,
    val homeVenueForm: List<String>,
    val awayVenueForm: List<String>,
    val homeGeneralMatches: List<FormMatchItem> = emptyList(),
    val awayGeneralMatches: List<FormMatchItem> = emptyList(),
    val homeVenueMatches: List<FormMatchItem> = emptyList(),
    val awayVenueMatches: List<FormMatchItem> = emptyList(),
    val homeStanding: TeamStandingOverview? = null,
    val awayStanding: TeamStandingOverview? = null,
    val h2hSummary: String,
    val h2hHomeWins: Int = 0,
    val h2hDraws: Int = 0,
    val h2hAwayWins: Int = 0,
    val h2hMatches: List<H2HMatchItem> = emptyList(),
    val insightText: String
)

fun computeRealTeamFormDetails(teamName: String, allMatches: List<Match>, venueOnly: Boolean? = null): List<FormMatchItem> {
    if (teamName.isBlank() || allMatches.isEmpty()) return emptyList()
    val targetName = teamName.trim().lowercase()
    val finishedMatches = allMatches.filter { m ->
        val st = m.status.trim().uppercase()
        val isFin = st in listOf("FINISHED", "FINALIZADO", "FT", "FINAL") || m.status.equals("Finished", ignoreCase = true)
        val homeMatch = m.homeTeam.name.trim().lowercase() == targetName
        val awayMatch = m.awayTeam.name.trim().lowercase() == targetName
        isFin && when (venueOnly) {
            true -> homeMatch
            false -> awayMatch
            null -> (homeMatch || awayMatch)
        }
    }.sortedByDescending { it.date ?: "" }.take(if (venueOnly != null) 4 else 5)

    return finishedMatches.map { match ->
        val isHome = match.homeTeam.name.trim().lowercase() == targetName
        val hScore = match.homeScore ?: 0
        val aScore = match.awayScore ?: 0
        val res = when {
            hScore == aScore -> "E"
            (isHome && hScore > aScore) || (!isHome && aScore > hScore) -> "V"
            else -> "D"
        }
        val oppName = if (isHome) match.awayTeam.name else match.homeTeam.name
        FormMatchItem(
            result = res,
            isHome = isHome,
            opponentName = oppName,
            scoreText = "$hScore-$aScore",
            date = match.date
        )
    }
}

fun computeSmartPredictionAnalysis(match: Match, allMatches: List<Match>): SmartPredictionAnalysis {
    val homeName = match.homeTeam.name
    val awayName = match.awayTeam.name

    // 1. Forma Reciente General detallada (Últimos 5 partidos)
    val homeGeneralMatches = computeRealTeamFormDetails(homeName, allMatches, venueOnly = null)
    val awayGeneralMatches = computeRealTeamFormDetails(awayName, allMatches, venueOnly = null)
    val homeGeneral = homeGeneralMatches.map { it.result }
    val awayGeneral = awayGeneralMatches.map { it.result }

    // 2. Forma Específica por Condición (Últimos 4 partidos de local / visitante)
    val homeVenueMatches = computeRealTeamFormDetails(homeName, allMatches, venueOnly = true)
    val awayVenueMatches = computeRealTeamFormDetails(awayName, allMatches, venueOnly = false)
    val homeVenue = homeVenueMatches.map { it.result }
    val awayVenue = awayVenueMatches.map { it.result }

    // Pesos decrecientes para los últimos 5 partidos: [5, 4, 3, 2, 1]
    val weights = listOf(5, 4, 3, 2, 1)
    
    var homeGeneralPts = 0f
    homeGeneral.take(5).forEachIndexed { i, res ->
        val w = weights.getOrElse(i) { 1 }
        homeGeneralPts += (if (res == "V") 3f else if (res == "E") 1f else 0f) * w
    }

    var awayGeneralPts = 0f
    awayGeneral.take(5).forEachIndexed { i, res ->
        val w = weights.getOrElse(i) { 1 }
        awayGeneralPts += (if (res == "V") 3f else if (res == "E") 1f else 0f) * w
    }

    // Puntos por condición de local/visita (Últimos 4 partidos en casa/fuera)
    var homeVenueBonus = 0f
    homeVenue.take(4).forEach { res ->
        homeVenueBonus += (if (res == "V") 3f else if (res == "E") 1f else -1f) // Penaliza si pierde en casa
    }

    var awayVenueBonus = 0f
    awayVenue.take(4).forEach { res ->
        awayVenueBonus += (if (res == "V") 3.5f else if (res == "E") 1.5f else 0f) // Premia si suma de visitante
    }

    // 3. Historial H2H (Partidos finalizados de la base local + catálogo histórico oficial)
    val localH2H = allMatches.filter {
        val st = it.status.trim().uppercase()
        val isFin = st in listOf("FINISHED", "FINALIZADO", "FT", "FINAL") || it.status.equals("Finished", ignoreCase = true)
        isFin &&
        ((it.homeTeam.name.equals(homeName, ignoreCase = true) && it.awayTeam.name.equals(awayName, ignoreCase = true)) ||
         (it.homeTeam.name.equals(awayName, ignoreCase = true) && it.awayTeam.name.equals(homeName, ignoreCase = true)))
    }
    val catalogH2H = com.example.worldcup2026.data.model.HistoricalH2HCatalog.getHistoricalMatches(homeName, awayName)
    val h2h = (localH2H + catalogH2H)
        .distinctBy { "${it.date?.take(10)}_${it.homeTeam.name}_${it.awayTeam.name}" }
        .sortedByDescending { it.date ?: "" }
    var h2hHomePts = 0f
    var h2hAwayPts = 0f
    var h2hHomeWins = 0
    var h2hDraws = 0
    var h2hAwayWins = 0

    h2h.forEach { m ->
        val h = m.homeScore ?: 0
        val a = m.awayScore ?: 0
        val isTargetHome = m.homeTeam.name.equals(homeName, ignoreCase = true)
        when {
            h == a -> {
                h2hDraws++
                h2hHomePts += 1f
                h2hAwayPts += 1f
            }
            (isTargetHome && h > a) || (!isTargetHome && a > h) -> {
                h2hHomeWins++
                h2hHomePts += 3f
            }
            else -> {
                h2hAwayWins++
                h2hAwayPts += 3f
            }
        }
    }

    val h2hMatchesList = h2h.sortedByDescending { it.date ?: "" }.take(8).map { m ->
        val tName = m.tournament_id?.let { tid ->
            allTournaments.find { it.id == tid }?.name
        } ?: "Competición Oficial"
        H2HMatchItem(
            id = m.id,
            homeTeamName = m.homeTeam.name,
            awayTeamName = m.awayTeam.name,
            homeScore = m.homeScore ?: 0,
            awayScore = m.awayScore ?: 0,
            date = m.date?.take(10),
            tournamentName = tName
        )
    }

    // 4. Posiciones en el torneo ("Así llegan en el torneo")
    var homeStanding: TeamStandingOverview? = null
    var awayStanding: TeamStandingOverview? = null
    val tid = match.tournament_id
    if (tid != null) {
        val tName = allTournaments.find { it.id == tid }?.name ?: "Competición Oficial"
        val tMatches = allMatches.filter { it.tournament_id == tid }
        val teamsInT = tMatches.flatMap { listOf(it.homeTeam, it.awayTeam) }
            .filter { it.name.isNotBlank() }
            .distinctBy { it.name.trim().lowercase() }
        if (teamsInT.isNotEmpty()) {
            try {
                // Resolver el grupo o zona de cada equipo respetando el formato del torneo
                fun resolveTeamGroup(teamName: String, rawGroup: String?): String? {
                    if (!rawGroup.isNullOrBlank() && rawGroup != "Eliminación" && rawGroup != "TBD" && rawGroup != "Fase de Grupos") {
                        return rawGroup
                    }
                    if (tid == 5) { // Liga Profesional 2027 (Tabla Única)
                        return "Liga Profesional"
                    }
                    if (tid == 6) { // Primera Nacional
                        if (PN_ZONA_A_TEAMS.any { it.equals(teamName.trim(), ignoreCase = true) }) return "Zona A"
                        if (PN_ZONA_B_TEAMS.any { it.equals(teamName.trim(), ignoreCase = true) }) return "Zona B"
                    }
                    return rawGroup.takeIf { !it.isNullOrBlank() && it != "Eliminación" && it != "TBD" }
                }

                val homeGroup = resolveTeamGroup(homeName, match.homeTeam.group)
                val awayGroup = resolveTeamGroup(awayName, match.awayTeam.group)

                fun getGroupTeams(groupName: String?): List<Team> {
                    if (groupName.isNullOrBlank()) return teamsInT
                    val byGroup = teamsInT.filter { t ->
                        val g = resolveTeamGroup(t.name, t.group)
                        g.equals(groupName, ignoreCase = true)
                    }
                    return if (byGroup.isNotEmpty()) byGroup else teamsInT
                }

                val homeGroupTeams = getGroupTeams(homeGroup)
                val homeStandings = com.example.worldcup2026.data.util.StandingsCalculator.calculateStandings(
                    groupTeams = homeGroupTeams,
                    allMatches = tMatches,
                    isWorldCup = (tid == 1)
                )
                val hIdx = homeStandings.indexOfFirst { it.team.name.trim().equals(homeName.trim(), ignoreCase = true) }
                if (hIdx >= 0) {
                    val s = homeStandings[hIdx]
                    homeStanding = TeamStandingOverview(
                        position = hIdx + 1,
                        points = s.pts,
                        played = s.pj,
                        goalDifference = s.gd,
                        group = homeGroup,
                        tournamentName = tName
                    )
                }

                val awayGroupTeams = if (homeGroup != null && awayGroup == homeGroup) homeGroupTeams else getGroupTeams(awayGroup)
                val awayStandings = if (homeGroup != null && awayGroup == homeGroup) homeStandings else {
                    com.example.worldcup2026.data.util.StandingsCalculator.calculateStandings(
                        groupTeams = awayGroupTeams,
                        allMatches = tMatches,
                        isWorldCup = (tid == 1)
                    )
                }
                val aIdx = awayStandings.indexOfFirst { it.team.name.trim().equals(awayName.trim(), ignoreCase = true) }
                if (aIdx >= 0) {
                    val s = awayStandings[aIdx]
                    awayStanding = TeamStandingOverview(
                        position = aIdx + 1,
                        points = s.pts,
                        played = s.pj,
                        goalDifference = s.gd,
                        group = awayGroup,
                        tournamentName = tName
                    )
                }
            } catch (_: Exception) {}
        }
    }

    // Ponderación compuesta: 60% Forma General + 25% Local/Visita + 15% H2H
    val homeStrength = (homeGeneralPts * 0.60f) + (homeVenueBonus * 0.25f * 3f) + (h2hHomePts * 0.15f * 3f) + 10f
    val awayStrength = (awayGeneralPts * 0.60f) + (awayVenueBonus * 0.25f * 3f) + (h2hAwayPts * 0.15f * 3f) + 10f

    val strengthDiff = kotlin.math.abs(homeStrength - awayStrength)
    val totalScore = (homeStrength + awayStrength + 15f).coerceAtLeast(1f)

    val rawHomeProb = ((homeStrength / totalScore) * 100).toInt()
    val rawAwayProb = ((awayStrength / totalScore) * 100).toInt()
    val drawBonus = (14f - (strengthDiff * 0.4f)).coerceIn(0f, 15f).toInt()
    val rawDrawProb = (100 - rawHomeProb - rawAwayProb + drawBonus).coerceIn(18, 38)
    
    val sum = (rawHomeProb + rawDrawProb + rawAwayProb).toFloat()
    val homeProb = ((rawHomeProb / sum) * 100).toInt().coerceIn(10, 75)
    val awayProb = ((rawAwayProb / sum) * 100).toInt().coerceIn(10, 75)
    val drawProb = (100 - homeProb - awayProb).coerceAtLeast(15)

    // Decisión de sugerencia inteligente
    val (suggestedWinner, suggestedLabel, predHomeG, predAwayG, insight) = when {
        homeProb - awayProb >= 18 -> {
            val hg = if (homeProb >= 55) 2 else 1
            val ag = 0
            Tuple5("L", "Local (L)", hg, ag, "$homeName llega con mejor racha y fortaleza como local.")
        }
        awayProb - homeProb >= 18 -> {
            val hg = 0
            val ag = if (awayProb >= 55) 2 else 1
            Tuple5("V", "Visitante (V)", hg, ag, "$awayName muestra mayor solidez reciente fuera de casa.")
        }
        kotlin.math.abs(homeProb - awayProb) <= 6 || drawProb >= 32 -> {
            Tuple5("E", "Empate (E)", 1, 1, "Duelo muy parejo con alta tendencia de empate.")
        }
        homeProb > awayProb -> {
            Tuple5("L,E", "Doble L / E", 1, 0, "Ligera ventaja para $homeName con alta probabilidad de paridad.")
        }
        else -> {
            Tuple5("E,V", "Doble E / V", 0, 1, "Ligera ventaja para $awayName con alta probabilidad de paridad.")
        }
    }

    val h2hStr = if (h2h.isEmpty()) {
        "Sin enfrentamientos previos registrados este año."
    } else {
        "Últimos ${h2h.size} cruces: $h2hHomeWins victorias $homeName, $h2hDraws empates, $h2hAwayWins $awayName"
    }

    return SmartPredictionAnalysis(
        homeProb = homeProb,
        drawProb = drawProb,
        awayProb = awayProb,
        suggestedWinner = suggestedWinner,
        suggestedLabel = suggestedLabel,
        suggestedHomeScore = predHomeG,
        suggestedAwayScore = predAwayG,
        homeGeneralForm = homeGeneral,
        awayGeneralForm = awayGeneral,
        homeVenueForm = homeVenue,
        awayVenueForm = awayVenue,
        homeGeneralMatches = homeGeneralMatches,
        awayGeneralMatches = awayGeneralMatches,
        homeVenueMatches = homeVenueMatches,
        awayVenueMatches = awayVenueMatches,
        homeStanding = homeStanding,
        awayStanding = awayStanding,
        h2hSummary = h2hStr,
        h2hHomeWins = h2hHomeWins,
        h2hDraws = h2hDraws,
        h2hAwayWins = h2hAwayWins,
        h2hMatches = h2hMatchesList,
        insightText = insight
    )
}

private object AiPredictionMemoryCache {
    val map = mutableMapOf<Int, com.example.worldcup2026.data.api.AiPredictionDto>()
}

private fun formatShortAiTeam(name: String): String {
    return when (name.trim()) {
        "Godoy Cruz Antonio Tomba" -> "Godoy Cruz"
        "Estudiantes de La Plata" -> "Estudiantes"
        "Gimnasia y Esgrima La Plata" -> "Gimnasia LP"
        "Gimnasia de Mendoza" -> "Gimnasia Mza"
        "Argentinos Juniors" -> "Argentinos"
        "Atlético Tucumán" -> "Atl. Tucumán"
        "Independiente Rivadavia" -> "Ind. Rivadavia"
        "Defensa y Justicia" -> "Defensa"
        "Rosario Central" -> "Central"
        "Newell's Old Boys" -> "Newell's"
        "Unión de Santa Fe" -> "Unión"
        "Vélez Sarsfield" -> "Vélez"
        "Boca Juniors" -> "Boca"
        "River Plate" -> "River"
        "Racing Club" -> "Racing"
        else -> name.trim().take(14)
    }
}

private fun formatAiRemainingTime(untilMs: Long, nowMs: Long): String {
    val diffMs = (untilMs - nowMs).coerceAtLeast(0L)
    val totalMinutes = diffMs / 60_000L
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
}

@Composable
private fun ScoreAiPredictionCard(
    match: Match,
    fallbackAnalysis: SmartPredictionAnalysis,
    isEditing: Boolean = false,
    onApplyPrediction: ((String, Int?, Int?) -> Unit)? = null
) {
    val context = LocalContext.current
    val unlockedUntil by AdManager.aiPredictionUnlockedUntil
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        AdManager.syncAiPredictionState(context)
        nowMs = System.currentTimeMillis()
    }

    LaunchedEffect(unlockedUntil) {
        while (unlockedUntil > System.currentTimeMillis()) {
            nowMs = System.currentTimeMillis()
            kotlinx.coroutines.delay(60_000L)
        }
        nowMs = System.currentTimeMillis()
    }

    val isUnlocked = nowMs < unlockedUntil

    if (!isUnlocked) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF0F172A),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF00E5FF).copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🤖 SCORE AI · PREDICCIÓN AVANZADA",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF00E5FF),
                        letterSpacing = 0.4.sp
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFFFFD700).copy(alpha = 0.18f),
                        border = androidx.compose.foundation.BorderStroke(0.5.dp, Color(0xFFFFD700).copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = "🔒 24 HS",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFFFFD700),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                // Vista previa visual bloqueada (sin cuotas ni chat)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF1E293B).copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("1-X-2: ••% | ••% | ••%", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.7f))
                            Text("xG: •.•• vs •.••", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF00E5FF).copy(alpha = 0.75f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Top 1: •-•", "Top 2: •-•", "Top 3: •-•").forEach { tag ->
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color.White.copy(alpha = 0.08f)
                                ) {
                                    Text(
                                        text = tag,
                                        fontSize = 10.sp,
                                        color = Color.White.copy(alpha = 0.7f),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = "• Incluye 3 claves tácticas y resumen Poisson calibrado por liga.",
                            fontSize = 10.sp,
                            color = Color.White.copy(alpha = 0.65f)
                        )
                    }
                }

                Text(
                    text = "Mirá 1 video corto para desbloquear la Predicción IA en TODOS los partidos y torneos durante 24 horas.",
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    color = Color.White.copy(alpha = 0.85f)
                )

                Button(
                    onClick = {
                        com.example.worldcup2026.data.util.SoundManager.playTic()
                        AdManager.showAiPredictionRewardedAd(context) {}
                    },
                    modifier = Modifier.fillMaxWidth().height(40.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF))
                ) {
                    Text(
                        text = if (com.example.worldcup2026.BuildConfig.IS_BETA) {
                            "🧪 Beta: Desbloquear IA 24 hs"
                        } else {
                            "▶ Ver 1 video · Desbloquear IA 24 hs"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.Black
                    )
                }
            }
        }
        return
    }

    var aiData by remember(match.id) { mutableStateOf(AiPredictionMemoryCache.map[match.id]) }
    var isLoading by remember(match.id) { mutableStateOf(aiData == null) }
    var isOfflineFallback by remember(match.id) { mutableStateOf(false) }

    LaunchedEffect(match.id, isUnlocked) {
        if (aiData != null) return@LaunchedEffect
        isLoading = true
        isOfflineFallback = false
        try {
            val res = com.example.worldcup2026.data.api.NetworkModule.apiService.getMatchAiPrediction(match.id)
            AiPredictionMemoryCache.map[match.id] = res
            aiData = res
        } catch (_: Exception) {
            isOfflineFallback = true
        } finally {
            isLoading = false
        }
    }

    val remainingLabel = remember(unlockedUntil, nowMs) {
        formatAiRemainingTime(unlockedUntil, nowMs)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF0F172A),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF00E5FF).copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Cabecera Score AI + Tiempo restante
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "🤖 SCORE AI",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF00E5FF)
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF10B981).copy(alpha = 0.2f),
                        border = androidx.compose.foundation.BorderStroke(0.5.dp, Color(0xFF10B981).copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = "✓ Activa · $remainingLabel",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF6EE7B7),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                if (com.example.worldcup2026.BuildConfig.IS_BETA) {
                    Text(
                        text = "🔒 Probar bloqueo",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFFAB91),
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { AdManager.resetAiPredictionUnlockForBeta(context) }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }
            }

            if (isLoading) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = Color(0xFF00E5FF)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Calculando modelo Poisson + IA...",
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }
            } else {
                val homeProb = aiData?.homeProb ?: fallbackAnalysis.homeProb
                val drawProb = aiData?.drawProb ?: fallbackAnalysis.drawProb
                val awayProb = aiData?.awayProb ?: fallbackAnalysis.awayProb
                val confidence = aiData?.confidence ?: when {
                    maxOf(homeProb, drawProb, awayProb) >= 52 -> "Alta"
                    maxOf(homeProb, drawProb, awayProb) >= 40 -> "Media"
                    else -> "Parejo"
                }
                val confidenceColor = when (confidence) {
                    "Alta" -> Color(0xFF10B981)
                    "Media" -> Color(0xFFFFD700)
                    else -> Color(0xFF38BDF8)
                }
                val suggestedWinner = aiData?.suggestedWinner ?: fallbackAnalysis.suggestedWinner
                val suggestedLabel = aiData?.suggestedLabel?.takeIf { it.isNotBlank() } ?: fallbackAnalysis.suggestedLabel
                val suggestedHome = aiData?.suggestedHomeScore ?: fallbackAnalysis.suggestedHomeScore ?: 1
                val suggestedAway = aiData?.suggestedAwayScore ?: fallbackAnalysis.suggestedAwayScore ?: 0
                val topScores = aiData?.topScores ?: listOf(
                    com.example.worldcup2026.data.api.AiTopScoreDto(suggestedHome, suggestedAway, 0)
                )
                val homeShort = formatShortAiTeam(match.homeTeam.name)
                val awayShort = formatShortAiTeam(match.awayTeam.name)

                // Sugerencia principal + confianza
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFFFFD700)
                    ) {
                        Text(
                            text = "💡 $suggestedLabel",
                            color = Color.Black,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = confidenceColor.copy(alpha = 0.2f),
                        border = androidx.compose.foundation.BorderStroke(0.5.dp, confidenceColor.copy(alpha = 0.7f))
                    ) {
                        Text(
                            text = if (isOfflineFallback) "Offline · $confidence" else "Confianza: $confidence",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = confidenceColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                // Barra 1-X-2
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp))) {
                        Box(modifier = Modifier.weight(homeProb.coerceAtLeast(1).toFloat()).fillMaxHeight().background(Color(0xFF4CAF50)))
                        Box(modifier = Modifier.weight(drawProb.coerceAtLeast(1).toFloat()).fillMaxHeight().background(Color(0xFFFFC107)))
                        Box(modifier = Modifier.weight(awayProb.coerceAtLeast(1).toFloat()).fillMaxHeight().background(Color(0xFFF44336)))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("🟩 $homeProb% $homeShort", fontSize = 10.sp, color = Color.White.copy(alpha = 0.9f), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("🟨 $drawProb% Emp.", fontSize = 10.sp, color = Color.White.copy(alpha = 0.9f), fontWeight = FontWeight.SemiBold)
                        Text("🟥 $awayProb% $awayShort", fontSize = 10.sp, color = Color.White.copy(alpha = 0.9f), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                // Franja xG
                if (aiData != null) {
                    val hXgStr = String.format(java.util.Locale.US, "%.2f", aiData!!.homeXg)
                    val aXgStr = String.format(java.util.Locale.US, "%.2f", aiData!!.awayXg)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF1E293B),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("xG $homeShort: $hXgStr", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF86EFAC))
                            Text("GOLES ESPERADOS", fontSize = 9.sp, fontWeight = FontWeight.Black, color = Color.White.copy(alpha = 0.5f))
                            Text("$aXgStr :xG $awayShort", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFCA5A5))
                        }
                    }
                }

                // Top 3 Marcadores Exactos (tocables en edición)
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = if (isEditing && onApplyPrediction != null) {
                            "Top 3 Marcadores Exactos (tocá uno para aplicar)"
                        } else {
                            "Top 3 Marcadores Exactos"
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        topScores.take(3).forEachIndexed { idx, sc ->
                            val isPrimary = idx == 0
                            val pickWinner = when {
                                sc.home > sc.away -> "L"
                                sc.home < sc.away -> "V"
                                else -> "E"
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isPrimary) Color(0xFF00E5FF).copy(alpha = 0.16f) else Color(0xFF1E293B),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (isPrimary) Color(0xFF00E5FF).copy(alpha = 0.7f) else Color.White.copy(alpha = 0.15f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(enabled = isEditing && onApplyPrediction != null) {
                                        com.example.worldcup2026.data.util.SoundManager.playTic()
                                        onApplyPrediction?.invoke(pickWinner, sc.home, sc.away)
                                    }
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "${sc.home} - ${sc.away}",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Black,
                                        color = if (isPrimary) Color(0xFF00E5FF) else Color.White
                                    )
                                    if (sc.prob > 0) {
                                        Text(
                                            text = "${sc.prob}% prob.",
                                            fontSize = 9.sp,
                                            color = Color.White.copy(alpha = 0.7f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 3 Claves tácticas
                val keys = aiData?.tacticalKeys.orEmpty()
                if (keys.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        keys.forEach { key ->
                            Text(
                                text = "• $key",
                                fontSize = 10.sp,
                                lineHeight = 14.sp,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }
                }

                // Resumen narrativo IA
                Text(
                    text = aiData?.summaryText?.takeIf { it.isNotBlank() } ?: fallbackAnalysis.insightText,
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    color = Color.White.copy(alpha = 0.78f)
                )

                if (isEditing && onApplyPrediction != null) {
                    Button(
                        onClick = {
                            com.example.worldcup2026.data.util.SoundManager.playTic()
                            onApplyPrediction(suggestedWinner, suggestedHome, suggestedAway)
                        },
                        modifier = Modifier.fillMaxWidth().height(36.dp),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(0.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                    ) {
                        Text(
                            text = "⚡ Aplicar sugerencia ($suggestedHome-$suggestedAway)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.Black
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MatchTeamStatsView(
    match: Match,
    allMatches: List<Match>,
    isEditing: Boolean = false,
    onApplyPrediction: ((String, Int?, Int?) -> Unit)? = null
) {
    val analysis = remember(match.id, allMatches.size) {
        computeSmartPredictionAnalysis(match, allMatches)
    }
    var showH2HDetail by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Bloques 1 y 2: Motor Score AI (monetizado 1 video = 24 hs, desbloqueado en Beta)
        ScoreAiPredictionCard(
            match = match,
            fallbackAnalysis = analysis,
            isEditing = isEditing,
            onApplyPrediction = onApplyPrediction
        )
        
        HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
        
        // Bloque 3: Así llegan en el torneo (Estilo Anulo Mufo)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Así llegan en el torneo", style = MaterialTheme.typography.bodyMedium, color = Color.White, fontWeight = FontWeight.Bold)

            // Tarjeta Local
            TeamArrivalCard(
                team = match.homeTeam,
                standing = analysis.homeStanding,
                generalMatches = analysis.homeGeneralMatches,
                venueMatches = analysis.homeVenueMatches,
                isHomeCondition = true,
                defaultTournamentName = match.tournament_id?.let { tid -> allTournaments.find { it.id == tid }?.name } ?: "Competición Oficial"
            )

            // Tarjeta Visitante
            TeamArrivalCard(
                team = match.awayTeam,
                standing = analysis.awayStanding,
                generalMatches = analysis.awayGeneralMatches,
                venueMatches = analysis.awayVenueMatches,
                isHomeCondition = false,
                defaultTournamentName = match.tournament_id?.let { tid -> allTournaments.find { it.id == tid }?.name } ?: "Competición Oficial"
            )
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

        // Bloque 4: Enfrentamientos Directos (H2H con 3 columnas y detalle)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Enfrentamientos Directos", style = MaterialTheme.typography.bodyMedium, color = Color.White, fontWeight = FontWeight.Bold)

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF161B26),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Resumen 3 Columnas
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Triunfos Local
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${analysis.h2hHomeWins}",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF00E676)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Triunfos de\n${match.homeTeam.name}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.75f),
                                textAlign = TextAlign.Center,
                                lineHeight = 12.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Empates
                        Column(modifier = Modifier.weight(0.7f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${analysis.h2hDraws}",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFFFFC107)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Empates",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.75f),
                                textAlign = TextAlign.Center
                            )
                        }

                        // Triunfos Visitante
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${analysis.h2hAwayWins}",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF00E676)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Triunfos de\n${match.awayTeam.name}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.75f),
                                textAlign = TextAlign.Center,
                                lineHeight = 12.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (analysis.h2hMatches.isNotEmpty()) {
                        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    com.example.worldcup2026.data.util.SoundManager.playTic()
                                    showH2HDetail = !showH2HDetail
                                }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (showH2HDetail) "Ocultar detalle ∧" else "Ver detalle (${analysis.h2hMatches.size} cruces) ∨",
                                color = Color(0xFF64B5F6),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (showH2HDetail) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                analysis.h2hMatches.forEach { pastMatch ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color.White.copy(alpha = 0.04f),
                                        border = androidx.compose.foundation.BorderStroke(0.5.dp, Color.White.copy(alpha = 0.08f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = pastMatch.tournamentName ?: "Competición Oficial",
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFFFFD700).copy(alpha = 0.8f)
                                                )
                                                if (!pastMatch.date.isNullOrBlank()) {
                                                    Text(
                                                        text = pastMatch.date,
                                                        fontSize = 9.sp,
                                                        color = Color.White.copy(alpha = 0.45f)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = pastMatch.homeTeamName,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color.White,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Text(
                                                    text = "${pastMatch.homeScore} - ${pastMatch.awayScore}",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Black,
                                                    color = Color(0xFF00E676),
                                                    modifier = Modifier.padding(horizontal = 8.dp)
                                                )
                                                Text(
                                                    text = pastMatch.awayTeamName,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color.White,
                                                    textAlign = TextAlign.End,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "Sin enfrentamientos previos registrados este año.",
                            fontSize = 11.sp,
                            color = Color.Gray,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TeamArrivalCard(
    team: Team,
    standing: TeamStandingOverview?,
    generalMatches: List<FormMatchItem>,
    venueMatches: List<FormMatchItem>,
    isHomeCondition: Boolean,
    defaultTournamentName: String
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF161B26),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Fila Superior: Escudo + Nombre + Subtítulo + Posición
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val logo = team.flagUrl.takeIf { !it.isNullOrBlank() }
                    ?: com.example.worldcup2026.data.model.MasterTeamCatalog.findTeamLogo(team.name)
                    ?: ""
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(logo)
                        .crossfade(true)
                        .build(),
                    contentDescription = null,
                    modifier = Modifier.size(36.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.08f)),
                    contentScale = ContentScale.Crop
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = team.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subText = if (standing != null) {
                        val gPart = if (!standing.group.isNullOrBlank()) " · ${standing.group}" else ""
                        val gdPart = if (standing.goalDifference > 0) "+${standing.goalDifference}" else "${standing.goalDifference}"
                        "${standing.tournamentName}$gPart · ${standing.points} pts · ${standing.played} PJ · DIF $gdPart"
                    } else {
                        defaultTournamentName
                    }
                    Text(
                        text = subText,
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.65f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (standing != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${standing.position}.°",
                        color = Color(0xFF00E676),
                        fontWeight = FontWeight.Black,
                        fontSize = 17.sp
                    )
                }
            }

            // Fila Últimos 5 partidos con indicador L / V
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Últimos 5:",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.width(72.dp)
                )

                if (generalMatches.isEmpty()) {
                    Text("Sin datos previos", fontSize = 11.sp, color = Color.Gray)
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        generalMatches.forEach { mItem ->
                            FormResultChip(item = mItem)
                        }
                    }
                }
            }

            // Rendimiento en condición (En su Estadio / De Visitante)
            if (venueMatches.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val condLabel = if (isHomeCondition) "↳ En su casa:" else "↳ Fuera/Visita:"
                    Text(
                        text = condLabel,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.5f),
                        modifier = Modifier.width(72.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        venueMatches.forEach { mItem ->
                            FormMiniDot(result = mItem.result)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FormResultChip(item: FormMatchItem) {
    val bg = when(item.result) {
        "V" -> Color(0xFF2E7D32)
        "E" -> Color(0xFFF57F17)
        else -> Color(0xFFC62828)
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(bg),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = item.result,
                color = Color.White,
                fontWeight = FontWeight.Black,
                fontSize = 11.sp
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = if (item.isHome) "L" else "V",
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = if (item.isHome) Color(0xFF90CAF9) else Color(0xFFFFCC80)
        )
    }
}

@Composable
fun FormMiniDot(result: String) {
    val bg = when(result) {
        "V" -> Color(0xFF2E7D32)
        "E" -> Color(0xFFF57F17)
        else -> Color(0xFFC62828)
    }
    Box(
        modifier = Modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(bg)
    )
}

fun computeRealTeamForm(teamName: String, allMatches: List<Match>, venueOnly: Boolean? = null): List<String> {
    if (teamName.isBlank() || allMatches.isEmpty()) return emptyList()
    val finishedMatches = allMatches.filter { 
        it.status == "Finished" && 
        when (venueOnly) {
            true -> it.homeTeam.name.equals(teamName, ignoreCase = true)
            false -> it.awayTeam.name.equals(teamName, ignoreCase = true)
            null -> (it.homeTeam.name.equals(teamName, ignoreCase = true) || it.awayTeam.name.equals(teamName, ignoreCase = true))
        }
    }.sortedByDescending { it.date ?: "" }.take(if (venueOnly != null) 4 else 5)

    return finishedMatches.map { match ->
        val isHome = match.homeTeam.name.equals(teamName, ignoreCase = true)
        val hScore = match.homeScore ?: 0
        val aScore = match.awayScore ?: 0
        when {
            hScore == aScore -> "E"
            (isHome && hScore > aScore) || (!isHome && aScore > hScore) -> "V"
            else -> "D"
        }
    }
}

fun computeRealH2H(homeName: String, awayName: String, allMatches: List<Match>): String {
    if (homeName.isBlank() || awayName.isBlank() || allMatches.isEmpty()) return "Sin enfrentamientos previos registrados."
    val h2h = allMatches.filter { 
        it.status == "Finished" && 
        ((it.homeTeam.name.equals(homeName, ignoreCase = true) && it.awayTeam.name.equals(awayName, ignoreCase = true)) ||
         (it.homeTeam.name.equals(awayName, ignoreCase = true) && it.awayTeam.name.equals(homeName, ignoreCase = true)))
    }
    if (h2h.isEmpty()) return "Sin enfrentamientos previos registrados."

    var homeWins = 0
    var draws = 0
    var awayWins = 0

    h2h.forEach { m ->
        val h = m.homeScore ?: 0
        val a = m.awayScore ?: 0
        val homeIsTarget = m.homeTeam.name.equals(homeName, ignoreCase = true)
        when {
            h == a -> draws++
            (homeIsTarget && h > a) || (!homeIsTarget && a > h) -> homeWins++
            else -> awayWins++
        }
    }

    return "Últimos ${h2h.size} cruces: $homeWins victorias $homeName, $draws empates, $awayWins victorias $awayName"
}

@Composable
fun FormCircle(result: String) {
    val color = when(result) {
        "V" -> Color(0xFF4CAF50)
        "E" -> Color(0xFFFFC107)
        else -> Color(0xFFF44336)
    }
    Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(color))
}

@Composable
fun MatchCountdownBadge(parsedStartDate: java.time.LocalDateTime?, rawDate: String) {
    var currentTime by remember { mutableStateOf(java.time.LocalDateTime.now()) }
    
    LaunchedEffect(parsedStartDate) {
        while (true) {
            currentTime = java.time.LocalDateTime.now()
            kotlinx.coroutines.delay(1000L)
        }
    }

    val timePart = when {
        rawDate.contains("T") -> rawDate.substringAfter("T").take(5)
        rawDate.contains(" ") -> rawDate.substringAfter(" ").take(5)
        else -> ""
    }
    val formattedTime = if (timePart.contains(":") && timePart.length == 5) "$timePart hs" else timePart

    if (parsedStartDate == null) {
        if (formattedTime.isNotEmpty()) {
            Text(
                text = formattedTime,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.8f),
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
        return
    }

    val duration = java.time.Duration.between(currentTime, parsedStartDate)
    val totalSeconds = duration.seconds

    if (totalSeconds > 0) {
        val days = duration.toDays()
        val hours = duration.toHours() % 24
        val minutes = (duration.toMinutes() % 60)
        val seconds = (totalSeconds % 60)

        val countdownText = when {
            days > 0 -> "${days}d ${hours}h ${minutes}m"
            hours > 0 -> String.format(java.util.Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
            else -> String.format(java.util.Locale.US, "%02d:%02d", minutes, seconds)
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(bottom = 4.dp)
        ) {
            if (formattedTime.isNotEmpty()) {
                Text(
                    text = formattedTime,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.85f),
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
            }
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color(0xFFFFC107).copy(alpha = 0.15f),
                modifier = Modifier.padding(top = 2.dp)
            ) {
                Text(
                    text = "⏳ $countdownText",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFFFC107),
                    fontWeight = FontWeight.Black,
                    fontSize = 9.sp,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    } else {
        if (formattedTime.isNotEmpty()) {
            Text(
                text = formattedTime,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.8f),
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
    }
}

@Composable
fun MatchLiveStatusBadge(
    statusUpper: String,
    clock: String?,
    parsedStartDate: java.time.LocalDateTime?,
    allowExtraTime: Boolean = false
) {
    var currentTime by remember { mutableStateOf(java.time.LocalDateTime.now()) }
    
    LaunchedEffect(Unit) {
        while (true) {
            currentTime = java.time.LocalDateTime.now()
            kotlinx.coroutines.delay(1000L)
        }
    }

    val clockLower = clock?.lowercase() ?: ""
    val isHalftime = statusUpper == "HALFTIME" || statusUpper == "ENTREETIEMPO" ||
            clockLower.contains("entretiempo") || clockLower.contains("halftime") || clockLower.contains("medio tiempo")
    val isWaterBreak = statusUpper == "PAUSA" || statusUpper == "PAUSE" ||
            clockLower.contains("hidratacion") || clockLower.contains("pausa") || clockLower.contains("water break")

    val isPenalties = clockLower.contains("penal") || clockLower.contains("shootout") || clockLower.contains("penalties") ||
            clockLower.contains("pens") || statusUpper == "PENALES" || statusUpper.contains("PENAL")
    val isExtraTime = clockLower.contains("extra") || clockLower.contains("overtime") || clockLower.contains("alargue") ||
            clockLower.contains("prórroga") || clockLower.contains("prorrogas") || clockLower.contains("aet")

    // Calcular segundos transcurridos desde el inicio
    val elapsedSeconds = remember(parsedStartDate, currentTime) {
        if (parsedStartDate != null) {
            val d = java.time.Duration.between(parsedStartDate, currentTime).seconds
            if (d > 0) d else 0L
        } else null
    }

    // Cronómetro dinámico o minuto oficial
    val (labelText, labelColor) = when {
        isPenalties -> "Penales" to Color(0xFFE91E63)
        isExtraTime -> {
            val extraLabel = if (!clock.isNullOrBlank() && !clockLower.contains("alargue")) "Alargue $clock" else "Alargue"
            extraLabel to Color(0xFF9C27B0)
        }
        isWaterBreak -> "Pausa Hidratación" to Color(0xFF03A9F4)
        isHalftime -> {
            if (elapsedSeconds != null && elapsedSeconds in (45 * 60)..(64 * 60)) {
                val remainingHalftime = (64 * 60) - elapsedSeconds
                val m = remainingHalftime / 60
                val s = remainingHalftime % 60
                String.format(java.util.Locale.US, "Entretiempo %02d:%02d", m, s) to Color(0xFFFF9800)
            } else {
                "Entretiempo" to Color(0xFFFF9800)
            }
        }
        else -> {
            if (elapsedSeconds != null) {
                when {
                    elapsedSeconds < 45 * 60 -> {
                        // 1er Tiempo: 00:00 a 45:00
                        val m = elapsedSeconds / 60
                        val s = elapsedSeconds % 60
                        String.format(java.util.Locale.US, "1er T %02d:%02d", m, s) to Color(0xFF4CAF50)
                    }
                    elapsedSeconds in (45 * 60)..(49 * 60) -> {
                        // Adición 1T: 45+m
                        val addMin = (elapsedSeconds - 45 * 60) / 60
                        "1er T 45'+$addMin" to Color(0xFF4CAF50)
                    }
                    elapsedSeconds in (49 * 60)..(64 * 60) -> {
                        // Entretiempo estimado (15 min) con cuenta regresiva de descanso
                        val remainingHalftime = (64 * 60) - elapsedSeconds
                        val m = remainingHalftime / 60
                        val s = remainingHalftime % 60
                        String.format(java.util.Locale.US, "Entretiempo %02d:%02d", m, s) to Color(0xFFFF9800)
                    }
                    elapsedSeconds in (64 * 60)..(109 * 60) -> {
                        // 2do Tiempo: 45:00 a 90:00
                        val secondHalfSeconds = (45 * 60) + (elapsedSeconds - 64 * 60)
                        val m = secondHalfSeconds / 60
                        val s = secondHalfSeconds % 60
                        String.format(java.util.Locale.US, "2do T %02d:%02d", m, s) to Color(0xFF4CAF50)
                    }
                    else -> {
                        // Adición 2T: 90+m hasta un máximo de 15 minutos; si hay alargue habilitado mostrar Alargue 2×15'
                        val addMin = (elapsedSeconds - 109 * 60) / 60
                        if (allowExtraTime && elapsedSeconds in (109 * 60)..(145 * 60)) {
                            "Alargue 2×15'" to Color(0xFF9C27B0)
                        } else if (addMin <= 15) {
                            "2do T 90'+$addMin" to Color(0xFF4CAF50)
                        } else {
                            "2do T Cumplido" to Color(0xFFFF9800)
                        }
                    }
                }
            } else if (!clock.isNullOrBlank()) {
                clock to Color(0xFF4CAF50)
            } else {
                "2do Tiempo" to Color(0xFF4CAF50)
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = labelColor.copy(alpha = 0.2f),
        modifier = Modifier.padding(top = 4.dp)
    ) {
        Text(
            text = labelText,
            style = MaterialTheme.typography.labelSmall,
            color = labelColor,
            fontWeight = FontWeight.Black,
            fontSize = 10.sp,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun AdminMatchDialog(
    match: Match,
    onDismiss: () -> Unit,
    onSave: (Int?, Int?, String) -> Unit,
    onDeleteMatch: (() -> Unit)? = null,
    onTeamUpdated: (() -> Unit)? = null
) {
    if (!com.example.worldcup2026.data.api.AuthManager.isAdmin()) {
        LaunchedEffect(Unit) { onDismiss() }
        return
    }
    var homeScoreStr by remember { mutableStateOf(match.homeScore?.toString() ?: "") }
    var awayScoreStr by remember { mutableStateOf(match.awayScore?.toString() ?: "") }
    var selectedStatus by remember { mutableStateOf(match.status) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    
    // Sub-dialogs para editar equipos
    var editingTeamTarget by remember { mutableStateOf<Team?>(null) } // match.homeTeam o match.awayTeam

    val context = androidx.compose.ui.platform.LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = Color(0xFF251515),
            shape = RoundedCornerShape(20.dp),
            title = {
                Text("⚠️ Eliminar Partido", fontWeight = FontWeight.Bold, color = Color(0xFFFF5252), fontSize = 16.sp)
            },
            text = {
                Text(
                    "¿Estás seguro de que deseas eliminar este partido?\n\n${match.homeTeam.name} vs ${match.awayTeam.name}\n\nEsta acción no se puede deshacer.",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        isSubmitting = true
                        coroutineScope.launch {
                            try {
                                val email = com.example.worldcup2026.data.api.AuthManager.getCurrentUserEmail()?.takeIf { it.isNotBlank() }
                                if (!com.example.worldcup2026.data.api.AuthManager.isAdmin() || email == null) {
                                    android.widget.Toast.makeText(context, "Acción permitida solo para administrador autenticado", android.widget.Toast.LENGTH_SHORT).show()
                                    return@launch
                                }
                                val response = com.example.worldcup2026.data.api.NetworkModule.apiService.deleteMatchAdmin(match.id)
                                if (response.isSuccessful) {
                                    android.widget.Toast.makeText(context, "Partido eliminado correctamente", android.widget.Toast.LENGTH_SHORT).show()
                                    onDeleteMatch?.invoke()
                                    onDismiss()
                                } else {
                                    android.widget.Toast.makeText(context, "Error al eliminar: ${response.code()}", android.widget.Toast.LENGTH_LONG).show()
                                }
                            } catch (e: Exception) {
                                android.widget.Toast.makeText(context, "Error: ${e.localizedMessage}", android.widget.Toast.LENGTH_LONG).show()
                            } finally {
                                isSubmitting = false
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("SÍ, ELIMINAR", fontWeight = FontWeight.Bold, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("CANCELAR", color = Color.White.copy(alpha = 0.7f))
                }
            }
        )
    }

    if (editingTeamTarget != null) {
        val targetTeam = editingTeamTarget!!
        AdminEditTeamDialog(
            team = targetTeam,
            onDismiss = { editingTeamTarget = null },
            onSuccess = {
                editingTeamTarget = null
                onTeamUpdated?.invoke()
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "⚙️ Panel de Control Admin",
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 17.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${match.homeTeam.name} vs ${match.awayTeam.name}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFFFD700),
                    textAlign = TextAlign.Center
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Selector de marcador
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        Text(match.homeTeam.name, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = {
                                val current = homeScoreStr.toIntOrNull()
                                if (current != null && current > 0) homeScoreStr = (current - 1).toString()
                                else homeScoreStr = ""
                            }, modifier = Modifier.size(32.dp)) {
                                Text("-", fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                            }
                            Text(if (homeScoreStr.isEmpty()) "-" else homeScoreStr, fontSize = 20.sp, fontWeight = FontWeight.Black, color = Color(0xFFFFD700), modifier = Modifier.padding(horizontal = 8.dp))
                            IconButton(onClick = {
                                val current = homeScoreStr.toIntOrNull() ?: 0
                                homeScoreStr = (current + 1).toString()
                            }, modifier = Modifier.size(32.dp)) {
                                Text("+", fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Text("VS", fontSize = 13.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f))

                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        Text(match.awayTeam.name, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = {
                                val current = awayScoreStr.toIntOrNull()
                                if (current != null && current > 0) awayScoreStr = (current - 1).toString()
                                else awayScoreStr = ""
                            }, modifier = Modifier.size(32.dp)) {
                                Text("-", fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                            }
                            Text(if (awayScoreStr.isEmpty()) "-" else awayScoreStr, fontSize = 20.sp, fontWeight = FontWeight.Black, color = Color(0xFFFFD700), modifier = Modifier.padding(horizontal = 8.dp))
                            IconButton(onClick = {
                                val current = awayScoreStr.toIntOrNull() ?: 0
                                awayScoreStr = (current + 1).toString()
                            }, modifier = Modifier.size(32.dp)) {
                                Text("+", fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Botones grandes y claros para Editar Equipos y Escudos
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("🛡️ Edición de Nombres y Escudos:", fontSize = 11.sp, color = Color(0xFFFFD700), fontWeight = FontWeight.Bold)
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { editingTeamTarget = match.homeTeam },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, tint = Color(0xFFFFD700), modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Editar Local", fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }

                        Button(
                            onClick = { editingTeamTarget = match.awayTeam },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, tint = Color(0xFFFFD700), modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Editar Visita", fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                }

                // Selector de estado
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text("Estado del partido:", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    
                    val statusOptions = listOf(
                        listOf("Scheduled" to "Programado", "LIVE" to "En Vivo"),
                        listOf("Finished" to "Finalizado", "Postponed" to "Postergado")
                    )
                    
                    statusOptions.forEachIndexed { idx, rowItems ->
                        if (idx > 0) Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowItems.forEach { (stKey, stLabel) ->
                                val isSel = selectedStatus.equals(stKey, ignoreCase = true)
                                FilterChip(
                                    modifier = Modifier.weight(1f),
                                    selected = isSel,
                                    onClick = { selectedStatus = stKey },
                                    label = {
                                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                            Text(
                                                stLabel,
                                                fontSize = 11.sp,
                                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                                maxLines = 1
                                            )
                                        }
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = when (stKey) {
                                            "Scheduled" -> Color(0xFF2196F3)
                                            "Finished" -> Color(0xFF4CAF50)
                                            "LIVE" -> Color(0xFFE91E63)
                                            else -> Color(0xFFFF9800)
                                        },
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                    }
                }

                // Botón para eliminar partido (repetido)
                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFF5252)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFF5252).copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("ELIMINAR PARTIDO", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val h = homeScoreStr.toIntOrNull()
                    val a = awayScoreStr.toIntOrNull()
                    onSave(h, a, selectedStatus)
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("GUARDAR", fontWeight = FontWeight.Bold, color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCELAR", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
            }
        }
    )
}

@Composable
fun AdminEditTeamDialog(
    team: Team,
    onDismiss: () -> Unit,
    onSuccess: () -> Unit
) {
    if (!com.example.worldcup2026.data.api.AuthManager.isAdmin()) {
        LaunchedEffect(Unit) { onDismiss() }
        return
    }
    var teamName by remember { mutableStateOf(team.name) }
    var flagUrl by remember { mutableStateOf(team.flagUrl ?: "") }
    var selectedImageBase64 by remember { mutableStateOf<String?>(null) }
    var selectedImageUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var isUploading by remember { mutableStateOf(false) }

    val context = androidx.compose.ui.platform.LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val imagePickerLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.GetContent()
    ) { uri: android.net.Uri? ->
        if (uri != null) {
            selectedImageUri = uri
            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                val originalBitmap = android.graphics.BitmapFactory.decodeStream(inputStream)
                inputStream?.close()
                if (originalBitmap != null) {
                    val maxDim = 256
                    val ratio = Math.min(maxDim.toFloat() / originalBitmap.width, maxDim.toFloat() / originalBitmap.height)
                    val targetW = if (ratio < 1.0f) (originalBitmap.width * ratio).toInt() else originalBitmap.width
                    val targetH = if (ratio < 1.0f) (originalBitmap.height * ratio).toInt() else originalBitmap.height
                    val scaledBitmap = android.graphics.Bitmap.createScaledBitmap(originalBitmap, targetW, targetH, true)
                    
                    val outputStream = java.io.ByteArrayOutputStream()
                    scaledBitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 95, outputStream)
                    val bytes = outputStream.toByteArray()
                    selectedImageBase64 = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
                    android.widget.Toast.makeText(context, "Escudo cargado listo para guardar", android.widget.Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                android.widget.Toast.makeText(context, "Error procesando imagen: ${e.message}", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text("🛡️ Editar Equipo y Escudo", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp)
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Previsualización de escudo
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
                        .padding(4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (selectedImageUri != null) {
                        coil.compose.AsyncImage(
                            model = selectedImageUri,
                            contentDescription = "Escudo seleccionado",
                            modifier = Modifier.size(56.dp)
                        )
                    } else if (flagUrl.isNotBlank()) {
                        coil.compose.AsyncImage(
                            model = flagUrl,
                            contentDescription = "Escudo",
                            modifier = Modifier.size(56.dp)
                        )
                    } else {
                        Icon(Icons.Default.Star, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f), modifier = Modifier.size(32.dp))
                    }
                }

                // Botón para elegir archivo de imagen
                Button(
                    onClick = { imagePickerLauncher.launch("image/*") },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (selectedImageUri != null) "CAMBIAR IMAGEN DE ESCUDO" else "SELECCIONAR ESCUDO DEL TELÉFONO", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                OutlinedTextField(
                    value = teamName,
                    onValueChange = { teamName = it },
                    label = { Text("Nombre del Club / Selección", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        focusedBorderColor = Color(0xFFFFD700),
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    )
                )

                OutlinedTextField(
                    value = flagUrl,
                    onValueChange = { flagUrl = it },
                    label = { Text("URL de Escudo (opcional)", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        focusedBorderColor = Color(0xFFFFD700),
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    )
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    isUploading = true
                    coroutineScope.launch {
                        try {
                            val email = com.example.worldcup2026.data.api.AuthManager.getCurrentUserEmail()?.takeIf { it.isNotBlank() }
                            if (!com.example.worldcup2026.data.api.AuthManager.isAdmin() || email == null) {
                                android.widget.Toast.makeText(context, "Acción permitida solo para administrador autenticado", android.widget.Toast.LENGTH_SHORT).show()
                                return@launch
                            }
                            val req = com.example.worldcup2026.data.api.AdminTeamEditRequest(
                                team_id = team.id,
                                name = teamName.trim(),
                                flag_url = if (flagUrl.isNotBlank()) flagUrl.trim() else null,
                                image_base64 = selectedImageBase64,
                                file_extension = ".png"
                            )
                            val resp = com.example.worldcup2026.data.api.NetworkModule.apiService.editTeamAdmin(req)
                            if (resp.isSuccessful) {
                                android.widget.Toast.makeText(context, "Equipo y escudo actualizados", android.widget.Toast.LENGTH_SHORT).show()
                                onSuccess()
                            } else {
                                android.widget.Toast.makeText(context, "Error: ${resp.code()}", android.widget.Toast.LENGTH_LONG).show()
                            }
                        } catch (e: Exception) {
                            android.widget.Toast.makeText(context, "Error: ${e.localizedMessage}", android.widget.Toast.LENGTH_LONG).show()
                        } finally {
                            isUploading = false
                        }
                    }
                },
                enabled = !isUploading && teamName.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD700)),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(if (isUploading) "SUBIENDO..." else "GUARDAR ESCUDO/NOMBRE", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCELAR", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
            }
        }
    )
}
