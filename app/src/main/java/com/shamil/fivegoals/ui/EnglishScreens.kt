package com.shamil.fivegoals.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shamil.fivegoals.content.EnglishContent
import com.shamil.fivegoals.content.Word
import com.shamil.fivegoals.data.AppData
import com.shamil.fivegoals.data.Goal
import com.shamil.fivegoals.logic.EnglishCourse
import kotlinx.coroutines.delay
import kotlin.random.Random

@Composable
fun EnglishRouter(route: Route, data: AppData, env: Env, today: Long, nav: Nav) {
    val gc = goalColors(Goal.ENGLISH, P.c.dark)
    val back = { nav.pop() }
    val words = env.words
    val total = EnglishCourse.lessonCount(words.size.coerceAtLeast(1))
    val unlocked = EnglishCourse.unlocked(data.enStartDay, today, total)
    when (route.name) {
        "lessons" -> SubScreen("Уроки · 1000 слов", gc.main, back, "Открыто $unlocked из $total · новый урок каждый день") {
            (1..total).forEach { n -> item(key = "l$n") {
                val open = n <= unlocked
                val done = n in data.enLessonsDone
                val range = EnglishCourse.wordsOf(n, words.size)
                val preview = words.filter { it.n in range }.take(4).joinToString(", ") { it.word }
                AppCard(onClick = if (open) ({ nav.push(Route(Goal.ENGLISH, "lesson", n.toString())) }) else null, padding = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(44.dp).clip(CircleShape).background(if (done) gc.main else if (open) gc.main.copy(alpha = 0.15f) else P.c.surface2), contentAlignment = Alignment.Center) {
                            if (done) Icon(Icons.Filled.Check, null, tint = Color.White) else if (!open) Icon(Icons.Filled.Lock, null, tint = P.c.textFaint, modifier = Modifier.size(18.dp))
                            else Text("$n", style = MaterialTheme.typography.labelLarge, color = gc.main)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Урок $n · слова ${range.first}–${range.last}", style = MaterialTheme.typography.titleMedium, color = if (open) P.c.text else P.c.textFaint)
                            Text(if (open) "$preview…" else "Откроется через " + com.shamil.fivegoals.logic.Dates.days(n - unlocked), style = MaterialTheme.typography.labelMedium, color = P.c.textFaint)
                        }
                        data.enTests[n]?.let { Text("$it%", style = MaterialTheme.typography.labelLarge, color = gc.main) }
                    }
                }
            } }
        }
        "lesson" -> LessonScreen(route.arg.toInt(), data, env, today, nav, gc)
        "test" -> TestScreen(route.arg.toInt(), data, env, today, nav, gc)
        "review" -> ReviewScreen(data, env, today, gc, back)
        "recorder" -> {
            val n = (data.enLessonsDone.maxOrNull() ?: 0).coerceAtLeast(1).coerceAtMost(unlocked)
            val range = EnglishCourse.wordsOf(n, words.size)
            SubScreen("Читаю вслух", gc.main, back, "Послушай → прочитай → запиши → сравни") {
                item { Banner("Нажми 🔊, чтобы услышать произношение (офлайн-голос Android). Затем запиши, как читаешь ты, и сравни.", gc.main) }
                if (env.ttsMissing) item { Banner("На телефоне не установлен английский голос. Настройки → Система → Язык → Синтез речи → Установить голосовые данные → English (US).", P.c.gold, Icons.Filled.WarningAmber) }
                item { SectionTitle("Предложения урока $n") }
                words.filter { it.n in range }.forEach { w -> item(key = "rs" + w.n) {
                    AppCard(padding = 14.dp) { Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { Text(w.example, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium)); Text(w.exampleRu, style = MaterialTheme.typography.labelMedium, color = P.c.textFaint) }
                        IconButton(onClick = { env.speak(w.example) }) { Icon(Icons.AutoMirrored.Filled.VolumeUp, "Слушать", tint = gc.main) }
                    } }
                } }
                item { SectionTitle("Моя запись") }
                recorderItems(data, env, "english", gc)
            }
        }
        "listen" -> ListeningScreen(data, env, today, gc, back)
        "grammar" -> SubScreen("Грамматика", gc.main, back, "Коротко и с примерами") {
            EnglishContent.grammar.forEach { g -> item(key = g.id) {
                Expandable(g.title, g.summary, gc.main) {
                    g.rules.forEach { Bullet(it, gc.main) }
                    Spacer(Modifier.height(8.dp))
                    g.examples.forEach { (en, ru) -> Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { Text(en, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium)); Text(ru, style = MaterialTheme.typography.labelMedium, color = P.c.textFaint) }
                        IconButton(onClick = { env.speak(en) }) { Icon(Icons.AutoMirrored.Filled.VolumeUp, "Слушать", tint = gc.main) }
                    } }
                }
            } }
            item { Text(EnglishContent.grammarSource, style = MaterialTheme.typography.labelMedium, color = P.c.textFaint) }
        }
        "about" -> SubScreen("Источники и план", gc.main, back) {
            listOf(EnglishContent.SOURCE_WORDS, EnglishContent.SOURCE_IPA, EnglishContent.SOURCE_EXAMPLES, EnglishContent.SOURCE_TRANSLATIONS, EnglishContent.grammarSource).forEach { s -> item { AppCard(padding = 14.dp) { Text(s, style = MaterialTheme.typography.bodyMedium) } } }
            item { Banner(EnglishContent.PLAN_3000, gc.main, Icons.Filled.Flag) }
        }
        else -> {
            val learned = EnglishCourse.learnedCount(data.enWords)
            val due = EnglishCourse.dueWords(data.enWords, today).size
            GoalHome(Goal.ENGLISH, data, env, today, nav, extra = "Выучено $learned из 1000 · на повтор сегодня: $due",
                top = {
                    AppCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ProgressRing(learned / 1000f, gc.main, size = 84.dp, stroke = 9.dp) { Text("$learned", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)) }
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Прогресс до 1000 слов", style = MaterialTheme.typography.titleMedium)
                                Text("Урок $unlocked из $total открыт · закреплено надолго: ${EnglishCourse.masteredCount(data.enWords)}", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            BigButton("Урок $unlocked", gc.main, Modifier.weight(1f), Icons.Filled.PlayArrow) { nav.push(Route(Goal.ENGLISH, "lesson", unlocked.toString())) }
                            BigButton("Повтор · $due", if (due > 0) gc.deep else P.c.surface2, Modifier.weight(1f), Icons.Filled.Replay) { nav.push(Route(Goal.ENGLISH, "review")) }
                        }
                    }
                },
                tiles = listOf(
                    { m -> Tile("Все уроки", "$total уроков по 12 слов", Icons.Filled.MenuBook, gc.main, m) { nav.push(Route(Goal.ENGLISH, "lessons")) } },
                    { m -> Tile("Повторение", "1 день → неделя → месяц", Icons.Filled.Replay, gc.main, m) { nav.push(Route(Goal.ENGLISH, "review")) } },
                    { m -> Tile("Читаю вслух", "Диктофон + произношение", Icons.Filled.Mic, gc.main, m) { nav.push(Route(Goal.ENGLISH, "recorder")) } },
                    { m -> Tile("Аудирование 15 мин", "Что слушать и как", Icons.Filled.Headphones, gc.main, m) { nav.push(Route(Goal.ENGLISH, "listen")) } },
                    { m -> Tile("Грамматика", "${EnglishContent.grammar.size} коротких уроков", Icons.Filled.Spellcheck, gc.main, m) { nav.push(Route(Goal.ENGLISH, "grammar")) } },
                    { m -> Tile("Источники и план", "NGSL · Tatoeba · до 3000 слов", Icons.Filled.Info, gc.main, m) { nav.push(Route(Goal.ENGLISH, "about")) } },
                ))
        }
    }
}

