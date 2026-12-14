package com.shamil.fivegoals.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shamil.fivegoals.content.FitnessContent
import com.shamil.fivegoals.content.GymExercise
import com.shamil.fivegoals.content.InfoBlock
import com.shamil.fivegoals.data.AppData
import com.shamil.fivegoals.data.ExerciseNote
import com.shamil.fivegoals.data.Goal
import com.shamil.fivegoals.data.WeightEntry
import com.shamil.fivegoals.data.WorkoutLog
import com.shamil.fivegoals.logic.Dates
import com.shamil.fivegoals.logic.Fitness
import java.time.LocalDate

@Composable
fun FitnessRouter(route: Route, data: AppData, env: Env, today: Long, nav: Nav) {
    val gc = goalColors(Goal.FITNESS, P.c.dark)
    val back = { nav.pop() }
    val s = data.settings
    when (route.name) {
        "weight" -> WeightScreen(data, env, today, gc, back)
        "program" -> SubScreen("Программа тренировок", gc.main, back, "4 дня в неделю") {
            item { Banner(FitnessContent.DOCTOR_WARNING, P.c.danger, Icons.Filled.HealthAndSafety) }
            item { AppCard { Text("Расписание недели", style = MaterialTheme.typography.titleMedium); FitnessContent.schedule.forEach { Bullet(it, gc.main) } } }
            FitnessContent.program.forEach { d -> item(key = "d" + d.index) {
                Tile(d.title, d.focus + " · " + d.exercises.size + " упражнений", Icons.Filled.FitnessCenter, gc.main) { nav.push(Route(Goal.FITNESS, "day", d.index.toString())) }
            } }
            item { info(FitnessContent.progression, gc) }
        }
        "day" -> {
            val day = FitnessContent.program.first { it.index.toString() == route.arg }
            SubScreen(day.title, gc.main, back, day.focus) {
                item { Banner("Перед тренировкой — разминка 8–10 минут, после — растяжка. При боли в суставе прекрати упражнение.", P.c.danger, Icons.Filled.HealthAndSafety) }
                day.exercises.forEach { e -> item(key = e.id) { ExerciseCard(e, data, env, gc) } }
                if (day.index == 4) item { Banner(FitnessContent.absNote, gc.main) }
                item {
                    val doneToday = data.workouts.any { it.day == today && it.programDay == day.index }
                    BigButton(if (doneToday) "Тренировка отмечена ✓" else "Отметить тренировку выполненной", gc.main, icon = Icons.Filled.CheckCircle, enabled = !doneToday) {
                        env.update { d -> d.withId { id -> copy(workouts = workouts + WorkoutLog(id, today, day.index)) }.markDone(today, "fit.workout") }
                    }
                }
            }
        }
        "log" -> WorkoutLogScreen(data, env, today, gc, back)
        "info" -> SubScreen("Питание, сушка, кардио", gc.main, back) {
            item { Banner(FitnessContent.DOCTOR_WARNING, P.c.danger, Icons.Filled.HealthAndSafety) }
            listOf(FitnessContent.warmup, FitnessContent.stretching, FitnessContent.cardio, FitnessContent.cutting, FitnessContent.nutrition, FitnessContent.progression, FitnessContent.rest).forEach { b -> item(key = b.title) { info(b, gc) } }
            item { Banner(FitnessContent.absNote, gc.main) }
            item { AppCard { Text("Источники", style = MaterialTheme.typography.titleMedium); FitnessContent.sources.forEach { Bullet(it) } } }
        }
        else -> {
            val cur = Fitness.latest(data.weights)?.kg
            GoalHome(Goal.FITNESS, data, env, today, nav,
                extra = if (cur != null) "Вес %.1f кг → цель %.0f кг".format(cur, s.targetWeight) else "Старт %.0f кг → цель %.0f кг".format(s.startWeight, s.targetWeight),
                top = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Banner(FitnessContent.DOCTOR_WARNING, P.c.danger, Icons.Filled.HealthAndSafety)
                        val plan = Fitness.planFor(LocalDate.ofEpochDay(today).dayOfWeek)
                        val planText = when (plan) { 0 -> "Сегодня день отдыха: прогулка и растяжка"; 5 -> "Сегодня лёгкое кардио 30–40 минут"; else -> "Сегодня: " + FitnessContent.program[plan - 1].title }
                        AppCard(onClick = { if (plan in 1..4) nav.push(Route(Goal.FITNESS, "day", plan.toString())) else nav.push(Route(Goal.FITNESS, "log")) }) {
                            Text("ПЛАН НА СЕГОДНЯ", style = MaterialTheme.typography.labelMedium, color = gc.main)
                            Text(planText, style = MaterialTheme.typography.titleLarge)
                        }
                    }
                },
                tiles = listOf(
                    { m -> Tile("Вес и график", if (cur != null) "%.1f кг".format(cur) else "Внеси первый вес", Icons.Filled.MonitorWeight, gc.main, m) { nav.push(Route(Goal.FITNESS, "weight")) } },
                    { m -> Tile("Программа", "Грудь, руки, спина, ноги, пресс", Icons.Filled.FitnessCenter, gc.main, m) { nav.push(Route(Goal.FITNESS, "program")) } },
                    { m -> Tile("Журнал тренировок", "${data.workouts.count { it.programDay in 1..4 }} тренировок", Icons.Filled.EventNote, gc.main, m) { nav.push(Route(Goal.FITNESS, "log")) } },
                    { m -> Tile("Питание и сушка", "Разминка, кардио, сон, вода", Icons.Filled.Restaurant, gc.main, m) { nav.push(Route(Goal.FITNESS, "info")) } },
                ))
        }
    }
}

