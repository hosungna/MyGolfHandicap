package com.hosungna.golfhandicap

import android.os.Bundle
import android.view.ViewGroup
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.MobileAds
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.floor
import kotlin.math.round

data class GolfRound(val date: String, val course: String, val score: Int, val rating: Double, val slope: Int, val pcc: Double) {
    val differential: Double get() = floor(((score - rating - pcc) * 113.0 / slope) * 10.0 + 0.5) / 10.0
}

data class SavedCourse(val name: String, val rating: Double, val slope: Int)

// Starter list: 25 verified 18-hole SoCal courses within ~50 miles of Downtown Los Angeles,
// with Blue, White and Red tees (75 entries). Course Rating / Slope Rating come from the
// official USGA National Course Rating Database (https://ncrdb.usga.org, retrieved 2026-12-28).
// Ratings use the Men's USGA tee rating for Blue, White and Red; the one exception is
// Navy Golf Course - Destroyer, whose Red tee is rated for Women only (73.6 / 129), so that
// Red entry uses the Women's USGA rating (men's forward tee there is Gold, 68.1 / 117).
val STARTER_COURSES = listOf(
    SavedCourse("Alhambra Golf Course (Blue)", 65.6, 115),
    SavedCourse("Alhambra Golf Course (White)", 63.8, 111),
    SavedCourse("Alhambra Golf Course (Red)", 62.2, 107),
    SavedCourse("Angeles National Golf Club (Blue)", 72.4, 137),
    SavedCourse("Angeles National Golf Club (White)", 70.5, 132),
    SavedCourse("Angeles National Golf Club (Red)", 64.5, 117),
    SavedCourse("Black Gold Golf Club (Blue)", 71.5, 132),
    SavedCourse("Black Gold Golf Club (White)", 69.8, 127),
    SavedCourse("Black Gold Golf Club (Red)", 64.4, 113),
    SavedCourse("Brookside #1 (Blue)", 72.7, 130),
    SavedCourse("Brookside #1 (White)", 71.2, 126),
    SavedCourse("Brookside #1 (Red)", 69.4, 121),
    SavedCourse("Brookside #2 (Blue)", 69.3, 121),
    SavedCourse("Brookside #2 (White)", 67.8, 117),
    SavedCourse("Brookside #2 (Red)", 66.0, 113),
    SavedCourse("Chester Washington Golf Course (Blue)", 70.6, 124),
    SavedCourse("Chester Washington Golf Course (White)", 69.6, 120),
    SavedCourse("Chester Washington Golf Course (Red)", 66.9, 114),
    SavedCourse("DeBell Golf Club (Blue)", 69.0, 120),
    SavedCourse("DeBell Golf Club (White)", 67.6, 117),
    SavedCourse("DeBell Golf Club (Red)", 65.9, 113),
    SavedCourse("Diamond Bar Golf Course (Blue)", 71.4, 128),
    SavedCourse("Diamond Bar Golf Course (White)", 69.5, 123),
    SavedCourse("Diamond Bar Golf Course (Red)", 64.8, 113),
    SavedCourse("El Prado Golf Course - Chino Creek (Blue)", 72.8, 130),
    SavedCourse("El Prado Golf Course - Chino Creek (White)", 70.4, 124),
    SavedCourse("El Prado Golf Course - Chino Creek (Red)", 67.2, 115),
    SavedCourse("Industry Hills - The Babe (Blue)", 72.3, 131),
    SavedCourse("Industry Hills - The Babe (White)", 70.1, 125),
    SavedCourse("Industry Hills - The Babe (Red)", 66.6, 116),
    SavedCourse("Industry Hills - The Ike (Blue)", 73.1, 135),
    SavedCourse("Industry Hills - The Ike (White)", 71.0, 128),
    SavedCourse("Industry Hills - The Ike (Red)", 68.1, 120),
    SavedCourse("La Mirada Golf Course (Blue)", 69.2, 119),
    SavedCourse("La Mirada Golf Course (White)", 67.9, 116),
    SavedCourse("La Mirada Golf Course (Red)", 66.1, 112),
    SavedCourse("Los Amigos Golf Course (Blue)", 69.2, 120),
    SavedCourse("Los Amigos Golf Course (White)", 67.7, 116),
    SavedCourse("Los Amigos Golf Course (Red)", 66.4, 113),
    SavedCourse("Los Verdes Golf Course (Blue)", 72.4, 125),
    SavedCourse("Los Verdes Golf Course (White)", 70.7, 121),
    SavedCourse("Los Verdes Golf Course (Red)", 68.2, 115),
    SavedCourse("Mountain Meadows Golf Course (Blue)", 71.6, 128),
    SavedCourse("Mountain Meadows Golf Course (White)", 70.1, 124),
    SavedCourse("Mountain Meadows Golf Course (Red)", 67.3, 117),
    SavedCourse("Navy Golf Course - Destroyer (Blue)", 72.4, 129),
    SavedCourse("Navy Golf Course - Destroyer (White)", 70.8, 125),
    SavedCourse("Navy Golf Course - Destroyer (Red)", 73.6, 129),
    SavedCourse("Recreation Park 18 (Blue)", 70.2, 119),
    SavedCourse("Recreation Park 18 (White)", 69.1, 116),
    SavedCourse("Recreation Park 18 (Red)", 68.1, 113),
    SavedCourse("Rio Hondo Golf Club (Blue)", 70.9, 125),
    SavedCourse("Rio Hondo Golf Club (White)", 69.3, 121),
    SavedCourse("Rio Hondo Golf Club (Red)", 64.6, 109),
    SavedCourse("Riviera Country Club (Blue)", 74.7, 139),
    SavedCourse("Riviera Country Club (White)", 72.4, 132),
    SavedCourse("Riviera Country Club (Red)", 67.0, 118),
    SavedCourse("San Dimas Canyon Golf Course (Blue)", 71.4, 124),
    SavedCourse("San Dimas Canyon Golf Course (White)", 69.5, 120),
    SavedCourse("San Dimas Canyon Golf Course (Red)", 66.5, 112),
    SavedCourse("Santa Anita Golf Course (Blue)", 70.2, 120),
    SavedCourse("Santa Anita Golf Course (White)", 68.7, 116),
    SavedCourse("Santa Anita Golf Course (Red)", 67.5, 113),
    SavedCourse("Skylinks at Long Beach (Blue)", 70.5, 122),
    SavedCourse("Skylinks at Long Beach (White)", 69.1, 119),
    SavedCourse("Skylinks at Long Beach (Red)", 66.6, 113),
    SavedCourse("Strawberry Farms Golf Club (Blue)", 71.0, 129),
    SavedCourse("Strawberry Farms Golf Club (White)", 69.0, 124),
    SavedCourse("Strawberry Farms Golf Club (Red)", 63.5, 109),
    SavedCourse("Westridge Golf Club (Blue)", 70.1, 128),
    SavedCourse("Westridge Golf Club (White)", 68.4, 123),
    SavedCourse("Westridge Golf Club (Red)", 65.8, 116),
    SavedCourse("Whittier Narrows - River/Pine (Blue)", 72.5, 123),
    SavedCourse("Whittier Narrows - River/Pine (White)", 71.5, 120),
    SavedCourse("Whittier Narrows - River/Pine (Red)", 69.1, 114),
)