@Composable
private fun WordCard(w: Word, data: AppData, env: Env, today: Long, gc: GoalColors) {
    val st = data.enWords[w.n]
    val uri = LocalUriHandler.current
    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(w.word, style = MaterialTheme.typography.headlineMedium.copy(fontSize = 30.sp))
                Text(w.ipa, style = MaterialTheme.typography.bodyLarge, color = gc.main)
            }
            Box(Modifier.size(50.dp).clip(CircleShape).background(gc.main.copy(alpha = 0.15f)).clickable { env.speak(w.word) }, contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Filled.VolumeUp, "Произношение", tint = gc.main)
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(w.ru, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(10.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(P.c.surface2).clickable { env.speak(w.example) }.padding(12.dp)) {
            Text(w.example, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium))
            Text(w.exampleRu, style = MaterialTheme.typography.bodyMedium)
            Text("Tatoeba #${w.tatoebaId} · нажми, чтобы послушать", style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp), color = P.c.textFaint, modifier = Modifier.clickable { runCatching { uri.openUri(w.tatoebaUrl) } })
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val knownSel = st != null && st.misses == 0
            val unknownSel = st != null && st.misses > 0 && st.stage <= 1
            Box(Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(14.dp)).background(if (unknownSel) P.c.danger else P.c.danger.copy(alpha = 0.12f)).clickable { env.update { d -> d.copy(enWords = d.enWords + (w.n to EnglishCourse.unknown(d.enWords[w.n], today))) } }, contentAlignment = Alignment.Center) {
                Text("Не знаю", style = MaterialTheme.typography.labelLarge, color = if (unknownSel) Color.White else P.c.danger)
            }
            Box(Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(14.dp)).background(if (knownSel) gc.main else gc.main.copy(alpha = 0.12f)).clickable { env.update { d -> if (d.enWords[w.n] != null && d.enWords[w.n]!!.misses == 0) d else d.copy(enWords = d.enWords + (w.n to com.shamil.fivegoals.data.WordState(1, today + 1, 0))) } }, contentAlignment = Alignment.Center) {
                Text("Знаю", style = MaterialTheme.typography.labelLarge, color = if (knownSel) Color.White else gc.main)
            }
        }
    }
}