@Composable
private fun info(b: InfoBlock, gc: GoalColors) = Expandable(b.title, color = gc.main) { b.items.forEach { Bullet(it, gc.main) } }

@Composable
private fun ExerciseCard(e: GymExercise, data: AppData, env: Env, gc: GoalColors) {
    val note = data.exerciseNotes[e.id] ?: ExerciseNote()
    Expandable(e.name, "${e.sets} × ${e.reps} · отдых ${e.rest}" + (if (note.weight.isNotBlank()) " · вес ${note.weight}" else ""), gc.main) {
        Text("Техника", style = MaterialTheme.typography.titleMedium, color = gc.main)
        e.technique.forEach { Bullet(it, gc.main) }
        Spacer(Modifier.height(8.dp))
        Text("Частые ошибки", style = MaterialTheme.typography.titleMedium, color = P.c.danger)
        e.mistakes.forEach { Bullet(it, P.c.danger) }
        Spacer(Modifier.height(8.dp))
        Text("Дома: " + e.homeAlt, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(12.dp))
        var w by remember(e.id) { mutableStateOf(note.weight) }
        var n by remember(e.id) { mutableStateOf(note.note) }
        Field(w, { w = it; env.update { d -> d.copy(exerciseNotes = d.exerciseNotes + (e.id to ExerciseNote(it, n))) } }, "Рабочий вес (например, 20 кг × 10)")
        Spacer(Modifier.height(8.dp))
        Field(n, { n = it; env.update { d -> d.copy(exerciseNotes = d.exerciseNotes + (e.id to ExerciseNote(w, it))) } }, "Заметка", singleLine = false)
    }
}

