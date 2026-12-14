package com.shamil.fivegoals.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shamil.fivegoals.content.Dua
import com.shamil.fivegoals.content.FaithContent
import com.shamil.fivegoals.data.AppData
import com.shamil.fivegoals.data.Goal
import com.shamil.fivegoals.logic.DailyPick
import com.shamil.fivegoals.logic.Dates
import com.shamil.fivegoals.logic.DailyTasks
import java.time.LocalDate

@Composable
fun FaithRouter(route: Route, data: AppData, env: Env, today: Long, nav: Nav) {
    val gc = goalColors(Goal.FAITH, P.c.dark)
    val back = { nav.pop() }
    when (route.name) {
        "namaz" -> SubScreen("Как совершать намаз", gc.main, back) {
            item { Banner(FaithContent.namazIntro, P.c.gold, Icons.Filled.WarningAmber) }
            FaithContent.namazSteps.forEach { s -> item(key = s.title) {
                AppCard { Text(s.title, style = MaterialTheme.typography.titleMedium, color = gc.main); Spacer(Modifier.height(4.dp)); Text(s.text, style = MaterialTheme.typography.bodyLarge); Spacer(Modifier.height(8.dp)); SourceLinks(s.sources, gc.main) }
            } }
            item { Expandable("Сунны намаза", color = gc.main) { FaithContent.namazSunnahs.forEach { Bullet(it, gc.main) } } }
            item { Expandable("Частые ошибки", color = P.c.danger) { FaithContent.namazMistakes.forEach { Bullet(it, P.c.danger) } } }
            item { AppCard { Text("Источники", style = MaterialTheme.typography.titleMedium); SourceLinks(FaithContent.namazSources, gc.main) } }
            item { Banner(FaithContent.IMAM_NOTE, gc.main) }
        }
        "duas" -> DuasScreen(data, env, today, gc, back)
        "hajj" -> HajjScreen(data, env, today, gc, back)
        else -> {
            val checked = data.checkedOn(today)
            val fard = DailyTasks.obligatoryPrayers.count { it in checked }
            val pick = DailyPick.pick(FaithContent.duas, { it.id in data.learnedDuas }, today)
            GoalHome(Goal.FAITH, data, env, today, nav, extra = "Фард-намазов сегодня: $fard из 5 · дуа выучено ${data.learnedDuas.size} из ${FaithContent.duas.size}",
                top = { if (pick != null) DuaOfDay(pick, data, env, gc) },
                tiles = listOf(
                    { m -> Tile("Как совершать намаз", "Пошагово, сунны, ошибки", Icons.Filled.MenuBook, gc.main, m) { nav.push(Route(Goal.FAITH, "namaz")) } },
                    { m -> Tile("Дуа и азкары", "${FaithContent.duas.size} текстов с источниками", Icons.Filled.AutoStories, gc.main, m) { nav.push(Route(Goal.FAITH, "duas")) } },
                    { m -> Tile("Подготовка к хаджу", "${data.hajjDone.size} из ${FaithContent.hajjItems.size} пунктов", Icons.Filled.Flight, gc.main, m) { nav.push(Route(Goal.FAITH, "hajj")) } },
                ),
                bottom = { Text(FaithContent.IMAM_NOTE, style = MaterialTheme.typography.labelMedium, color = P.c.textFaint, modifier = Modifier.padding(top = 10.dp)) })
        }
    }
}

@Composable
private fun DuaOfDay(d: Dua, data: AppData, env: Env, gc: GoalColors) {
    AppCard {
        Text("ДУА ДНЯ ДЛЯ ЗАУЧИВАНИЯ", style = MaterialTheme.typography.labelMedium, color = gc.main)
        Text(d.title, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Arabic(d.arabic.substringBefore("\n\n"))
        Spacer(Modifier.height(6.dp))
        Text(d.translit.substringBefore("\n\n"), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), color = gc.main)
        Spacer(Modifier.height(4.dp))
        Text(d.translation.substringBefore("Скажи: «Прибегаю"), style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(10.dp))
        LearnedChip(d, data, env, gc)
    }
}

@Composable
fun Arabic(text: String) {
    Text(text, style = MaterialTheme.typography.headlineSmall.copy(fontSize = 25.sp, lineHeight = 44.sp, textDirection = TextDirection.Rtl), textAlign = TextAlign.Right, modifier = Modifier.fillMaxWidth(), color = P.c.text)
}

@Composable
private fun LearnedChip(d: Dua, data: AppData, env: Env, gc: GoalColors) {
    val learned = d.id in data.learnedDuas
    Chip(if (learned) "✓ Выучено" else "Отметить выученным", learned, gc.main) { env.update { x -> x.copy(learnedDuas = if (learned) x.learnedDuas - d.id else x.learnedDuas + d.id) } }
}

