package com.example.worldcup2026.data.model

data class MasterTeam(
    val name: String,
    val flagUrl: String,
    val tournamentId: Int,
    val categoryName: String
)

data class MasterTournament(
    val id: Int,
    val name: String,
    val displayName: String,
    val category: String,
    val isActive: Boolean = false,
    val logoUrl: String? = null
)

object MasterTeamCatalog {

    // 0. LISTA CANÓNICA OFICIAL DE TORNEOS (Categorizados en AFA, CONMEBOL, FIFA, OTROS TORNEOS)
    val MASTER_TOURNAMENTS = listOf(
        // AFA
        MasterTournament(6, "Copa Argentina", "Copa Argentina", "AFA", isActive = true, logoUrl = "https://a.espncdn.com/i/leaguelogos/soccer/500/1884.png"),
        MasterTournament(5, "Liga Profesional", "LPF", "AFA", isActive = true, logoUrl = "https://a.espncdn.com/i/leaguelogos/soccer/500/1.png"),
        MasterTournament(7, "Torneo Primera Nacional", "Primera Nacional", "AFA", isActive = true, logoUrl = "https://a.espncdn.com/i/leaguelogos/soccer/500/78.png"),
        MasterTournament(15, "Torneo Federal A", "Federal A", "AFA", isActive = true, logoUrl = "https://a.espncdn.com/i/leaguelogos/soccer/500/2281.png"),
        MasterTournament(8, "Primera B Metropolitana", "Primera B Metro", "AFA", isActive = true, logoUrl = "https://a.espncdn.com/i/leaguelogos/soccer/500/79.png"),
        MasterTournament(34, "Trofeo de Campeones", "Trofeo de Campeones", "AFA", isActive = true, logoUrl = "https://imagecache.365scores.com/image/upload/f_png,w_80,h_80,c_limit,q_auto:eco,d_Competitions:default1.png/v7/Competitions/7285"),
        MasterTournament(26, "Supercopa Argentina", "Supercopa Argentina", "AFA", isActive = false, logoUrl = "https://imagecache.365scores.com/image/upload/f_png,w_80,h_80,c_limit,q_auto:eco,d_Competitions:default1.png/v1/Competitions/5433"),
        MasterTournament(27, "Supercopa Internacional", "Supercopa Internacional", "AFA", isActive = false, logoUrl = "https://imagecache.365scores.com/image/upload/f_png,w_80,h_80,c_limit,q_auto:eco,d_Competitions:default1.png/v1/Competitions/8470"),
        MasterTournament(19, "Amistosos AFA", "Amistosos AFA", "AFA", isActive = false, logoUrl = "https://a.espncdn.com/i/leaguelogos/soccer/500/1.png"),

        // CONMEBOL
        MasterTournament(24, "Copa América", "Copa América", "CONMEBOL", isActive = false, logoUrl = "https://a.espncdn.com/i/leaguelogos/soccer/500/19.png"),
        MasterTournament(2, "Eliminatorias Sudamericanas", "Eliminatorias", "CONMEBOL", isActive = false, logoUrl = "https://a.espncdn.com/i/leaguelogos/soccer/500/19.png"),
        MasterTournament(3, "Copa Conmebol Libertadores", "Libertadores", "CONMEBOL", isActive = true, logoUrl = "https://a.espncdn.com/i/leaguelogos/soccer/500/2683.png"),
        MasterTournament(4, "Copa Conmebol Sudamericana", "Sudamericana", "CONMEBOL", isActive = true, logoUrl = "https://a.espncdn.com/i/leaguelogos/soccer/500/2684.png"),
        MasterTournament(33, "Recopa Sudamericana", "Recopa Sudamericana", "CONMEBOL", isActive = false, logoUrl = "https://a.espncdn.com/i/leaguelogos/soccer/500/19.png"),
        MasterTournament(21, "Amistosos Conmebol", "Amistosos Conmebol", "CONMEBOL", isActive = false, logoUrl = "https://a.espncdn.com/i/leaguelogos/soccer/500/19.png"),

        // FIFA
        MasterTournament(1, "Campeonato Mundial De Fútbol", "Mundial 2026", "FIFA", isActive = false, logoUrl = "https://a.espncdn.com/i/leaguelogos/soccer/500/4.png"),
        MasterTournament(12, "Finalísima", "Finalísima", "FIFA", isActive = false, logoUrl = "https://a.espncdn.com/i/leaguelogos/soccer/500/4.png"),
        MasterTournament(22, "Campeonato Mundial de Clubes", "Mundial Clubes", "FIFA", isActive = false, logoUrl = "https://a.espncdn.com/i/leaguelogos/soccer/500/4.png"),
        MasterTournament(23, "Copa Intercontinental", "Intercontinental", "FIFA", isActive = false, logoUrl = "https://a.espncdn.com/i/leaguelogos/soccer/500/4.png"),
        MasterTournament(14, "Amistosos FIFA", "Amistosos FIFA", "FIFA", isActive = true, logoUrl = "https://a.espncdn.com/i/leaguelogos/soccer/500/4.png"),

        // OTROS TORNEOS
        MasterTournament(9, "Brasileirão", "Brasileirão", "OTROS TORNEOS", isActive = true, logoUrl = "https://a.espncdn.com/i/leaguelogos/soccer/500/85.png"),
        MasterTournament(31, "La Liga", "La Liga", "OTROS TORNEOS", isActive = true, logoUrl = "https://a.espncdn.com/i/leaguelogos/soccer/500/15.png")
    )

    val ACTIVE_TOURNAMENTS = MASTER_TOURNAMENTS.filter { it.isActive }
    val ACTIVE_TOURNAMENT_IDS = ACTIVE_TOURNAMENTS.map { it.id }.toSet()

    // 1. SELECCIONES OFICIALES CONMEBOL (10)
    val CONMEBOL_SELECTIONS = listOf(
        MasterTeam("Argentina", "https://a.espncdn.com/i/teamlogos/soccer/500/202.png", 2, "CONMEBOL"),
        MasterTeam("Bolivia", "https://a.espncdn.com/i/teamlogos/soccer/500/203.png", 2, "CONMEBOL"),
        MasterTeam("Brasil", "https://a.espncdn.com/i/teamlogos/soccer/500/205.png", 2, "CONMEBOL"),
        MasterTeam("Chile", "https://ellocodelpedal.duckdns.org/img/teams/chile.png", 2, "CONMEBOL"),
        MasterTeam("Colombia", "https://ellocodelpedal.duckdns.org/img/teams/colombia.png", 2, "CONMEBOL"),
        MasterTeam("Ecuador", "https://a.espncdn.com/i/teamlogos/soccer/500/209.png", 2, "CONMEBOL"),
        MasterTeam("Paraguay", "https://ellocodelpedal.duckdns.org/img/teams/paraguay.png", 2, "CONMEBOL"),
        MasterTeam("Perú", "https://ellocodelpedal.duckdns.org/img/teams/peru.png", 2, "CONMEBOL"),
        MasterTeam("Uruguay", "https://ellocodelpedal.duckdns.org/img/teams/uruguay.png", 2, "CONMEBOL"),
        MasterTeam("Venezuela", "https://ellocodelpedal.duckdns.org/img/teams/venezuela.png", 2, "CONMEBOL")
    )

