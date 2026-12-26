package com.example.worldcup2026.data.api

import com.example.worldcup2026.data.model.Group
import com.example.worldcup2026.data.model.Match
import com.example.worldcup2026.data.model.Team
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import retrofit2.http.Path
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory
import java.net.InetAddress
import java.net.Socket
import java.lang.reflect.Type
import com.google.gson.JsonDeserializer
import com.google.gson.JsonElement
import com.google.gson.JsonDeserializationContext

interface WorldCupApiService {
    @GET("api/tournaments")
    suspend fun getTournaments(): List<ApiTournament>
    @GET("api/teams")
    suspend fun getTeams(@Query("tournament_id") tournamentId: Int? = null): List<Team>

    @GET("api/groups")
    suspend fun getGroups(@Query("tournament_id") tournamentId: Int? = null): List<Group>

    @GET("api/matches")
    suspend fun getMatches(@Query("tournament_id") tournamentId: Int? = null): List<Match>

    @GET("api/matches/live")
    suspend fun getLiveMatches(@Query("tournament_id") tournamentId: Int? = null): List<LiveMatchDto>

    @GET("api/tournaments/{id}/annual-standings")
    suspend fun getAnnualStandings(@Path("id") tournamentId: Int): List<AnnualStandingDto>

    @GET("api/tournaments/{id}/descenso-standings")
    suspend fun getDescensoStandings(@Path("id") tournamentId: Int): List<DescensoStandingDto>

    @GET("api/tournaments/{id}/goleadores")
    suspend fun getGoleadores(@Path("id") tournamentId: Int): List<GoleadorDto>

    @GET("api/tournaments/qualification-summary")
    suspend fun getQualificationSummary(): QualificationSummaryDto

    @GET("api/matches/{id}/ai-prediction")
    suspend fun getMatchAiPrediction(@Path("id") matchId: Int): AiPredictionDto

    @retrofit2.http.POST("api/admin/match/update")
    suspend fun updateMatchAdmin(@retrofit2.http.Body req: AdminMatchUpdateRequest): retrofit2.Response<Unit>

    @GET("api/admin/scrapers/status")
    suspend fun getScrapersStatus(): ScrapersStatusResponse

    @retrofit2.http.POST("api/admin/scrapers/run")
    suspend fun runScrapersAdmin(
        @Query("tournament_id") tournamentId: Int? = null
    ): retrofit2.Response<Unit>

    @retrofit2.http.POST("api/admin/scrapers/toggle")
    suspend fun toggleScraperAdmin(
        @Query("tournament_id") tournamentId: Int,
        @Query("active") active: Boolean
    ): retrofit2.Response<Unit>

    @retrofit2.http.POST("api/admin/tournaments/edit")
    suspend fun editTournamentAdmin(
        @retrofit2.http.Body req: AdminTournamentEditRequest
    ): retrofit2.Response<AdminTournamentEditResponse>

    @retrofit2.http.POST("api/admin/teams/edit")
    suspend fun editTeamAdmin(
        @retrofit2.http.Body req: AdminTeamEditRequest
    ): retrofit2.Response<AdminTeamEditResponse>

    @retrofit2.http.DELETE("api/admin/matches/{match_id}")
    suspend fun deleteMatchAdmin(
        @Path("match_id") matchId: Int
    ): retrofit2.Response<Unit>

    @retrofit2.http.GET("api/admin/round/summary")
    suspend fun getRoundsSummary(
        @Query("tournament_id") tournamentId: Int
    ): TournamentRoundsSummaryResponse

    @retrofit2.http.POST("api/admin/round/reschedule")
    suspend fun rescheduleRoundAdmin(
        @retrofit2.http.Body req: RescheduleRoundRequest
    ): retrofit2.Response<RescheduleRoundResponse>

    @retrofit2.http.POST("api/admin/match/reschedule")
    suspend fun rescheduleMatchAdmin(
        @retrofit2.http.Body req: RescheduleMatchRequest
    ): retrofit2.Response<RescheduleMatchResponse>
}

data class RescheduleMatchRequest(
    val match_id: Int,
    val days_offset: Int? = 0,
    val new_date: String? = null,
    val new_time: String? = null,
    val is_manual_override: Boolean? = true
)

data class RescheduleMatchResponse(
    val status: String,
    val match_id: Int,
    val old_date: String?,
    val new_date: String?,
    val is_manual_override: Boolean?
)

data class RescheduleRoundRequest(
    val tournament_id: Int,
    val matchday: Int,
    val days_offset: Int? = 0,
    val new_date: String? = null,
    val new_time: String? = null,
    val is_manual_override: Boolean? = true
)

