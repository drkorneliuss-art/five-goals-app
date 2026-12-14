package com.shamil.fivegoals.logic

import com.shamil.fivegoals.data.Goal
import com.shamil.fivegoals.data.Income
import com.shamil.fivegoals.data.WeightEntry
import com.shamil.fivegoals.data.WordState
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.TextStyle
import java.time.temporal.IsoFields
import java.util.Locale

data class DailyTask(val id: String, val goal: Goal, val title: String, val hint: String = "")

/** Ежедневные задачи каждой цели. Идентификаторы не менять: по ним хранятся отметки. */
object DailyTasks {
    val speech = listOf(
        DailyTask("speech.artic", Goal.SPEECH, "Артикуляционная гимнастика", "10 минут, перед зеркалом"),
        DailyTask("speech.breath", Goal.SPEECH, "Дыхательные упражнения", "5–7 минут, дыхание животом"),
        DailyTask("speech.twisters", Goal.SPEECH, "Скороговорки", "10 минут: медленно → чётко → быстро"),
        DailyTask("speech.read", Goal.SPEECH, "Чтение вслух", "10 минут с выражением"),
        DailyTask("speech.record", Goal.SPEECH, "Запись голоса", "1–2 минуты на диктофон и прослушать"),
        DailyTask("speech.filler", Goal.SPEECH, "Тренажёр слов-паразитов", "1 минута речи на случайную тему"),
    )
    val fitness = listOf(
        DailyTask("fit.workout", Goal.FITNESS, "Тренировка или отдых по плану", "Смотри расписание недели"),
        DailyTask("fit.water", Goal.FITNESS, "Вода 2–2,5 литра", "Стакан утром и перед каждой едой"),
        DailyTask("fit.protein", Goal.FITNESS, "Белок в каждом приёме пищи", "Мясо, рыба, яйца, творог, бобовые"),
        DailyTask("fit.steps", Goal.FITNESS, "8 000+ шагов", "Прогулка 30–40 минут"),
        DailyTask("fit.nosweet", Goal.FITNESS, "Без сладкого и сладких напитков", "Фрукты можно"),
        DailyTask("fit.sleep", Goal.FITNESS, "Сон 7+ часов", "Лечь до 23:00"),
    )
    val income = listOf(
        DailyTask("inc.shorts", Goal.INCOME, "Снять и смонтировать 1 шортс", "15–60 секунд, один тезис"),
        DailyTask("inc.tg", Goal.INCOME, "Пост в Telegram-канал", "Шаблоны — в разделе «Посты и продвижение»"),
        DailyTask("inc.insta", Goal.INCOME, "Пост в Instagram / TikTok", "Рилс или карусель"),
        DailyTask("inc.client", Goal.INCOME, "Ответить заказчику / написать 3 новым", "Не оставлять сообщения без ответа"),
        DailyTask("inc.project", Goal.INCOME, "Работа над проектом 1–2 часа", "Приложение, бот или заказ"),
    )
    val faith = listOf(
        DailyTask("faith.fajr.s", Goal.FAITH, "Фаджр — сунна", "2 ракаата до фарда"),
        DailyTask("faith.fajr", Goal.FAITH, "Фаджр — фард", "2 ракаата"),
        DailyTask("faith.dhuhr.s1", Goal.FAITH, "Зухр — сунна до", "4 ракаата"),
        DailyTask("faith.dhuhr", Goal.FAITH, "Зухр — фард", "4 ракаата"),
        DailyTask("faith.dhuhr.s2", Goal.FAITH, "Зухр — сунна после", "2 ракаата"),
        DailyTask("faith.asr", Goal.FAITH, "Аср — фард", "4 ракаата"),
        DailyTask("faith.maghrib", Goal.FAITH, "Магриб — фард", "3 ракаата"),
        DailyTask("faith.maghrib.s", Goal.FAITH, "Магриб — сунна после", "2 ракаата"),
        DailyTask("faith.isha", Goal.FAITH, "Иша — фард", "4 ракаата"),
        DailyTask("faith.isha.s", Goal.FAITH, "Иша — сунна после", "2 ракаата"),
        DailyTask("faith.witr", Goal.FAITH, "Витр", "После иша, до рассвета"),
        DailyTask("faith.morning", Goal.FAITH, "Утренние азкары", "После фаджра"),
        DailyTask("faith.evening", Goal.FAITH, "Вечерние азкары", "После асра / вечером"),
    )
    val english = listOf(
        DailyTask("en.lesson", Goal.ENGLISH, "Новый урок: 12 слов", "Слова, транскрипция, примеры"),
        DailyTask("en.review", Goal.ENGLISH, "Повторение слов", "Знаю / Не знаю — интервальные повторы"),
        DailyTask("en.test", Goal.ENGLISH, "Мини-тест урока", "Перевод + вставь слово в предложение"),
        DailyTask("en.read", Goal.ENGLISH, "Прочитать примеры вслух и записать", "Сравнить с произношением"),
        DailyTask("en.listen", Goal.ENGLISH, "15 минут аудирования", "Видео или подкаст на английском"),
    )
    val obligatoryPrayers = setOf("faith.fajr", "faith.dhuhr", "faith.asr", "faith.maghrib", "faith.isha")