    // 2. LIGA PROFESIONAL DE FÚTBOL 2027 (30)
    val LIGA_PROFESIONAL = listOf(
        MasterTeam("Deportivo Madryn", "https://a.espncdn.com/i/teamlogos/soccer/500/17701.png", 5, "Liga Profesional"),
        MasterTeam("Argentinos Juniors", "https://a.espncdn.com/i/teamlogos/soccer/500/3.png", 5, "Liga Profesional"),
        MasterTeam("Atlético Tucumán", "https://a.espncdn.com/i/teamlogos/soccer/500/9785.png", 5, "Liga Profesional"),
        MasterTeam("Banfield", "https://a.espncdn.com/i/teamlogos/soccer/500/235.png", 5, "Liga Profesional"),
        MasterTeam("Barracas Central", "https://a.espncdn.com/i/teamlogos/soccer/500/10060.png", 5, "Liga Profesional"),
        MasterTeam("Belgrano (Córdoba)", "https://a.espncdn.com/i/teamlogos/soccer/500/4.png", 5, "Liga Profesional"),
        MasterTeam("Boca Juniors", "https://a.espncdn.com/i/teamlogos/soccer/500/5.png", 5, "Liga Profesional"),
        MasterTeam("Central Córdoba (Santiago del Estero)", "https://a.espncdn.com/i/teamlogos/soccer/500/11989.png", 5, "Liga Profesional"),
        MasterTeam("Defensa y Justicia", "https://a.espncdn.com/i/teamlogos/soccer/500/8950.png", 5, "Liga Profesional"),
        MasterTeam("Deportivo Riestra", "https://a.espncdn.com/i/teamlogos/soccer/500/17702.png", 5, "Liga Profesional"),
        MasterTeam("Estudiantes de La Plata", "https://a.espncdn.com/i/teamlogos/soccer/500/8.png", 5, "Liga Profesional"),
        MasterTeam("Godoy Cruz Antonio Tomba", "https://a.espncdn.com/i/teamlogos/soccer/500/6756.png", 5, "Liga Profesional"),
        MasterTeam("Gimnasia y Esgrima (Mendoza)", "https://a.espncdn.com/i/teamlogos/soccer/500/17703.png", 5, "Liga Profesional"),
        MasterTeam("Gimnasia La Plata", "https://a.espncdn.com/i/teamlogos/soccer/500/9.png", 5, "Liga Profesional"),
        MasterTeam("Huracán", "https://a.espncdn.com/i/teamlogos/soccer/500/10.png", 5, "Liga Profesional"),
        MasterTeam("Independiente", "https://a.espncdn.com/i/teamlogos/soccer/500/11.png", 5, "Liga Profesional"),
        MasterTeam("Independiente Rivadavia", "https://a.espncdn.com/i/teamlogos/soccer/500/9744.png", 5, "Liga Profesional"),
        MasterTeam("Instituto (Córdoba)", "https://a.espncdn.com/i/teamlogos/soccer/500/2975.png", 5, "Liga Profesional"),
        MasterTeam("Lanús", "https://a.espncdn.com/i/teamlogos/soccer/500/12.png", 5, "Liga Profesional"),
        MasterTeam("Newell's Old Boys", "https://a.espncdn.com/i/teamlogos/soccer/500/14.png", 5, "Liga Profesional"),
        MasterTeam("Platense", "https://a.espncdn.com/i/teamlogos/soccer/500/7764.png", 5, "Liga Profesional"),
        MasterTeam("Racing Club", "https://a.espncdn.com/i/teamlogos/soccer/500/15.png", 5, "Liga Profesional"),
        MasterTeam("River Plate", "https://a.espncdn.com/i/teamlogos/soccer/500/16.png", 5, "Liga Profesional"),
        MasterTeam("Rosario Central", "https://a.espncdn.com/i/teamlogos/soccer/500/17.png", 5, "Liga Profesional"),
        MasterTeam("San Lorenzo", "https://a.espncdn.com/i/teamlogos/soccer/500/18.png", 5, "Liga Profesional"),
        MasterTeam("Sarmiento (Junín)", "https://a.espncdn.com/i/teamlogos/soccer/500/10158.png", 5, "Liga Profesional"),
        MasterTeam("Talleres (Córdoba)", "https://a.espncdn.com/i/teamlogos/soccer/500/19.png", 5, "Liga Profesional"),
        MasterTeam("Tigre", "https://a.espncdn.com/i/teamlogos/soccer/500/7767.png", 5, "Liga Profesional"),
        MasterTeam("Unión (Santa Fe)", "https://a.espncdn.com/i/teamlogos/soccer/500/20.png", 5, "Liga Profesional"),
        MasterTeam("Vélez Sarsfield", "https://a.espncdn.com/i/teamlogos/soccer/500/21.png", 5, "Liga Profesional")
    )

