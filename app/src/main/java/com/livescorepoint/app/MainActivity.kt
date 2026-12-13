package com.livescorepoint.app

import androidx.compose.ui.graphics.asImageBitmap
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private const val API_BASE =
    "https://lsp-cricket-api.uddinamaan619.workers.dev"

private val BackgroundColor = Color(0xFF0B1018)
private val SurfaceColor = Color(0xFF151D29)
private val CardColor = Color(0xFF1B2635)
private val PrimaryBlue = Color(0xFF75A9E8)
private val PrimaryText = Color(0xFFF1F4F8)
private val SecondaryText = Color(0xFF9AA8B8)
private val LiveRed = Color(0xFFE65B65)
private val SuccessGreen = Color(0xFF55B88A)

private val sportsList = listOf(
    "Cricket",
    "Football",
    "Hockey",
    "Esports",
    "F1",
    "Wrestling",
    "Kabaddi"
)

private val cricketCategories = listOf(
    "International Men's",
    "Domestic",
    "Women's",
    "Leagues"
)

private val navigationItems = listOf(
    "Home",
    "Matches",
    "Videos",
    "News",
    "More"
)

data class MatchItem(
    val id: String = "",
    val sport: String = "Cricket",
    val category: String = "",
    val competition: String = "",
    val home: String = "",
    val away: String = "",
    val homeLogo: String = "",
    val awayLogo: String = "",
    val homeScore: String = "",
    val awayScore: String = "",
    val status: String = "",
    val date: String = "",
    val time: String = "",
    val venue: String = "",
    val result: String = "",
    val isLive: Boolean = false,
    val isFinished: Boolean = false,
    val isUpcoming: Boolean = false
)

data class TeamRanking(
    val position: Int = 0,
    val name: String = "",
    val played: Int = 0,
    val won: Int = 0,
    val drawn: Int = 0,
    val lost: Int = 0,
    val goalsFor: Int = 0,
    val goalsAgainst: Int = 0,
    val points: Int = 0
)

data class PlayerRanking(
    val position: Int = 0,
    val name: String = "",
    val team: String = "",
    val value: String = "",
    val category: String = ""
)

data class NewsItem(
    val title: String = "",
    val description: String = "",
    val image: String = "",
    val url: String = "",
    val source: String = ""
)

data class EventItem(
    val title: String = "",
    val date: String = "",
    val venue: String = "",
    val sport: String = ""
)

data class GoalEvent(
    val minute: String = "",
    val team: String = "",
    val player: String = "",
    val type: String = ""
)

enum class MatchFilter {
    LIVE,
    UPCOMING,
    RECENT
}

enum class MatchCentreTab {
    INFO,
    OVERVIEW,
    SCORECARD,
    SQUADS,
    HIGHLIGHTS
}

enum class FootballMatchCentreTab {
    DETAILS,
    OVERVIEW,
    SCORECARD,
    SQUADS,
    HIGHLIGHTS
}
private suspend fun apiGet(path: String): JSONObject? {
    return withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null

        try {
            connection =
                URL(API_BASE + path).openConnection() as HttpURLConnection

            connection.requestMethod = "GET"
            connection.connectTimeout = 15000
            connection.readTimeout = 15000
            connection.setRequestProperty("Accept", "application/json")

            if (connection.responseCode !in 200..299) {
                return@withContext null
            }

            val response = connection.inputStream
                .bufferedReader()
                .use { it.readText() }
                .trim()

            when {
                response.startsWith("[") ->
                    JSONObject().put("matches", JSONArray(response))

                response.startsWith("{") ->
                    JSONObject(response)

                else -> null
            }
        } catch (e: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }
}

private fun JSONObject.firstString(vararg keys: String): String {
    for (key in keys) {
        val value = opt(key)

        if (value != null && value != JSONObject.NULL) {
            val result = value.toString().trim()
            if (result.isNotBlank()) return result
        }
    }
    return ""
}

private fun JSONObject.firstInt(vararg keys: String): Int {
    for (key in keys) {
        val value = opt(key)

        val number = when (value) {
            is Number -> value.toInt()
            is String -> value.toIntOrNull()
            else -> null
        }

        if (number != null) return number
    }
    return 0
}

private fun JSONObject.firstArray(vararg keys: String): JSONArray? {
    for (key in keys) {
        val value = opt(key)
        if (value is JSONArray) return value
    }
    return null
}

private fun JSONObject.firstObject(vararg keys: String): JSONObject? {
    for (key in keys) {
        val value = opt(key)
        if (value is JSONObject) return value
    }
    return null
}

private fun unwrapData(response: JSONObject): JSONObject {
    return response.optJSONObject("data") ?: response
}

private fun toObjectList(array: JSONArray): List<JSONObject> {
    val result = mutableListOf<JSONObject>()

    for (index in 0 until array.length()) {
        val item = array.optJSONObject(index)
        if (item != null) result.add(item)
    }

    return result
}

