package com.shamil.fivegoals.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shamil.fivegoals.content.Word
import com.shamil.fivegoals.data.AppData
import com.shamil.fivegoals.data.Goal
import com.shamil.fivegoals.data.Recording
import com.shamil.fivegoals.logic.Dates
import com.shamil.fivegoals.logic.Progress

fun AppData.markDone(day: Long, id: String): AppData = if (id in checkedOn(day)) this else toggle(day, id)

/** Всё, что экранам нужно от платформы. В тестах снимков подставляется заглушка. */
open class Env {
    var update: ((AppData) -> AppData) -> Unit = {}
    var recordingKind by mutableStateOf<String?>(null)
    var playing by mutableStateOf<String?>(null)
    var ttsMissing by mutableStateOf(false)
    var words: List<Word> = emptyList()
    open fun startRecording(kind: String) {}
    open fun stopRecording() {}
    open fun play(r: Recording) {}
    open fun stopPlaying() {}
    open fun deleteRecording(r: Recording) {}
    open fun speak(text: String, slow: Boolean = false) {}
    open fun pickTime(goal: Goal) {}
    open fun exportJson() {}
    open fun importJson() {}
    open fun requestNotifications() {}
    open fun openExactAlarmSettings() {}
    open fun message(text: String) {}
    var notificationsAllowed by mutableStateOf(true)
    var exactAlarms by mutableStateOf(true)
}

enum class Tab(val title: String, val icon: ImageVector) { TODAY("Сегодня", Icons.Filled.Home), STATS("Статистика", Icons.Filled.BarChart), SETTINGS("Настройки", Icons.Filled.Settings) }

/** Маршрут внутри цели: name — экран, arg — параметр (номер урока, день программы…). */
data class Route(val goal: Goal, val name: String = "", val arg: String = "")

class Nav(initial: List<Route> = emptyList()) {
    val stack = mutableStateListOf<Route>().apply { addAll(initial) }
    fun push(r: Route) { stack.add(r) }
    fun pop() { if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex) }
    val top: Route? get() = stack.lastOrNull()
}

fun goalIcon(g: Goal): ImageVector = when (g) {
    Goal.SPEECH -> Icons.Filled.RecordVoiceOver
    Goal.FITNESS -> Icons.Filled.FitnessCenter
    Goal.INCOME -> Icons.Filled.TrendingUp
    Goal.FAITH -> Icons.Filled.NightsStay
    Goal.ENGLISH -> Icons.Filled.Translate
}

@Composable
fun FiveGoalsApp(data: AppData, env: Env, today: Long, nav: Nav, tab: Tab, onTab: (Tab) -> Unit, snackbar: SnackbarHostState? = null) {
    BackHandler(enabled = nav.stack.isNotEmpty()) { nav.pop() }
    Box(Modifier.fillMaxSize().background(P.c.bg)) {
        AnimatedContent(targetState = nav.top to tab, label = "nav",
            transitionSpec = {
                val forward = (targetState.first != null && initialState.first == null) || (targetState.first?.name?.isNotEmpty() == true && initialState.first?.name.isNullOrEmpty())
                if (forward) (slideInHorizontally(tween(320)) { it / 3 } + fadeIn(tween(320))) togetherWith fadeOut(tween(200))
                else fadeIn(tween(260)) togetherWith (slideOutHorizontally(tween(260)) { it / 4 } + fadeOut(tween(200)))
            }) { (route, t) ->
            if (route == null) {
                Scaffold(containerColor = P.c.bg, bottomBar = { BottomBar(tab = t, onTab = onTab) }, snackbarHost = { snackbar?.let { SnackbarHost(it) } }) { pad ->
                    Box(Modifier.padding(pad)) {
                        when (t) {
                            Tab.TODAY -> HomeScreen(data, today) { nav.push(Route(it)) }
                            Tab.STATS -> StatsScreen(data, env, today)
                            Tab.SETTINGS -> SettingsScreen(data, env)
                        }
                    }
                }
            } else {
                Scaffold(containerColor = P.c.bg, snackbarHost = { snackbar?.let { SnackbarHost(it) } }) { pad ->
                    Box(Modifier.padding(bottom = pad.calculateBottomPadding())) { GoalRouter(route, data, env, today, nav) }
                }
            }
        }
    }
}

@Composable
fun GoalRouter(route: Route, data: AppData, env: Env, today: Long, nav: Nav) {
    when (route.goal) {
        Goal.SPEECH -> SpeechRouter(route, data, env, today, nav)
        Goal.FITNESS -> FitnessRouter(route, data, env, today, nav)
        Goal.INCOME -> IncomeRouter(route, data, env, today, nav)
        Goal.FAITH -> FaithRouter(route, data, env, today, nav)
        Goal.ENGLISH -> EnglishRouter(route, data, env, today, nav)
    }
}

@Composable
fun BottomBar(tab: Tab, onTab: (Tab) -> Unit) {
    Box(Modifier.fillMaxWidth().background(P.c.bg).navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(P.c.surface).padding(6.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            Tab.entries.forEach { t ->
                val sel = t == tab
                Row(Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).background(if (sel) P.c.surface2 else Color.Transparent).clickable { onTab(t) }.padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(t.icon, t.title, tint = if (sel) P.c.text else P.c.textFaint, modifier = Modifier.size(22.dp))
                    if (sel) { Spacer(Modifier.width(6.dp)); Text(t.title, style = MaterialTheme.typography.labelLarge, color = P.c.text) }
                }
            }
        }
    }
}