    // 3. PRIMERA NACIONAL (36)
    val PRIMERA_NACIONAL = listOf(
        MasterTeam("Acassuso", "https://a.espncdn.com/i/teamlogos/soccer/500/10058.png", 7, "Primera Nacional"),
        MasterTeam("Agropecuario", "https://a.espncdn.com/i/teamlogos/soccer/500/17700.png", 7, "Primera Nacional"),
        MasterTeam("All Boys", "https://a.espncdn.com/i/teamlogos/soccer/500/234.png", 7, "Primera Nacional"),
        MasterTeam("Almagro", "https://a.espncdn.com/i/teamlogos/soccer/500/2972.png", 7, "Primera Nacional"),
        MasterTeam("Almirante Brown", "https://a.espncdn.com/i/teamlogos/soccer/500/9740.png", 7, "Primera Nacional"),
        MasterTeam("Atlanta", "https://a.espncdn.com/i/teamlogos/soccer/500/10059.png", 7, "Primera Nacional"),
        MasterTeam("Atletico Rafaela", "https://a.espncdn.com/i/teamlogos/soccer/500/2384.png", 7, "Primera Nacional"),
        MasterTeam("Central Norte", "https://a.espncdn.com/i/teamlogos/soccer/500/10061.png", 7, "Primera Nacional"),
        MasterTeam("Chacarita Juniors", "https://a.espncdn.com/i/teamlogos/soccer/500/6.png", 7, "Primera Nacional"),
        MasterTeam("Chaco For Ever", "https://a.espncdn.com/i/teamlogos/soccer/500/10156.png", 7, "Primera Nacional"),
        MasterTeam("Ciudad de Bolívar", "https://a.espncdn.com/i/teamlogos/soccer/500/20340.png", 7, "Primera Nacional"),
        MasterTeam("Colegiales", "https://a.espncdn.com/i/teamlogos/soccer/500/10062.png", 7, "Primera Nacional"),
        MasterTeam("Colón (Santa Fe)", "https://a.espncdn.com/i/teamlogos/soccer/500/7.png", 7, "Primera Nacional"),
        MasterTeam("Defensores de Belgrano", "https://a.espncdn.com/i/teamlogos/soccer/500/9741.png", 7, "Primera Nacional"),
        MasterTeam("Deportivo Madryn", "https://a.espncdn.com/i/teamlogos/soccer/500/17701.png", 7, "Primera Nacional"),
        MasterTeam("Deportivo Maipú", "https://a.espncdn.com/i/teamlogos/soccer/500/19688.png", 7, "Primera Nacional"),
        MasterTeam("Deportivo Morón", "https://a.espncdn.com/i/teamlogos/soccer/500/9742.png", 7, "Primera Nacional"),
        MasterTeam("Estudiantes (Buenos Aires)", "https://a.espncdn.com/i/teamlogos/soccer/500/10063.png", 7, "Primera Nacional"),
        MasterTeam("Ferro Carril Oeste", "https://a.espncdn.com/i/teamlogos/soccer/500/9743.png", 7, "Primera Nacional"),
        MasterTeam("Gimnasia y Esgrima (Jujuy)", "https://a.espncdn.com/i/teamlogos/soccer/500/2973.png", 7, "Primera Nacional"),
        MasterTeam("Gimnasia y Tiro (Salta)", "https://a.espncdn.com/i/teamlogos/soccer/500/2974.png", 7, "Primera Nacional"),
        MasterTeam("Godoy Cruz Antonio Tomba", "https://a.espncdn.com/i/teamlogos/soccer/500/6756.png", 7, "Primera Nacional"),
        MasterTeam("Güemes", "https://a.espncdn.com/i/teamlogos/soccer/500/19687.png", 7, "Primera Nacional"),
        MasterTeam("Los Andes", "https://a.espncdn.com/i/teamlogos/soccer/500/2976.png", 7, "Primera Nacional"),
        MasterTeam("Midland", "https://a.espncdn.com/i/teamlogos/soccer/500/10157.png", 7, "Primera Nacional"),
        MasterTeam("Mitre (Santiago del Estero)", "https://a.espncdn.com/i/teamlogos/soccer/500/17703.png", 7, "Primera Nacional"),
        MasterTeam("Nueva Chicago", "https://a.espncdn.com/i/teamlogos/soccer/500/2978.png", 7, "Primera Nacional"),
        MasterTeam("Patronato", "https://a.espncdn.com/i/teamlogos/soccer/500/9746.png", 7, "Primera Nacional"),
        MasterTeam("Quilmes", "https://a.espncdn.com/i/teamlogos/soccer/500/239.png", 7, "Primera Nacional"),
        MasterTeam("Racing (Córdoba)", "https://a.espncdn.com/i/teamlogos/soccer/500/2980.png", 7, "Primera Nacional"),
        MasterTeam("San Martín (San Juan)", "https://a.espncdn.com/i/teamlogos/soccer/500/9745.png", 7, "Primera Nacional"),
        MasterTeam("San Martín (Tucumán)", "https://a.espncdn.com/i/teamlogos/soccer/500/9747.png", 7, "Primera Nacional"),
        MasterTeam("San Miguel", "https://a.espncdn.com/i/teamlogos/soccer/500/10065.png", 7, "Primera Nacional"),
        MasterTeam("San Telmo", "https://a.espncdn.com/i/teamlogos/soccer/500/10066.png", 7, "Primera Nacional"),
        MasterTeam("Temperley", "https://a.espncdn.com/i/teamlogos/soccer/500/9748.png", 7, "Primera Nacional"),
        MasterTeam("Tristán Suárez", "https://a.espncdn.com/i/teamlogos/soccer/500/9749.png", 7, "Primera Nacional")
    )

    // 4. PRIMERA B METROPOLITANA (22)
    val PRIMERA_B_METRO = listOf(
        MasterTeam("Acassuso (Boulogne)", "https://a.espncdn.com/i/teamlogos/soccer/500/10058.png", 8, "Primera B Metropolitana"),
        MasterTeam("Arsenal de Sarandí", "https://imagecache.365scores.com/image/upload/f_png,w_80,h_80,c_limit,q_auto:eco,d_Competitors:default1.png/v1/Competitors/5913", 8, "Primera B Metropolitana"),
        MasterTeam("Defensores Unidos", "https://imagecache.365scores.com/image/upload/f_png,w_80,h_80,c_limit,q_auto:eco,d_Competitors:default1.png/v1/Competitors/11932", 8, "Primera B Metropolitana"),
        MasterTeam("Deportivo Camioneros", "https://imagecache.365scores.com/image/upload/f_png,w_80,h_80,c_limit,q_auto:eco,d_Competitors:default1.png/v1/Competitors/17402", 8, "Primera B Metropolitana"),
        MasterTeam("Ituzaingó", "https://imagecache.365scores.com/image/upload/f_png,w_80,h_80,c_limit,q_auto:eco,d_Competitors:default1.png/v1/Competitors/11933", 8, "Primera B Metropolitana"),
        MasterTeam("Real Pilar", "https://imagecache.365scores.com/image/upload/f_png,w_80,h_80,c_limit,q_auto:eco,d_Competitors:default1.png/v1/Competitors/49732", 8, "Primera B Metropolitana"),
        MasterTeam("Talleres de Remedios de Escalada", "https://imagecache.365scores.com/image/upload/f_png,w_80,h_80,c_limit,q_auto:eco,d_Competitors:default1.png/v1/Competitors/11899", 8, "Primera B Metropolitana"),
        MasterTeam("Villa Dálmine", "https://imagecache.365scores.com/image/upload/f_png,w_80,h_80,c_limit,q_auto:eco,d_Competitors:default1.png/v1/Competitors/9808", 8, "Primera B Metropolitana"),
        MasterTeam("Argentino de Merlo (Merlo)", "https://a.espncdn.com/i/teamlogos/soccer/500/10155.png", 8, "Primera B Metropolitana"),
        MasterTeam("Argentino de Quilmes (Quilmes)", "https://a.espncdn.com/i/teamlogos/soccer/500/10159.png", 8, "Primera B Metropolitana"),
        MasterTeam("Brown de Adrogué (Adrogué)", "https://a.espncdn.com/i/teamlogos/soccer/500/10060.png", 8, "Primera B Metropolitana"),
        MasterTeam("Cañuelas (Cañuelas)", "https://a.espncdn.com/i/teamlogos/soccer/500/18842.png", 8, "Primera B Metropolitana"),
        MasterTeam("Colegiales (Munro)", "https://a.espncdn.com/i/teamlogos/soccer/500/10062.png", 8, "Primera B Metropolitana"),
        MasterTeam("Comunicaciones (CABA)", "https://a.espncdn.com/i/teamlogos/soccer/500/10068.png", 8, "Primera B Metropolitana"),
        MasterTeam("Deportivo Armenio (Ingeniero Maschwitz)", "https://a.espncdn.com/i/teamlogos/soccer/500/10069.png", 8, "Primera B Metropolitana"),
        MasterTeam("Deportivo Laferrere (Gregorio de Laferrere)", "https://a.espncdn.com/i/teamlogos/soccer/500/10070.png", 8, "Primera B Metropolitana"),
        MasterTeam("Deportivo Merlo (Parque San Martín)", "https://a.espncdn.com/i/teamlogos/soccer/500/9749.png", 8, "Primera B Metropolitana"),
        MasterTeam("Dock Sud (Dock Sud)", "https://a.espncdn.com/i/teamlogos/soccer/500/10074.png", 8, "Primera B Metropolitana"),
        MasterTeam("Excursionistas (CABA)", "https://a.espncdn.com/i/teamlogos/soccer/500/10071.png", 8, "Primera B Metropolitana"),
        MasterTeam("Fénix (Moreno)", "https://a.espncdn.com/i/teamlogos/soccer/500/18846.png", 8, "Primera B Metropolitana"),
        MasterTeam("Ferrocarril Midland (Libertad)", "https://a.espncdn.com/i/teamlogos/soccer/500/10157.png", 8, "Primera B Metropolitana"),
        MasterTeam("Flandria (Jáuregui)", "https://a.espncdn.com/i/teamlogos/soccer/500/10072.png", 8, "Primera B Metropolitana"),
        MasterTeam("Liniers (San Justo)", "https://a.espncdn.com/i/teamlogos/soccer/500/20342.png", 8, "Primera B Metropolitana"),
        MasterTeam("Los Andes (Lomas de Zamora)", "https://a.espncdn.com/i/teamlogos/soccer/500/2976.png", 8, "Primera B Metropolitana"),
        MasterTeam("Sacachispas (CABA)", "https://a.espncdn.com/i/teamlogos/soccer/500/10075.png", 8, "Primera B Metropolitana"),
        MasterTeam("San Martín (Burzaco)", "https://a.espncdn.com/i/teamlogos/soccer/500/18844.png", 8, "Primera B Metropolitana"),
        MasterTeam("Sportivo Italiano (Ciudad Evita)", "https://a.espncdn.com/i/teamlogos/soccer/500/10075.png", 8, "Primera B Metropolitana"),
        MasterTeam("UAI Urquiza (Villa Lynch)", "https://a.espncdn.com/i/teamlogos/soccer/500/10077.png", 8, "Primera B Metropolitana"),
        MasterTeam("Villa San Carlos (Berisso)", "https://a.espncdn.com/i/teamlogos/soccer/500/10078.png", 8, "Primera B Metropolitana")
    )