private fun JSONArray.stringList(): List<String> {
    val result = mutableListOf<String>()

    for (index in 0 until length()) {
        val value = optString(index).trim()
        if (value.isNotBlank()) result.add(value)
    }

    return result
}

private fun formatScore(item: JSONObject): String {
    val runs = item.optInt("r", -1)
    val wickets = item.optInt("w", -1)
    val overs = item.firstString("o")

    if (runs < 0) return ""

    val wicketText = if (wickets >= 0) "-$wickets" else ""
    val overText = if (overs.isNotBlank()) " ($overs)" else ""

    return "$runs$wicketText$overText"
}

private fun getMatchStatusFlags(
    status: String
): Triple<Boolean, Boolean, Boolean> {
    val text = status.lowercase()

    val finished = listOf(
        "won by",
        "drawn",
        "tied",
        "no result",
        "abandoned",
        "completed",
        "match over"
    ).any { text.contains(it) }

    val upcoming = listOf(
        "upcoming",
        "scheduled",
        "not started",
        "starts at",
        "fixture"
    ).any { text.contains(it) }

    val live = !finished && !upcoming && status.isNotBlank()

    return Triple(live, finished, upcoming)
}
private fun parseMatch(item: JSONObject): MatchItem {
    val teams = item.optJSONArray("teams")?.stringList() ?: emptyList()
    val teamInfo = item.optJSONArray("teamInfo")
        ?.let { toObjectList(it) } ?: emptyList()

    val home = teams.getOrNull(0).orEmpty()
    val away = teams.getOrNull(1).orEmpty()

    fun findTeamLogo(teamName: String): String {
        if (teamName.isBlank()) return ""

        val team = teamInfo.firstOrNull {
            it.firstString("name").equals(teamName, ignoreCase = true)
        }

        return team?.firstString("img", "logo", "image") ?: ""
    }

    val scores = item.optJSONArray("score")
        ?.let { toObjectList(it) } ?: emptyList()

    fun findTeamScore(teamName: String): String {
        if (teamName.isBlank()) return ""

        val matchingScore = scores.firstOrNull { score ->
            val inning = score.firstString("inning")
            inning.contains(teamName, ignoreCase = true)
        }

        return matchingScore?.let { formatScore(it) } ?: ""
    }

    val status = item.firstString("status")
    val flags = getMatchStatusFlags(status)

    val dateTime = item.firstString("dateTimeGMT")
    val date = item.firstString("date").ifBlank {
        dateTime.take(10)
    }

    val time = if (dateTime.length >= 16) {
        dateTime.substring(11, 16) + " GMT"
    } else {
        ""
    }

    return MatchItem(
        id = item.firstString("id", "matchId"),
        sport = "Cricket",
        category = item.firstString("matchType"),
        competition = item.firstString("name"),
        home = home,
        away = away,
        homeLogo = findTeamLogo(home),
        awayLogo = findTeamLogo(away),
        homeScore = findTeamScore(home),
        awayScore = findTeamScore(away),
        status = status,
        date = date,
        time = time,
        venue = item.firstString("venue"),
        result = if (flags.second) status else "",
        isLive = flags.first,
        isFinished = flags.second,
        isUpcoming = flags.third
    )
}

private fun parseMatches(response: JSONObject): List<MatchItem> {
    val array = response.firstArray(
        "matches",
        "data",
        "results"
    ) ?: return emptyList()

    return toObjectList(array)
        .map { parseMatch(it) }
        .filter {
            it.home.isNotBlank() && it.away.isNotBlank()
        }
}

private fun sortMatches(
    matches: List<MatchItem>
): List<MatchItem> {
    return matches.sortedWith(
        compareBy<MatchItem> {
            when {
                it.isLive -> 0
                it.isUpcoming -> 1
                it.isFinished -> 2
                else -> 3
            }
        }.thenBy { it.date }
    )
}

private fun filterMatches(
    matches: List<MatchItem>,
    filter: MatchFilter
): List<MatchItem> {
    return when (filter) {
        MatchFilter.LIVE ->
            matches.filter { it.isLive }

        MatchFilter.UPCOMING ->
            matches.filter { it.isUpcoming }

        MatchFilter.RECENT ->
            matches.filter { it.isFinished }
    }
}
private suspend fun loadMatches(
    sport: String
): List<MatchItem> {
    return try {
        when (sport) {
            "Cricket" -> {
                val response = apiGet("/currentMatches")
                    ?: return emptyList()

                sortMatches(parseMatches(response))
            }

            else -> emptyList()
        }
    } catch (e: Exception) {
        emptyList()
    }
}

private suspend fun loadMatchDetails(
    matchId: String
): JSONObject? {
    if (matchId.isBlank()) return null

    return apiGet("/scorecard?id=$matchId")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor =
            android.graphics.Color.rgb(11, 16, 24)

        window.navigationBarColor =
            android.graphics.Color.rgb(11, 16, 24)

        setContent {
            SportexXApp()
        }
    }
}

