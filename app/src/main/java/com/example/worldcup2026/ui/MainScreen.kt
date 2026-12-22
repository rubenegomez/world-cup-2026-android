package com.example.worldcup2026.ui

import com.example.worldcup2026.data.model.Match
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.Alignment
import androidx.compose.animation.core.*
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import com.example.worldcup2026.ui.CelebrationScreen
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: WorldCupViewModel = viewModel(),
    initialMatchId: String? = null,
    initialJoinCode: String? = null
) {
    val context = LocalContext.current
    val infiniteTransition = rememberInfiniteTransition(label = "live_pulse")
    val livePulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = EaseInOutQuad),
            repeatMode = RepeatMode.Reverse
        ),
        label = "live_alpha"
    )
    val prefs = remember { context.getSharedPreferences("world_cup_prefs", android.content.Context.MODE_PRIVATE) }
    val uiState by viewModel.uiState
    val pendingReward by viewModel.pendingRewardDialog
    val betaState by viewModel.betaLifecycleState
    val prodeViewModel: ProdeViewModel = viewModel()
    val isAuthenticated by prodeViewModel.isAuthenticated.collectAsState()
    val currentAuthEmail = com.example.worldcup2026.data.api.AuthManager.currentEmailState.value
    val repoAuthEmail = com.example.worldcup2026.data.repository.ProdeRepository.authenticatedEmailState.value
    val isAdminUser = remember(isAuthenticated, currentAuthEmail, repoAuthEmail) {
        com.example.worldcup2026.data.api.AuthManager.isAdmin()
    }
    var isBetaAdminSigningIn by remember { mutableStateOf(false) }
    val betaScope = rememberCoroutineScope()
    val openOfficialUpgrade: (String) -> Unit = { url ->
        try {
            val intent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url))
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (_: Exception) {
            android.widget.Toast.makeText(context, "Abrí $url", android.widget.Toast.LENGTH_LONG).show()
        }
    }
    var selectedScreen by remember { mutableIntStateOf(0) }
    var selectedTournamentName by remember { mutableStateOf("Calendario de Partidos") }
    var isWatchingAd by remember { mutableStateOf(false) }
    var showVipDialog by remember { mutableStateOf(false) }
    var showCelebration by remember { mutableStateOf(false) }
    var showSplash by remember { mutableStateOf(true) }
    var isRefreshing by remember { mutableStateOf(false) }
    var selectedDate by remember { mutableStateOf<java.time.LocalDate?>(null) }
    var selectedTournamentForStandings by remember { mutableStateOf<Int?>(null) }
    
    var selectedMatchForVip by remember { mutableStateOf<Match?>(null) }
    var showTour by remember { mutableStateOf(!prefs.getBoolean("has_completed_showcase_tour_v1", false)) }
    var tourStepIndex by remember { mutableIntStateOf(0) }
    
    val adFreeUntil by viewModel.adFreeUntil
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(adFreeUntil) {
        nowMillis = System.currentTimeMillis()
        while (adFreeUntil > nowMillis) {
            val waitMs = (adFreeUntil - nowMillis).coerceAtMost(60_000L).coerceAtLeast(1_000L)
            kotlinx.coroutines.delay(waitMs)
            nowMillis = System.currentTimeMillis()
        }
    }
    val isAdsEnabled = !com.example.worldcup2026.BuildConfig.IS_BETA && (nowMillis > adFreeUntil)
    
    val celebrationMatch by viewModel.celebrationMatch
    
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                if (intent?.action == "com.example.worldcup2026.MATCH_EVENT") {
                    val matchId = intent.getIntExtra("match_id", -1)
                    val homeTeamStr = intent.getStringExtra("homeTeam") ?: ""
                    val awayTeamStr = intent.getStringExtra("awayTeam") ?: ""
                    val homeScoreVal = intent.getStringExtra("homeScore")?.toIntOrNull() ?: 1
                    val awayScoreVal = intent.getStringExtra("awayScore")?.toIntOrNull() ?: 0
                    val eventTypeStr = intent.getStringExtra("eventType") ?: "goal"
                    val scorerStr = intent.getStringExtra("scorer") ?: ""
                    val homeFlagStr = intent.getStringExtra("homeFlag")?.takeIf { it.isNotBlank() }
                        ?: com.example.worldcup2026.data.model.MasterTeamCatalog.findTeamLogo(homeTeamStr) ?: ""
                    val awayFlagStr = intent.getStringExtra("awayFlag")?.takeIf { it.isNotBlank() }
                        ?: com.example.worldcup2026.data.model.MasterTeamCatalog.findTeamLogo(awayTeamStr) ?: ""
                    
                    val fallbackMatch = com.example.worldcup2026.data.model.Match(
                        id = if (matchId != -1) matchId else 9999,
                        tournament_id = 5,
                        homeTeam = com.example.worldcup2026.data.model.Team(id = 991, name = homeTeamStr, flagUrl = homeFlagStr, group = "Fase Regular"),
                        awayTeam = com.example.worldcup2026.data.model.Team(id = 992, name = awayTeamStr, flagUrl = awayFlagStr, group = "Fase Regular"),
                        homeScore = homeScoreVal,
                        awayScore = awayScoreVal,
                        date = java.time.LocalDate.now().toString(),
                        status = if (eventTypeStr == "end") "Finished" else "LIVE",
                        stadium = "",
                        scorers = if (scorerStr.isNotBlank()) listOf(scorerStr) else emptyList()
                    )
                    
                    if (eventTypeStr == "goal") {
                        viewModel.triggerCelebration(if (matchId != -1) matchId else 9999, fallbackMatch)
                    }
                }
            }
        }
        val filter = IntentFilter("com.example.worldcup2026.MATCH_EVENT")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            context.registerReceiver(receiver, filter)
        }
        onDispose {
            context.unregisterReceiver(receiver)
        }
    }
    
    LaunchedEffect(selectedScreen) {
        val screenName = when (selectedScreen) {
            0 -> "Calendario"
            1 -> "Prode"
            2 -> "Acerca de"
            3 -> "Ajustes"
            4 -> "Partidos del Día"
            5 -> "Posiciones"
            6 -> "Fixture"
            7 -> "Clasificación y Ascensos"
            else -> "Desconocido"
        }
        com.example.worldcup2026.data.util.AnalyticsManager.logScreenView(screenName)
    }

    LaunchedEffect(initialJoinCode) {
        if (!initialJoinCode.isNullOrBlank()) {
            selectedScreen = 1
        }
    }

    LaunchedEffect(initialMatchId, uiState) {
        if (initialMatchId != null && uiState is WorldCupUiState.Success) {
            val state = uiState as WorldCupUiState.Success
            val m = state.matches.find { it.id.toString() == initialMatchId }
            if (m != null) {
                selectedScreen = 0 // Navegar a la pantalla de partidos
                try {
                    val datePart = m.date?.substringBefore(" ")
                    if (!datePart.isNullOrBlank()) {
                        selectedDate = java.time.LocalDate.parse(datePart)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    LaunchedEffect(uiState) {
        val state = uiState as? WorldCupUiState.Success ?: return@LaunchedEffect
        if (state.champion != null) {
            val hasShown = prefs.getBoolean("has_shown_celebration_${state.champion.id}", false)
            showCelebration = !hasShown
        } else {
            showCelebration = false
        }
    }

    LaunchedEffect(context) {
        AdManager.loadInterstitialAd(context)
    }

    if (showSplash) {
        SplashScreen(onTimeout = { showSplash = false })
    } else {
        Box(modifier = Modifier.fillMaxSize()) {
            // Fondo del Estadio
            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(id = com.example.worldcup2026.R.drawable.stadium_bg),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                alpha = 0.6f
            )
            
            // Capa de oscurecimiento para legibilidad
            val isDarkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f
            val bgOverlayColor = if (isDarkTheme) Color.Black.copy(alpha = 0.82f) else MaterialTheme.colorScheme.background.copy(alpha = 0.94f)
            Box(modifier = Modifier.fillMaxSize().background(bgOverlayColor))
 
            if (com.example.worldcup2026.BuildConfig.IS_BETA && !isAdminUser && betaState.isExpired) {
                BetaExpiredMigrationScreen(
                    state = betaState,
                    isSigningIn = isBetaAdminSigningIn,
                    onDownloadOfficial = { openOfficialUpgrade(betaState.officialUpgradeUrl) },
                    onAdminSignIn = {
                        betaScope.launch {
                            isBetaAdminSigningIn = true
                            try {
                                val token = com.example.worldcup2026.data.api.AuthManager(context).signInWithGoogle()
                                if (token != null) {
                                    prodeViewModel.handleSignIn(token)
                                }
                            } finally {
                                isBetaAdminSigningIn = false
                            }
                        }
                    }
                )
            } else if (uiState is WorldCupUiState.Success && (uiState as WorldCupUiState.Success).champion != null && showCelebration) {
                // Pantalla de Celebración EXCLUYENTE
                val state = uiState as WorldCupUiState.Success
                CelebrationScreen(
                    champion = state.champion!!,
                    onDismiss = { 
                        showCelebration = false 
                        prefs.edit().putBoolean("has_shown_celebration_${state.champion.id}", true).apply()
                    }
                )
            } else if (isWatchingAd) {
                AdWatchingScreen(onComplete = {
                    isWatchingAd = false
                    showVipDialog = true
                })
            } else {
                // Scaffold normal solo si no hay festejo ni anuncio
                Scaffold(
                    containerColor = androidx.compose.ui.graphics.Color.Transparent,
                    topBar = {
                        if (selectedScreen != -1) {
                            Column {
                            val hasLiveMatches = viewModel.liveTournaments.value.any { it.value }
                            CenterAlignedTopAppBar(
                                title = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        // Siempre mostramos el título general, excepto en vistas anidadas si quisiéramos botón atrás
                                        if (selectedScreen == 4 || selectedScreen == 2) {
                                            IconButton(onClick = { selectedScreen = if (selectedScreen == 2) 3 else 0 }) {
                                                Icon(Icons.Default.ArrowBack, contentDescription = "Volver", tint = MaterialTheme.colorScheme.onSurface)
                                            }
                                        }
                                        Text(
                                            text = "ARENA PRODE",
                                            fontWeight = FontWeight.Black,
                                            color = androidx.compose.ui.graphics.Color.White,
                                            fontSize = 18.sp,
                                            maxLines = 1,
                                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(start = 16.dp)
                                        )
                                        if (hasLiveMatches) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(0xFF4CAF50).copy(alpha = livePulseAlpha))
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = "EN VIVO",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color(0xFF4CAF50),
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 9.sp
                                                )
                                            }
                                        }
                                    },
                                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                ),
                                actions = {
                                    if (isRefreshing) {
                                        Box(modifier = Modifier.padding(end = 16.dp)) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(20.dp),
                                                    strokeWidth = 2.dp,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        } else {
                                            IconButton(
                                                onClick = {
                                                    isRefreshing = true
                                                    viewModel.syncLiveResults { success ->
                                                        isRefreshing = false
                                                        android.widget.Toast.makeText(
                                                            context,
                                                            if (success) "Resultados en vivo actualizados" else "Error al sincronizar resultados",
                                                            android.widget.Toast.LENGTH_SHORT
                                                        ).show()
                                                    }
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Refresh,
                                                    contentDescription = "Sincronizar resultados",
                                                    tint = androidx.compose.ui.graphics.Color.White
                                                )
                                            }
                                        }
                                        IconButton(onClick = { 
                                            com.example.worldcup2026.data.util.SoundManager.playTic()
                                            selectedScreen = 3 
                                        }) {
                                            Icon(Icons.Default.Settings, contentDescription = "Ajustes", tint = androidx.compose.ui.graphics.Color.White)
                                        }
                                    }
                                )
                            if (com.example.worldcup2026.BuildConfig.IS_BETA) {
                                BetaDaysStrip(
                                    daysRemaining = betaState.daysRemaining,
                                    isAdmin = isAdminUser,
                                    onUpgradeClick = { openOfficialUpgrade(betaState.officialUpgradeUrl) }
                                )
                            }
                            }
                            }
                        },
                    bottomBar = {
                        Column {
                            if (isAdsEnabled) {
                                    AdmobBanner()
                                }
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.15f),
                                    contentColor = androidx.compose.ui.graphics.Color.White
                                ) {
                                    NavigationBarItem(
                                        selected = selectedScreen == 0,
                                        onClick = { 
                                            com.example.worldcup2026.data.util.SoundManager.playTic()
                                            selectedScreen = 0 
                                        },
                                        icon = { Icon(Icons.Default.Today, contentDescription = null) },
                                        label = { Text("Calendario", style = MaterialTheme.typography.labelSmall) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                        )
                                    )

                                    NavigationBarItem(
                                        selected = selectedScreen == 6,
                                        onClick = { 
                                            com.example.worldcup2026.data.util.SoundManager.playTic()
                                            selectedScreen = 6 
                                        },
                                        icon = { Icon(Icons.Default.DateRange, contentDescription = null) },
                                        label = { Text("Fixture", style = MaterialTheme.typography.labelSmall) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                        )
                                    )

                                    NavigationBarItem(
                                        selected = selectedScreen == 5,
                                        onClick = { 
                                            com.example.worldcup2026.data.util.SoundManager.playTic()
                                            selectedScreen = 5 
                                        },
                                        icon = { Icon(Icons.Default.Leaderboard, contentDescription = null) },
                                        label = { Text("Posiciones", style = MaterialTheme.typography.labelSmall) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                        )
                                    )

                                    NavigationBarItem(
                                        selected = selectedScreen == 7,
                                        onClick = { 
                                            com.example.worldcup2026.data.util.SoundManager.playTic()
                                            selectedScreen = 7 
                                        },
                                        icon = { Icon(Icons.Default.EmojiEvents, contentDescription = null) },
                                        label = { Text("Clasif.", style = MaterialTheme.typography.labelSmall) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                        )
                                    )

                                    NavigationBarItem(
                                        selected = selectedScreen == 1,
                                        onClick = { 
                                            com.example.worldcup2026.data.util.SoundManager.playTic()
                                            selectedScreen = 1 
                                        },
                                        icon = { Icon(Icons.Default.Star, contentDescription = null) },
                                        label = { Text("Prode", style = MaterialTheme.typography.labelSmall) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                        )
                                    )
                            }
                        }
                    }
                ) { paddingValues ->
                    Column(modifier = Modifier.padding(paddingValues)) {
                        val isConnected by viewModel.isServerConnected
                        if (!isConnected) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFE53935).copy(alpha = 0.15f))
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = "Desconectado",
                                        tint = Color(0xFFE53935),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Sin conexión con el servidor. Datos sin actualizar.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFE53935),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        
                        Box(modifier = Modifier.weight(1f)) {
                            when (val state = uiState) {
                            is WorldCupUiState.Loading -> {
                                SplashScreen(isLoading = true)
                            }
                            is WorldCupUiState.Success -> {
                                when (selectedScreen) {
                                    0 -> CalendarScreen(
                                        viewModel = viewModel,
                                        matches = state.matches,
                                        onNavigateToMatches = { date ->
                                            selectedDate = date
                                            selectedScreen = 4
                                        },
                                        onNavigateToProde = {
                                            selectedScreen = 1
                                        },
                                        onNavigateToStandings = {
                                            selectedScreen = 5
                                        }
                                    )
                                    1 -> ProdeScreen(worldCupViewModel = viewModel, initialJoinCode = initialJoinCode, onNavigateToSettings = { selectedScreen = 3 })
                                    2 -> AboutScreen()
                                    3 -> SettingsContainer(viewModel, onReplayTour = { selectedScreen = 0; tourStepIndex = 0; showTour = true })
                                    4 -> {
                                        if (selectedDate != null) {
                                            DailyMatchesScreen(
                                                date = selectedDate!!,
                                                matches = state.matches,
                                                viewModel = viewModel,
                                                onNavigateToTournament = { id ->
                                                    selectedTournamentForStandings = id
                                                    selectedScreen = 5
                                                },
                                                onShowVipStats = { match ->
                                                    selectedMatchForVip = match
                                                    if (isAdsEnabled) {
                                                        com.example.worldcup2026.ui.AdManager.showInterstitialAd(context) {
                                                            showVipDialog = true
                                                        }
                                                    } else {
                                                        showVipDialog = true
                                                    }
                                                },
                                                showAds = isAdsEnabled
                                            )
                                        } else {
                                            selectedScreen = 0
                                        }
                                    }
                                      5 -> {
                                          StandingsScreen(
                                              matches = state.matches,
                                              initialTournamentId = selectedTournamentForStandings ?: 5,
                                              initialTabName = null,
                                              viewModel = viewModel,
                                              onNavigateToMatch = { match ->
                                                  try {
                                                      val datePart = match.date?.substringBefore(" ")
                                                      if (!datePart.isNullOrBlank()) {
                                                          selectedDate = java.time.LocalDate.parse(datePart)
                                                          selectedScreen = 4
                                                      } else {
                                                          selectedScreen = 1
                                                      }
                                                  } catch (e: Exception) {
                                                      selectedScreen = 1
                                                  }
                                              }
                                          )
                                      }
                                      6 -> {
                                          StandingsScreen(
                                              matches = state.matches,
                                              initialTournamentId = selectedTournamentForStandings ?: 5,
                                              initialTabName = "FIXTURE",
                                              viewModel = viewModel,
                                              onNavigateToMatch = { match ->
                                                  try {
                                                      val datePart = match.date?.substringBefore(" ")
                                                      if (!datePart.isNullOrBlank()) {
                                                          selectedDate = java.time.LocalDate.parse(datePart)
                                                          selectedScreen = 4
                                                      } else {
                                                          selectedScreen = 1
                                                      }
                                                  } catch (e: Exception) {
                                                      selectedScreen = 1
                                                  }
                                              }
                                          )
                                      }
                                      7 -> QualificationSummaryScreen()
                                 }

                                  if (celebrationMatch != null) {
                                       val match = celebrationMatch!!
                                       if (match.status.equals("Finished", ignoreCase = true)) {
                                           com.example.worldcup2026.ui.MatchFinishedOverlay(
                                               match = match,
                                               onDismiss = { viewModel.dismissCelebration() }
                                           )
                                       } else {
                                           com.example.worldcup2026.ui.GoalCelebrationOverlay(
                                               match = match,
                                               onDismiss = { viewModel.dismissCelebration() }
                                           )
                                       }
                                   }

                                 if (showVipDialog && selectedMatchForVip != null) {
                                     VipStatsDialog(
                                         match = selectedMatchForVip!!,
                                         onDismiss = { 
                                             showVipDialog = false
                                             selectedMatchForVip = null
                                         }
                                     )
                                 }

                                 val houseVideoAd = AdManager.currentHouseVideoAd.value
                                 if (houseVideoAd != null) {
                                     HouseVideoAdPlayerOverlay(
                                         houseAd = houseVideoAd,
                                         onDismiss = { AdManager.dismissHouseVideoAd() }
                                     )
                                 }

                                 if (AdManager.showAdsterraInterstitialDialog.value) {
                                     AdsterraInterstitialOverlay(
                                         isRewarded = AdManager.isAdsterraInterstitialRewarded.value,
                                         onActionClicked = { AdManager.completeAdsterraInterstitialAction() },
                                         onSkipDismiss = { AdManager.dismissAdsterraInterstitialWithoutAction() }
                                     )
                                 }

                                if (pendingReward != null) {
                                    val reward = pendingReward!!
                                    
                                    AlertDialog(
                                        onDismissRequest = { viewModel.dismissRewardDialog(reward.round) },
                                        containerColor = androidx.compose.ui.graphics.Color(0xFF1E1E1E),
                                        shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
                                        icon = {
                                            Icon(
                                                imageVector = Icons.Default.Star,
                                                contentDescription = null,
                                                tint = androidx.compose.ui.graphics.Color(0xFFFFD700),
                                                modifier = Modifier.size(40.dp)
                                            )
                                        },
                                        title = {
                                            Text(
                                                text = "¡Resultados Procesados!",
                                                fontWeight = FontWeight.Black,
                                                color = androidx.compose.ui.graphics.Color.White,
                                                fontSize = 20.sp,
                                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                            )
                                        },
                                        text = {
                                            Column(
                                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                                horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
                                            ) {
                                                if (reward.points > 0) {
                                                    Text(
                                                        text = "Acertaste y sumaste",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.7f),
                                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                                    )
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(
                                                        text = "${reward.points} PUNTOS",
                                                        fontWeight = FontWeight.Black,
                                                        fontSize = 24.sp,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                                    )
                                                    Spacer(modifier = Modifier.height(8.dp))
                                                    Text(
                                                        text = "¡Obtuviste ${reward.hours} horas sin publicidad como recompensa!",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = androidx.compose.ui.graphics.Color.White,
                                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                                    )
                                                } else {
                                                    Text(
                                                        text = "No lograste sumar puntos en el Prode para esta fecha.",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.7f),
                                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                                    )
                                                    Spacer(modifier = Modifier.height(8.dp))
                                                    Text(
                                                        text = "¡Mucha suerte en la siguiente fecha! Sigues participando.",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = androidx.compose.ui.graphics.Color.White,
                                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                                    )
                                                }
                                            }
                                        },
                                        confirmButton = {
                                            Column(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                if (reward.points > 0) {
                                                    OutlinedButton(
                                                        onClick = {
                                                            val sendIntent = Intent().apply {
                                                                action = Intent.ACTION_SEND
                                                                putExtra(
                                                                    Intent.EXTRA_TEXT,
                                                                    "🏆 ¡Sumé ${reward.points} PUNTOS en la Jornada de Arena Prode y gané ${reward.hours}hs sin publicidad! ⚽🔥\nDescargá la app y jugá el prode: https://ellocodelpedal.duckdns.org/join"
                                                                )
                                                                type = "text/plain"
                                                            }
                                                            val shareIntent = Intent.createChooser(sendIntent, "Compartir en redes sociales")
                                                            context.startActivity(shareIntent)
                                                        },
                                                        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                                                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFFD700)),
                                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFFD700)),
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Icon(Icons.Default.Share, contentDescription = "Compartir", modifier = Modifier.size(16.dp))
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Text("COMPARTIR EN REDES", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                                    }
                                                }
                                                Button(
                                                    onClick = { viewModel.dismissRewardDialog(reward.round) },
                                                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Text(
                                                        text = if (reward.points > 0) "¡EXCELENTE!" else "ENTENDIDO",
                                                        color = androidx.compose.ui.graphics.Color.White,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    )
                                }
                            }
                            is WorldCupUiState.Error -> {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                                    Text("Error al cargar datos", color = androidx.compose.ui.graphics.Color.White)
                                }
                            }
                        }
                    }

                        val changelogInfo by viewModel.changelogInfo
                        if (changelogInfo != null) {
                            ChangelogDialog(
                                versionName = changelogInfo!!.versionName,
                                versionCode = changelogInfo!!.versionCode,
                                releaseNotes = changelogInfo!!.releaseNotes,
                                onDismiss = { viewModel.dismissChangelogDialog() }
                            )
                        }

                        val updateInfo by viewModel.appUpdateInfo
                        if (updateInfo != null) {
                            UpdateAvailableDialog(
                                updateInfo = updateInfo!!,
                                onDismiss = { viewModel.dismissUpdateDialog() }
                            )
                        }

                        val isAdBlockerActive by viewModel.isAdBlockerDetected
                        if (isAdBlockerActive && isAdsEnabled) {
                            AlertDialog(
                                onDismissRequest = { /* No descartable hasta desactivar o reintentar */ },
                                containerColor = androidx.compose.ui.graphics.Color(0xFF1E1E1E),
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
                                icon = {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = "Bloqueador detectado",
                                        tint = androidx.compose.ui.graphics.Color(0xFFFF5252),
                                        modifier = Modifier.size(44.dp)
                                    )
                                },
                                title = {
                                    Text(
                                        text = "🚫 Bloqueador Detectado",
                                        fontWeight = FontWeight.Black,
                                        color = androidx.compose.ui.graphics.Color.White,
                                        fontSize = 19.sp,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                },
                                text = {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "Hemos detectado un bloqueador de anuncios (AdBlock, DNS privado o VPN) activo.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.85f),
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = "Para continuar disfrutando de las estadísticas en vivo, el Prode y todas las funciones gratuitas, por favor desactiva tu bloqueador de anuncios.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = androidx.compose.ui.graphics.Color(0xFFFFD700),
                                            fontWeight = FontWeight.Bold,
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                    }
                                },
                                confirmButton = {
                                    Button(
                                        onClick = { viewModel.checkAdBlocker() },
                                        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("REINTENTAR / YA LO DESACTIVÉ", fontWeight = FontWeight.Black, fontSize = 13.sp)
                                    }
                                }
                            )
                        }
                    }
                }
            }

            if (!showSplash && !showCelebration && !isWatchingAd && showTour) {
                InteractiveJourneyTour(
                    currentStepIndex = tourStepIndex,
                    onStepChange = { nextIndex ->
                        tourStepIndex = nextIndex
                        if (nextIndex in interactiveJourneySteps.indices) {
                            val nextTargetScreen = interactiveJourneySteps[nextIndex].screenTarget
                            if (nextTargetScreen == 4 && selectedDate == null) {
                                selectedDate = java.time.LocalDate.now()
                            }
                            selectedScreen = nextTargetScreen
                        }
                    },
                    onTourFinished = {
                        showTour = false
                        tourStepIndex = 0
                        selectedScreen = 0
                        prefs.edit().putBoolean("has_completed_showcase_tour_v1", true).apply()
                    }
                )
            }
        }
    }
}