    // 5. TORNEO FEDERAL A (37)
    val TORNEO_FEDERAL_A = listOf(
        MasterTeam("9 de Julio (Rafaela, Santa Fe)", "https://a.espncdn.com/i/teamlogos/soccer/500/19689.png", 15, "Torneo Federal A"),
        MasterTeam("Alvarado (Mar del Plata, Buenos Aires)", "https://a.espncdn.com/i/teamlogos/soccer/500/19686.png", 15, "Torneo Federal A"),
        MasterTeam("Argentino (Monte Maíz, Córdoba)", "https://a.espncdn.com/i/teamlogos/soccer/500/19692.png", 15, "Torneo Federal A"),
        MasterTeam("Atenas (Río Cuarto, Córdoba)", "https://a.espncdn.com/i/teamlogos/soccer/500/19690.png", 15, "Torneo Federal A"),
        MasterTeam("Atlético Escobar (Ingeniero Maschwitz, Buenos Aires)", "https://a.espncdn.com/i/teamlogos/soccer/500/20348.png", 15, "Torneo Federal A"),
        MasterTeam("Bartolomé Mitre (Posadas, Misiones)", "https://a.espncdn.com/i/teamlogos/soccer/500/20344.png", 15, "Torneo Federal A"),
        MasterTeam("Boca Unidos (Corrientes)", "https://a.espncdn.com/i/teamlogos/soccer/500/9748.png", 15, "Torneo Federal A"),
        MasterTeam("Cipolletti (Cipolletti, Río Negro)", "https://a.espncdn.com/i/teamlogos/soccer/500/11975.png", 15, "Torneo Federal A"),
        MasterTeam("Círculo Deportivo (Comandante Nicanor Otamendi, Buenos Aires)", "https://a.espncdn.com/i/teamlogos/soccer/500/19691.png", 15, "Torneo Federal A"),
        MasterTeam("Costa Brava (General Pico, La Pampa)", "https://a.espncdn.com/i/teamlogos/soccer/500/20345.png", 15, "Torneo Federal A"),
        MasterTeam("Defensores de Belgrano (Villa Ramallo, Buenos Aires)", "https://a.espncdn.com/i/teamlogos/soccer/500/11976.png", 15, "Torneo Federal A"),
        MasterTeam("Defensores de Vilelas (Puerto Vilelas, Chaco)", "https://a.espncdn.com/i/teamlogos/soccer/500/20346.png", 15, "Torneo Federal A"),
        MasterTeam("Deportivo Rincón (Rincón de los Sauces, Neuquén)", "https://a.espncdn.com/i/teamlogos/soccer/500/20347.png", 15, "Torneo Federal A"),
        MasterTeam("Douglas Haig (Pergamino, Buenos Aires)", "https://a.espncdn.com/i/teamlogos/soccer/500/10064.png", 15, "Torneo Federal A"),
        MasterTeam("El Linqueño (Lincoln, Buenos Aires)", "https://a.espncdn.com/i/teamlogos/soccer/500/19693.png", 15, "Torneo Federal A"),
        MasterTeam("FADEP / Fundación Amigos por el Deporte (Russell, Mendoza)", "https://a.espncdn.com/i/teamlogos/soccer/500/20349.png", 15, "Torneo Federal A"),
        MasterTeam("Germinal (Rawson, Chubut)", "https://a.espncdn.com/i/teamlogos/soccer/500/19694.png", 15, "Torneo Federal A"),
        MasterTeam("Gimnasia y Esgrima (Chivilcoy, Buenos Aires)", "https://a.espncdn.com/i/teamlogos/soccer/500/20350.png", 15, "Torneo Federal A"),
        MasterTeam("Gimnasia y Esgrima (Concepción del Uruguay, Entre Ríos)", "https://a.espncdn.com/i/teamlogos/soccer/500/11977.png", 15, "Torneo Federal A"),
        MasterTeam("Guillermo Brown (Puerto Madryn, Chubut)", "https://a.espncdn.com/i/teamlogos/soccer/500/10160.png", 15, "Torneo Federal A"),
        MasterTeam("Huracán Las Heras (Las Heras, Mendoza)", "https://a.espncdn.com/i/teamlogos/soccer/500/17704.png", 15, "Torneo Federal A"),
        MasterTeam("Independiente (Chivilcoy, Buenos Aires)", "https://a.espncdn.com/i/teamlogos/soccer/500/19695.png", 15, "Torneo Federal A"),
        MasterTeam("Juventud Antoniana (Salta)", "https://a.espncdn.com/i/teamlogos/soccer/500/2979.png", 15, "Torneo Federal A"),
        MasterTeam("Juventud Unida Universitario (San Luis)", "https://a.espncdn.com/i/teamlogos/soccer/500/11978.png", 15, "Torneo Federal A"),
        MasterTeam("Kimberley (Mar del Plata, Buenos Aires)", "https://a.espncdn.com/i/teamlogos/soccer/500/20351.png", 15, "Torneo Federal A"),
        MasterTeam("Olimpo (Bahía Blanca, Buenos Aires)", "https://a.espncdn.com/i/teamlogos/soccer/500/13.png", 15, "Torneo Federal A"),
        MasterTeam("Ramón Santamarina (Tandil, Buenos Aires)", "https://a.espncdn.com/i/teamlogos/soccer/500/10067.png", 15, "Torneo Federal A"),
        MasterTeam("San Martín (Formosa)", "https://a.espncdn.com/i/teamlogos/soccer/500/17707.png", 15, "Torneo Federal A"),
        MasterTeam("San Martín (San Martín, Mendoza)", "https://a.espncdn.com/i/teamlogos/soccer/500/11974.png", 15, "Torneo Federal A"),
        MasterTeam("Sarmiento (La Banda, Santiago del Estero)", "https://a.espncdn.com/i/teamlogos/soccer/500/20352.png", 15, "Torneo Federal A"),
        MasterTeam("Sarmiento (Resistencia, Chaco)", "https://a.espncdn.com/i/teamlogos/soccer/500/11979.png", 15, "Torneo Federal A"),
        MasterTeam("Sol de América (Formosa)", "https://a.espncdn.com/i/teamlogos/soccer/500/19696.png", 15, "Torneo Federal A"),
        MasterTeam("Sol de Mayo (Viedma, Río Negro)", "https://a.espncdn.com/i/teamlogos/soccer/500/17705.png", 15, "Torneo Federal A"),
        MasterTeam("Sportivo Belgrano (San Francisco, Córdoba)", "https://a.espncdn.com/i/teamlogos/soccer/500/10079.png", 15, "Torneo Federal A"),
        MasterTeam("Sportivo Las Parejas (Las Parejas, Santa Fe)", "https://a.espncdn.com/i/teamlogos/soccer/500/17706.png", 15, "Torneo Federal A"),
        MasterTeam("Tucumán Central (San Miguel de Tucumán, Tucumán)", "https://a.espncdn.com/i/teamlogos/soccer/500/20353.png", 15, "Torneo Federal A"),
        MasterTeam("Villa Mitre (Bahía Blanca, Buenos Aires)", "https://a.espncdn.com/i/teamlogos/soccer/500/10080.png", 15, "Torneo Federal A")
    )