data class RescheduleRoundResponse(
    val status: String,
    val tournament_id: Int,
    val matchday: Int,
    val updated_count: Int
)

data class RoundSummaryItem(
    val matchday: Int,
    val total_matches: Int,
    val min_date: String?,
    val max_date: String?
)

data class TournamentRoundsSummaryResponse(
    val tournament_id: Int,
    val rounds: List<RoundSummaryItem>
)

data class AdminTeamEditRequest(
    val team_id: Int,
    val name: String? = null,
    val flag_url: String? = null,
    val image_base64: String? = null,
    val file_extension: String? = ".png"
)

data class AdminTeamEditResponse(
    val status: String,
    val message: String? = null,
    val team_id: Int? = null,
    val name: String? = null,
    val flagUrl: String? = null
)

data class AdminTournamentEditRequest(
    val tournament_id: Int,
    val name: String? = null,
    val logo_url: String? = null,
    val image_base64: String? = null,
    val file_extension: String? = ".png"
)

data class AdminTournamentEditResponse(
    val status: String,
    val message: String? = null,
    val tournament_id: Int? = null,
    val name: String? = null,
    val logo_url: String? = null
)

data class ApiTournament(
    val id: Int,
    val name: String,
    val type: String,
    val category: String? = null,
    val is_active: Boolean = true,
    val order: Int = 0,
    val logo_url: String? = null
)

data class ScraperStatusItem(
    val tournament_id: Int,
    val tournament_name: String,
    val type: String,
    val category: String? = null,
    val match_count: Int,
    val live_count: Int,
    val latest_date: String?,
    val status: String,
    val is_active: Boolean = true
)

data class ScrapersStatusResponse(
    val status: String,
    val scrapers: List<ScraperStatusItem>
)

data class AdminMatchUpdateRequest(
    val matchId: Int,
    val homeScore: Int?,
    val awayScore: Int?,
    val status: String
)

data class AnnualStandingDto(
    val pos: Int,
    val team_id: Int,
    val team_name: String,
    val logo_url: String,
    val pj: Int,
    val g: Int,
    val e: Int,
    val p: Int,
    val gf: Int,
    val gc: Int,
    val dg: Int,
    val pts: Int
)

data class DescensoStandingDto(
    val pos: Int,
    val team_id: Int,
    val team_name: String,
    val logo_url: String,
    val historical_pts: Int,
    val historical_pj: Int,
    val current_pts: Int,
    val current_pj: Int,
    val total_pts: Int,
    val total_pj: Int,
    val promedio: Double
)

data class AiTopScoreDto(
    val home: Int,
    val away: Int,
    val prob: Int
)

data class AiPredictionDto(
    @com.google.gson.annotations.SerializedName("match_id") val matchId: Int,
    @com.google.gson.annotations.SerializedName("tournament_id") val tournamentId: Int? = null,
    @com.google.gson.annotations.SerializedName("model_version") val modelVersion: String = "poisson_dc_v1",
    @com.google.gson.annotations.SerializedName("home_team") val homeTeam: String = "",
    @com.google.gson.annotations.SerializedName("away_team") val awayTeam: String = "",
    @com.google.gson.annotations.SerializedName("home_xg") val homeXg: Double = 0.0,
    @com.google.gson.annotations.SerializedName("away_xg") val awayXg: Double = 0.0,
    @com.google.gson.annotations.SerializedName("home_prob") val homeProb: Int = 34,
    @com.google.gson.annotations.SerializedName("draw_prob") val drawProb: Int = 33,
    @com.google.gson.annotations.SerializedName("away_prob") val awayProb: Int = 33,
    val confidence: String = "Parejo",
    @com.google.gson.annotations.SerializedName("suggested_winner") val suggestedWinner: String = "L,E",
    @com.google.gson.annotations.SerializedName("suggested_label") val suggestedLabel: String = "",
    @com.google.gson.annotations.SerializedName("suggested_home_score") val suggestedHomeScore: Int = 1,
    @com.google.gson.annotations.SerializedName("suggested_away_score") val suggestedAwayScore: Int = 0,
    @com.google.gson.annotations.SerializedName("top_scores") val topScores: List<AiTopScoreDto> = emptyList(),
    @com.google.gson.annotations.SerializedName("tactical_keys") val tacticalKeys: List<String> = emptyList(),
    @com.google.gson.annotations.SerializedName("summary_text") val summaryText: String = "",
    @com.google.gson.annotations.SerializedName("narrative_source") val narrativeSource: String = "poisson_rules",
    val cached: Boolean = false,
    @com.google.gson.annotations.SerializedName("updated_at") val updatedAt: String = ""
)

