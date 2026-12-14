package com.shamil.fivegoals

import com.shamil.fivegoals.data.*
import com.shamil.fivegoals.logic.*
import com.shamil.fivegoals.ui.setStatus
import com.shamil.fivegoals.ui.markDone
import org.junit.Assert.*
import org.junit.Test
import java.time.DayOfWeek
import java.time.YearMonth
import java.time.LocalDate

class ProgressTest {
    private val speech = DailyTasks.speech.map { it.id }
    private val today = 20_000L

    @Test fun goalProgressIsShareOfTasks() {
        assertEquals(0f, Progress.goal(Goal.SPEECH, emptySet()), 1e-6f)
        assertEquals(0.5f, Progress.goal(Goal.SPEECH, speech.take(3).toSet()), 1e-6f)
        assertEquals(1f, Progress.goal(Goal.SPEECH, speech.toSet()), 1e-6f)
    }

    @Test fun overallIsAverageOfFiveGoals() {
        assertEquals(0.2f, Progress.overall(speech.toSet()), 1e-6f)
        assertEquals(1f, Progress.overall(DailyTasks.all.map { it.id }.toSet()), 1e-6f)
    }

    @Test fun taskIdsAreUnique() {
        val ids = DailyTasks.all.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertEquals(5, Goal.entries.size)
        Goal.entries.forEach { assertTrue(DailyTasks.of(it).isNotEmpty()) }
    }

    @Test fun thresholdCounting() {
        assertFalse(Progress.counted(Goal.SPEECH, speech.take(3).toSet(), 60))
        assertTrue(Progress.counted(Goal.SPEECH, speech.take(4).toSet(), 60))
        assertFalse(Progress.counted(Goal.SPEECH, emptySet(), 0))
        assertTrue(Progress.counted(Goal.SPEECH, speech.toSet(), 100))
    }

    @Test fun streakIgnoresUnfinishedToday() {
        val full = speech.toSet()
        val checks = mapOf(today - 1 to full, today - 2 to full, today - 3 to full, today - 5 to full)
        assertEquals(3, Progress.streak(Goal.SPEECH, checks, today, 60))
        assertEquals(4, Progress.streak(Goal.SPEECH, checks + (today to full), today, 60))
        assertEquals(0, Progress.streak(Goal.SPEECH, mapOf(today - 2 to full), today, 60))
    }

    @Test fun bestStreakFindsLongestRun() {
        val f = speech.toSet()
        val checks = mapOf(1L to f, 2L to f, 3L to f, 4L to f, 7L to f, 8L to f, 9L to setOf(speech[0]))
        assertEquals(4, Progress.bestStreak(Goal.SPEECH, checks, 60))
    }

    @Test fun seriesAndCounts() {
        val f = speech.toSet()
        val checks = mapOf(today to f, today - 2 to speech.take(3).toSet())
        val s = Progress.series(Goal.SPEECH, checks, today - 6, today)
        assertEquals(7, s.size)
        assertEquals(1f, s.last(), 1e-6f)
        assertEquals(0.5f, s[4], 1e-6f)
        assertEquals(1.5f / 7, Progress.average(s), 1e-5f)
        assertEquals(1, Progress.countedDays(Goal.SPEECH, checks, today - 6, today, 60))
        assertEquals(2, Progress.countedDays(Goal.SPEECH, checks, today - 6, today, 50))
        assertEquals(1, Progress.perfectDays(Goal.SPEECH, checks, today - 6, today))
        assertEquals(50, Progress.percent(0.5f))
    }

    @Test fun toggleAndMarkDone() {
        var d = AppData().toggle(today, "speech.artic")
        assertTrue("speech.artic" in d.checkedOn(today))
        d = d.toggle(today, "speech.artic")
        assertFalse("speech.artic" in d.checkedOn(today))
        val m = d.markDone(today, "en.read").markDone(today, "en.read")
        assertEquals(setOf("en.read"), m.checkedOn(today))
    }
}