    // 6. CLUBES INTERNACIONALES (CONMEBOL - LIBERTADORES Y SUDAMERICANA SIN ARGENTINOS)
    val INTERNATIONAL_CLUBS = listOf(
        // Bolivia
        MasterTeam("Always Ready", "https://a.espncdn.com/i/teamlogos/soccer/500/19697.png", 3, "Bolivia"),
        MasterTeam("Blooming", "https://a.espncdn.com/i/teamlogos/soccer/500/2201.png", 4, "Bolivia"),
        MasterTeam("Bolívar", "https://a.espncdn.com/i/teamlogos/soccer/500/2202.png", 3, "Bolivia"),
        MasterTeam("Guabirá", "https://a.espncdn.com/i/teamlogos/soccer/500/2204.png", 4, "Bolivia"),
        MasterTeam("Independiente Petrolero", "https://a.espncdn.com/i/teamlogos/soccer/500/20355.png", 4, "Bolivia"),
        MasterTeam("Nacional Potosí", "https://a.espncdn.com/i/teamlogos/soccer/500/11983.png", 3, "Bolivia"),
        MasterTeam("San Antonio Bulo Bulo", "https://a.espncdn.com/i/teamlogos/soccer/500/20356.png", 4, "Bolivia"),
        MasterTeam("The Strongest", "https://a.espncdn.com/i/teamlogos/soccer/500/2207.png", 3, "Bolivia"),

        // Brasil
        MasterTeam("Atlético Mineiro", "https://a.espncdn.com/i/teamlogos/soccer/500/814.png", 4, "Brasil"),
        MasterTeam("Bahía", "https://a.espncdn.com/i/teamlogos/soccer/500/3457.png", 3, "Brasil"),
        MasterTeam("Botafogo", "https://a.espncdn.com/i/teamlogos/soccer/500/815.png", 3, "Brasil"),
        MasterTeam("Corinthians", "https://a.espncdn.com/i/teamlogos/soccer/500/816.png", 3, "Brasil"),
        MasterTeam("Cruzeiro", "https://a.espncdn.com/i/teamlogos/soccer/500/817.png", 3, "Brasil"),
        MasterTeam("Flamengo", "https://a.espncdn.com/i/teamlogos/soccer/500/819.png", 3, "Brasil"),
        MasterTeam("Fluminense", "https://a.espncdn.com/i/teamlogos/soccer/500/820.png", 3, "Brasil"),
        MasterTeam("Grêmio", "https://a.espncdn.com/i/teamlogos/soccer/500/821.png", 4, "Brasil"),
        MasterTeam("Mirassol", "https://a.espncdn.com/i/teamlogos/soccer/500/10081.png", 3, "Brasil"),
        MasterTeam("Palmeiras", "https://a.espncdn.com/i/teamlogos/soccer/500/824.png", 3, "Brasil"),
        MasterTeam("Red Bull Bragantino", "https://a.espncdn.com/i/teamlogos/soccer/500/10082.png", 4, "Brasil"),
        MasterTeam("Santos", "https://a.espncdn.com/i/teamlogos/soccer/500/826.png", 4, "Brasil"),
        MasterTeam("São Paulo", "https://a.espncdn.com/i/teamlogos/soccer/500/825.png", 4, "Brasil"),
        MasterTeam("Vasco da Gama", "https://a.espncdn.com/i/teamlogos/soccer/500/3454.png", 4, "Brasil"),

        // Chile
        MasterTeam("Audax Italiano", "https://a.espncdn.com/i/teamlogos/soccer/500/2209.png", 4, "Chile"),
        MasterTeam("Cobresal", "https://a.espncdn.com/i/teamlogos/soccer/500/2210.png", 4, "Chile"),
        MasterTeam("Coquimbo Unido", "https://a.espncdn.com/i/teamlogos/soccer/500/2211.png", 3, "Chile"),
        MasterTeam("Huachipato", "https://a.espncdn.com/i/teamlogos/soccer/500/2212.png", 3, "Chile"),
        MasterTeam("O'Higgins", "https://a.espncdn.com/i/teamlogos/soccer/500/2214.png", 3, "Chile"),
        MasterTeam("Palestino", "https://a.espncdn.com/i/teamlogos/soccer/500/2215.png", 4, "Chile"),
        MasterTeam("Universidad Católica", "https://a.espncdn.com/i/teamlogos/soccer/500/2218.png", 3, "Chile"),
        MasterTeam("Universidad de Chile", "https://a.espncdn.com/i/teamlogos/soccer/500/2219.png", 4, "Chile"),

        // Colombia
        MasterTeam("América de Cali", "https://a.espncdn.com/i/teamlogos/soccer/500/2221.png", 4, "Colombia"),
        MasterTeam("Atlético Bucaramanga", "https://a.espncdn.com/i/teamlogos/soccer/500/2222.png", 4, "Colombia"),
        MasterTeam("Atlético Nacional", "https://a.espncdn.com/i/teamlogos/soccer/500/2220.png", 4, "Colombia"),
        MasterTeam("Deportes Tolima", "https://a.espncdn.com/i/teamlogos/soccer/500/2223.png", 3, "Colombia"),
        MasterTeam("Independiente Medellín", "https://a.espncdn.com/i/teamlogos/soccer/500/2225.png", 3, "Colombia"),
        MasterTeam("Independiente Santa Fe", "https://a.espncdn.com/i/teamlogos/soccer/500/2228.png", 3, "Colombia"),
        MasterTeam("Junior", "https://a.espncdn.com/i/teamlogos/soccer/500/2226.png", 3, "Colombia"),
        MasterTeam("Millonarios", "https://a.espncdn.com/i/teamlogos/soccer/500/2227.png", 4, "Colombia"),

        // Ecuador
        MasterTeam("Barcelona SC", "https://a.espncdn.com/i/teamlogos/soccer/500/2229.png", 3, "Ecuador"),
        MasterTeam("Deportivo Cuenca", "https://a.espncdn.com/i/teamlogos/soccer/500/2232.png", 4, "Ecuador"),
        MasterTeam("Independiente del Valle", "https://a.espncdn.com/i/teamlogos/soccer/500/11980.png", 3, "Ecuador"),
        MasterTeam("Libertad FC", "https://a.espncdn.com/i/teamlogos/soccer/500/20357.png", 4, "Ecuador"),
        MasterTeam("Liga de Quito", "https://a.espncdn.com/i/teamlogos/soccer/500/2230.png", 3, "Ecuador"),
        MasterTeam("Macará", "https://a.espncdn.com/i/teamlogos/soccer/500/11984.png", 4, "Ecuador"),
        MasterTeam("Orense", "https://a.espncdn.com/i/teamlogos/soccer/500/20358.png", 4, "Ecuador"),
        MasterTeam("Universidad Católica (Ecuador)", "https://a.espncdn.com/i/teamlogos/soccer/500/11982.png", 3, "Ecuador"),

        // Paraguay
        MasterTeam("Cerro Porteño", "https://a.espncdn.com/i/teamlogos/soccer/500/2232.png", 3, "Paraguay"),
        MasterTeam("Deportivo Recoleta", "https://a.espncdn.com/i/teamlogos/soccer/500/20359.png", 4, "Paraguay"),
        MasterTeam("Guaraní", "https://a.espncdn.com/i/teamlogos/soccer/500/2233.png", 3, "Paraguay"),
        MasterTeam("Libertad", "https://a.espncdn.com/i/teamlogos/soccer/500/2234.png", 3, "Paraguay"),
        MasterTeam("Nacional (Paraguay)", "https://a.espncdn.com/i/teamlogos/soccer/500/2236.png", 4, "Paraguay"),
        MasterTeam("Olimpia", "https://a.espncdn.com/i/teamlogos/soccer/500/2237.png", 4, "Paraguay"),
        MasterTeam("Sportivo 2 de Mayo", "https://a.espncdn.com/i/teamlogos/soccer/500/20354.png", 3, "Paraguay"),
        MasterTeam("Sportivo Trinidense", "https://a.espncdn.com/i/teamlogos/soccer/500/11985.png", 4, "Paraguay"),

        // Perú
        MasterTeam("Alianza Atlético", "https://a.espncdn.com/i/teamlogos/soccer/500/2238.png", 4, "Perú"),
        MasterTeam("Alianza Lima", "https://a.espncdn.com/i/teamlogos/soccer/500/2240.png", 3, "Perú"),
        MasterTeam("Cienciano", "https://a.espncdn.com/i/teamlogos/soccer/500/2239.png", 4, "Perú"),
        MasterTeam("Cusco FC", "https://a.espncdn.com/i/teamlogos/soccer/500/11986.png", 3, "Perú"),
        MasterTeam("Deportivo Garcilaso", "https://a.espncdn.com/i/teamlogos/soccer/500/20360.png", 4, "Perú"),
        MasterTeam("FBC Melgar", "https://a.espncdn.com/i/teamlogos/soccer/500/2241.png", 4, "Perú"),
        MasterTeam("Sporting Cristal", "https://a.espncdn.com/i/teamlogos/soccer/500/2242.png", 3, "Perú"),
        MasterTeam("Universitario", "https://a.espncdn.com/i/teamlogos/soccer/500/2244.png", 3, "Perú"),

        // Uruguay
        MasterTeam("Boston River", "https://a.espncdn.com/i/teamlogos/soccer/500/11987.png", 4, "Uruguay"),
        MasterTeam("Defensor Sporting", "https://a.espncdn.com/i/teamlogos/soccer/500/2247.png", 4, "Uruguay"),
        MasterTeam("Juventud de Las Piedras", "https://a.espncdn.com/i/teamlogos/soccer/500/2249.png", 3, "Uruguay"),
        MasterTeam("Liverpool (Uruguay)", "https://a.espncdn.com/i/teamlogos/soccer/500/2250.png", 3, "Uruguay"),
        MasterTeam("Montevideo City Torque", "https://a.espncdn.com/i/teamlogos/soccer/500/18845.png", 4, "Uruguay"),
        MasterTeam("Nacional (Uruguay)", "https://a.espncdn.com/i/teamlogos/soccer/500/2251.png", 3, "Uruguay"),
        MasterTeam("Peñarol", "https://a.espncdn.com/i/teamlogos/soccer/500/2253.png", 3, "Uruguay"),
        MasterTeam("Racing Club de Montevideo", "https://a.espncdn.com/i/teamlogos/soccer/500/2252.png", 4, "Uruguay"),

        // Venezuela
        MasterTeam("Academia Puerto Cabello", "https://a.espncdn.com/i/teamlogos/soccer/500/19698.png", 4, "Venezuela"),
        MasterTeam("Carabobo", "https://a.espncdn.com/i/teamlogos/soccer/500/2255.png", 3, "Venezuela"),
        MasterTeam("Caracas FC", "https://a.espncdn.com/i/teamlogos/soccer/500/2254.png", 4, "Venezuela"),
        MasterTeam("Deportivo La Guaira", "https://a.espncdn.com/i/teamlogos/soccer/500/11988.png", 3, "Venezuela"),
        MasterTeam("Deportivo Táchira", "https://a.espncdn.com/i/teamlogos/soccer/500/2256.png", 3, "Venezuela"),
        MasterTeam("Metropolitanos", "https://a.espncdn.com/i/teamlogos/soccer/500/19699.png", 4, "Venezuela"),
        MasterTeam("Monagas", "https://a.espncdn.com/i/teamlogos/soccer/500/2257.png", 4, "Venezuela"),
        MasterTeam("Universidad Central de Venezuela (UCV)", "https://a.espncdn.com/i/teamlogos/soccer/500/20361.png", 3, "Venezuela")
    )

