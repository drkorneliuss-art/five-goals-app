package com.shamil.fivegoals.data

import org.json.JSONArray
import org.json.JSONObject

enum class Goal(val key: String, val title: String, val subtitle: String) {
    SPEECH("speech", "Речь и голос", "Дикция, дыхание, уверенная речь"),
    FITNESS("fitness", "Форма", "С 97 до 80 кг без спешки"),
    INCOME("income", "Заработок", "Контент, клиенты, вайб-кодинг"),
    FAITH("faith", "Вера", "Намаз, азкары, подготовка к хаджу"),
    ENGLISH("english", "Английский", "1000 самых частых слов");

    companion object { fun of(key: String) = entries.firstOrNull { it.key == key } }
}

enum class ThemeMode(val title: String) { SYSTEM("Как в системе"), LIGHT("Светлая"), DARK("Тёмная") }

enum class ClientStatus(val title: String) { IN_WORK("В работе"), DELIVERED("Сдан"), PAID("Оплачен") }

data class Reminder(val enabled: Boolean = false, val hour: Int = 9, val minute: Int = 0)

data class Settings(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val reminders: Map<Goal, Reminder> = defaultReminders(),
    /** Процент выполнения задач цели, начиная с которого день засчитывается в серию. */
    val streakThreshold: Int = 60,
    val startWeight: Double = 97.0,
    val targetWeight: Double = 80.0,
    val currency: String = "₽",
    /** Планируемая дата выезда на хадж (epochDay) или null. */
    val hajjDate: Long? = null,
) {
    companion object {
        fun defaultReminders() = mapOf(
            Goal.SPEECH to Reminder(false, 8, 0),
            Goal.FITNESS to Reminder(false, 18, 30),
            Goal.INCOME to Reminder(false, 20, 0),
            Goal.FAITH to Reminder(false, 21, 30),
            Goal.ENGLISH to Reminder(false, 19, 0),
        )
    }
}

data class Recording(val id: Long, val file: String, val createdAt: Long, val durationMs: Long, val note: String = "", val kind: String = "speech")

/** Состояние слова в интервальном повторении: stage 0 — новое, 1 — повтор через день, 2 — через неделю, 3 — через месяц, 4 — выучено надолго. */
data class WordState(val stage: Int, val due: Long, val misses: Int = 0)
data class FillerSession(val id: Long, val at: Long, val topic: String, val count: Int, val seconds: Int)
data class WeightEntry(val day: Long, val kg: Double)
data class ExerciseNote(val weight: String = "", val note: String = "")
/** programDay: 1..4 — день программы, 0 — отдых, 5 — кардио. */
data class WorkoutLog(val id: Long, val day: Long, val programDay: Int, val note: String = "")
data class Client(val id: Long, val name: String, val order: String, val amount: Double, val status: ClientStatus, val createdDay: Long)
data class Income(val id: Long, val day: Long, val amount: Double, val note: String, val clientId: Long? = null)
data class IdeaNote(val id: Long, val at: Long, val text: String)

data class AppData(
    /** Отметки ежедневных задач: день (epochDay) → id выполненных задач. */
    val checks: Map<Long, Set<String>> = emptyMap(),
    val learnedTwisters: Set<String> = emptySet(),
    val learnedDuas: Set<String> = emptySet(),
    val hajjDone: Set<String> = emptySet(),
    val questionChecks: Set<String> = emptySet(),
    val recordings: List<Recording> = emptyList(),
    val filler: List<FillerSession> = emptyList(),
    val weights: List<WeightEntry> = emptyList(),
    val exerciseNotes: Map<String, ExerciseNote> = emptyMap(),
    val workouts: List<WorkoutLog> = emptyList(),
    val clients: List<Client> = emptyList(),
    val incomes: List<Income> = emptyList(),
    val ideas: List<IdeaNote> = emptyList(),
    val settings: Settings = Settings(),
    val nextId: Long = 1,
    /** Английский: день начала курса (epochDay), прогресс слов по номеру в списке, пройденные уроки и лучшие результаты тестов (%). */
    val enStartDay: Long? = null,
    val enWords: Map<Int, WordState> = emptyMap(),
    val enLessonsDone: Set<Int> = emptySet(),
    val enTests: Map<Int, Int> = emptyMap(),
) {
    fun checkedOn(day: Long): Set<String> = checks[day].orEmpty()

    fun toggle(day: Long, taskId: String): AppData {
        val cur = checkedOn(day)
        val next = if (taskId in cur) cur - taskId else cur + taskId
        return copy(checks = if (next.isEmpty()) checks - day else checks + (day to next))
    }

    fun withId(block: AppData.(Long) -> AppData): AppData = copy(nextId = nextId + 1).block(nextId)
}