class FitnessMoneyTest {
    @Test fun weekPlan() {
        assertEquals(listOf(1, 2, 0, 3, 4, 5, 0), DayOfWeek.entries.map { Fitness.planFor(it) })
    }
    @Test fun weightProgress() {
        assertEquals(0f, Fitness.weightProgress(97.0, 80.0, null), 1e-6f)
        assertEquals(0.5f, Fitness.weightProgress(97.0, 80.0, 88.5), 1e-6f)
        assertEquals(1f, Fitness.weightProgress(97.0, 80.0, 79.0), 1e-6f)
        assertEquals(17..34, Fitness.weeksToGoal(97.0, 80.0))
        assertNull(Fitness.weeksToGoal(80.0, 80.0))
        val w = listOf(WeightEntry(100, 97.0), WeightEntry(107, 96.2))
        assertEquals(-0.8, Fitness.weeklyChange(w, 107)!!, 1e-9)
        assertEquals(107L, Fitness.latest(w)!!.day)
    }
    @Test fun monthTotalsAndFormat() {
        val ym = YearMonth.of(2026, 12)
        val dec = LocalDate.of(2026, 12, 5).toEpochDay(); val nov = LocalDate.of(2026, 11, 30).toEpochDay()
        val t = Money.monthTotals(listOf(Income(1, dec, 15000.0, "бот"), Income(2, dec, 5000.0, "монтаж"), Income(3, nov, 7000.0, "")), ym, 3)
        assertEquals(listOf(0.0, 7000.0, 20000.0), t.map { it.second })
        assertEquals(YearMonth.of(2026, 10), t.first().first)
        assertEquals("1 250 000 ₽", Money.format(1_250_000.0, "₽"))
    }
    @Test fun paidClientCreatesIncomeOnce() {
        var d = AppData().withId { id -> copy(clients = listOf(Client(id, "Аня", "бот", 12000.0, ClientStatus.IN_WORK, 1))) }
        val cid = d.clients.first().id
        d = setStatus(d, cid, ClientStatus.PAID, 5)
        d = setStatus(d, cid, ClientStatus.PAID, 6)
        assertEquals(1, d.incomes.size)
        assertEquals(12000.0, d.incomes.first().amount, 0.0)
        assertEquals(cid, d.incomes.first().clientId)
        d = setStatus(d, cid, ClientStatus.DELIVERED, 7)
        assertTrue(d.incomes.isEmpty())
        assertEquals(ClientStatus.DELIVERED, d.clients.first().status)
    }
    @Test fun dailyPickPrefersUnlearned() {
        val items = listOf("a", "b", "c")
        assertEquals("c", DailyPick.pick(items, { it != "c" }, 10))
        assertNotNull(DailyPick.pick(items, { true }, 3))
        assertNull(DailyPick.pick(emptyList<String>(), { false }, 3))
    }
    @Test fun pluralDays() {
        assertEquals("1 день", Dates.days(1)); assertEquals("3 дня", Dates.days(3)); assertEquals("5 дней", Dates.days(5)); assertEquals("21 день", Dates.days(21)); assertEquals("12 дней", Dates.days(12))
    }
}

class JsonTest {
    @Test fun roundTripKeepsEverything() {
        val d = AppData(
            checks = mapOf(20000L to setOf("speech.artic", "faith.fajr"), 20001L to setOf("en.lesson")),
            learnedTwisters = setOf("tw.1"), learnedDuas = setOf("d.kursi"), hajjDone = setOf("h.passport"), questionChecks = setOf("q1"),
            recordings = listOf(Recording(3, "rec_1.m4a", 123456L, 5000L, "заметка", "english")),
            filler = listOf(FillerSession(4, 99L, "Тема", 7, 60)),
            weights = listOf(WeightEntry(20000, 96.4)),
            exerciseNotes = mapOf("bench" to ExerciseNote("60 кг", "легко")),
            workouts = listOf(WorkoutLog(5, 20000, 1, "ok")),
            clients = listOf(Client(6, "Иван", "Лендинг", 25000.0, ClientStatus.PAID, 20000)),
            incomes = listOf(Income(7, 20000, 25000.0, "Иван", 6), Income(8, 20001, 300.5, "чаевые")),
            ideas = listOf(IdeaNote(9, 1L, "Бот для записи")),
            settings = Settings(theme = ThemeMode.DARK, reminders = Settings.defaultReminders() + (Goal.ENGLISH to Reminder(true, 7, 5)), streakThreshold = 80, startWeight = 97.0, targetWeight = 82.0, currency = "сомони", hajjDate = 20400L),
            nextId = 10, enStartDay = 19990L, enWords = mapOf(1 to WordState(2, 20007, 1), 2 to WordState(4, Long.MAX_VALUE, 0)), enLessonsDone = setOf(1, 2), enTests = mapOf(1 to 92),
        )
        val back = AppJson.decode(AppJson.encode(d))
        assertEquals(d, back)
    }
    @Test fun defaultsRoundTrip() { assertEquals(AppData(), AppJson.decode(AppJson.encode(AppData()))) }
    @Test(expected = Exception::class) fun rejectsForeignJson() { AppJson.decode("{\"app\":\"other\"}") }
    @Test fun exportIsMarked() { assertTrue(AppJson.encode(AppData()).contains("5 целей")) }
}

class ReminderTimeTest {
    private val zone = java.time.ZoneId.of("Asia/Dushanbe")
    private fun at(h: Int, m: Int) = LocalDate.of(2026, 12, 14).atTime(h, m).atZone(zone).toInstant().toEpochMilli()
    @Test fun laterTodayOrTomorrow() {
        val r = com.shamil.fivegoals.reminders.ReminderScheduler
        assertEquals(at(19, 0), r.nextTrigger(at(18, 30), 19, 0, zone))
        assertEquals(at(19, 0) + 86_400_000L, r.nextTrigger(at(19, 0), 19, 0, zone))
        assertEquals(at(7, 15) + 86_400_000L, r.nextTrigger(at(20, 0), 7, 15, zone))
    }
    @Test fun everyGoalHasDefaultReminder() { assertEquals(Goal.entries.toSet(), Settings.defaultReminders().keys) }
}