    // 1b. SELECCIONES INTERNACIONALES (CONCACAF, UEFA, RESTO DEL MUNDO)
    val WORLD_SELECTIONS = listOf(
        // CONCACAF
        MasterTeam("United States", "https://a.espncdn.com/i/teamlogos/soccer/500/628.png", 14, "CONCACAF"),
        MasterTeam("Estados Unidos", "https://a.espncdn.com/i/teamlogos/soccer/500/628.png", 14, "CONCACAF"),
        MasterTeam("Mexico", "https://a.espncdn.com/i/teamlogos/soccer/500/201.png", 14, "CONCACAF"),
        MasterTeam("México", "https://a.espncdn.com/i/teamlogos/soccer/500/201.png", 14, "CONCACAF"),
        MasterTeam("Canada", "https://a.espncdn.com/i/teamlogos/soccer/500/208.png", 14, "CONCACAF"),
        MasterTeam("Canadá", "https://a.espncdn.com/i/teamlogos/soccer/500/208.png", 14, "CONCACAF"),
        MasterTeam("Costa Rica", "https://a.espncdn.com/i/teamlogos/soccer/500/215.png", 14, "CONCACAF"),
        MasterTeam("Panama", "https://a.espncdn.com/i/teamlogos/soccer/500/218.png", 14, "CONCACAF"),
        MasterTeam("Panamá", "https://a.espncdn.com/i/teamlogos/soccer/500/218.png", 14, "CONCACAF"),
        MasterTeam("Jamaica", "https://a.espncdn.com/i/teamlogos/soccer/500/212.png", 14, "CONCACAF"),
        MasterTeam("Honduras", "https://a.espncdn.com/i/teamlogos/soccer/500/210.png", 14, "CONCACAF"),

        // UEFA
        MasterTeam("España", "https://a.espncdn.com/i/teamlogos/soccer/500/164.png", 14, "UEFA"),
        MasterTeam("Spain", "https://a.espncdn.com/i/teamlogos/soccer/500/164.png", 14, "UEFA"),
        MasterTeam("Francia", "https://a.espncdn.com/i/teamlogos/soccer/500/476.png", 14, "UEFA"),
        MasterTeam("France", "https://a.espncdn.com/i/teamlogos/soccer/500/476.png", 14, "UEFA"),
        MasterTeam("Alemania", "https://a.espncdn.com/i/teamlogos/soccer/500/481.png", 14, "UEFA"),
        MasterTeam("Germany", "https://a.espncdn.com/i/teamlogos/soccer/500/481.png", 14, "UEFA"),
        MasterTeam("Italia", "https://ellocodelpedal.duckdns.org/img/teams/italia.png", 14, "UEFA"),
        MasterTeam("Italy", "https://ellocodelpedal.duckdns.org/img/teams/italia.png", 14, "UEFA"),
        MasterTeam("Inglaterra", "https://ellocodelpedal.duckdns.org/img/teams/reino_unido.png", 14, "UEFA"),
        MasterTeam("England", "https://ellocodelpedal.duckdns.org/img/teams/reino_unido.png", 14, "UEFA"),
        MasterTeam("Reino Unido", "https://ellocodelpedal.duckdns.org/img/teams/reino_unido.png", 14, "UEFA"),
        MasterTeam("Dinamarca", "https://ellocodelpedal.duckdns.org/img/teams/dinamarca.png", 14, "UEFA"),
        MasterTeam("Denmark", "https://ellocodelpedal.duckdns.org/img/teams/dinamarca.png", 14, "UEFA"),
        MasterTeam("Turquía", "https://ellocodelpedal.duckdns.org/img/teams/turquia.png", 14, "UEFA"),
        MasterTeam("Turkey", "https://ellocodelpedal.duckdns.org/img/teams/turquia.png", 14, "UEFA"),
        MasterTeam("Israel", "https://ellocodelpedal.duckdns.org/img/teams/israel.png", 14, "UEFA"),
        MasterTeam("Portugal", "https://a.espncdn.com/i/teamlogos/soccer/500/482.png", 14, "UEFA"),
        MasterTeam("Países Bajos", "https://a.espncdn.com/i/teamlogos/soccer/500/477.png", 14, "UEFA"),
        MasterTeam("Netherlands", "https://a.espncdn.com/i/teamlogos/soccer/500/477.png", 14, "UEFA"),
        MasterTeam("Croacia", "https://a.espncdn.com/i/teamlogos/soccer/500/478.png", 14, "UEFA"),
        MasterTeam("Croatia", "https://a.espncdn.com/i/teamlogos/soccer/500/478.png", 14, "UEFA"),
        MasterTeam("Bélgica", "https://a.espncdn.com/i/teamlogos/soccer/500/480.png", 14, "UEFA"),
        MasterTeam("Belgium", "https://a.espncdn.com/i/teamlogos/soccer/500/480.png", 14, "UEFA"),

        // ASIA / ÁFRICA / OCEANÍA
        MasterTeam("South Korea", "https://a.espncdn.com/i/teamlogos/soccer/500/451.png", 14, "AFC"),
        MasterTeam("Corea del Sur", "https://a.espncdn.com/i/teamlogos/soccer/500/451.png", 14, "AFC"),
        MasterTeam("Japón", "https://a.espncdn.com/i/teamlogos/soccer/500/452.png", 14, "AFC"),
        MasterTeam("Japan", "https://a.espncdn.com/i/teamlogos/soccer/500/452.png", 14, "AFC"),
        MasterTeam("Marruecos", "https://a.espncdn.com/i/teamlogos/soccer/500/644.png", 14, "CAF"),
        MasterTeam("Morocco", "https://a.espncdn.com/i/teamlogos/soccer/500/644.png", 14, "CAF"),
        MasterTeam("Senegal", "https://a.espncdn.com/i/teamlogos/soccer/500/654.png", 14, "CAF"),
        MasterTeam("Nigeria", "https://a.espncdn.com/i/teamlogos/soccer/500/650.png", 14, "CAF"),
        MasterTeam("Arabia Saudita", "https://a.espncdn.com/i/teamlogos/soccer/500/652.png", 14, "AFC"),
        MasterTeam("Saudi Arabia", "https://a.espncdn.com/i/teamlogos/soccer/500/652.png", 14, "AFC"),
        MasterTeam("Australia", "https://a.espncdn.com/i/teamlogos/soccer/500/629.png", 14, "AFC")
    )