/** Резервная копия и файл хранения: обычный JSON, читается и вручную. */
object AppJson {
    const val VERSION = 1

    fun encode(d: AppData): String = JSONObject().apply {
        put("app", "5 целей"); put("version", VERSION)
        put("checks", JSONObject().apply { d.checks.forEach { (day, set) -> put(day.toString(), JSONArray(set.sorted())) } })
        put("learnedTwisters", JSONArray(d.learnedTwisters.sorted()))
        put("learnedDuas", JSONArray(d.learnedDuas.sorted()))
        put("hajjDone", JSONArray(d.hajjDone.sorted()))
        put("questionChecks", JSONArray(d.questionChecks.sorted()))
        put("recordings", JSONArray(d.recordings.map { JSONObject().put("id", it.id).put("file", it.file).put("createdAt", it.createdAt).put("durationMs", it.durationMs).put("note", it.note).put("kind", it.kind) }))
        put("filler", JSONArray(d.filler.map { JSONObject().put("id", it.id).put("at", it.at).put("topic", it.topic).put("count", it.count).put("seconds", it.seconds) }))
        put("weights", JSONArray(d.weights.map { JSONObject().put("day", it.day).put("kg", it.kg) }))
        put("exerciseNotes", JSONObject().apply { d.exerciseNotes.forEach { (k, v) -> put(k, JSONObject().put("weight", v.weight).put("note", v.note)) } })
        put("workouts", JSONArray(d.workouts.map { JSONObject().put("id", it.id).put("day", it.day).put("programDay", it.programDay).put("note", it.note) }))
        put("clients", JSONArray(d.clients.map { JSONObject().put("id", it.id).put("name", it.name).put("order", it.order).put("amount", it.amount).put("status", it.status.name).put("createdDay", it.createdDay) }))
        put("incomes", JSONArray(d.incomes.map { i -> JSONObject().put("id", i.id).put("day", i.day).put("amount", i.amount).put("note", i.note).also { o -> i.clientId?.let { o.put("clientId", it) } } }))
        put("ideas", JSONArray(d.ideas.map { JSONObject().put("id", it.id).put("at", it.at).put("text", it.text) }))
        val s = d.settings
        put("settings", JSONObject().apply {
            put("theme", s.theme.name); put("streakThreshold", s.streakThreshold)
            put("startWeight", s.startWeight); put("targetWeight", s.targetWeight); put("currency", s.currency)
            s.hajjDate?.let { put("hajjDate", it) }
            put("reminders", JSONObject().apply { s.reminders.forEach { (g, r) -> put(g.key, JSONObject().put("enabled", r.enabled).put("hour", r.hour).put("minute", r.minute)) } })
        })
        put("nextId", d.nextId)
        d.enStartDay?.let { put("enStartDay", it) }
        put("enWords", JSONObject().apply { d.enWords.forEach { (n, w) -> put(n.toString(), JSONObject().put("stage", w.stage).put("due", w.due).put("misses", w.misses)) } })
        put("enLessonsDone", JSONArray(d.enLessonsDone.sorted()))
        put("enTests", JSONObject().apply { d.enTests.forEach { (k, v) -> put(k.toString(), v) } })
    }.toString(1)

    private fun JSONArray?.strings(): Set<String> = if (this == null) emptySet() else (0 until length()).map { getString(it) }.toSet()
    private inline fun <T> JSONArray?.objs(f: (JSONObject) -> T): List<T> = if (this == null) emptyList() else (0 until length()).map { f(getJSONObject(it)) }