data class GoleadorDto(
    val pos: Int,
    val player_name: String,
    val team_name: String,
    val logo_url: String,
    val goals: Int
)

data class CupSlotDto(
    val slot_order: Int = 0,
    val team_name: String = "",
    val logo_url: String = "",
    val stage: String = "",
    val source: String = "",
    val status: String = "PENDING",
    val is_extra_conmebol: Boolean = false,
    val detail: String = ""
)

data class AnnualBadgeDto(
    val team_name: String = "",
    val code: String = "",
    val short_label: String = "",
    val detail: String = "",
    val color_hex: String = "#00E676"
)

data class MovementSlotDto(
    val label: String = "",
    val team_name: String = "",
    val logo_url: String = "",
    val status: String = "PENDING",
    val detail: String = ""
)

data class DivisionParticipantDto(
    val team_name: String = "",
    val logo_url: String = "",
    val origin: String = "STAY",
    val detail: String = ""
)

data class DivisionMovementDto(
    val id: String = "",
    val name: String = "",
    val subtitle: String = "",
    val ascensos: List<MovementSlotDto> = emptyList(),
    val descensos: List<MovementSlotDto> = emptyList(),
    val target_teams_2027: Int = 0,
    val participants_note: String = "",
    val participants_2027: List<DivisionParticipantDto> = emptyList()
)

data class CountryCupTeamDto(
    val team_name: String = "",
    val logo_url: String = "",
    val source: String = "",
    val stage: String = "",
    val status: String = "CONFIRMED"
)

data class CountryQualificationDto(
    val country_code: String = "",
    val country_name: String = "",
    val flag_url: String = "",
    val total_slots: Int = 4,
    val confirmed_count: Int = 0,
    val note: String = "",
    val teams: List<CountryCupTeamDto> = emptyList()
)

data class QualificationSummaryDto(
    val season: Int = 2026,
    val target_cups_year: Int = 2027,
    val updated_at: String = "",
    val libertadores: List<CupSlotDto> = emptyList(),
    val sudamericana: List<CupSlotDto> = emptyList(),
    val liberated_spots: List<String> = emptyList(),
    val notes: List<String> = emptyList(),
    val annual_badges: List<AnnualBadgeDto> = emptyList(),
    val divisions: List<DivisionMovementDto> = emptyList(),
    val libertadores_countries: List<CountryQualificationDto> = emptyList(),
    val sudamericana_countries: List<CountryQualificationDto> = emptyList()
)

data class LiveMatchDto(
    val matchId: Int,
    val tournament_id: Int? = null,
    val homeScore: Int?,
    val awayScore: Int?,
    val homePenalties: Int? = null,
    val awayPenalties: Int? = null,
    val status: String,
    val homePossession: Int?,
    val awayPossession: Int?,
    val homeShots: Int?,
    val awayShots: Int?,
    val homeFouls: Int?,
    val awayFouls: Int?,
    val homeCorners: Int?,
    val awayCorners: Int?,
    val homeSaves: Int?,
    val awaySaves: Int?,
    val homeYellowCards: Int?,
    val awayYellowCards: Int?,
    val homeRedCards: Int?,
    val awayRedCards: Int?,
    val homePasses: String?,
    val awayPasses: String?,
    val scorers: List<String>?,
    val events: List<String>?,
    val clock: String?
)

class TeamDeserializer : JsonDeserializer<Team> {
    override fun deserialize(json: JsonElement?, typeOfT: Type?, context: JsonDeserializationContext?): Team {
        if (json == null || json.isJsonNull || !json.isJsonObject) {
            return Team(180, "Por definirse", "", "TBD", null, emptyList())
        }
        val obj = json.asJsonObject
        val id = if (obj.has("id") && !obj.get("id").isJsonNull) obj.get("id").asInt else 180
        val name = if (obj.has("name") && !obj.get("name").isJsonNull) obj.get("name").asString else "Por definirse"
        val flagUrl = if (obj.has("flagUrl") && !obj.get("flagUrl").isJsonNull) obj.get("flagUrl").asString else ""
        val group = if (obj.has("group") && !obj.get("group").isJsonNull) obj.get("group").asString else "TBD"
        val tournamentId = if (obj.has("tournament_id") && !obj.get("tournament_id").isJsonNull) obj.get("tournament_id").asInt else null
        return Team(id, name, flagUrl, group, tournamentId, emptyList())
    }
}