@Composable
fun HomeScreen(data: AppData, today: Long, open: (Goal) -> Unit) {
    val checked = data.checkedOn(today)
    val overall = Progress.overall(checked)
    val thr = data.settings.streakThreshold
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Column(Modifier.statusBarsPadding().padding(top = 12.dp, start = 4.dp)) {
                Text(Dates.full(today), style = MaterialTheme.typography.labelMedium, color = P.c.textFaint)
                Text(greeting(), style = MaterialTheme.typography.displaySmall)
            }
        }
        item {
            AppCard(padding = 20.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ProgressRing(overall, Color(0xFF8B7CF6), size = 92.dp, stroke = 10.dp) {
                        Text("${Progress.percent(overall)}%", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
                    }
                    Spacer(Modifier.width(18.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Прогресс дня", style = MaterialTheme.typography.titleLarge)
                        val done = Goal.entries.count { Progress.goal(it, checked) >= 1f }
                        Text("Целей закрыто полностью: $done из 5", style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Goal.entries.forEach { g ->
                                val gc = goalColors(g, P.c.dark)
                                ProgressRing(Progress.goal(g, checked), gc.main, size = 30.dp, stroke = 4.dp)
                            }
                        }
                    }
                }
            }
        }
        items(Goal.entries.size) { i ->
            val g = Goal.entries[i]
            GoalCard(g, Progress.goal(g, checked), Progress.streak(g, data.checks, today, thr)) { open(g) }
        }
        item { Text("Отметки сохраняются только на телефоне. Без интернета и регистрации.", style = MaterialTheme.typography.labelMedium, color = P.c.textFaint, modifier = Modifier.padding(8.dp)) }
    }
}

private fun greeting(): String {
    val h = java.time.LocalTime.now().hour
    return when (h) { in 4..11 -> "Доброе утро, Шамиль"; in 12..16 -> "Добрый день, Шамиль"; in 17..22 -> "Добрый вечер, Шамиль"; else -> "Доброй ночи, Шамиль" }
}

@Composable
fun GoalCard(goal: Goal, progress: Float, streak: Int, onClick: () -> Unit) {
    val gc = goalColors(goal, P.c.dark)
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(gc.brush).clickable(onClick = onClick)) {
        // декоративные круги
        Box(Modifier.align(Alignment.TopEnd).offset(x = 40.dp, y = (-40).dp).size(150.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.08f)))
        Box(Modifier.align(Alignment.BottomEnd).offset(x = 10.dp, y = 50.dp).size(110.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.06f)))
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(46.dp).clip(RoundedCornerShape(15.dp)).background(Color.White.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                    Icon(goalIcon(goal), null, tint = Color.White, modifier = Modifier.size(26.dp))
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(goal.title, style = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp), color = Color.White)
                    Text(goal.subtitle, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.8f))
                }
                StreakBadge(streak)
            }
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                LinearBar(progress, Color.White, Modifier.weight(1f), height = 9.dp, track = Color.White.copy(alpha = 0.25f))
                Spacer(Modifier.width(12.dp))
                Text("${Progress.percent(progress)}%", style = MaterialTheme.typography.labelLarge, color = Color.White)
            }
        }
    }
}

/** Шапка цели: название, кольцо прогресса дня, серия и лучшая серия. */
@Composable
fun GoalHeader(goal: Goal, data: AppData, today: Long, extra: String = "") {
    val checked = data.checkedOn(today)
    val p = Progress.goal(goal, checked)
    val thr = data.settings.streakThreshold
    GradientHero(goal) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(goal.title, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                Text(goal.subtitle, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f))
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StreakBadge(Progress.streak(goal, data.checks, today, thr))
                    Box(Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.18f)).padding(horizontal = 10.dp, vertical = 5.dp)) {
                        Text("рекорд ${Progress.bestStreak(goal, data.checks, thr)}", style = MaterialTheme.typography.labelLarge, color = Color.White)
                    }
                }
                if (extra.isNotEmpty()) { Spacer(Modifier.height(8.dp)); Text(extra, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.9f)) }
            }
            ProgressRing(p, Color.White, size = 84.dp, stroke = 9.dp, track = Color.White.copy(alpha = 0.25f)) {
                Text("${Progress.percent(p)}%", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = Color.White)
            }
        }
    }
}

/** Главный экран цели: шапка, ежедневные задачи и плитки разделов. */
@Composable
fun GoalHome(goal: Goal, data: AppData, env: Env, today: Long, nav: Nav, extra: String = "", top: (@Composable () -> Unit)? = null, tiles: List<@Composable (Modifier) -> Unit>, bottom: (@Composable () -> Unit)? = null) {
    val gc = goalColors(goal, P.c.dark)
    val checked = data.checkedOn(today)
    SubScreen(goal.title, gc.main, onBack = { nav.pop() }) {
        item { GoalHeader(goal, data, today, extra) }
        if (top != null) item { top() }
        item { SectionTitle("Задачи на сегодня") }
        com.shamil.fivegoals.logic.DailyTasks.of(goal).forEach { t ->
            item(key = t.id) { CheckRow(t.title, t.hint, t.id in checked, gc.main) { env.update { it.toggle(today, t.id) } } }
        }
        item { SectionTitle("Разделы") }
        item { TileGrid(tiles) }
        if (bottom != null) item { bottom() }
    }
}
