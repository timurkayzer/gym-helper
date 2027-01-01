package com.gymhelper.app.ui

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
import com.gymhelper.app.GymHelperApp
import com.gymhelper.app.data.IntervalDay
import com.gymhelper.app.data.IntervalSession
import com.gymhelper.app.data.WeightSession
import com.gymhelper.app.data.WeightSessionSet
import com.gymhelper.app.ui.history.HistoryScreen
import com.gymhelper.app.ui.history.IntervalHistoryDetailScreen
import com.gymhelper.app.ui.history.WeightHistoryDetailScreen
import com.gymhelper.app.ui.home.HomeScreen
import com.gymhelper.app.ui.interval.IntervalDayEditScreen
import com.gymhelper.app.ui.interval.IntervalProgramDetailScreen
import com.gymhelper.app.ui.interval.IntervalProgramsScreen
import com.gymhelper.app.ui.interval.IntervalSessionScreen
import com.gymhelper.app.ui.settings.SettingsScreen
import com.gymhelper.app.ui.theme.GymHelperTheme
import com.gymhelper.app.ui.weight.WeightDayEditScreen
import com.gymhelper.app.ui.weight.WeightProgramDetailScreen
import com.gymhelper.app.ui.weight.WeightProgramsScreen
import com.gymhelper.app.ui.weight.WeightSessionScreen
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Opens every screen with sample data, in both themes and all five languages, so a
 * missing string argument or a layout crash fails the build. Screenshots are written
 * to app/build/screenshots for comparing with docs/design/screens.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w390dp-h860dp-xhdpi")
class ScreensRenderTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val app: GymHelperApp = ApplicationProvider.getApplicationContext()
    private val ids = mutableMapOf<String, Long>()

    @Before
    fun seed() = runBlocking {
        // The app's database is a process-wide singleton, so start every test empty.
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            com.gymhelper.app.data.AppDatabase.get(app).clearAllTables()
        }
        val repo = app.repository
        val boxingProgram = repo.createIntervalProgram("Boxing")
        val boxing = repo.createIntervalDay(boxingProgram, "Boxing")
        val circle = repo.createIntervalDay(boxingProgram, "Circle")
        repo.updateIntervalDay(
            IntervalDay(id = boxing, programId = boxingProgram, name = "Boxing", roundSeconds = 180, restBetweenExercisesSeconds = 45, restBetweenRoundsSeconds = 60, rounds = 3),
        )
        listOf("Jab-cross" to 120, "Hooks" to null, "Uppercuts" to null, "Slip & roll" to null, "Footwork" to null, "Power combos" to null)
            .forEachIndexed { index, (name, seconds) -> repo.addIntervalExercise(boxing, name, index, seconds) }
        repo.addIntervalExercise(circle, "Burpees", 0, null)

        val ppl = repo.createWeightProgram("Low volume")
        val push = repo.createWeightDay(ppl, "Push")
        repo.createWeightDay(ppl, "Pull")
        val bench = repo.addWeightExercise(push, "Bench press", 3, 8, 0)
        repo.addWeightExercise(push, "Incline dumbbell press", 3, 10, 1)
        repo.addWeightExercise(push, "Overhead press", 3, 8, 2)

        val weightSession = repo.saveWeightSession(
            WeightSession(dayId = push, programName = "Low volume", dayName = "Push", startedAtEpochMs = DEC_20 - 3_000_000, completedAtEpochMs = DEC_20),
            (1..3).map { WeightSessionSet(sessionId = 0, exerciseId = bench, exerciseName = "Bench press", reps = 8, setNumber = it, weightKg = 87.5 + it * 2.5) },
            mapOf(bench to 90.0),
        )
        val intervalSession = repo.saveIntervalSession(
            IntervalSession(dayId = circle, programName = "Boxing", dayName = "Circle", startedAtEpochMs = DEC_23 - 1_500_000, completedAtEpochMs = DEC_23, stoppedEarly = false),
            emptyList(),
        )
        ids += mapOf(
            "boxingProgram" to boxingProgram, "boxing" to boxing, "ppl" to ppl, "push" to push,
            "weightSession" to weightSession, "intervalSession" to intervalSession,
        )
    }

    private val screens: List<Pair<String, @Composable () -> Unit>> by lazy {
        val noop: () -> Unit = {}
        val noopId: (Long) -> Unit = {}
        listOf(
            "home" to { HomeScreen(noop, noop, noop, noop, noopId, noopId) },
            "settings" to { SettingsScreen(onBack = noop) },
            "interval_programs" to { IntervalProgramsScreen(onBack = noop, onOpenProgram = noopId) },
            "interval_days" to { IntervalProgramDetailScreen(ids.getValue("boxingProgram"), noop, noopId, noopId) },
            "interval_day_detail" to { IntervalDayEditScreen(ids.getValue("boxing"), noop, noopId) },
            "interval_session" to { IntervalSessionScreen(ids.getValue("boxing"), noop, noopId) },
            "weight_programs" to { WeightProgramsScreen(onBack = noop, onOpenProgram = noopId) },
            "weight_days" to { WeightProgramDetailScreen(ids.getValue("ppl"), noop, noopId, noopId) },
            "weight_day_detail" to { WeightDayEditScreen(ids.getValue("push"), noop, noopId) },
            "weight_session" to { WeightSessionScreen(ids.getValue("push"), noop, noopId) },
            "history" to { HistoryScreen(noop, noopId, noopId) },
            "weight_history_detail" to { WeightHistoryDetailScreen(ids.getValue("weightSession"), noop) },
            "interval_history_detail" to { IntervalHistoryDetailScreen(ids.getValue("intervalSession"), noop) },
        )
    }

    private fun renderAll(dark: Boolean, language: String) {
        var current by mutableStateOf(0)
        compose.setContent {
            GymHelperTheme(darkTheme = dark) { screens[current].second() }
        }
        val dir = File("build/screenshots/$language").apply { mkdirs() }
        screens.forEachIndexed { index, (name, _) ->
            current = index
            // Room loads on its own threads, which the test clock does not wait for.
            repeat(6) {
                compose.mainClock.advanceTimeBy(300)
                compose.waitForIdle()
                Thread.sleep(50)
            }
            // captureToImage() waits for a hardware redraw that Robolectric never does.
            val view = compose.activity.window.decorView
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            File(dir, "${name}_${if (dark) "dark" else "light"}.png").outputStream().use {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
        }
    }

    @Test
    fun `english dark`() = renderAll(dark = true, language = "en")

    @Test
    fun `english light`() = renderAll(dark = false, language = "en")

    @Test
    fun `german`() = inLanguage("de") { renderAll(dark = true, language = "de") }

    @Test
    fun `russian`() = inLanguage("ru") { renderAll(dark = false, language = "ru") }

    @Test
    fun `spanish`() = inLanguage("es") { renderAll(dark = true, language = "es") }

    @Test
    fun `french`() = inLanguage("fr") { renderAll(dark = false, language = "fr") }

    private fun inLanguage(tag: String, block: () -> Unit) {
        RuntimeEnvironment.setQualifiers("+$tag")
        block()
    }

    private companion object {
        const val DEC_20 = 1_797_768_000_000L // 2026-12-20 12:00 UTC
        const val DEC_23 = 1_798_027_200_000L // 2026-12-23 12:00 UTC
    }
}