@Composable
fun SportexXApp() {
    MaterialTheme(
        colorScheme = darkColorScheme(
            background = BackgroundColor,
            surface = SurfaceColor,
            primary = PrimaryBlue,
            onBackground = PrimaryText,
            onSurface = PrimaryText
        )
    ) {
        SportexXMainScreen()
    }
}
@Composable
private fun SportexXMainScreen() {
    var selectedSport by remember { mutableStateOf("Cricket") }
    var selectedCategory by remember {
        mutableStateOf("International Men's")
    }
    var selectedFilter by remember {
        mutableStateOf(MatchFilter.LIVE)
    }
    var selectedSection by remember { mutableStateOf("Home") }
    var selectedMatch by remember { mutableStateOf<MatchItem?>(null) }

    var matches by remember { mutableStateOf(emptyList<MatchItem>()) }
    var isLoading by remember { mutableStateOf(false) }

    LaunchedEffect(selectedSport) {
        isLoading = true
        matches = loadMatches(selectedSport)
        isLoading = false
    }

    BackHandler(enabled = selectedMatch != null) {
        selectedMatch = null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundColor)
    ) {
        if (selectedMatch != null) {
            MatchCentreRouter(
                match = selectedMatch!!,
                onBack = { selectedMatch = null }
            )
        } else {
            MainHeader()

            SportsSelector(
                selectedSport = selectedSport,
                onSportSelected = {
                    selectedSport = it
                    selectedSection = "Home"
                }
            )

            if (selectedSport == "Cricket") {
                CricketCategorySelector(
                    selectedCategory = selectedCategory,
                    onCategorySelected = {
                        selectedCategory = it
                    }
                )
            }

            if (selectedSection == "Home" ||
                selectedSection == "Matches"
            ) {
                MatchFilters(
                    selectedFilter = selectedFilter,
                    onFilterSelected = {
                        selectedFilter = it
                    }
                )
            }

            Box(modifier = Modifier.weight(1f)) {
                MainSectionContent(
                    selectedSection = selectedSection,
                    selectedSport = selectedSport,
                    selectedCategory = selectedCategory,
                    selectedFilter = selectedFilter,
                    matches = matches,
                    isLoading = isLoading,
                    onMatchClick = {
                        selectedMatch = it
                    }
                )
            }

            BottomNavigationBar(
                selectedSection = selectedSection,
                onSectionSelected = {
                    selectedSection = it
                }
            )
        }
    }
}
@Composable
private fun MainHeader() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(BackgroundColor)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = "SportexX",
                color = PrimaryText,
                fontSize = 25.sp,
                fontWeight = FontWeight.ExtraBold
            )

            Text(
                text = "Every Game. Every Moment.",
                color = SecondaryText,
                fontSize = 11.sp
            )
        }

        Icon(
            imageVector = Icons.Default.NotificationsNone,
            contentDescription = "Notifications",
            tint = PrimaryText,
            modifier = Modifier.size(24.dp)
        )
    }
}

@Composable
private fun SportsSelector(
    selectedSport: String,
    onSportSelected: (String) -> Unit
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            horizontal = 12.dp,
            vertical = 8.dp
        ),
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        items(sportsList) { sport ->
            val selected = selectedSport == sport

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        if (selected) PrimaryBlue.copy(alpha = 0.18f)
                        else SurfaceColor
                    )
                    .clickable {
                        onSportSelected(sport)
                    }
                    .padding(
                        horizontal = 17.dp,
                        vertical = 10.dp
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = sport,
                    color = if (selected) PrimaryBlue else SecondaryText,
                    fontSize = 13.sp,
                    fontWeight = if (selected) {
                        FontWeight.Bold
                    } else {
                        FontWeight.Medium
                    }
                )
            }
        }
    }
}