@Composable
private fun DuasScreen(data: AppData, env: Env, today: Long, gc: GoalColors, back: () -> Unit) {
    val cats = listOf("Все") + FaithContent.categories
    var cat by rememberSaveable { mutableIntStateOf(0) }
    SubScreen("Дуа и азкары", gc.main, back, "Выучено ${data.learnedDuas.size} из ${FaithContent.duas.size}") {
        item { ChipRow(cats, cat, gc.main) { cat = it } }
        item { Banner(FaithContent.TRANSLATION_NOTE, gc.main) }
        FaithContent.duas.filter { cat == 0 || it.category == cats[cat] }.forEach { d -> item(key = d.id) {
            Expandable(d.title, d.category + " · " + d.grade, gc.main, trailing = { if (d.id in data.learnedDuas) Icon(Icons.Filled.CheckCircle, null, tint = gc.main, modifier = Modifier.padding(end = 6.dp)) }) {
                if (d.uncertain) { Banner("Сверить с имамом: " + d.note, P.c.gold, Icons.Filled.WarningAmber); Spacer(Modifier.height(10.dp)) }
                Arabic(d.arabic)
                Spacer(Modifier.height(10.dp))
                Text("Транскрипция", style = MaterialTheme.typography.labelMedium, color = gc.main)
                Text(d.translit, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium))
                Spacer(Modifier.height(8.dp))
                Text("Перевод (смысловой)", style = MaterialTheme.typography.labelMedium, color = gc.main)
                Text(d.translation, style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(8.dp))
                Text("Когда читать", style = MaterialTheme.typography.labelMedium, color = gc.main)
                Text(d.whenToRead, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                Text("Достоверность: " + d.grade, style = MaterialTheme.typography.labelLarge, color = if (d.uncertain) P.c.gold else P.c.textDim)
                Spacer(Modifier.height(6.dp))
                SourceLinks(d.sources, gc.main)
                Spacer(Modifier.height(10.dp))
                LearnedChip(d, data, env, gc)
            }
        } }
        item { Banner(FaithContent.IMAM_NOTE, gc.main) }
    }
}

@Composable
private fun HajjScreen(data: AppData, env: Env, today: Long, gc: GoalColors, back: () -> Unit) {
    val hajj = data.settings.hajjDate
    SubScreen("Подготовка к хаджу", gc.main, back, "${data.hajjDone.size} из ${FaithContent.hajjItems.size} пунктов") {
        item { Banner(FaithContent.hajjNote, P.c.gold, Icons.Filled.WarningAmber) }
        item {
            AppCard {
                Text("ДАТА ВЫЕЗДА", style = MaterialTheme.typography.labelMedium, color = gc.main)
                if (hajj == null) Text("Укажи планируемый месяц выезда — появятся сроки для каждого пункта.", style = MaterialTheme.typography.bodyMedium)
                else Text(Dates.full(hajj) + " · через " + Dates.days((hajj - today).toInt().coerceAtLeast(0)), style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SoftButton("−1 мес", gc.main) { env.update { d -> d.copy(settings = d.settings.copy(hajjDate = LocalDate.ofEpochDay(d.settings.hajjDate ?: (today + 365)).minusMonths(1).toEpochDay())) } }
                    SoftButton("+1 мес", gc.main) { env.update { d -> d.copy(settings = d.settings.copy(hajjDate = LocalDate.ofEpochDay(d.settings.hajjDate ?: (today + 300)).plusMonths(1).toEpochDay())) } }
                    if (hajj != null) SoftButton("Сброс", P.c.textFaint) { env.update { d -> d.copy(settings = d.settings.copy(hajjDate = null)) } }
                }
                LinearBar(data.hajjDone.size / FaithContent.hajjItems.size.toFloat(), gc.main, Modifier.padding(top = 14.dp))
            }
        }
        item { Expandable("Обряды хаджа по порядку", "По официальному руководству Минхаджа КСА", gc.main) {
            FaithContent.rites.forEachIndexed { i, r ->
                Row(Modifier.padding(vertical = 6.dp)) {
                    Box(Modifier.size(28.dp).clip(CircleShape).background(gc.main), contentAlignment = Alignment.Center) { Text("${i + 1}", style = MaterialTheme.typography.labelLarge, color = androidx.compose.ui.graphics.Color.White) }
                    Spacer(Modifier.width(12.dp))
                    Column { Text(r.day, style = MaterialTheme.typography.labelMedium, color = gc.main); Text(r.title, style = MaterialTheme.typography.titleMedium); Text(r.text, style = MaterialTheme.typography.bodyMedium) }
                }
            }
            SourceLinks(listOf(com.shamil.fivegoals.content.Source("Минхадж КСА — Руководство по хаджу", "https://haj.gov.sa/en/Awareness-Center/Awareness-Guides/Hajj-Guide")), gc.main)
        } }
        FaithContent.hajjSections.forEach { sec ->
            item { SectionTitle(sec) }
            FaithContent.hajjItems.filter { it.section == sec }.forEach { h -> item(key = h.id) {
                val done = h.id in data.hajjDone
                val deadline = if (hajj != null && h.monthsBefore != null) LocalDate.ofEpochDay(hajj).minusMonths(h.monthsBefore.toLong()).toEpochDay() else null
                val hint = buildString {
                    if (h.detail.isNotEmpty()) append(h.detail)
                    if (h.monthsBefore != null) { if (isNotEmpty()) append("\n"); append(if (h.monthsBefore == 0) "Срок: во время поездки" else "Срок: за ${h.monthsBefore} мес." + (deadline?.let { " — до " + Dates.short(it) + " " + LocalDate.ofEpochDay(it).year + (if (!done && it < today) " ⚠ просрочено" else "") } ?: "")) }
                    h.source?.let { append("\nИсточник: " + it.title) }
                }
                CheckRow(h.title, hint, done, gc.main) { env.update { d -> d.copy(hajjDone = if (done) d.hajjDone - h.id else d.hajjDone + h.id) } }
            } }
        }
        item { SectionTitle("Дуа для поездки") }
        FaithContent.duas.filter { it.category == "Путешествие и хадж" }.forEach { d -> item(key = "hd" + d.id) {
            AppCard(padding = 14.dp) { Text(d.title, style = MaterialTheme.typography.titleMedium); Text(d.whenToRead, style = MaterialTheme.typography.bodyMedium) }
        } }
        item { Text("Полные тексты — в разделе «Дуа и азкары» → «Путешествие и хадж».", style = MaterialTheme.typography.labelMedium, color = P.c.textFaint) }
    }
}