class Tls12SocketFactory(private val delegate: SSLSocketFactory) : SSLSocketFactory() {
    override fun getDefaultCipherSuites(): Array<String> = delegate.defaultCipherSuites
    override fun getSupportedCipherSuites(): Array<String> = delegate.supportedCipherSuites
    override fun createSocket(s: Socket, host: String, port: Int, autoClose: Boolean): Socket =
        patch(delegate.createSocket(s, host, port, autoClose))
    override fun createSocket(host: String, port: Int): Socket =
        patch(delegate.createSocket(host, port))
    override fun createSocket(host: String, port: Int, localHost: InetAddress, localPort: Int): Socket =
        patch(delegate.createSocket(host, port, localHost, localPort))
    override fun createSocket(host: InetAddress, port: Int): Socket =
        patch(delegate.createSocket(host, port))
    override fun createSocket(address: InetAddress, port: Int, localAddress: InetAddress, localPort: Int): Socket =
        patch(delegate.createSocket(address, port, localAddress, localPort))

    private fun patch(socket: Socket): Socket {
        if (socket is SSLSocket) {
            val supported = socket.supportedProtocols.toSet()
            val enabled = mutableListOf<String>()
            if (supported.contains("TLSv1.3")) enabled.add("TLSv1.3")
            if (supported.contains("TLSv1.2")) enabled.add("TLSv1.2")
            if (enabled.isNotEmpty()) {
                socket.enabledProtocols = enabled.toTypedArray()
            }
        }
        return socket
    }
}

object NetworkModule {
    const val BASE_URL = "https://ellocodelpedal.duckdns.org/"

    private val trustAllCerts = arrayOf<TrustManager>(
        object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
            override fun getAcceptedIssuers(): Array<X509Certificate> = arrayOf()
        }
    )

    private val sslContext = try {
        SSLContext.getInstance("TLS").apply {
            init(null, trustAllCerts, SecureRandom())
        }
    } catch (e: Exception) {
        null
    }

    private val customGson = com.google.gson.GsonBuilder()
        .registerTypeAdapter(Team::class.java, TeamDeserializer())
        .create()

    private fun fetchFirebaseToken(forceRefresh: Boolean): String? = try {
        val user = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
        if (user != null) {
            com.google.android.gms.tasks.Tasks.await(
                user.getIdToken(forceRefresh),
                10,
                TimeUnit.SECONDS
            )?.token
        } else null
    } catch (_: Exception) {
        null
    }

    private val adminFirebaseAuthInterceptor = Interceptor { chain ->
        val original = chain.request()
        if (!original.url.encodedPath.startsWith("/api/admin/") || original.header("Authorization") != null) {
            return@Interceptor chain.proceed(original)
        }
        val token = fetchFirebaseToken(false)
        val req = if (!token.isNullOrBlank()) {
            original.newBuilder().header("Authorization", "Bearer $token").build()
        } else {
            original
        }
        val resp = chain.proceed(req)
        if (resp.code == 401 && !token.isNullOrBlank()) {
            val freshToken = fetchFirebaseToken(true)
            if (!freshToken.isNullOrBlank() && freshToken != token) {
                resp.close()
                val retryReq = original.newBuilder().header("Authorization", "Bearer $freshToken").build()
                return@Interceptor chain.proceed(retryReq)
            }
        }
        resp
    }

    private val okHttpClient = OkHttpClient.Builder().apply {
        connectTimeout(90, TimeUnit.SECONDS)
        readTimeout(90, TimeUnit.SECONDS)
        writeTimeout(90, TimeUnit.SECONDS)
        retryOnConnectionFailure(true)
        addInterceptor(adminFirebaseAuthInterceptor)
        connectionSpecs(listOf(
            okhttp3.ConnectionSpec.MODERN_TLS,
            okhttp3.ConnectionSpec.COMPATIBLE_TLS,
            okhttp3.ConnectionSpec.CLEARTEXT
        ))
        if (sslContext != null) {
            sslSocketFactory(Tls12SocketFactory(sslContext.socketFactory), trustAllCerts[0] as X509TrustManager)
            hostnameVerifier { _, _ -> true }
        }
    }.build()

    val telemetryHttpClient: OkHttpClient by lazy {
        okHttpClient.newBuilder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .retryOnConnectionFailure(false)
            .build()
    }

    val apiService: WorldCupApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(customGson))
            .build()
            .create(WorldCupApiService::class.java)
    }

    const val PRODE_BASE_URL = "https://ellocodelpedal.duckdns.org/"

    val prodeApiService: ProdeApiService by lazy {
        Retrofit.Builder()
            .baseUrl(PRODE_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(customGson))
            .build()
            .create(ProdeApiService::class.java)
    }
}
