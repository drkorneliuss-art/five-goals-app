package com.shamil.fivegoals

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.shamil.fivegoals.data.*
import com.shamil.fivegoals.logic.DailyTasks
import com.shamil.fivegoals.ui.*
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate
import kotlin.random.Random

/** Снимки экранов без устройства. Запуск: SCREENSHOT_DIR=… ./gradlew testDebugUnitTest --tests '*Screenshot*' */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h860dp-xxhdpi")
class ScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private val dir = System.getenv("SCREENSHOT_DIR").orEmpty()
    private val today = LocalDate.of(2026, 12, 14).toEpochDay()

    private fun env() = Env().apply { words = TestWords.words }

    private fun data(): AppData {
        val r = Random(5)
        val checks = mutableMapOf<Long, Set<String>>()
        for (back in 0..40) {
            val day = today - back
            val p = if (back == 0) 0.5 else if (back in 18..19) 0.1 else 0.78
            checks[day] = DailyTasks.all.filter { r.nextDouble() < p }.map { it.id }.toSet()
        }
        val words = (1..58).associateWith { n -> if (n % 9 == 0) WordState(1, today, 1) else if (n < 30) WordState(2, today + 3) else WordState(1, if (n % 4 == 0) today else today + 1) }
        return AppData(
            checks = checks,
            learnedTwisters = setOf("tw.1", "tw.2", "tw.5"), learnedDuas = setOf("d.bismillah3", "d.eat", "d.sleep"),
            hajjDone = FaithContent_hajjFirst(4),
            weights = listOf(97.0, 96.6, 96.1, 95.9, 95.2, 94.8, 94.5).mapIndexed { i, kg -> WeightEntry(today - 42 + i * 7, kg) },
            workouts = listOf(WorkoutLog(1, today - 7, 1), WorkoutLog(2, today - 6, 2), WorkoutLog(3, today - 4, 3), WorkoutLog(4, today - 3, 4), WorkoutLog(5, today - 2, 5)),
            clients = listOf(Client(10, "Алишер", "Telegram-бот записи", 15000.0, ClientStatus.IN_WORK, today - 3), Client(11, "Мадина", "Монтаж 10 Reels", 8000.0, ClientStatus.DELIVERED, today - 6), Client(12, "Студия «Лайм»", "Мини-игра", 25000.0, ClientStatus.PAID, today - 12)),
            incomes = listOf(Income(20, today - 12, 25000.0, "Студия «Лайм»: Мини-игра", 12), Income(21, today - 40, 18000.0, "Бот"), Income(22, today - 70, 9000.0, "Монтаж"), Income(23, today - 100, 4000.0, "Шортс")),
            settings = Settings(hajjDate = LocalDate.of(2027, 5, 1).toEpochDay()),
            nextId = 100, enStartDay = today - 5, enWords = words, enLessonsDone = setOf(1, 2, 3, 4, 5), enTests = mapOf(1 to 92, 2 to 83, 3 to 100, 4 to 75, 5 to 88),
        )
    }

    private fun FaithContent_hajjFirst(n: Int) = com.shamil.fivegoals.content.FaithContent.hajjItems.take(n).map { it.id }.toSet()

    private fun shot(name: String, dark: Boolean, content: @Composable () -> Unit) {
        assumeTrue(dir.isNotEmpty())
        rule.setContent { FiveGoalsTheme(dark) { content() } }
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(2000)
        rule.waitForIdle()
        val v = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
        v.draw(android.graphics.Canvas(bmp))
        File(dir).mkdirs()
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun app(name: String, dark: Boolean, tab: Tab = Tab.TODAY, route: Route? = null) = shot(name, dark) {
        FiveGoalsApp(data(), env(), today, Nav(listOfNotNull(route)), tab, {})
    }

    @Test fun s01() = app("01_home_dark", true)
    @Test fun s02() = app("02_home_light", false)
    @Test fun s03() = app("03_speech_dark", true, route = Route(Goal.SPEECH))
    @Test fun s04() = app("04_twisters_light", false, route = Route(Goal.SPEECH, "twisters"))
    @Test fun s05() = app("05_fitness_light", false, route = Route(Goal.FITNESS))
    @Test fun s06() = app("06_fitness_weight_dark", true, route = Route(Goal.FITNESS, "weight"))
    @Test fun s07() = app("07_fitness_day_light", false, route = Route(Goal.FITNESS, "day", "1"))
    @Test fun s08() = app("08_income_dark", true, route = Route(Goal.INCOME))
    @Test fun s09() = app("09_income_chart_light", false, route = Route(Goal.INCOME, "incomes"))
    @Test fun s10() = app("10_faith_light", false, route = Route(Goal.FAITH))
    @Test fun s11() = app("11_duas_dark", true, route = Route(Goal.FAITH, "duas"))
    @Test fun s12() = app("12_hajj_light", false, route = Route(Goal.FAITH, "hajj"))
    @Test fun s13() = app("13_english_dark", true, route = Route(Goal.ENGLISH))
    @Test fun s14() = app("14_english_lesson_light", false, route = Route(Goal.ENGLISH, "lesson", "6"))
    @Test fun s15() = app("15_english_test_dark", true, route = Route(Goal.ENGLISH, "test", "5"))
    @Test fun s16() = app("16_english_lessons_light", false, route = Route(Goal.ENGLISH, "lessons"))
    @Test fun s17() = app("17_english_grammar_dark", true, route = Route(Goal.ENGLISH, "grammar"))
    @Test fun s18() = app("18_stats_dark", true, Tab.STATS)
    @Test fun s19() = app("19_stats_light", false, Tab.STATS)
    @Test fun s20() = app("20_settings_light", false, Tab.SETTINGS)
    @Test fun s21() = app("21_settings_dark", true, Tab.SETTINGS)
}
