package com.hosungna.golfhandicap

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.ViewGroup
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.MobileAds
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale
import kotlin.math.floor
import kotlin.math.round

data class GolfRound(val date: String, val course: String, val score: Int, val rating: Double, val slope: Int, val pcc: Double) {
    val differential: Double get() = floor(((score - rating - pcc) * 113.0 / slope) * 10.0 + 0.5) / 10.0
}

data class SavedCourse(val name: String, val rating: Double, val slope: Int)

// Starter list: 42 verified 18-hole SoCal courses within ~50 miles of Downtown Los Angeles
// (145 tee entries), sorted alphabetically by course name with tees ordered longest to shortest.
// Course Rating / Slope Rating come from the official USGA National Course Rating Database
// (https://ncrdb.usga.org/courseTeeInfo?CourseID=..., retrieved 2026-12-28).
// - v1.0.3 courses (25 courses, 75 Blue/White/Red entries) use the Men's USGA tee rating; the
//   one exception is Navy Golf Course - Destroyer, whose Red tee is rated for Women only
//   (73.6 / 129), so that Red entry uses the Women's USGA rating (men's forward tee there is
//   Gold, 68.1 / 117).
// - v1.0.4 adds 17 NCRDB-verified courses (70 entries) using their actual USGA tee names
//   (Black, Blue, White, Gold, Yellow, Green, Silver, Copper, Orange, Hanse, Purple,
//   Professional, etc.) with Men's USGA rating rows; combos and the short Family tee are
//   omitted. CourseIDs: Balboa - Sepulveda (14478), Coyote Hills (2600), El Dorado Park
//   (3661), Encino - Sepulveda (3286), Griffith Park - Harding (3613), Griffith Park - Wilson
//   (3614), Hansen Dam (3287), Marshall Canyon (2182), Mile Square - Classic (3646; the single
//   Mile Square entry NCRDB rates, the current consolidated 18), Oak Creek (2562), Rancho Park
//   (3654), River View (3592), Rustic Canyon (2586), Tierra Rejada (3602; NCRDB tee names are
//   Professional / Championship (BLACK) / Tournament (BLUE) / Players (WHITE) / Forward (GOLD)),
//   The Links at Victoria (2160), Upland Hills (2423), Woodley Lakes (2167).
// - Rancho Park (3654): NCRDB currently lists every tee with a "(TEMP)" suffix (temporary
//   ratings); the numbers below are the official NCRDB values as published on 2026-12-28.
// - Marshall Canyon (2182): men's tees are Blue / White / Silver; its Red tee is rated for
//   Women only (72.3 / 123) and is not listed here.
val STARTER_COURSES = listOf(
    SavedCourse("Alhambra Golf Course (Blue)", 65.6, 115),
    SavedCourse("Alhambra Golf Course (White)", 63.8, 111),
    SavedCourse("Alhambra Golf Course (Red)", 62.2, 107),
    SavedCourse("Angeles National Golf Club (Blue)", 72.4, 137),
    SavedCourse("Angeles National Golf Club (White)", 70.5, 132),
    SavedCourse("Angeles National Golf Club (Red)", 64.5, 117),
    SavedCourse("Balboa Golf Course - Sepulveda (Black)", 70.5, 116),
    SavedCourse("Balboa Golf Course - Sepulveda (Blue)", 69.4, 113),
    SavedCourse("Balboa Golf Course - Sepulveda (White)", 68.3, 110),
    SavedCourse("Balboa Golf Course - Sepulveda (Yellow)", 66.1, 105),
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
    SavedCourse("Coyote Hills Golf Course (Gold)", 72.1, 134),
    SavedCourse("Coyote Hills Golf Course (Black)", 69.9, 128),
    SavedCourse("Coyote Hills Golf Course (Blue)", 68.2, 124),
    SavedCourse("Coyote Hills Golf Course (White)", 66.0, 119),
    SavedCourse("Coyote Hills Golf Course (Green)", 62.8, 110),
    SavedCourse("DeBell Golf Club (Blue)", 69.0, 120),
    SavedCourse("DeBell Golf Club (White)", 67.6, 117),
    SavedCourse("DeBell Golf Club (Red)", 65.9, 113),
    SavedCourse("Diamond Bar Golf Course (Blue)", 71.4, 128),
    SavedCourse("Diamond Bar Golf Course (White)", 69.5, 123),
    SavedCourse("Diamond Bar Golf Course (Red)", 64.8, 113),
    SavedCourse("El Dorado Park Golf Course (Black)", 73.0, 132),
    SavedCourse("El Dorado Park Golf Course (Blue)", 71.0, 127),
    SavedCourse("El Dorado Park Golf Course (White)", 69.8, 124),
    SavedCourse("El Dorado Park Golf Course (Gold)", 67.1, 117),
    SavedCourse("El Prado Golf Course - Chino Creek (Blue)", 72.8, 130),
    SavedCourse("El Prado Golf Course - Chino Creek (White)", 70.4, 124),
    SavedCourse("El Prado Golf Course - Chino Creek (Red)", 67.2, 115),
    SavedCourse("Encino Golf Course - Sepulveda (Black)", 71.8, 118),
    SavedCourse("Encino Golf Course - Sepulveda (Blue)", 69.9, 113),
    SavedCourse("Encino Golf Course - Sepulveda (White)", 67.7, 107),
    SavedCourse("Encino Golf Course - Sepulveda (Yellow)", 63.9, 98),
    SavedCourse("Griffith Park - Harding (Black)", 71.4, 121),
    SavedCourse("Griffith Park - Harding (Blue)", 70.0, 118),
    SavedCourse("Griffith Park - Harding (White)", 68.7, 115),
    SavedCourse("Griffith Park - Harding (Yellow)", 63.0, 101),
    SavedCourse("Griffith Park - Wilson (Black)", 73.0, 126),
    SavedCourse("Griffith Park - Wilson (Blue)", 71.7, 122),
    SavedCourse("Griffith Park - Wilson (White)", 70.2, 118),
    SavedCourse("Griffith Park - Wilson (Yellow)", 65.0, 105),
    SavedCourse("Hansen Dam Golf Course (Black)", 72.1, 124),
    SavedCourse("Hansen Dam Golf Course (Blue)", 70.5, 120),
    SavedCourse("Hansen Dam Golf Course (White)", 68.4, 116),
    SavedCourse("Hansen Dam Golf Course (Yellow)", 65.7, 109),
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
    SavedCourse("Marshall Canyon Golf Course (Blue)", 69.8, 123),
    SavedCourse("Marshall Canyon Golf Course (White)", 68.5, 120),
    SavedCourse("Marshall Canyon Golf Course (Silver)", 65.2, 113),
    SavedCourse("Mile Square Golf Course - Classic (Black)", 72.3, 127),
    SavedCourse("Mile Square Golf Course - Classic (Blue)", 70.7, 123),
    SavedCourse("Mile Square Golf Course - Classic (White)", 68.6, 118),
    SavedCourse("Mile Square Golf Course - Classic (Yellow)", 66.3, 112),
    SavedCourse("Mile Square Golf Course - Classic (Green)", 64.1, 106),
    SavedCourse("Mountain Meadows Golf Course (Blue)", 71.6, 128),
    SavedCourse("Mountain Meadows Golf Course (White)", 70.1, 124),
    SavedCourse("Mountain Meadows Golf Course (Red)", 67.3, 117),
    SavedCourse("Navy Golf Course - Destroyer (Blue)", 72.4, 129),
    SavedCourse("Navy Golf Course - Destroyer (White)", 70.8, 125),
    SavedCourse("Navy Golf Course - Destroyer (Red)", 73.6, 129),
    SavedCourse("Oak Creek Golf Club (Black)", 72.5, 133),
    SavedCourse("Oak Creek Golf Club (Gold)", 71.2, 130),
    SavedCourse("Oak Creek Golf Club (White)", 69.2, 127),
    SavedCourse("Oak Creek Golf Club (Copper)", 66.2, 118),
    SavedCourse("Oak Creek Golf Club (Silver)", 64.1, 112),
    SavedCourse("Rancho Park Golf Course (Black)", 71.9, 128),
    SavedCourse("Rancho Park Golf Course (Blue)", 70.0, 123),
    SavedCourse("Rancho Park Golf Course (White)", 68.3, 119),
    SavedCourse("Rancho Park Golf Course (Yellow)", 66.2, 113),
    SavedCourse("Recreation Park 18 (Blue)", 70.2, 119),
    SavedCourse("Recreation Park 18 (White)", 69.1, 116),
    SavedCourse("Recreation Park 18 (Red)", 68.1, 113),
    SavedCourse("Rio Hondo Golf Club (Blue)", 70.9, 125),
    SavedCourse("Rio Hondo Golf Club (White)", 69.3, 121),
    SavedCourse("Rio Hondo Golf Club (Red)", 64.6, 109),
    SavedCourse("River View Golf Club (Blue)", 68.4, 120),
    SavedCourse("River View Golf Club (White)", 65.6, 115),
    SavedCourse("River View Golf Club (Red)", 63.1, 108),
    SavedCourse("Riviera Country Club (Blue)", 74.7, 139),
    SavedCourse("Riviera Country Club (White)", 72.4, 132),
    SavedCourse("Riviera Country Club (Red)", 67.0, 118),
    SavedCourse("Rustic Canyon Golf Course (Orange)", 73.8, 134),
    SavedCourse("Rustic Canyon Golf Course (Blue)", 71.8, 129),
    SavedCourse("Rustic Canyon Golf Course (Hanse)", 71.0, 127),
    SavedCourse("Rustic Canyon Golf Course (Purple)", 69.1, 123),
    SavedCourse("Rustic Canyon Golf Course (Yellow)", 65.7, 115),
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
    SavedCourse("The Links at Victoria (Blue)", 72.6, 127),
    SavedCourse("The Links at Victoria (White)", 70.6, 122),
    SavedCourse("The Links at Victoria (Gold)", 67.7, 116),
    SavedCourse("The Links at Victoria (Red)", 63.5, 105),
    SavedCourse("Tierra Rejada Golf Club (Professional)", 73.8, 136),
    SavedCourse("Tierra Rejada Golf Club (Black)", 71.4, 130),
    SavedCourse("Tierra Rejada Golf Club (Blue)", 69.3, 124),
    SavedCourse("Tierra Rejada Golf Club (White)", 66.9, 118),
    SavedCourse("Tierra Rejada Golf Club (Gold)", 64.7, 112),
    SavedCourse("Upland Hills Country Club (Blue)", 67.1, 119),
    SavedCourse("Upland Hills Country Club (White)", 65.3, 115),
    SavedCourse("Upland Hills Country Club (Red)", 62.7, 108),
    SavedCourse("Westridge Golf Club (Blue)", 70.1, 128),
    SavedCourse("Westridge Golf Club (White)", 68.4, 123),
    SavedCourse("Westridge Golf Club (Red)", 65.8, 116),
    SavedCourse("Whittier Narrows - River/Pine (Blue)", 72.5, 123),
    SavedCourse("Whittier Narrows - River/Pine (White)", 71.5, 120),
    SavedCourse("Whittier Narrows - River/Pine (Red)", 69.1, 114),
    SavedCourse("Woodley Lakes Golf Course (Black)", 71.5, 119),
    SavedCourse("Woodley Lakes Golf Course (Blue)", 70.3, 116),
    SavedCourse("Woodley Lakes Golf Course (White)", 68.9, 113),
    SavedCourse("Woodley Lakes Golf Course (Yellow)", 66.3, 106),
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
                    // v1.0.6: Masters emerald & gold index card (matches the emerald launcher icon #0B4D31).
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF0B4D31)), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.fillMaxWidth().padding(18.dp)) {
                            Text(
                                "ESTIMATED HANDICAP INDEX",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFD8B86A),
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.4.sp
                            )
                            Text(
                                result.index?.let { String.format("%.1f", it) } ?: "—",
                                style = MaterialTheme.typography.displayLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(result.message, color = Color.White.copy(alpha = 0.92f))
                            Spacer(Modifier.height(4.dp))
                            Text("${rounds.size} rounds saved", style = MaterialTheme.typography.bodySmall, color = Color(0xFFD8B86A))
                        }
                    }
                }
                item {
                    CourseHandicapCard(courses = savedCourses, handicapIndex = result.index, onSaveCourse = { saved ->
                        val updated = (listOf(saved) + savedCourses.filterNot { it.name.equals(saved.name, ignoreCase = true) }).take(50)
                        savedCourses = updated
                        prefs.edit().putString("courses_v1", saveCoursesJson(updated)).apply()
                    })
                }
                item { Text("Add an 18-hole round", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
                item {
                    OutlinedTextField(
                        value = date,
                        onValueChange = { input -> date = input.filter { it.isDigit() }.take(8) },
                        label = { Text("Date (MMDDYYYY)") },
                        placeholder = { Text("e.g. 12282026") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        trailingIcon = {
                            IconButton(onClick = {
                                val cal = Calendar.getInstance()
                                if (validateDateInput(date) == null) {
                                    cal.set(
                                        date.substring(4, 8).toInt(),
                                        date.substring(0, 2).toInt() - 1,
                                        date.substring(2, 4).toInt()
                                    )
                                }
                                DatePickerDialog(
                                    context,
                                    { _, year, month, dayOfMonth ->
                                        date = String.format(Locale.US, "%02d%02d%04d", month + 1, dayOfMonth, year)
                                    },
                                    cal.get(Calendar.YEAR),
                                    cal.get(Calendar.MONTH),
                                    cal.get(Calendar.DAY_OF_MONTH)
                                ).show()
                            }) {
                                Icon(Icons.Default.DateRange, contentDescription = "Pick date from calendar")
                            }
                        }
                    )
                }
                item {
                    Column(Modifier.fillMaxWidth()) {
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
                    // v1.0.7: "Add course manually" box directly below the course picker.
                    Spacer(Modifier.height(8.dp))
                    ManualCourseBox(
                        accentColor = Color(0xFF0B4D31),
                        onCourseSaved = { saved ->
                            val updated = (listOf(saved) + savedCourses.filterNot { it.name.equals(saved.name, ignoreCase = true) }).take(50)
                            savedCourses = updated
                            prefs.edit().putString("courses_v1", saveCoursesJson(updated)).apply()
                            course = saved.name
                            rating = saved.rating.toString()
                            slope = saved.slope.toString()
                            courseMenuExpanded = false
                        }
                    )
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
                        val dateError = validateDateInput(date)
                        val s = score.trim().toIntOrNull(); val r = rating.trim().toDoubleOrNull(); val sl = slope.trim().toIntOrNull(); val pc = pcc.trim().toDoubleOrNull()
                        error = when {
                            dateError != null -> dateError
                            s == null || s !in 50..180 -> "Gross score must be between 50 and 180."
                            r == null || r !in 50.0..85.0 -> "Course rating must be between 50.0 and 85.0."
                            sl == null || sl !in 55..155 -> "Slope rating must be between 55 and 155."
                            pc == null || pc !in -1.0..3.0 -> "PCC adjustment must be between -1 and 3."
                            else -> ""
                        }
                        if (error.isEmpty()) {
                            val cleanCourse = course.trim().ifBlank { "Course" }
                            rounds = (listOf(GolfRound(dateInputToIso(date), cleanCourse, s!!, r!!, sl!!, pc!!)) + rounds).take(20)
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
                                Text("${formatDisplayDate(round.date)}  •  Score ${round.score}  •  Rating ${round.rating} / Slope ${round.slope}", style = MaterialTheme.typography.bodySmall)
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

/**
 * v1.0.6: Course Handicap calculator, placed right under the index card.
 * WHS formula: Course Handicap = round(Handicap Index × (Slope Rating ÷ 113) + (Course Rating − Par)).
 * A plus (negative) result is shown in standard golf notation, e.g. "+2".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourseHandicapCard(courses: List<SavedCourse>, handicapIndex: Double?, onSaveCourse: (SavedCourse) -> Unit) {
    val mastersGreen = Color(0xFF0B4D31)
    if (handicapIndex == null) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Text(
                "Add 3 rounds to calculate Course Handicap",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }
    var expanded by rememberSaveable { mutableStateOf(true) }
    var chCourse by rememberSaveable { mutableStateOf("") }
    var chRating by rememberSaveable { mutableStateOf("") }
    var chSlope by rememberSaveable { mutableStateOf("") }
    var chPar by rememberSaveable { mutableStateOf("72") }
    var chMenuExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Course Handicap", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = mastersGreen)
                Icon(
                    imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (expanded) "Collapse Course Handicap" else "Expand Course Handicap",
                    tint = mastersGreen
                )
            }
            if (expanded) {
                Spacer(Modifier.height(10.dp))
                val filteredCourses = remember(chCourse, courses) {
                    val q = chCourse.trim()
                    when {
                        q.isEmpty() -> courses
                        courses.any { it.name.equals(q, ignoreCase = true) } -> courses
                        else -> {
                            val tokens = q.split(Regex("\\s+")).filter { it.isNotEmpty() }
                            courses.filter { c -> tokens.all { c.name.contains(it, ignoreCase = true) } }
                        }
                    }
                }
                ExposedDropdownMenuBox(
                    expanded = chMenuExpanded && filteredCourses.isNotEmpty(),
                    onExpandedChange = { chMenuExpanded = it }
                ) {
                    OutlinedTextField(
                        value = chCourse,
                        onValueChange = {
                            chCourse = it
                            chMenuExpanded = true
                        },
                        label = { Text("Course / tee") },
                        placeholder = { Text("Search course or tee") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = chMenuExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryEditable),
                        singleLine = true
                    )
                    ExposedDropdownMenu(
                        expanded = chMenuExpanded && filteredCourses.isNotEmpty(),
                        onDismissRequest = { chMenuExpanded = false },
                        modifier = Modifier.heightIn(max = 320.dp)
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
                                    chCourse = preset.name
                                    chRating = preset.rating.toString()
                                    chSlope = preset.slope.toString()
                                    chMenuExpanded = false
                                }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                // v1.0.7: matching compact "Add course manually" box directly below the calculator's picker.
                ManualCourseBox(
                    compact = true,
                    accentColor = mastersGreen,
                    onCourseSaved = { saved ->
                        onSaveCourse(saved)
                        chCourse = saved.name
                        chRating = saved.rating.toString()
                        chSlope = saved.slope.toString()
                    }
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = chPar,
                        onValueChange = { input -> chPar = input.filter { it.isDigit() }.take(2) },
                        label = { Text("Par") },
                        modifier = Modifier.width(96.dp),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Rating ${chRating.ifBlank { "—" }} · Slope ${chSlope.ifBlank { "—" }}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "From selected course / tee",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                val parValue = chPar.trim().toIntOrNull()
                val ratingValue = chRating.trim().toDoubleOrNull()
                val slopeValue = chSlope.trim().toIntOrNull()
                when {
                    chCourse.trim().isEmpty() || ratingValue == null || slopeValue == null -> Text(
                        "Select a course / tee to calculate your Course Handicap.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    parValue == null || parValue !in 54..78 -> Text(
                        "Par must be between 54 and 78.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    else -> {
                        val courseHandicap = Math.round(handicapIndex * (slopeValue / 113.0) + (ratingValue - parValue)).toInt()
                        val strokesLabel = if (courseHandicap < 0) "+${-courseHandicap}" else "$courseHandicap"
                        Text(
                            "$strokesLabel strokes",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = mastersGreen
                        )
                        Text(
                            "Based on Index ${String.format(Locale.US, "%.1f", handicapIndex)} · Slope $slopeValue · Rating $ratingValue · Par $parValue",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (courseHandicap < 0) {
                            Text(
                                "Plus Course Handicap: you give ${-courseHandicap} stroke${if (courseHandicap == -1) "" else "s"} to the course.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * v1.0.7: "Add course manually" box shown directly below the course picker.
 * Collapsed by default (header shows a subtle + / expand chevron); tapping expands an
 * inline bordered entry box with Course / tee name, Course rating (50.0..85.0) and
 * Slope rating (55..155). "Use & save course" validates the inputs, hands the new
 * [SavedCourse] to [onCourseSaved] (which saves it to courses_v1 and fills the active
 * fields), then clears and collapses the box.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualCourseBox(
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    accentColor: Color = Color(0xFF0B4D31),
    onCourseSaved: (SavedCourse) -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    var ratingText by rememberSaveable { mutableStateOf("") }
    var slopeText by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf("") }
    val emerald = Color(0xFF176B45)
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = emerald,
        focusedLabelColor = emerald,
        cursorColor = emerald
    )

    OutlinedCard(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded }
                .padding(horizontal = 14.dp, vertical = if (compact) 10.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    tint = accentColor
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        "Add course manually",
                        style = if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                    if (!compact) {
                        Text(
                            "Can't find your course? Enter it here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Icon(
                imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                contentDescription = if (expanded) "Collapse add course manually" else "Expand add course manually",
                tint = accentColor
            )
        }
        if (expanded) {
            HorizontalDivider(color = accentColor.copy(alpha = 0.25f))
            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; if (error.isNotEmpty()) error = "" },
                    label = { Text("Course / tee name") },
                    placeholder = { Text("e.g. Oakmont CC (Blue)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = fieldColors
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = ratingText,
                        onValueChange = { input ->
                            ratingText = input.filter { it.isDigit() || it == '.' }.take(5)
                            if (error.isNotEmpty()) error = ""
                        },
                        label = { Text("Course rating") },
                        placeholder = { Text("e.g. 72.4") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = fieldColors
                    )
                    OutlinedTextField(
                        value = slopeText,
                        onValueChange = { input ->
                            slopeText = input.filter { it.isDigit() }.take(3)
                            if (error.isNotEmpty()) error = ""
                        },
                        label = { Text("Slope rating") },
                        placeholder = { Text("e.g. 132") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = fieldColors
                    )
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        val cleanName = name.trim()
                        val r = ratingText.trim().toDoubleOrNull()
                        val sl = slopeText.trim().toIntOrNull()
                        error = when {
                            cleanName.isEmpty() -> "Enter a course / tee name."
                            r == null || r !in 50.0..85.0 -> "Course rating must be between 50.0 and 85.0."
                            sl == null || sl !in 55..155 -> "Slope rating must be between 55 and 155."
                            else -> ""
                        }
                        if (error.isEmpty()) {
                            onCourseSaved(SavedCourse(cleanName, r!!, sl!!))
                            name = ""; ratingText = ""; slopeText = ""; expanded = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = emerald)
                ) { Text("Use & save course") }
                if (error.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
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

// Date input format is MMDDYYYY (8 digits, numeric keyboard). New rounds are stored as
// canonical YYYY-MM-DD; rounds saved by older versions (YYYY-MM-DD, MM/DD/YYYY, 6-digit
// MMDDYY, "No date", or free text) still display without crashing.
private val DATE_INPUT_REGEX = Regex("^\\d{8}$")
private val ISO_DATE_REGEX = Regex("^(\\d{4})[-/.](\\d{1,2})[-/.](\\d{1,2})$")
private val SLASH_DATE_REGEX = Regex("^(\\d{1,2})[-/.](\\d{1,2})[-/.](\\d{4})$")
private val SIX_DIGIT_DATE_REGEX = Regex("^(\\d{2})(\\d{2})(\\d{2})$")

fun isLeapYear(year: Int): Boolean = (year % 4 == 0 && year % 100 != 0) || year % 400 == 0

fun daysInMonth(month: Int, year: Int): Int = when (month) {
    1, 3, 5, 7, 8, 10, 12 -> 31
    4, 6, 9, 11 -> 30
    2 -> if (isLeapYear(year)) 29 else 28
    else -> 0
}

/** Validates an MMDDYYYY input string. Returns a friendly error message, or null when valid. */
fun validateDateInput(input: String): String? {
    val v = input.trim()
    if (v.isEmpty()) return "Enter the date as MMDDYYYY (e.g. 12282026)."
    if (!DATE_INPUT_REGEX.matches(v)) return "Date must be 8 digits in MMDDYYYY format (e.g. 12282026)."
    val month = v.substring(0, 2).toInt()
    val day = v.substring(2, 4).toInt()
    val year = v.substring(4, 8).toInt()
    if (month !in 1..12) return "Month must be 01–12 in MMDDYYYY format (e.g. 12282026)."
    if (year !in 1900..2100) return "Year must be a 4-digit year between 1900 and 2100."
    if (day !in 1..31 || day > daysInMonth(month, year)) return "Day ${v.substring(2, 4)} is not valid for month ${v.substring(0, 2)}."
    return null
}

/** Converts a validated 8-digit MMDDYYYY string to the stored YYYY-MM-DD format. */
fun dateInputToIso(input: String): String {
    val v = input.trim()
    return "${v.substring(4, 8)}-${v.substring(0, 2)}-${v.substring(2, 4)}"
}

/** Formats a saved round date as MM/DD/YYYY; unrecognized legacy text is returned as-is. */
fun formatDisplayDate(saved: String): String {
    val v = saved.trim()
    if (v.isEmpty()) return v
    if (DATE_INPUT_REGEX.matches(v)) {
        return "${v.substring(0, 2)}/${v.substring(2, 4)}/${v.substring(4, 8)}"
    }
    val iso = ISO_DATE_REGEX.matchEntire(v)
    if (iso != null) {
        val y = iso.groupValues[1]
        val m = iso.groupValues[2]
        val d = iso.groupValues[3]
        return "${m.padStart(2, '0')}/${d.padStart(2, '0')}/$y"
    }
    val slash = SLASH_DATE_REGEX.matchEntire(v)
    if (slash != null) {
        val m = slash.groupValues[1]
        val d = slash.groupValues[2]
        val y = slash.groupValues[3]
        return "${m.padStart(2, '0')}/${d.padStart(2, '0')}/$y"
    }
    val six = SIX_DIGIT_DATE_REGEX.matchEntire(v)
    if (six != null) {
        val m = six.groupValues[1].toInt()
        val d = six.groupValues[2].toInt()
        if (m in 1..12 && d in 1..31) return "${six.groupValues[1]}/${six.groupValues[2]}/20${six.groupValues[3]}"
    }
    return v
}
