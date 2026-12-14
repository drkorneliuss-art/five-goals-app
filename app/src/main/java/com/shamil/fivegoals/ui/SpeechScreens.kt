package com.shamil.fivegoals.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shamil.fivegoals.content.ExerciseKind
import com.shamil.fivegoals.content.SpeechContent
import com.shamil.fivegoals.content.TwisterLevel
import com.shamil.fivegoals.data.AppData
import com.shamil.fivegoals.data.FillerSession
import com.shamil.fivegoals.data.Goal
import com.shamil.fivegoals.logic.Dates
import kotlinx.coroutines.delay

@Composable
fun SpeechRouter(route: Route, data: AppData, env: Env, today: Long, nav: Nav) {
    val gc = goalColors(Goal.SPEECH, P.c.dark)
    val back = { nav.pop() }
    when (route.name) {
        "exercises" -> ExercisesScreen(gc, back)
        "twisters" -> TwistersScreen(data, env, gc, back)
        "recorder" -> SubScreen("Диктофон", gc.main, back, "Запиши себя и послушай со стороны") { recorderItems(data, env, "speech", gc) }
        "filler" -> FillerScreen(data, env, today, gc, back)
        else -> {
            val learned = data.learnedTwisters.size
            GoalHome(Goal.SPEECH, data, env, today, nav, extra = "Скороговорок выучено: $learned из ${SpeechContent.twisters.size}",
                top = { AppCard { Text("Мольба Мусы для ясной речи", style = MaterialTheme.typography.titleMedium); Spacer(Modifier.height(6.dp))
                    Text("رَبِّ اشْرَحْ لِي صَدْرِي ۝ وَيَسِّرْ لِي أَمْرِي ۝ وَاحْلُلْ عُقْدَةً مِّن لِّسَانِي ۝ يَفْقَهُوا قَوْلِي", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth())
                    Text("«Господи! Раскрой мне мою грудь, облегчи мне моё дело, развяжи узел на моём языке, чтобы они поняли мою речь» (Коран 20:25–28)", style = MaterialTheme.typography.bodyMedium) } },
                tiles = listOf(
                    { m -> Tile("Упражнения", "${SpeechContent.exercises.size} упражнений: зачем, как, сколько", Icons.Filled.SelfImprovement, gc.main, m) { nav.push(Route(Goal.SPEECH, "exercises")) } },
                    { m -> Tile("Скороговорки", "3 уровня · ${SpeechContent.twisters.size} шт.", Icons.Filled.Speed, gc.main, m) { nav.push(Route(Goal.SPEECH, "twisters")) } },
                    { m -> Tile("Диктофон и журнал", "Записи по неделям", Icons.Filled.Mic, gc.main, m) { nav.push(Route(Goal.SPEECH, "recorder")) } },
                    { m -> Tile("Слова-паразиты", "1 минута речи на тему", Icons.Filled.Timer, gc.main, m) { nav.push(Route(Goal.SPEECH, "filler")) } },
                ))
        }
    }
}

@Composable
private fun ExercisesScreen(gc: GoalColors, back: () -> Unit) {
    var kind by rememberSaveable { mutableIntStateOf(0) }
    val kinds = ExerciseKind.entries
    SubScreen("Упражнения", gc.main, back, "Делай ежедневно 15–25 минут") {
        item { ChipRow(kinds.map { it.title }, kind, gc.main) { kind = it } }
        item { Banner("Порядок занятия: дыхание → артикуляция → голос → скороговорки → чтение вслух. Занимайся перед зеркалом.", gc.main) }
        SpeechContent.exercises.filter { it.kind == kinds[kind] }.forEach { e ->
            item(key = e.id) {
                Expandable(e.title, "${e.kind.title} · ${e.minutes} в день", gc.main) {
                    Text("Зачем", style = MaterialTheme.typography.titleMedium, color = gc.main)
                    Text(e.why, style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.height(10.dp))
                    Text("Как выполнять", style = MaterialTheme.typography.titleMedium, color = gc.main)
                    e.how.forEachIndexed { i, s -> Bullet("${i + 1}. $s", gc.main) }
                    Spacer(Modifier.height(6.dp))
                    Text("Время: ${e.minutes} в день", style = MaterialTheme.typography.labelLarge, color = P.c.textDim)
                }
            }
        }
        item { Text("Источники: классические методики сценической речи (Козлянинова И.П., Промптова И.Ю. «Сценическая речь», М.: ГИТИС) и логопедическая артикуляционная гимнастика.", style = MaterialTheme.typography.labelMedium, color = P.c.textFaint) }
    }
}