    fun of(goal: Goal): List<DailyTask> = when (goal) {
        Goal.SPEECH -> speech; Goal.FITNESS -> fitness; Goal.INCOME -> income; Goal.FAITH -> faith; Goal.ENGLISH -> english
    }
    val all: List<DailyTask> get() = Goal.entries.flatMap { of(it) }
}

object Progress {
    /** Доля выполненных задач цели за день, 0..1. */
    fun goal(goal: Goal, checked: Set<String>): Float {
        val tasks = DailyTasks.of(goal)
        if (tasks.isEmpty()) return 0f
        return tasks.count { it.id in checked }.toFloat() / tasks.size
    }

    /** Средний прогресс по всем пяти целям за день. */
    fun overall(checked: Set<String>): Float = Goal.entries.map { goal(it, checked) }.average().toFloat()

    fun counted(goal: Goal, checked: Set<String>, thresholdPercent: Int): Boolean {
        val p = goal(goal, checked)
        return p > 0f && p * 100f + 1e-3f >= thresholdPercent
    }

    /** Текущая серия: дни подряд, засчитанные по порогу. Незавершённый сегодняшний день серию не обрывает. */
    fun streak(goal: Goal, checks: Map<Long, Set<String>>, today: Long, thresholdPercent: Int): Int {
        var day = if (counted(goal, checks[today].orEmpty(), thresholdPercent)) today else today - 1
        var n = 0
        while (counted(goal, checks[day].orEmpty(), thresholdPercent)) { n++; day-- }
        return n
    }

    fun bestStreak(goal: Goal, checks: Map<Long, Set<String>>, thresholdPercent: Int): Int {
        val days = checks.filter { counted(goal, it.value, thresholdPercent) }.keys.sorted()
        var best = 0; var cur = 0; var prev = Long.MIN_VALUE
        for (d in days) { cur = if (d == prev + 1) cur + 1 else 1; best = maxOf(best, cur); prev = d }
        return best
    }

    // Ряд прогресса по дням from..to; goal == null — общий.
    fun series(goal: Goal?, checks: Map<Long, Set<String>>, from: Long, to: Long): List<Float> =
        (from..to).map { d -> val c = checks[d].orEmpty(); if (goal == null) overall(c) else goal(goal, c) }

    fun average(values: List<Float>): Float = if (values.isEmpty()) 0f else values.average().toFloat()

    fun countedDays(goal: Goal, checks: Map<Long, Set<String>>, from: Long, to: Long, thresholdPercent: Int): Int =
        (from..to).count { counted(goal, checks[it].orEmpty(), thresholdPercent) }

    /** Полностью выполненные дни (все задачи) за период. */
    fun perfectDays(goal: Goal, checks: Map<Long, Set<String>>, from: Long, to: Long): Int =
        (from..to).count { goal(goal, checks[it].orEmpty()) >= 1f }