data class HandicapResult(val index: Double?, val used: Int, val adjustment: Double, val message: String)

object HandicapCalculator {
    // WHS Rule 5.2a for 18-hole Score Differentials. Rounds are ordered newest first.
    fun calculate(rounds: List<GolfRound>): HandicapResult {
        val count = minOf(rounds.size, 20)
        if (count < 3) return HandicapResult(null, 0, 0.0, "Add at least 3 eligible 18-hole rounds.")
        val table = when (count) {
            3 -> 1 to -2.0
            4 -> 1 to -1.0
            5 -> 1 to 0.0
            6 -> 2 to -1.0
            7, 8 -> 2 to 0.0
            in 9..11 -> 3 to 0.0
            in 12..14 -> 4 to 0.0
            15, 16 -> 5 to 0.0
            17, 18 -> 6 to 0.0
            19 -> 7 to 0.0
            else -> 8 to 0.0
        }
        val selected = rounds.take(count).map { it.differential }.sorted().take(table.first)
        val raw = selected.average() + table.second
        val index = (round(raw * 10.0) / 10.0).coerceAtMost(54.0)
        return HandicapResult(index, table.first, table.second, "Based on ${table.first} lowest of the most recent $count rounds.")
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MobileAds.initialize(this) {}
        setContent { GolfHandicapApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GolfHandicapApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("golf_handicap", 0) }
    var rounds by remember { mutableStateOf(loadRounds(prefs.getString("rounds", "[]") ?: "[]")) }
    var savedCourses by remember { mutableStateOf(mergeCourses(loadCourses(prefs.getString("courses_v1", "[]") ?: "[]"))) }
    var courseMenuExpanded by remember { mutableStateOf(false) }
    var date by remember { mutableStateOf("") }
    var course by remember { mutableStateOf("") }
    var score by remember { mutableStateOf("") }
    var rating by remember { mutableStateOf("") }
    var slope by remember { mutableStateOf("113") }
    var pcc by remember { mutableStateOf("0") }
    var error by remember { mutableStateOf("") }
    val result = HandicapCalculator.calculate(rounds)

    MaterialTheme(colorScheme = lightColorScheme(primary = androidx.compose.ui.graphics.Color(0xFF176B45))) {
        Scaffold(
            topBar = { TopAppBar(title = { Text("My Golf Handicap", fontWeight = FontWeight.Bold) }) },
            bottomBar = { BannerAdView() }
        ) { padding ->
            LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(18.dp)) {
                            Text("ESTIMATED HANDICAP INDEX", style = MaterialTheme.typography.labelMedium)
                            Text(result.index?.let { String.format("%.1f", it) } ?: "—", style = MaterialTheme.typography.displayLarge, fontWeight = FontWeight.Bold)
                            Text(result.message)
                            Text("${rounds.size} rounds saved", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                item { Text("Add an 18-hole round", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
                item { OutlinedTextField(date, { date = it }, label = { Text("Date (e.g. 2026-12-27)") }, modifier = Modifier.fillMaxWidth(), singleLine = true) }
                item {
                    val filteredCourses = remember(course, savedCourses) {
                        val q = course.trim()
                        when {
                            q.isEmpty() -> savedCourses
                            savedCourses.any { it.name.equals(q, ignoreCase = true) } -> savedCourses
                            else -> {
                                val tokens = q.split(Regex("\\s+")).filter { it.isNotEmpty() }
                                savedCourses.filter { c -> tokens.all { c.name.contains(it, ignoreCase = true) } }
                            }
                        }
                    }
                    ExposedDropdownMenuBox(
                        expanded = courseMenuExpanded && filteredCourses.isNotEmpty(),
                        onExpandedChange = { courseMenuExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = course,
                            onValueChange = {
                                course = it
                                courseMenuExpanded = true
                            },
                            label = { Text("Course / tee name") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = courseMenuExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryEditable),
                            singleLine = true
                        )
                        ExposedDropdownMenu(
                            expanded = courseMenuExpanded && filteredCourses.isNotEmpty(),
                            onDismissRequest = { courseMenuExpanded = false },
                            modifier = Modifier.heightIn(max = 420.dp)
                        ) {
                            filteredCourses.forEach { preset ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(preset.name, fontWeight = FontWeight.Medium)
                                            Text("Rating ${preset.rating} / Slope ${preset.slope}", style = MaterialTheme.typography.bodySmall)
                                        }
                                    },
                                    onClick = {
                                        course = preset.name
                                        rating = preset.rating.toString()
                                        slope = preset.slope.toString()
                                        courseMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
                item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField(score, { score = it }, "Gross score", Modifier.weight(1f))
                    NumberField(rating, { rating = it }, "Course rating", Modifier.weight(1f))
                } }
                item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField(slope, { slope = it }, "Slope rating", Modifier.weight(1f))
                    NumberField(pcc, { pcc = it }, "PCC adjustment", Modifier.weight(1f))
                } }
                item {
                    Button(onClick = {
                        val s = score.toIntOrNull(); val r = rating.toDoubleOrNull(); val sl = slope.toIntOrNull(); val pc = pcc.toDoubleOrNull()
                        error = when {
                            s == null || s !in 18..300 -> "Enter a valid adjusted gross score."
                            r == null || r !in 20.0..100.0 -> "Enter a valid course rating."
                            sl == null || sl !in 55..155 -> "Slope rating must be between 55 and 155."
                            pc == null || pc !in -1.0..3.0 -> "PCC adjustment must be between -1 and 3."
                            else -> ""
                        }
                        if (error.isEmpty()) {
                            val cleanCourse = course.trim().ifBlank { "Course" }
                            rounds = (listOf(GolfRound(date.ifBlank { "No date" }, cleanCourse, s!!, r!!, sl!!, pc!!)) + rounds).take(20)
                            prefs.edit().putString("rounds", saveRounds(rounds)).apply()
                            if (cleanCourse != "Course") {
                                val updated = (listOf(SavedCourse(cleanCourse, r, sl)) + savedCourses.filterNot { it.name.equals(cleanCourse, ignoreCase = true) }).take(50)
                                savedCourses = updated
                                prefs.edit().putString("courses_v1", saveCoursesJson(updated)).apply()
                            }
                            date = ""; course = ""; score = ""; rating = ""; slope = "113"; pcc = "0"
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text("Add round") }
                    if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
                }
                item { Text("Recent rounds", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
                if (rounds.isEmpty()) item { Text("Your saved rounds will appear here.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                itemsIndexed(rounds) { index, round ->
                    Card(Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text(round.course, fontWeight = FontWeight.SemiBold)
                                Text("${round.date}  •  Score ${round.score}  •  Rating ${round.rating} / Slope ${round.slope}", style = MaterialTheme.typography.bodySmall)
                                Text("Differential: ${String.format("%.1f", round.differential)}", style = MaterialTheme.typography.bodyMedium)
                            }
                            TextButton(onClick = {
                                rounds = rounds.toMutableList().also { it.removeAt(index) }
                                prefs.edit().putString("rounds", saveRounds(rounds)).apply()
                            }) { Text("Delete") }
                        }
                    }
                }
                item {
                    Text("Calculation notes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Score Differential = (Adjusted Gross Score − Course Rating − PCC) × 113 ÷ Slope Rating. Differentials are rounded to one decimal. This basic calculator applies the WHS score-count table and 54.0 maximum.", style = MaterialTheme.typography.bodySmall)
                    Text("Not included: 9-hole score pairing, exceptional-score reduction, soft/hard caps, committee adjustments, or official score posting. My Golf Handicap is not affiliated with, endorsed by, or an official GHIN service. This is an estimate, not an official GHIN Handicap Index.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

/** Bottom Banner ad unit for My Golf Handicap. */
@Composable
fun BannerAdView() {
    Box(modifier = Modifier.fillMaxWidth().navigationBarsPadding(), contentAlignment = androidx.compose.ui.Alignment.Center) {
        AndroidView(
            modifier = Modifier.fillMaxWidth().height(50.dp),
            factory = { context ->
                AdView(context).apply {
                    setAdSize(AdSize.BANNER)
                    // Production AdMob Banner Ad Unit ID (Bottom Banner).
                    adUnitId = "ca-app-pub-2947983745736162/5118747967"
                    layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                    loadAd(AdRequest.Builder().build())
                }
            }
        )
    }
}

@Composable
fun NumberField(value: String, onValueChange: (String) -> Unit, label: String, modifier: Modifier = Modifier) {
    OutlinedTextField(value, onValueChange, label = { Text(label) }, modifier = modifier, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
}

fun loadRounds(json: String): List<GolfRound> = try {
    val array = JSONArray(json)
    (0 until array.length()).map { i ->
        val o = array.getJSONObject(i)
        GolfRound(o.getString("date"), o.getString("course"), o.getInt("score"), o.getDouble("rating"), o.getInt("slope"), o.getDouble("pcc"))
    }
} catch (_: Exception) { emptyList() }

fun saveRounds(rounds: List<GolfRound>): String {
    val array = JSONArray()
    rounds.forEach { r -> array.put(JSONObject().put("date", r.date).put("course", r.course).put("score", r.score).put("rating", r.rating).put("slope", r.slope).put("pcc", r.pcc)) }
    return array.toString()
}

fun loadCourses(json: String): List<SavedCourse> = try {
    val array = JSONArray(json)
    (0 until array.length()).map { i ->
        val o = array.getJSONObject(i)
        SavedCourse(o.getString("name"), o.getDouble("rating"), o.getInt("slope"))
    }
} catch (_: Exception) { emptyList() }

fun saveCoursesJson(courses: List<SavedCourse>): String {
    val array = JSONArray()
    courses.forEach { c -> array.put(JSONObject().put("name", c.name).put("rating", c.rating).put("slope", c.slope)) }
    return array.toString()
}

fun mergeCourses(userCourses: List<SavedCourse>): List<SavedCourse> {
    val seen = mutableSetOf<String>()
    val result = mutableListOf<SavedCourse>()
    (userCourses + STARTER_COURSES).forEach { c ->
        val key = c.name.trim().lowercase()
        if (seen.add(key)) result.add(c)
    }
    return result
}