    /** Бросает исключение, если это не резервная копия «5 целей». */
    fun decode(text: String): AppData {
        val o = JSONObject(text)
        require(o.optString("app") == "5 целей") { "Это не файл резервной копии «5 целей»" }
        val checks = o.optJSONObject("checks")?.let { c -> c.keys().asSequence().associate { it.toLong() to c.getJSONArray(it).strings() } }.orEmpty()
        val so = o.optJSONObject("settings") ?: JSONObject()
        val rem = Settings.defaultReminders().toMutableMap()
        so.optJSONObject("reminders")?.let { r ->
            Goal.entries.forEach { g -> r.optJSONObject(g.key)?.let { rem[g] = Reminder(it.optBoolean("enabled"), it.optInt("hour", 9).coerceIn(0, 23), it.optInt("minute").coerceIn(0, 59)) } }
        }
        val settings = Settings(
            theme = runCatching { ThemeMode.valueOf(so.optString("theme", "SYSTEM")) }.getOrDefault(ThemeMode.SYSTEM),
            reminders = rem,
            streakThreshold = so.optInt("streakThreshold", 60).coerceIn(10, 100),
            startWeight = so.optDouble("startWeight", 97.0),
            targetWeight = so.optDouble("targetWeight", 80.0),
            currency = so.optString("currency", "₽"),
            hajjDate = if (so.has("hajjDate")) so.getLong("hajjDate") else null,
        )
        val d = AppData(
            checks = checks,
            learnedTwisters = o.optJSONArray("learnedTwisters").strings(),
            learnedDuas = o.optJSONArray("learnedDuas").strings(),
            hajjDone = o.optJSONArray("hajjDone").strings(),
            questionChecks = o.optJSONArray("questionChecks").strings(),
            recordings = o.optJSONArray("recordings").objs { Recording(it.getLong("id"), it.getString("file"), it.getLong("createdAt"), it.optLong("durationMs"), it.optString("note"), it.optString("kind", "speech")) },
            filler = o.optJSONArray("filler").objs { FillerSession(it.getLong("id"), it.getLong("at"), it.optString("topic"), it.optInt("count"), it.optInt("seconds", 60)) },
            weights = o.optJSONArray("weights").objs { WeightEntry(it.getLong("day"), it.getDouble("kg")) },
            exerciseNotes = o.optJSONObject("exerciseNotes")?.let { e -> e.keys().asSequence().associateWith { k -> e.getJSONObject(k).let { ExerciseNote(it.optString("weight"), it.optString("note")) } } }.orEmpty(),
            workouts = o.optJSONArray("workouts").objs { WorkoutLog(it.getLong("id"), it.getLong("day"), it.optInt("programDay"), it.optString("note")) },
            clients = o.optJSONArray("clients").objs { Client(it.getLong("id"), it.optString("name"), it.optString("order"), it.optDouble("amount", 0.0), runCatching { ClientStatus.valueOf(it.optString("status")) }.getOrDefault(ClientStatus.IN_WORK), it.optLong("createdDay")) },
            incomes = o.optJSONArray("incomes").objs { Income(it.getLong("id"), it.getLong("day"), it.optDouble("amount", 0.0), it.optString("note"), if (it.has("clientId")) it.getLong("clientId") else null) },
            ideas = o.optJSONArray("ideas").objs { IdeaNote(it.getLong("id"), it.getLong("at"), it.optString("text")) },
            settings = settings,
            enStartDay = if (o.has("enStartDay")) o.getLong("enStartDay") else null,
            enWords = o.optJSONObject("enWords")?.let { e -> e.keys().asSequence().associate { k -> k.toInt() to e.getJSONObject(k).let { WordState(it.optInt("stage"), it.optLong("due"), it.optInt("misses")) } } }.orEmpty(),
            enLessonsDone = o.optJSONArray("enLessonsDone")?.let { a -> (0 until a.length()).map { a.getInt(it) }.toSet() }.orEmpty(),
            enTests = o.optJSONObject("enTests")?.let { e -> e.keys().asSequence().associate { it.toInt() to e.getInt(it) } }.orEmpty(),
        )
        val maxId = (d.recordings.map { it.id } + d.filler.map { it.id } + d.workouts.map { it.id } + d.clients.map { it.id } + d.incomes.map { it.id } + d.ideas.map { it.id }).maxOrNull() ?: 0
        return d.copy(nextId = maxOf(o.optLong("nextId", 1), maxId + 1))
    }
}