    fun percent(p: Float): Int = Math.round(p * 100f)
}

object Fitness {
    /** Расписание недели: день программы 1..4, 0 — отдых, 5 — лёгкое кардио. */
    fun planFor(dow: DayOfWeek): Int = when (dow) {
        DayOfWeek.MONDAY -> 1; DayOfWeek.TUESDAY -> 2; DayOfWeek.WEDNESDAY -> 0
        DayOfWeek.THURSDAY -> 3; DayOfWeek.FRIDAY -> 4; DayOfWeek.SATURDAY -> 5; DayOfWeek.SUNDAY -> 0
    }

    fun latest(weights: List<WeightEntry>): WeightEntry? = weights.maxByOrNull { it.day }

    /** Доля пути от стартового веса к цели, 0..1. */
    fun weightProgress(start: Double, target: Double, current: Double?): Float {
        if (current == null || start == target) return 0f
        return ((start - current) / (start - target)).toFloat().coerceIn(0f, 1f)
    }

    /** Безопасный темп сушки: 0,5–1 кг в неделю. Сколько недель до цели (диапазон). */
    fun weeksToGoal(current: Double, target: Double): IntRange? {
        val left = current - target
        if (left <= 0) return null
        return Math.ceil(left / 1.0).toInt()..Math.ceil(left / 0.5).toInt()
    }

    /** Изменение веса за последние 7 дней (кг, минус — похудение) или null. */
    fun weeklyChange(weights: List<WeightEntry>, today: Long): Double? {
        val sorted = weights.sortedBy { it.day }
        val last = sorted.lastOrNull() ?: return null
        val ref = sorted.lastOrNull { it.day <= last.day - 7 } ?: sorted.firstOrNull { it.day >= today - 14 && it.day < last.day } ?: return null
        return last.kg - ref.kg
    }
}

object Money {
    fun monthTotals(incomes: List<Income>, last: YearMonth, months: Int): List<Pair<YearMonth, Double>> =
        (months - 1 downTo 0).map { back ->
            val ym = last.minusMonths(back.toLong())
            ym to incomes.filter { YearMonth.from(LocalDate.ofEpochDay(it.day)) == ym }.sumOf { it.amount }
        }

    fun format(v: Double, currency: String): String {
        val n = Math.round(v)
        val s = n.toString().reversed().chunked(3).joinToString(" ").reversed()
        return "$s $currency"
    }

    fun monthName(ym: YearMonth): String = ym.month.getDisplayName(TextStyle.SHORT_STANDALONE, Locale("ru")).replace(".", "")
}

object Dates {
    val ru: Locale = Locale("ru")
    fun today(zone: ZoneId = ZoneId.systemDefault()): Long = LocalDate.now(zone).toEpochDay()
    fun dayOf(millis: Long, zone: ZoneId = ZoneId.systemDefault()): Long = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate().toEpochDay()

    /** Ключ ISO-недели «2026-W50» для группировки журнала записей. */
    fun weekKey(day: Long): String {
        val d = LocalDate.ofEpochDay(day)
        return "%d-W%02d".format(d.get(IsoFields.WEEK_BASED_YEAR), d.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR))
    }

    /** «7–13 дек» для недели, в которую входит день. */
    fun weekLabel(day: Long): String {
        val d = LocalDate.ofEpochDay(day)
        val mon = d.with(DayOfWeek.MONDAY); val sun = d.with(DayOfWeek.SUNDAY)
        val m = { x: LocalDate -> x.month.getDisplayName(TextStyle.SHORT, ru).replace(".", "") }
        return if (mon.month == sun.month) "${mon.dayOfMonth}–${sun.dayOfMonth} ${m(sun)}" else "${mon.dayOfMonth} ${m(mon)} – ${sun.dayOfMonth} ${m(sun)}"
    }

    fun short(day: Long): String { val d = LocalDate.ofEpochDay(day); return "${d.dayOfMonth} ${d.month.getDisplayName(TextStyle.SHORT, ru).replace(".", "")}" }
    fun full(day: Long): String { val d = LocalDate.ofEpochDay(day); return "${d.dayOfWeek.getDisplayName(TextStyle.FULL, ru).replaceFirstChar { it.uppercase() }}, ${d.dayOfMonth} ${d.month.getDisplayName(TextStyle.FULL, ru)}" }
    fun dow(day: Long): String = LocalDate.ofEpochDay(day).dayOfWeek.getDisplayName(TextStyle.SHORT_STANDALONE, ru).replaceFirstChar { it.uppercase() }

    /** Слово «день» в нужной форме: 1 день, 2 дня, 5 дней. */
    fun days(n: Int): String {
        val m10 = n % 10; val m100 = n % 100
        val w = when { m10 == 1 && m100 != 11 -> "день"; m10 in 2..4 && m100 !in 12..14 -> "дня"; else -> "дней" }
        return "$n $w"
    }
}