@Composable
private fun WeightScreen(data: AppData, env: Env, today: Long, gc: GoalColors, back: () -> Unit) {
    val s = data.settings
    val sorted = data.weights.sortedBy { it.day }
    val cur = sorted.lastOrNull()?.kg
    var input by rememberSaveable { mutableStateOf("") }
    SubScreen("Вес", gc.main, back, "Взвешивайся утром натощак 2–3 раза в неделю") {
        item {
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ProgressRing(Fitness.weightProgress(s.startWeight, s.targetWeight, cur), gc.main, size = 96.dp, stroke = 10.dp) {
                        Text("${(Fitness.weightProgress(s.startWeight, s.targetWeight, cur) * 100).toInt()}%", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                    }
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(if (cur != null) "%.1f кг".format(cur) else "— кг", style = MaterialTheme.typography.headlineMedium)
                        Text("Старт %.0f · цель %.0f кг".format(s.startWeight, s.targetWeight), style = MaterialTheme.typography.bodyMedium)
                        if (cur != null) {
                            val left = cur - s.targetWeight
                            Text(if (left > 0) "Осталось %.1f кг".format(left) else "Цель достигнута! 🎉", style = MaterialTheme.typography.labelLarge, color = gc.main)
                            Fitness.weeksToGoal(cur, s.targetWeight)?.let { Text("При 0,5–1 кг/нед: ${it.first}–${it.last} недель", style = MaterialTheme.typography.labelMedium, color = P.c.textFaint) }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                LineChart(sorted.takeLast(60).map { it.day to it.kg }, s.targetWeight, s.startWeight, gc.main)
                Text("Пунктир — цель %.0f кг".format(s.targetWeight), style = MaterialTheme.typography.labelMedium, color = P.c.gold)
                Fitness.weeklyChange(sorted, today)?.let { ch ->
                    Spacer(Modifier.height(6.dp))
                    Text("За неделю: %+.1f кг".format(ch) + when { ch < -1.2 -> " — слишком быстро, добавь еды"; ch <= -0.3 -> " — отличный темп"; else -> "" }, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        item {
            AppCard {
                Text("Новое взвешивание (сегодня)", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Field(input, { input = it }, "Вес, кг", number = true)
                Spacer(Modifier.height(10.dp))
                BigButton("Сохранить", gc.main, icon = Icons.Filled.Save) {
                    val v = input.replace(',', '.').toDoubleOrNull()
                    if (v != null && v in 30.0..300.0) { env.update { d -> d.copy(weights = d.weights.filter { it.day != today } + WeightEntry(today, v)) }; input = "" } else env.message("Введи вес числом, например 96.4")
                }
            }
        }
        if (sorted.isNotEmpty()) {
            item { SectionTitle("История") }
            sorted.reversed().take(40).forEach { w -> item(key = "w" + w.day) {
                AppCard(padding = 14.dp) { Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(Dates.full(w.day), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Text("%.1f кг".format(w.kg), style = MaterialTheme.typography.titleMedium, color = gc.main)
                    IconButton(onClick = { env.update { d -> d.copy(weights = d.weights.filter { it.day != w.day }) } }) { Icon(Icons.Filled.DeleteOutline, "Удалить", tint = P.c.textFaint) }
                } }
            } }
        }
    }
}

@Composable
private fun WorkoutLogScreen(data: AppData, env: Env, today: Long, gc: GoalColors, back: () -> Unit) {
    SubScreen("Журнал тренировок", gc.main, back, "Тренировки и дни отдыха") {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SoftButton("День отдыха", gc.main, Modifier.weight(1f), Icons.Filled.Hotel) {
                    env.update { d -> if (d.workouts.any { it.day == today && it.programDay == 0 }) d else d.withId { id -> copy(workouts = workouts + WorkoutLog(id, today, 0)) }.markDone(today, "fit.workout") }
                }
                SoftButton("Кардио", gc.main, Modifier.weight(1f), Icons.Filled.DirectionsWalk) {
                    env.update { d -> if (d.workouts.any { it.day == today && it.programDay == 5 }) d else d.withId { id -> copy(workouts = workouts + WorkoutLog(id, today, 5)) }.markDone(today, "fit.workout") }
                }
            }
        }
        item {
            val from = today - 27
            AppCard {
                Text("Последние 4 недели", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                val v = (from..today).map { d -> val w = data.workouts.filter { it.day == d }; when { w.any { it.programDay in 1..4 } -> 1f; w.any { it.programDay == 5 } -> 0.6f; w.any { it.programDay == 0 } -> 0.25f; else -> 0f } }
                BarChart(v, emptyList(), gc.main, height = 70.dp, maxValue = 1f)
                Text("Высокий — силовая, средний — кардио, низкий — отдых", style = MaterialTheme.typography.labelMedium, color = P.c.textFaint)
            }
        }
        val list = data.workouts.sortedByDescending { it.day * 10 + it.programDay }
        if (list.isEmpty()) item { Text("Пока пусто. Отмечай тренировки на экране дня программы.", style = MaterialTheme.typography.bodyMedium) }
        list.take(60).forEach { w -> item(key = "wl" + w.id) {
            AppCard(padding = 14.dp) { Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(when (w.programDay) { 0 -> "День отдыха"; 5 -> "Кардио"; else -> FitnessContent.program[w.programDay - 1].title }, style = MaterialTheme.typography.titleMedium)
                    Text(Dates.full(w.day), style = MaterialTheme.typography.labelMedium, color = P.c.textFaint)
                }
                IconButton(onClick = { env.update { d -> d.copy(workouts = d.workouts.filter { it.id != w.id }) } }) { Icon(Icons.Filled.DeleteOutline, "Удалить", tint = P.c.textFaint) }
            } }
        } }
    }
}