@Composable
private fun CricketCategorySelector(
    selectedCategory: String,
    onCategorySelected: (String) -> Unit
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            horizontal = 14.dp,
            vertical = 8.dp
        ),
        horizontalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        items(cricketCategories) { category ->
            val selected = selectedCategory == category

            Column(
                modifier = Modifier
                    .clickable {
                        onCategorySelected(category)
                    }
                    .padding(vertical = 5.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = category,
                    color = if (selected) PrimaryBlue else SecondaryText,
                    fontSize = 13.sp,
                    fontWeight = if (selected) {
                        FontWeight.Bold
                    } else {
                        FontWeight.Medium
                    }
                )

                Spacer(modifier = Modifier.height(7.dp))

                if (selected) {
                    Box(
                        modifier = Modifier
                            .width(27.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(PrimaryBlue)
                    )
                } else {
                    Spacer(modifier = Modifier.height(3.dp))
                }
            }
        }
    }
}
@Composable
private fun MatchFilters(
    selectedFilter: MatchFilter,
    onFilterSelected: (MatchFilter) -> Unit
) {
    val filters = listOf(
        MatchFilter.LIVE to "Live Matches",
        MatchFilter.UPCOMING to "Upcoming",
        MatchFilter.RECENT to "Recent Results"
    )

    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            horizontal = 15.dp,
            vertical = 10.dp
        ),
        horizontalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        items(filters) { (filter, label) ->
            val selected = selectedFilter == filter

            Column(
                modifier = Modifier.clickable {
                    onFilterSelected(filter)
                },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = label,
                    color = if (selected) PrimaryBlue else SecondaryText,
                    fontSize = 13.sp,
                    fontWeight = if (selected) {
                        FontWeight.Bold
                    } else {
                        FontWeight.Medium
                    }
                )

                Spacer(modifier = Modifier.height(7.dp))

                if (selected) {
                    Box(
                        modifier = Modifier
                            .width(28.dp)
                            .height(3.dp)
                            .background(
                                PrimaryBlue,
                                RoundedCornerShape(5.dp)
                            )
                    )
                } else {
                    Spacer(modifier = Modifier.height(3.dp))
                }
            }
        }
    }
}

@Composable
private fun MainSectionContent(
    selectedSection: String,
    selectedSport: String,
    selectedCategory: String,
    selectedFilter: MatchFilter,
    matches: List<MatchItem>,
    isLoading: Boolean,
    onMatchClick: (MatchItem) -> Unit
) {
    when (selectedSection) {
        "Home", "Matches" -> {
            if (selectedSport != "Cricket" &&
                selectedSport != "Football"
            ) {
                ComingSoonScreen(selectedSport)
            } else {
                MatchHomeContent(
                    selectedSport = selectedSport,
                    selectedCategory = selectedCategory,
                    selectedFilter = selectedFilter,
                    matches = matches,
                    isLoading = isLoading,
                    onMatchClick = onMatchClick
                )
            }
        }

        "Videos" -> ComingSoonScreen("Videos")
        "News" -> ComingSoonScreen("News")
        "More" -> MoreScreen()
        else -> ComingSoonScreen(selectedSection)
    }
}

@Composable
private fun MatchHomeContent(
    selectedSport: String,
    selectedCategory: String,
    selectedFilter: MatchFilter,
    matches: List<MatchItem>,
    isLoading: Boolean,
    onMatchClick: (MatchItem) -> Unit
) {
    val filteredMatches = filterMatches(matches, selectedFilter)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = when (selectedFilter) {
                MatchFilter.LIVE -> "Live Matches"
                MatchFilter.UPCOMING -> "Upcoming Matches"
                MatchFilter.RECENT -> "Recent Results"
            },
            color = PrimaryText,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(
                start = 16.dp,
                end = 16.dp,
                top = 14.dp,
                bottom = 10.dp
            )
        )

        when {
            isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = PrimaryBlue)
                }
            }

            selectedSport == "Football" -> {
                ComingSoonScreen("Football Matches")
            }

            filteredMatches.isEmpty() -> {
                EmptyMatchesMessage()
            }

            else -> {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredMatches) { match ->
                        MatchCard(
                            match = match,
                            onClick = { onMatchClick(match) },
                            compact = true
                        )
                    }
                }
            }
        }

        if (selectedFilter == MatchFilter.LIVE) {
            SchedulePointsSection(
                selectedSport = selectedSport
            )
        }

        if (selectedSectionIsHome(selectedSport)) {
            Text(
                text = "Top News",
                color = PrimaryText,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(16.dp)
            )

            ComingSoonScreen("Sports News")

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Major Events",
                color = PrimaryText,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(16.dp)
            )

            ComingSoonScreen("Major Events")
        }
    }
}

private fun selectedSectionIsHome(sport: String): Boolean {
    return sport == "Cricket" || sport == "Football"
}