/** Дуа дня: по кругу среди ещё не выученных, детерминированно по дате. */
object DailyPick {
    fun <T> pick(items: List<T>, learned: (T) -> Boolean, day: Long): T? {
        val pool = items.filterNot(learned).ifEmpty { items }
        if (pool.isEmpty()) return null
        return pool[Math.floorMod(day, pool.size.toLong()).toInt()]
    }
}

/** Курс «1000 слов»: уроки по 12 слов, новый урок открывается каждый день, повторы через 1 день, 1 неделю, 1 месяц. */
object EnglishCourse {
    const val WORDS_PER_LESSON = 12
    val intervals = listOf(1L, 7L, 30L)
    const val MASTERED = 4

    fun lessonCount(totalWords: Int): Int = (totalWords + WORDS_PER_LESSON - 1) / WORDS_PER_LESSON
    /** Номера слов (1-based) урока lesson (1-based). */
    fun wordsOf(lesson: Int, totalWords: Int): IntRange = ((lesson - 1) * WORDS_PER_LESSON + 1)..minOf(lesson * WORDS_PER_LESSON, totalWords)
    fun lessonOf(word: Int): Int = (word - 1) / WORDS_PER_LESSON + 1

    /** Сколько уроков открыто: первый — в день старта, дальше по одному в день. */
    fun unlocked(startDay: Long?, today: Long, totalLessons: Int): Int =
        if (startDay == null) 1 else (today - startDay + 1).coerceIn(1, totalLessons.toLong()).toInt()

    /** Отметка «Знаю»: слово переходит на следующий интервал. */
    fun known(state: WordState?, today: Long): WordState {
        val stage = ((state?.stage ?: 0) + 1).coerceAtMost(MASTERED)
        val due = if (stage >= MASTERED) Long.MAX_VALUE else today + intervals[stage - 1]
        return WordState(stage, due, state?.misses ?: 0)
    }

    /** Отметка «Не знаю»: слово возвращается завтра с первого интервала. */
    fun unknown(state: WordState?, today: Long): WordState = WordState(1, today + 1, (state?.misses ?: 0) + 1).let { if (state == null || state.stage <= 1) it else it }

    fun dueWords(words: Map<Int, WordState>, today: Long): List<Int> = words.filter { it.value.stage in 1 until MASTERED && it.value.due <= today }.keys.sorted()

    /** «Выучено» — слово хотя бы раз отмечено «Знаю» и не сброшено в «Не знаю» последним ответом. */
    fun learnedCount(words: Map<Int, WordState>): Int = words.values.count { it.stage >= 2 || (it.stage == 1 && it.misses == 0) }
    fun masteredCount(words: Map<Int, WordState>): Int = words.values.count { it.stage >= MASTERED }

    fun testScore(correct: Int, total: Int): Int = if (total == 0) 0 else Math.round(correct * 100f / total)

    /** Предложение с пропуском вместо слова: «I ___ to school». */
    fun blank(sentence: String, form: String): String = sentence.replace(Regex("\\b" + Regex.escape(form) + "\\b"), "_____")
}
