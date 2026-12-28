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

// Starter list of popular courses (typical White/Regular tees — verify against your scorecard).
val STARTER_COURSES = listOf(
    SavedCourse("Griffith Park - Wilson (White)", 70.6, 121),
    SavedCourse("Griffith Park - Harding (White)", 69.2, 118),
    SavedCourse("Rancho Park (White)", 69.9, 123),
    SavedCourse("Brookside #1 (White)", 70.4, 121),
    SavedCourse("Torrey Pines South (White)", 72.1, 134),
    SavedCourse("Torrey Pines North (White)", 69.8, 126),
    SavedCourse("Riviera Country Club (White)", 72.0, 131),
    SavedCourse("Pebble Beach Golf Links (White)", 71.7, 136)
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
                        if (q.isEmpty()) savedCourses
                        else savedCourses.filter { it.name.contains(q, ignoreCase = true) }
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
                            onDismissRequest = { courseMenuExpanded = false }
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