    // 1c. EQUIPOS MESSI CUP (16 Clubes Internacionales Sub-16)
    val MESSI_CUP_TEAMS = listOf(
        MasterTeam("Inter Miami CF", "https://a.espncdn.com/i/teamlogos/soccer/500/19692.png", 31, "Messi Cup"),
        MasterTeam("River Plate", "https://a.espncdn.com/i/teamlogos/soccer/500/16.png", 31, "Messi Cup"),
        MasterTeam("Boca Juniors", "https://a.espncdn.com/i/teamlogos/soccer/500/5.png", 31, "Messi Cup"),
        MasterTeam("Newell's Old Boys", "https://a.espncdn.com/i/teamlogos/soccer/500/14.png", 31, "Messi Cup"),
        MasterTeam("FC Barcelona", "https://a.espncdn.com/i/teamlogos/soccer/500/83.png", 31, "Messi Cup"),
        MasterTeam("Barcelona", "https://a.espncdn.com/i/teamlogos/soccer/500/83.png", 31, "Messi Cup"),
        MasterTeam("Atlético de Madrid", "https://a.espncdn.com/i/teamlogos/soccer/500/1068.png", 31, "Messi Cup"),
        MasterTeam("Chelsea", "https://a.espncdn.com/i/teamlogos/soccer/500/363.png", 31, "Messi Cup"),
        MasterTeam("Manchester City", "https://a.espncdn.com/i/teamlogos/soccer/500/382.png", 31, "Messi Cup"),
        MasterTeam("Arsenal", "https://a.espncdn.com/i/teamlogos/soccer/500/359.png", 31, "Messi Cup"),
        MasterTeam("Inter Milan", "https://a.espncdn.com/i/teamlogos/soccer/500/110.png", 31, "Messi Cup"),
        MasterTeam("Inter de Milán", "https://a.espncdn.com/i/teamlogos/soccer/500/110.png", 31, "Messi Cup"),
        MasterTeam("Ajax", "https://a.espncdn.com/i/teamlogos/soccer/500/139.png", 31, "Messi Cup"),
        MasterTeam("Benfica", "https://a.espncdn.com/i/teamlogos/soccer/500/299.png", 31, "Messi Cup"),
        MasterTeam("Palmeiras", "https://a.espncdn.com/i/teamlogos/soccer/500/2029.png", 31, "Messi Cup"),
        MasterTeam("Flamengo", "https://a.espncdn.com/i/teamlogos/soccer/500/598.png", 31, "Messi Cup"),
        MasterTeam("Independiente del Valle", "https://a.espncdn.com/i/teamlogos/soccer/500/11980.png", 31, "Messi Cup"),
        MasterTeam("UE Cornellà", "https://a.espncdn.com/i/teamlogos/soccer/500/10041.png", 31, "Messi Cup"),
        MasterTeam("Cornellà", "https://a.espncdn.com/i/teamlogos/soccer/500/10041.png", 31, "Messi Cup")
    )