@Composable
private fun LessonScreen(n: Int, data: AppData, env: Env, today: Long, nav: Nav, gc: GoalColors) {
    val words = env.words.filter { it.n in EnglishCourse.wordsOf(n, env.words.size) }
    LaunchedEffect(n) { if (data.enStartDay == null) env.update { it.copy(enStartDay = today) } }
    SubScreen("Урок $n", gc.main, { nav.pop() }, "${words.size} слов · отметь «Знаю» или «Не знаю»") {
        if (env.ttsMissing) item { Banner("Для озвучки установи английский голос: Настройки → Система → Язык → Синтез речи.", P.c.gold, Icons.Filled.WarningAmber) }
        words.forEach { w -> item(key = "w" + w.n) { WordCard(w, data, env, today, gc) } }
        item {
            val done = n in data.enLessonsDone
            BigButton(if (done) "Урок пройден ✓ — пройти тест" else "Завершить урок и пройти тест", gc.main, icon = Icons.Filled.Quiz) {
                env.update { d ->
                    var m = d.enWords
                    words.forEach { w -> if (m[w.n] == null) m = m + (w.n to com.shamil.fivegoals.data.WordState(1, today + 1, 0)) }
                    d.copy(enWords = m, enLessonsDone = d.enLessonsDone + n, enStartDay = d.enStartDay ?: today).markDone(today, "en.lesson")
                }
                nav.push(Route(Goal.ENGLISH, "test", n.toString()))
            }
        }
        item { Text("Слова из урока вернутся на повторение завтра, затем через неделю и через месяц.", style = MaterialTheme.typography.labelMedium, color = P.c.textFaint) }
    }
}

data class Question(val prompt: String, val hint: String, val options: List<String>, val answer: Int, val speak: String)

