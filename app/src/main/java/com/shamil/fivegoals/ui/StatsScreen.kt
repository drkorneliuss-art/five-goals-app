package com.shamil.fivegoals.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shamil.fivegoals.data.AppData
import com.shamil.fivegoals.data.Goal
import com.shamil.fivegoals.logic.Dates
import com.shamil.fivegoals.logic.EnglishCourse
import com.shamil.fivegoals.logic.Fitness
import com.shamil.fivegoals.logic.Money
import com.shamil.fivegoals.logic.Progress
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun StatsScreen(data: AppData, env: Env, today: Long) {
    var mode by rememberSaveable { mutableIntStateOf(0) }
    val days = if (mode == 0) 7 else 30
    val from = today - days + 1
    val thr = data.settings.streakThreshold
    val overall = Progress.series(null, data.checks, from, today)
    val labels = (from..today).mapIndexed { i, d -> if (mode == 0) Dates.dow(d) else if (i % 5 == 0 || d == today) LocalDate.ofEpochDay(d).dayOfMonth.toString() else "" }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(18.dp, 14.dp, 18.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Статистика", style = MaterialTheme.typography.headlineMedium) }
        item { ChipRow(listOf("Неделя", "Месяц"), mode, P.c.text) { mode = it } }
        item {
            AppCard {
                Text("ОБЩИЙ ПРОГРЕСС", style = MaterialTheme.typography.labelMedium, color = P.c.textFaint)
                Text("${Progress.percent(Progress.average(overall))}% в среднем", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(12.dp))
                BarChart(overall.map { it * 100f }, labels, goalColors(Goal.SPEECH, P.c.dark).main, maxValue = 100f, valueLabel = if (mode == 0) ({ v -> "${v.toInt()}" }) else null)
            }
        }
        Goal.entries.forEach { g -> item(key = g.key) {
            val gc = goalColors(g, P.c.dark)
            val s = Progress.series(g, data.checks, from, today)
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ProgressRing(Progress.average(s), gc.main, size = 52.dp, stroke = 6.dp) { Text("${Progress.percent(Progress.average(s))}", style = MaterialTheme.typography.labelLarge) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(g.title, style = MaterialTheme.typography.titleMedium)
                        Text("Засчитано дней: ${Progress.countedDays(g, data.checks, from, today, thr)} из $days · 100%: ${Progress.perfectDays(g, data.checks, from, today)}", style = MaterialTheme.typography.labelMedium, color = P.c.textFaint)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("🔥 ${Progress.streak(g, data.checks, today, thr)}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text("лучшая ${Progress.bestStreak(g, data.checks, thr)}", style = MaterialTheme.typography.labelMedium, color = P.c.textFaint)
                    }
                }
                Spacer(Modifier.height(10.dp))
                BarChart(s.map { it * 100f }, labels, gc.main, height = 70.dp, maxValue = 100f)
            }
        } }
        item { SectionTitle("Результаты") }
        item {
            val cur = Fitness.latest(data.weights)?.kg
            val ym = YearMonth.from(LocalDate.ofEpochDay(today))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatPill(cur?.let { "%.1f".format(it) } ?: "—", "вес, кг · цель ${data.settings.targetWeight.toInt()}", goalColors(Goal.FITNESS, P.c.dark).main, Modifier.weight(1f))
                StatPill("${EnglishCourse.learnedCount(data.enWords)}", "англ. слов из 1000", goalColors(Goal.ENGLISH, P.c.dark).main, Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatPill(Money.format(Money.monthTotals(data.incomes, ym, 1).first().second, data.settings.currency), "доход за ${Money.monthName(ym)}", goalColors(Goal.INCOME, P.c.dark).main, Modifier.weight(1f))
                StatPill("${data.learnedDuas.size}", "дуа выучено", goalColors(Goal.FAITH, P.c.dark).main, Modifier.weight(1f))
            }
        }
        item { Text("День засчитывается в серию, если цель выполнена хотя бы на $thr% (меняется в настройках). Незаконченный сегодняшний день серию не обнуляет.", style = MaterialTheme.typography.labelMedium, color = P.c.textFaint) }
    }
}