    private val ALIAS_TO_CANONICAL = mapOf(
        "peru" to "Perú",
        "mexico" to "México",
        "canada" to "Canadá",
        "panama" to "Panamá",
        "usa" to "Estados Unidos",
        "united states" to "Estados Unidos",
        "united states of america" to "Estados Unidos",
        "united states men" to "Estados Unidos",
        "south korea" to "Corea del Sur",
        "korea republic" to "Corea del Sur",
        "korea south" to "Corea del Sur",
        "corea" to "Corea del Sur",
        "brazil" to "Brasil",
        "spain" to "España",
        "espana" to "España",
        "germany" to "Alemania",
        "france" to "Francia",
        "italy" to "Italia",
        "england" to "Inglaterra",
        "netherlands" to "Países Bajos",
        "holanda" to "Países Bajos",
        "paises bajos" to "Países Bajos",
        "japan" to "Japón",
        "japon" to "Japón",
        "croatia" to "Croacia",
        "belgium" to "Bélgica",
        "belgica" to "Bélgica",
        "morocco" to "Marruecos",
        "saudi arabia" to "Arabia Saudita"
    )

    private val ALL_MASTER_TEAMS by lazy {
        CONMEBOL_SELECTIONS + WORLD_SELECTIONS + LIGA_PROFESIONAL + PRIMERA_NACIONAL + PRIMERA_B_METRO + TORNEO_FEDERAL_A + INTERNATIONAL_CLUBS + MESSI_CUP_TEAMS
    }

    private fun removeAccents(str: String): String {
        return str.replace("á", "a")
            .replace("é", "e")
            .replace("í", "i")
            .replace("ó", "o")
            .replace("ú", "u")
            .replace("Á", "A")
            .replace("É", "E")
            .replace("Í", "I")
            .replace("Ó", "O")
            .replace("Ú", "U")
            .replace("ñ", "n")
            .replace("Ñ", "N")
    }

    private fun cleanAgeCategory(name: String): String {
        return name
            .replace(Regex("(?i)\\b(sub[- ]?\\d{1,2}|u[- ]?\\d{1,2}|men|women|u\\d{2})\\b"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun findTeamLogo(teamName: String?): String? {
        if (teamName.isNullOrBlank()) return null
        val clean = teamName.trim()
        val strippedAge = cleanAgeCategory(clean)

        val candidates = listOf(clean, strippedAge).distinct()

        for (cand in candidates) {
            val lowerClean = cand.lowercase()

            // 1. Alias directo o traducción
            val targetName = ALIAS_TO_CANONICAL[lowerClean] ?: cand

            // 2. Coincidencia exacta
            val exact = ALL_MASTER_TEAMS.find { it.name.equals(targetName, ignoreCase = true) }
            if (exact != null && exact.flagUrl.isNotBlank()) return exact.flagUrl

            // 3. Coincidencia sin tildes
            val normalizedClean = removeAccents(targetName).lowercase()
            val matchNoAccent = ALL_MASTER_TEAMS.find {
                removeAccents(it.name).equals(normalizedClean, ignoreCase = true)
            }
            if (matchNoAccent != null && matchNoAccent.flagUrl.isNotBlank()) return matchNoAccent.flagUrl

            // 4. Nombre base antes de paréntesis
            val baseName = cand.substringBefore("(").trim()
            val baseNoAccent = removeAccents(baseName).lowercase()
            val matchBase = ALL_MASTER_TEAMS.find { 
                val itBase = removeAccents(it.name.substringBefore("(").trim()).lowercase()
                itBase == baseNoAccent
            }
            if (matchBase != null && matchBase.flagUrl.isNotBlank()) return matchBase.flagUrl

            // 5. Coincidencia parcial amplia
            val partial = ALL_MASTER_TEAMS.find { 
                val itBase = removeAccents(it.name.substringBefore("(").trim()).lowercase()
                normalizedClean.contains(itBase) || itBase.contains(normalizedClean)
            }
            if (partial != null && partial.flagUrl.isNotBlank()) return partial.flagUrl
        }
        return null
    }

    private val dynamicTournamentLogos = java.util.concurrent.ConcurrentHashMap<Int, String>()
    private val dynamicTournamentNames = java.util.concurrent.ConcurrentHashMap<Int, String>()

    fun syncFromApi(tournaments: List<com.example.worldcup2026.data.api.ApiTournament>, context: android.content.Context? = null) {
        val prefs = context?.getSharedPreferences("tournament_custom_prefs", android.content.Context.MODE_PRIVATE)
        val editor = prefs?.edit()
        for (t in tournaments) {
            if (!t.logo_url.isNullOrBlank()) {
                dynamicTournamentLogos[t.id] = t.logo_url
                editor?.putString("server_logo_${t.id}", t.logo_url)
            }
            if (t.name.isNotBlank()) {
                dynamicTournamentNames[t.id] = t.name
                editor?.putString("server_name_${t.id}", t.name)
            }
        }
        editor?.apply()
    }

    fun getTournamentLogo(context: android.content.Context?, tournamentId: Int): String? {
        dynamicTournamentLogos[tournamentId]?.let { return it }

        if (context != null) {
            val prefs = context.getSharedPreferences("tournament_custom_prefs", android.content.Context.MODE_PRIVATE)
            val custom = prefs.getString("custom_logo_$tournamentId", null)
            if (!custom.isNullOrBlank() && !custom.startsWith("content://")) {
                dynamicTournamentLogos[tournamentId] = custom
                return custom
            }
            val serverLogo = prefs.getString("server_logo_$tournamentId", null)
            if (!serverLogo.isNullOrBlank()) {
                dynamicTournamentLogos[tournamentId] = serverLogo
                return serverLogo
            }
            if (!custom.isNullOrBlank()) return custom
        }
        return MASTER_TOURNAMENTS.find { it.id == tournamentId }?.logoUrl
    }

    fun getTournamentDisplayName(context: android.content.Context?, tournamentId: Int): String {
        dynamicTournamentNames[tournamentId]?.let { return it }

        if (context != null) {
            val prefs = context.getSharedPreferences("tournament_custom_prefs", android.content.Context.MODE_PRIVATE)
            val custom = prefs.getString("custom_name_$tournamentId", null)
            if (!custom.isNullOrBlank()) {
                dynamicTournamentNames[tournamentId] = custom
                return custom
            }
            val serverName = prefs.getString("server_name_$tournamentId", null)
            if (!serverName.isNullOrBlank()) {
                dynamicTournamentNames[tournamentId] = serverName
                return serverName
            }
        }
        return MASTER_TOURNAMENTS.find { it.id == tournamentId }?.displayName
            ?: MASTER_TOURNAMENTS.find { it.id == tournamentId }?.name
            ?: "Torneo #$tournamentId"
    }

    fun saveCustomTournament(context: android.content.Context, tournamentId: Int, name: String?, logoUrl: String?) {
        val prefs = context.getSharedPreferences("tournament_custom_prefs", android.content.Context.MODE_PRIVATE)
        prefs.edit().apply {
            if (!name.isNullOrBlank()) {
                putString("custom_name_$tournamentId", name.trim())
                putString("server_name_$tournamentId", name.trim())
                dynamicTournamentNames[tournamentId] = name.trim()
            }
            if (!logoUrl.isNullOrBlank()) {
                putString("custom_logo_$tournamentId", logoUrl.trim())
                putString("server_logo_$tournamentId", logoUrl.trim())
                dynamicTournamentLogos[tournamentId] = logoUrl.trim()
            }
            apply()
        }
    }
}