@Composable
private fun TwistersScreen(data: AppData, env: Env, gc: GoalColors, back: () -> Unit) {
    var lvl by rememberSaveable { mutableIntStateOf(0) }
    val levels = TwisterLevel.entries
    val list = SpeechContent.twisters.filter { it.level == levels[lvl] }
    SubScreen("Скороговорки", gc.main, back, "Выучено ${data.learnedTwisters.size} из ${SpeechContent.twisters.size}") {
        item { ChipRow(levels.map { it.title }, lvl, gc.main) { lvl = it } }
        item { Banner(levels[lvl].hint + ". Сначала медленно и преувеличенно чётко, потом в обычном темпе, потом быстро. Запиши лучшую попытку на диктофон.", gc.main) }
        list.forEach { t ->
            item(key = t.id) {
                val learned = t.id in data.learnedTwisters
                AppCard {
                    Text(t.text, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 19.sp, lineHeight = 27.sp, fontWeight = FontWeight.Medium))
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Звуки: ${t.focus}", style = MaterialTheme.typography.labelMedium, color = P.c.textFaint, modifier = Modifier.weight(1f))
                        Chip(if (learned) "✓ Выучено" else "Отметить выученной", learned, gc.main) {
                            env.update { d -> d.copy(learnedTwisters = if (learned) d.learnedTwisters - t.id else d.learnedTwisters + t.id) }
                        }
                    }
                }
            }
        }
    }
}

/** Общий блок диктофона: кнопка записи и журнал по неделям. kind — «speech» или «english». */
fun LazyListScope.recorderItems(data: AppData, env: Env, kind: String, gc: GoalColors) {
    item { RecordButton(env, kind, gc) }
    val recs = data.recordings.filter { it.kind == kind }.sortedByDescending { it.createdAt }
    if (recs.isEmpty()) item { Text("Записей пока нет. Нажми на кнопку и прочитай скороговорку или абзац текста.", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(8.dp)) }
    recs.groupBy { Dates.weekKey(Dates.dayOf(it.createdAt)) }.forEach { (_, list) ->
        item { SectionTitle("Неделя · " + Dates.weekLabel(Dates.dayOf(list.first().createdAt)) + " · " + list.size + " зап.") }
        list.forEach { r ->
            item(key = "rec" + r.id) {
                val playing = env.playing == r.file
                AppCard(padding = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(46.dp).clip(CircleShape).background(if (playing) gc.main else gc.main.copy(alpha = 0.15f)).clickable { if (playing) env.stopPlaying() else env.play(r) }, contentAlignment = Alignment.Center) {
                            Icon(if (playing) Icons.Filled.Stop else Icons.Filled.PlayArrow, null, tint = if (playing) Color.White else gc.main)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            val t = java.time.Instant.ofEpochMilli(r.createdAt).atZone(java.time.ZoneId.systemDefault())
                            Text("${Dates.dow(Dates.dayOf(r.createdAt))}, ${Dates.short(Dates.dayOf(r.createdAt))} · %02d:%02d".format(t.hour, t.minute), style = MaterialTheme.typography.titleMedium)
                            Text("Длительность %d:%02d".format(r.durationMs / 60000, (r.durationMs / 1000) % 60), style = MaterialTheme.typography.labelMedium, color = P.c.textFaint)
                        }
                        IconButton(onClick = { env.deleteRecording(r) }) { Icon(Icons.Filled.DeleteOutline, "Удалить", tint = P.c.textFaint) }
                    }
                }
            }
        }
    }
    item { Text("Записи хранятся только в памяти телефона и не попадают в JSON-копию.", style = MaterialTheme.typography.labelMedium, color = P.c.textFaint, modifier = Modifier.padding(6.dp)) }
}