@Composable
private fun EmptyMatchesMessage() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(130.dp)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "No matches available right now",
            color = SecondaryText,
            textAlign = TextAlign.Center,
            fontSize = 14.sp
        )
    }
}
@Composable
private fun MatchCard(
    match: MatchItem,
    onClick: () -> Unit,
    compact: Boolean = true
) {
    Card(
        modifier = Modifier
            .width(if (compact) 310.dp else 340.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = SurfaceColor
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = match.competition.ifBlank {
                        match.category.ifBlank { match.sport }
                    },
                    color = SecondaryText,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Text(
                    text = when {
                        match.isLive -> "● LIVE"
                        match.isFinished -> "FINISHED"
                        else -> "UPCOMING"
                    },
                    color = when {
                        match.isLive -> LiveRed
                        match.isFinished -> SuccessGreen
                        else -> PrimaryBlue
                    },
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(15.dp))

            MatchTeamRowWithLogo(
                team = match.home,
                logo = match.homeLogo,
                score = match.homeScore
            )

            Spacer(modifier = Modifier.height(12.dp))

            MatchTeamRowWithLogo(
                team = match.away,
                logo = match.awayLogo,
                score = match.awayScore
            )

            Spacer(modifier = Modifier.height(13.dp))

            HorizontalDivider(
                color = SecondaryText.copy(alpha = 0.18f)
            )

            Spacer(modifier = Modifier.height(9.dp))

            Text(
                text = match.status.ifBlank {
                    "${match.date} ${match.time}".trim()
                },
                color = SecondaryText,
                fontSize = 11.sp,
                maxLines = 2
            )

            if (match.venue.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = match.venue,
                    color = SecondaryText,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun MatchTeamRowWithLogo(
    team: String,
    logo: String,
    score: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TeamLogo(
            team = team,
            logo = logo
        )

        Spacer(modifier = Modifier.width(10.dp))

        Text(
            text = team.ifBlank { "Team" },
            color = PrimaryText,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        Text(
            text = score.ifBlank { "-" },
            color = PrimaryText,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun TeamLogo(
    team: String,
    logo: String
) {
    val bitmap by produceState<androidx.compose.ui.graphics.ImageBitmap?>(
        initialValue = null,
        key1 = logo
    ) {
        value = if (logo.startsWith("https://") ||
            logo.startsWith("http://")
        ) {
            withContext(Dispatchers.IO) {
                try {
                    val connection =
                        URL(logo).openConnection() as HttpURLConnection

                    connection.connectTimeout = 8000
                    connection.readTimeout = 8000

                    try {
                        connection.inputStream.use { stream ->
                            android.graphics.BitmapFactory
                                .decodeStream(stream)
                                ?.asImageBitmap()
                        }
                    } finally {
                        connection.disconnect()
                    }
                } catch (e: Exception) {
                    null
                }
            }
        } else {
            null
        }
    }

    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(50))
            .background(CardColor),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            androidx.compose.foundation.Image(
                bitmap = bitmap!!,
                contentDescription = "$team logo",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(3.dp)
            )
        } else {
            Text(
                text = team.take(2).uppercase(),
                color = PrimaryBlue,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun SchedulePointsSection(
    selectedSport: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 16.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(SurfaceColor)
            .padding(15.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Schedule",
                color = PrimaryText,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Points Table",
                color = PrimaryBlue,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(9.dp))

        Text(
            text = "Tournament schedule and points table will appear when supported data is available.",
            color = SecondaryText,
            fontSize = 11.sp
        )
    }
}
@Composable
private fun MatchCentreRouter(
    match: MatchItem,
    onBack: () -> Unit
) {
    if (match.sport == "Football") {
        FootballMatchCentre(
            match = match,
            onBack = onBack
        )
    } else {
        CricketMatchCentre(
            match = match,
            onBack = onBack
        )
    }
}

@Composable
private fun CricketMatchCentre(
    match: MatchItem,
    onBack: () -> Unit
) {
    var selectedTab by remember {
        mutableStateOf(MatchCentreTab.INFO)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundColor)
    ) {
        MatchCentreHeader(
            match = match,
            onBack = onBack
        )

        MatchCentreTabs(
            selectedTab = selectedTab,
            onTabSelected = { selectedTab = it }
        )

        when (selectedTab) {
            MatchCentreTab.INFO ->
                CricketInfoTab(match)

            MatchCentreTab.OVERVIEW ->
                CricketOverviewTab(match)

            MatchCentreTab.SCORECARD ->
                CricketScorecardTab(match)

            MatchCentreTab.SQUADS ->
                CricketSquadsTab(match)

            MatchCentreTab.HIGHLIGHTS ->
                CricketHighlightsTab()
        }
    }
}

@Composable
private fun FootballMatchCentre(
    match: MatchItem,
    onBack: () -> Unit
) {
    var selectedTab by remember {
        mutableStateOf(FootballMatchCentreTab.DETAILS)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundColor)
    ) {
        MatchCentreHeader(
            match = match,
            onBack = onBack
        )

        FootballMatchCentreTabs(
            selectedTab = selectedTab,
            onTabSelected = { selectedTab = it }
        )

        when (selectedTab) {
            FootballMatchCentreTab.DETAILS ->
                FootballDetailsTab(match)

            FootballMatchCentreTab.OVERVIEW ->
                FootballOverviewTab(match)

            FootballMatchCentreTab.SCORECARD ->
                FootballScorecardTab(match)

            FootballMatchCentreTab.SQUADS ->
                FootballSquadsTab(match)

            FootballMatchCentreTab.HIGHLIGHTS ->
                FootballHighlightsTab()
        }
    }
}

@Composable
private fun MatchCentreHeader(
    match: MatchItem,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(BackgroundColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 15.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.ArrowBack,
                contentDescription = "Back",
                tint = PrimaryText,
                modifier = Modifier
                    .size(23.dp)
                    .clickable { onBack() }
            )

            Spacer(modifier = Modifier.width(13.dp))

            Text(
                text = "Match Centre",
                color = PrimaryText,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )
        }

        MatchHeaderCard(match)
    }
}

@Composable
private fun MatchHeaderCard(
    match: MatchItem
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(SurfaceColor)
            .padding(15.dp)
    ) {
        Text(
            text = match.competition.ifBlank { match.sport },
            color = SecondaryText,
            fontSize = 11.sp,
            maxLines = 1
        )

        Spacer(modifier = Modifier.height(15.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                TeamLogo(match.home, match.homeLogo)
                Spacer(modifier = Modifier.height(7.dp))
                Text(
                    text = match.home,
                    color = PrimaryText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "${match.homeScore.ifBlank { "-" }}  -  ${match.awayScore.ifBlank { "-" }}",
                    color = PrimaryText,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                Text(
                    text = match.status.ifBlank { "Match information unavailable" },
                    color = if (match.isLive) LiveRed else SecondaryText,
                    fontSize = 10.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                TeamLogo(match.away, match.awayLogo)
                Spacer(modifier = Modifier.height(7.dp))
                Text(
                    text = match.away,
                    color = PrimaryText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun MatchCentreTabs(
    selectedTab: MatchCentreTab,
    onTabSelected: (MatchCentreTab) -> Unit
) {
    val tabs = listOf(
        MatchCentreTab.INFO,
        MatchCentreTab.OVERVIEW,
        MatchCentreTab.SCORECARD,
        MatchCentreTab.SQUADS,
        MatchCentreTab.HIGHLIGHTS
    )

    ScrollableTabRow(
        selectedTabIndex = tabs.indexOf(selectedTab),
        containerColor = BackgroundColor,
        contentColor = PrimaryBlue,
        edgePadding = 10.dp,
        divider = {}
    ) {
        tabs.forEach { tab ->
            Tab(
                selected = selectedTab == tab,
                onClick = { onTabSelected(tab) },
                text = {
                    Text(
                        text = tab.name,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        }
    }
}

@Composable
private fun FootballMatchCentreTabs(
    selectedTab: FootballMatchCentreTab,
    onTabSelected: (FootballMatchCentreTab) -> Unit
) {
    val tabs = listOf(
        FootballMatchCentreTab.DETAILS,
        FootballMatchCentreTab.OVERVIEW,
        FootballMatchCentreTab.SCORECARD,
        FootballMatchCentreTab.SQUADS,
        FootballMatchCentreTab.HIGHLIGHTS
    )

    ScrollableTabRow(
        selectedTabIndex = tabs.indexOf(selectedTab),
        containerColor = BackgroundColor,
        contentColor = PrimaryBlue,
        edgePadding = 10.dp,
        divider = {}
    ) {
        tabs.forEach { tab ->
            Tab(
                selected = selectedTab == tab,
                onClick = { onTabSelected(tab) },
                text = {
                    Text(
                        text = tab.name,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        }
    }
}
// Bitmap extension used by TeamLogo in Part 8
private fun android.graphics.Bitmap.asImageBitmap():
    androidx.compose.ui.graphics.ImageBitmap {
    return androidx.compose.ui.graphics.asImageBitmap(this)
}

@Composable
private fun CentrePage(
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content
    )
}

@Composable
private fun CentreSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(SurfaceColor)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Text(
            text = title,
            color = PrimaryText,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )

        content()
    }
}

@Composable
private fun InfoRow(
    label: String,
    value: String
) {
    if (value.isNotBlank()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = label,
                color = SecondaryText,
                fontSize = 12.sp,
                modifier = Modifier.weight(1f)
            )

            Text(
                text = value,
                color = PrimaryText,
                fontSize = 12.sp,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1.3f)
            )
        }
    }
}

@Composable
private fun CricketInfoTab(match: MatchItem) {
    CentrePage {
        CentreSection("Match Information") {
            InfoRow("Competition", match.competition)
            InfoRow("Match Type", match.category)
            InfoRow("Teams", "${match.home} vs ${match.away}")
            InfoRow("Date", match.date)
            InfoRow("Time", match.time)
            InfoRow("Venue", match.venue)
            InfoRow("Status", match.status)
        }

        CentreSection("Officials") {
            Text(
                text = "Umpires and match referee information will appear when provided by the API.",
                color = SecondaryText,
                fontSize = 12.sp
            )
        }

        CentreSection("Live Streaming") {
            Text(
                text = "Official streaming information is not available.",
                color = SecondaryText,
                fontSize = 12.sp
            )
        }

        CentreSection("Recent Meetings") {
            Text(
                text = "Recent meeting records are not available.",
                color = SecondaryText,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun CricketOverviewTab(match: MatchItem) {
    var details by remember(match.id) {
        mutableStateOf<JSONObject?>(null)
    }
    var loading by remember(match.id) {
        mutableStateOf(true)
    }

    LaunchedEffect(match.id) {
        loading = true
        details = loadMatchDetails(match.id)
        loading = false
    }

    CentrePage {
        CentreSection("Live Match Overview") {
            Text(
                text = "${match.home}  ${match.homeScore.ifBlank { "-" }}",
                color = PrimaryText,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "${match.away}  ${match.awayScore.ifBlank { "-" }}",
                color = PrimaryText,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = match.status,
                color = if (match.isLive) LiveRed else SecondaryText,
                fontSize = 12.sp
            )
        }

        CentreSection("Batting and Bowling Details") {
            when {
                loading -> CircularProgressIndicator(
                    color = PrimaryBlue,
                    modifier = Modifier.size(25.dp)
                )

                details == null -> Text(
                    text = "Detailed live statistics are unavailable.",
                    color = SecondaryText,
                    fontSize = 12.sp
                )

                else -> Text(
                    text = "Additional batting and bowling figures will appear when supplied in the scorecard data.",
                    color = SecondaryText,
                    fontSize = 12.sp
                )
            }
        }

        CentreSection("Commentary") {
            Text(
                text = "Ball-by-ball commentary is not available in the current response.",
                color = SecondaryText,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun CricketScorecardTab(match: MatchItem) {
    var details by remember(match.id) {
        mutableStateOf<JSONObject?>(null)
    }
    var loading by remember(match.id) {
        mutableStateOf(true)
    }

    LaunchedEffect(match.id) {
        loading = true
        details = loadMatchDetails(match.id)
        loading = false
    }

    CentrePage {
        CentreSection("Scorecard") {
            Text(
                text = "${match.home}: ${match.homeScore.ifBlank { "-" }}",
                color = PrimaryText,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "${match.away}: ${match.awayScore.ifBlank { "-" }}",
                color = PrimaryText,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )

            when {
                loading -> CircularProgressIndicator(
                    color = PrimaryBlue,
                    modifier = Modifier.size(25.dp)
                )

                details == null -> Text(
                    text = "Scorecard data is currently unavailable.",
                    color = SecondaryText,
                    fontSize = 12.sp
                )

                else -> Text(
                    text = "Full batting, bowling, extras and innings details will be displayed when available in the API response.",
                    color = SecondaryText,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun CricketSquadsTab(match: MatchItem) {
    CentrePage {
        CentreSection(match.home) {
            Text(
                text = "Player list and roles will appear when squad data is available.",
                color = SecondaryText,
                fontSize = 12.sp
            )
        }

        CentreSection(match.away) {
            Text(
                text = "Player list and roles will appear when squad data is available.",
                color = SecondaryText,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun CricketHighlightsTab() {
    CentrePage {
        CentreSection("Match Highlights") {
            Text(
                text = "Official match highlights are not available.",
                color = SecondaryText,
                fontSize = 12.sp
            )
        }
    }
}
@Composable
private fun FootballDetailsTab(match: MatchItem) {
    CentrePage {
        CentreSection("Live Match") {
            Text(
                text = match.status.ifBlank {
                    "Match events are unavailable."
                },
                color = if (match.isLive) LiveRed else SecondaryText,
                fontSize = 13.sp
            )

            InfoRow("Home", match.home)
            InfoRow("Away", match.away)
            InfoRow("Score", "${match.homeScore} - ${match.awayScore}")
        }

        CentreSection("Match Statistics") {
            Text(
                text = "Possession, shots, corners, fouls and cards will appear when supported by the football API.",
                color = SecondaryText,
                fontSize = 12.sp
            )
        }

        CentreSection("Match Information") {
            InfoRow("Competition", match.competition)
            InfoRow("Date", match.date)
            InfoRow("Time", match.time)
            InfoRow("Venue", match.venue)
        }
    }
}

@Composable
private fun FootballOverviewTab(match: MatchItem) {
    CentrePage {
        CentreSection("Live Match Overview") {
            Text(
                text = "${match.home}  ${match.homeScore.ifBlank { "-" }}",
                color = PrimaryText,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "${match.away}  ${match.awayScore.ifBlank { "-" }}",
                color = PrimaryText,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Goals, cards and substitutions will appear when event data is available.",
                color = SecondaryText,
                fontSize = 12.sp
            )
        }

        CentreSection("Match Statistics") {
            Text(
                text = "Detailed match statistics are not available in the current football response.",
                color = SecondaryText,
                fontSize = 12.sp
            )
        }

        CentreSection("Current Lineup") {
            Text(
                text = "Player lineups and key player information will appear when supplied by the API.",
                color = SecondaryText,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun FootballScorecardTab(match: MatchItem) {
    CentrePage {
        CentreSection("Starting Lineups") {
            Text(
                text = match.home,
                color = PrimaryText,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Formation and starting XI are not available.",
                color = SecondaryText,
                fontSize = 12.sp
            )

            HorizontalDivider(
                color = SecondaryText.copy(alpha = 0.2f)
            )

            Text(
                text = match.away,
                color = PrimaryText,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Formation and starting XI are not available.",
                color = SecondaryText,
                fontSize = 12.sp
            )
        }

        CentreSection("Match Statistics") {
            Text(
                text = "Possession, shots, shots on target, corners, fouls and cards will appear when supported.",
                color = SecondaryText,
                fontSize = 12.sp
            )
        }

        CentreSection("Match Events") {
            Text(
                text = "Goals, assists, substitutions and cards are not available in the current response.",
                color = SecondaryText,
                fontSize = 12.sp
            )
        }

        CentreSection("Player Statistics") {
            Text(
                text = "Player ratings, passes, tackles, saves and other statistics will appear when available.",
                color = SecondaryText,
                fontSize = 12.sp
            )
        }

        CentreSection("Match Information") {
            InfoRow("Competition", match.competition)
            InfoRow("Date", match.date)
            InfoRow("Time", match.time)
            InfoRow("Venue", match.venue)
        }

        CentreSection("Recent Meetings") {
            Text(
                text = "Recent head-to-head results are not available.",
                color = SecondaryText,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun FootballSquadsTab(match: MatchItem) {
    CentrePage {
        CentreSection(match.home) {
            Text(
                text = "Starting XI, formation, coach and substitutes will appear when squad data is available.",
                color = SecondaryText,
                fontSize = 12.sp
            )
        }

        CentreSection(match.away) {
            Text(
                text = "Starting XI, formation, coach and substitutes will appear when squad data is available.",
                color = SecondaryText,
                fontSize = 12.sp
            )
        }

        CentreSection("Match Information") {
            InfoRow("Competition", match.competition)
            InfoRow("Date", match.date)
            InfoRow("Venue", match.venue)
        }
    }
}

@Composable
private fun FootballHighlightsTab() {
    CentrePage {
        CentreSection("Match Highlights") {
            Text(
                text = "Official match highlights are not available.",
                color = SecondaryText,
                fontSize = 12.sp
            )
        }

        CentreSection("Key Moments") {
            Text(
                text = "Goals, cards and substitutions will appear when verified event data is available.",
                color = SecondaryText,
                fontSize = 12.sp
            )
        }

        CentreSection("Video Highlights") {
            Text(
                text = "No official video clips are currently available.",
                color = SecondaryText,
                fontSize = 12.sp
            )
        }
    }
}
@Composable
private fun BottomNavigationBar(
    selectedSection: String,
    onSectionSelected: (String) -> Unit
) {
    val items = listOf(
        "Home" to Icons.Default.Home,
        "Matches" to Icons.Default.Sports,
        "Videos" to Icons.Default.PlayCircle,
        "News" to Icons.Default.Article,
        "More" to Icons.Default.Menu
    )

    NavigationBar(
        containerColor = SurfaceColor,
        contentColor = PrimaryBlue
    ) {
        items.forEach { item ->
            NavigationBarItem(
                selected = selectedSection == item.first,
                onClick = {
                    onSectionSelected(item.first)
                },
                icon = {
                    Icon(
                        imageVector = item.second,
                        contentDescription = item.first
                    )
                },
                label = {
                    Text(
                        text = item.first,
                        fontSize = 10.sp
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = PrimaryBlue,
                    selectedTextColor = PrimaryBlue,
                    unselectedIconColor = SecondaryText,
                    unselectedTextColor = SecondaryText,
                    indicatorColor = PrimaryBlue.copy(alpha = 0.13f)
                )
            )
        }
    }
}

@Composable
private fun MoreScreen() {
    var selectedItem by remember {
        mutableStateOf("")
    }

    CentrePage {
        Text(
            text = "More",
            color = PrimaryText,
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold
        )

        CentreSection("Rankings") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        selectedItem = "Rankings"
                    }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Leaderboard,
                    contentDescription = "Rankings",
                    tint = PrimaryBlue
                )

                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    text = "Rankings",
                    color = PrimaryText,
                    fontSize = 14.sp,
                    modifier = Modifier.weight(1f)
                )

                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "Open",
                    tint = SecondaryText
                )
            }
        }

        CentreSection("Other") {
            InfoRow("App", "SportexX")
            InfoRow("Version", "1.0")
        }

        if (selectedItem == "Rankings") {
            CentreSection("Rankings") {
                Text(
                    text = "Team Ranking and Player Ranking screens will be connected when verified ranking data is available.",
                    color = SecondaryText,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun ComingSoonScreen(
    title: String
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 20.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(SurfaceColor)
            .padding(22.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.Sports,
                contentDescription = null,
                tint = PrimaryBlue,
                modifier = Modifier.size(30.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = title,
                color = PrimaryText,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(5.dp))

            Text(
                text = "This feature is coming soon.",
                color = SecondaryText,
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}