fun buildTest(lesson: List<Word>, all: List<Word>, seed: Int): List<Question> {
    val r = Random(seed)
    val qs = mutableListOf<Question>()
    lesson.forEach { w ->
        val wrong = (all - w).filter { it.ru != w.ru }.shuffled(r).take(3).map { it.ru }
        val opts = (wrong + w.ru).shuffled(r)
        qs += Question(w.word, "Выбери перевод", opts, opts.indexOf(w.ru), w.word)
    }
    lesson.shuffled(r).take(6).forEach { w ->
        val wrong = (lesson - w).map { it.form.lowercase() }.filter { it != w.form.lowercase() }.distinct().shuffled(r).take(3)
        val opts = (wrong + w.form.lowercase()).shuffled(r)
        qs += Question(EnglishCourse.blank(w.example, w.form), "Вставь слово · " + w.exampleRu, opts, opts.indexOf(w.form.lowercase()), w.example)
    }
    return qs
}

@Composable
private fun TestScreen(n: Int, data: AppData, env: Env, today: Long, nav: Nav, gc: GoalColors) {
    val lesson = env.words.filter { it.n in EnglishCourse.wordsOf(n, env.words.size) }
    val qs = remember(n) { buildTest(lesson, env.words, n * 31 + today.toInt()) }
    var idx by rememberSaveable { mutableIntStateOf(0) }
    var correct by rememberSaveable { mutableIntStateOf(0) }
    var chosen by rememberSaveable { mutableIntStateOf(-1) }
    SubScreen("Тест · урок $n", gc.main, { nav.pop() }, if (idx < qs.size) "Вопрос ${idx + 1} из ${qs.size}" else "Готово") {
        item { LinearBar(idx / qs.size.toFloat(), gc.main) }
        if (idx < qs.size) {
            val q = qs[idx]
            item {
                AppCard(padding = 22.dp) {
                    Text(q.hint, style = MaterialTheme.typography.labelMedium, color = gc.main)
                    Spacer(Modifier.height(8.dp))
                    Text(q.prompt, style = if (q.prompt.length < 20) MaterialTheme.typography.displaySmall else MaterialTheme.typography.headlineSmall)
                }
            }
            q.options.forEachIndexed { i, o -> item(key = "o$idx-$i") {
                val state = when { chosen < 0 -> 0; i == q.answer -> 1; i == chosen -> 2; else -> 0 }
                val bg = when (state) { 1 -> gc.main; 2 -> P.c.danger; else -> P.c.surface }
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(bg).border(1.dp, P.c.outline, RoundedCornerShape(18.dp)).clickable(enabled = chosen < 0) {
                    chosen = i; if (i == q.answer) correct++; env.speak(q.speak)
                }.padding(18.dp)) { Text(o, style = MaterialTheme.typography.titleMedium, color = if (state != 0) Color.White else P.c.text) }
            } }
            if (chosen >= 0) item { BigButton(if (idx == qs.size - 1) "Результат" else "Дальше", gc.main) {
                chosen = -1; idx++
                if (idx == qs.size) { val score = EnglishCourse.testScore(correct, qs.size); env.update { d -> d.copy(enTests = d.enTests + (n to maxOf(score, d.enTests[n] ?: 0))).markDone(today, "en.test") } }
            } }
        } else {
            item {
                val score = EnglishCourse.testScore(correct, qs.size)
                AppCard(padding = 24.dp) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        ProgressRing(score / 100f, gc.main, size = 140.dp, stroke = 12.dp) { Text("$score%", style = MaterialTheme.typography.displaySmall) }
                        Spacer(Modifier.height(12.dp))
                        Text("Правильно $correct из ${qs.size}", style = MaterialTheme.typography.titleLarge)
                        Text(if (score >= 80) "Отлично! Слова закреплены." else "Повтори карточки урока и пройди тест ещё раз.", style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(16.dp))
                        BigButton("Пройти заново", gc.main, icon = Icons.Filled.Replay) { idx = 0; correct = 0; chosen = -1 }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReviewScreen(data: AppData, env: Env, today: Long, gc: GoalColors, back: () -> Unit) {
    val dueNums = remember(today) { EnglishCourse.dueWords(data.enWords, today) }
    var pos by rememberSaveable { mutableIntStateOf(0) }
    var reveal by rememberSaveable { mutableStateOf(false) }
    val byN = remember(env.words) { env.words.associateBy { it.n } }
    SubScreen("Повторение", gc.main, back, "Сегодня: ${dueNums.size} слов") {
        if (dueNums.isEmpty() || pos >= dueNums.size) {
            item { AppCard(padding = 24.dp) {
                Text(if (dueNums.isEmpty()) "На сегодня повторять нечего 🎉" else "Повторение закончено! 🎉", style = MaterialTheme.typography.titleLarge)
                Text("Пройди новый урок — его слова вернутся завтра, через неделю и через месяц.", style = MaterialTheme.typography.bodyMedium)
            } }
            if (dueNums.isNotEmpty()) item { LaunchedEffect(Unit) { env.update { it.markDone(today, "en.review") } } }
        } else {
            val w = byN[dueNums[pos]]
            item { LinearBar(pos / dueNums.size.toFloat(), gc.main) }
            if (w != null) item {
                AppCard(padding = 24.dp, onClick = { reveal = true; env.speak(w.word) }) {
                    Column(Modifier.fillMaxWidth().heightIn(min = 220.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Text(w.word, style = MaterialTheme.typography.displaySmall)
                        Text(w.ipa, style = MaterialTheme.typography.bodyLarge, color = gc.main)
                        Spacer(Modifier.height(14.dp))
                        AnimatedContent(reveal, label = "reveal") { r ->
                            if (r) Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(w.ru, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                                Spacer(Modifier.height(8.dp))
                                Text(w.example, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                                Text(w.exampleRu, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                            } else Text("Вспомни перевод и нажми на карточку", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            if (w != null && reveal) item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BigButton("Не знаю", P.c.danger, Modifier.weight(1f)) { env.update { d -> d.copy(enWords = d.enWords + (w.n to EnglishCourse.unknown(d.enWords[w.n], today))) }; pos++; reveal = false }
                    BigButton("Знаю", gc.main, Modifier.weight(1f)) { env.update { d -> d.copy(enWords = d.enWords + (w.n to EnglishCourse.known(d.enWords[w.n], today))) }; pos++; reveal = false }
                }
            }
        }
    }
}

@Composable
private fun ListeningScreen(data: AppData, env: Env, today: Long, gc: GoalColors, back: () -> Unit) {
    var left by rememberSaveable { mutableIntStateOf(15 * 60) }
    var running by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(running) {
        while (running && left > 0) { delay(1000); left-- }
        if (running && left == 0) { running = false; env.update { it.markDone(today, "en.listen") } }
    }
    SubScreen("Аудирование · 15 минут", gc.main, back, "Каждый день, лучше в одно время") {
        item {
            AppCard(padding = 22.dp) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    ProgressRing(left / 900f, gc.main, size = 150.dp, stroke = 12.dp) { Text("%d:%02d".format(left / 60, left % 60), style = MaterialTheme.typography.displaySmall) }
                    Spacer(Modifier.height(16.dp))
                    if (left == 0) Text("Практика засчитана ✓", style = MaterialTheme.typography.titleMedium, color = gc.main)
                    else BigButton(if (running) "Пауза" else "Старт таймера", gc.main, icon = if (running) Icons.Filled.Pause else Icons.Filled.PlayArrow) { running = !running }
                    if (left != 15 * 60) { Spacer(Modifier.height(8.dp)); SoftButton("Сбросить", gc.main) { running = false; left = 15 * 60 } }
                }
            }
        }
        item { AppCard { Text("План на 15 минут", style = MaterialTheme.typography.titleMedium, color = gc.main); EnglishContent.listeningTips.forEach { Bullet(it, gc.main) } } }
        item { AppCard { Text("Где брать материал", style = MaterialTheme.typography.titleMedium, color = gc.main); EnglishContent.listeningWhere.forEach { Bullet(it, gc.main) } } }
    }
}