@Composable
fun RecordButton(env: Env, kind: String, gc: GoalColors) {
    val rec = env.recordingKind == kind
    val pulse = rememberInfiniteTransition(label = "pulse")
    val s by pulse.animateFloat(1f, if (rec) 1.12f else 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "s")
    var secs by remember { mutableIntStateOf(0) }
    LaunchedEffect(rec) { secs = 0; while (rec) { delay(1000); secs++ } }
    AppCard(padding = 22.dp) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(104.dp).scale(s).clip(CircleShape).background(if (rec) P.c.danger else gc.main).clickable { if (rec) env.stopRecording() else env.startRecording(kind) }, contentAlignment = Alignment.Center) {
                Icon(if (rec) Icons.Filled.Stop else Icons.Filled.Mic, null, tint = Color.White, modifier = Modifier.size(46.dp))
            }
            Spacer(Modifier.height(12.dp))
            Text(if (rec) "Идёт запись · %d:%02d".format(secs / 60, secs % 60) else "Нажми, чтобы записать", style = MaterialTheme.typography.titleMedium)
            Text(if (rec) "Нажми ещё раз, чтобы остановить" else "Слушай запись и отмечай: чёткость, темп, паузы, паразиты", style = MaterialTheme.typography.labelMedium, color = P.c.textFaint, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun FillerScreen(data: AppData, env: Env, today: Long, gc: GoalColors, back: () -> Unit) {
    var topic by rememberSaveable { mutableStateOf(SpeechContent.topics[(today % SpeechContent.topics.size).toInt()]) }
    var running by rememberSaveable { mutableStateOf(false) }
    var left by rememberSaveable { mutableIntStateOf(60) }
    var count by rememberSaveable { mutableIntStateOf(0) }
    var finished by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(running) {
        while (running && left > 0) { delay(1000); left-- }
        if (running && left == 0) {
            running = false; finished = true
            val c = count; val tp = topic
            env.update { d -> d.withId { id -> copy(filler = filler + FillerSession(id, System.currentTimeMillis(), tp, c, 60)) }.markDone(today, "speech.filler") }
        }
    }
    SubScreen("Слова-паразиты", gc.main, back, "Говори 1 минуту, отмечай каждое «э-э», «ну», «типа»") {
        item {
            AppCard(padding = 22.dp) {
                Text("ТЕМА", style = MaterialTheme.typography.labelMedium, color = gc.main)
                Text(topic, style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(10.dp))
                SoftButton("Другая тема", gc.main, icon = Icons.Filled.Shuffle) { if (!running) { topic = SpeechContent.topics.random(); finished = false; left = 60; count = 0 } }
            }
        }
        item {
            AppCard(padding = 22.dp) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    ProgressRing(left / 60f, gc.main, size = 150.dp, stroke = 12.dp) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("0:%02d".format(left), style = MaterialTheme.typography.displaySmall)
                            Text("осталось", style = MaterialTheme.typography.labelMedium, color = P.c.textFaint)
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Box(Modifier.size(140.dp).clip(CircleShape).background(if (running) P.c.danger else P.c.surface2).clickable(enabled = running) { count++ }, contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(count.toString(), style = MaterialTheme.typography.displaySmall, color = if (running) Color.White else P.c.text)
                            Text("паразит!", style = MaterialTheme.typography.labelLarge, color = if (running) Color.White else P.c.textFaint)
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    if (!running) BigButton(if (finished) "Ещё раз" else "Старт — 1 минута", gc.main, icon = Icons.Filled.PlayArrow) { left = 60; count = 0; finished = false; running = true }
                    else SoftButton("Остановить", P.c.danger) { running = false; left = 60 }
                    if (finished) { Spacer(Modifier.height(10.dp)); Text(verdict(count), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center) }
                }
            }
        }
        item { Expandable("Частые слова-паразиты и советы", color = gc.main) {
            Text(SpeechContent.fillerWords.joinToString(" · "), style = MaterialTheme.typography.bodyLarge, color = gc.main)
            Spacer(Modifier.height(8.dp)); SpeechContent.fillerTips.forEach { Bullet(it, gc.main) } } }
        val hist = data.filler.sortedByDescending { it.at }
        if (hist.isNotEmpty()) {
            item { SectionTitle("История") }
            item {
                AppCard {
                    val last = hist.take(14).reversed()
                    BarChart(last.map { it.count.toFloat() }, last.map { Dates.short(Dates.dayOf(it.at)).substringBefore(" ") }, gc.main, height = 110.dp)
                    Spacer(Modifier.height(8.dp))
                    Text("Меньше столбик — лучше. Среднее за последние 7: %.1f".format(hist.take(7).map { it.count }.average()), style = MaterialTheme.typography.labelMedium)
                }
            }
            hist.take(30).forEach { h -> item(key = "f" + h.id) {
                Row(Modifier.fillMaxWidth().clip(SmallShape).background(P.c.surface).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text(h.topic, style = MaterialTheme.typography.titleMedium); Text(Dates.short(Dates.dayOf(h.at)), style = MaterialTheme.typography.labelMedium, color = P.c.textFaint) }
                    Text(h.count.toString(), style = MaterialTheme.typography.headlineSmall, color = gc.main)
                }
            } }
        }
    }
}

private fun verdict(n: Int) = when {
    n == 0 -> "Идеально! Ни одного паразита 👏"
    n <= 3 -> "Отлично: $n. Почти чистая речь."
    n <= 8 -> "Хорошо: $n. Заменяй паразиты паузой."
    else -> "$n — есть над чем поработать. Говори медленнее и делай паузы."
}
