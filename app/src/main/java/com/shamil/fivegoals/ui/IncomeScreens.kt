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
import com.shamil.fivegoals.content.IncomeContent
import com.shamil.fivegoals.data.AppData
import com.shamil.fivegoals.data.Client
import com.shamil.fivegoals.data.ClientStatus
import com.shamil.fivegoals.data.Goal
import com.shamil.fivegoals.data.IdeaNote
import com.shamil.fivegoals.data.Income
import com.shamil.fivegoals.logic.Dates
import com.shamil.fivegoals.logic.Money
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun IncomeRouter(route: Route, data: AppData, env: Env, today: Long, nav: Nav) {
    val gc = goalColors(Goal.INCOME, P.c.dark)
    val back = { nav.pop() }
    val cur = data.settings.currency
    when (route.name) {
        "clients" -> ClientsScreen(data, env, today, gc, back)
        "incomes" -> IncomesScreen(data, env, today, gc, back)
        "lessons" -> SubScreen("Вайб-кодинг", gc.main, back, "Уроки и шпаргалки") {
            IncomeContent.lessons.forEach { l -> item(key = l.id) {
                Expandable(l.title, l.summary, gc.main) {
                    l.steps.forEach { Bullet(it, gc.main) }
                    if (l.example.isNotEmpty()) { Spacer(Modifier.height(8.dp)); Banner(l.example, gc.main, Icons.Filled.Lightbulb) }
                }
            } }
            item { SectionTitle("Шпаргалки") }
            IncomeContent.cheatSheets.forEach { c -> item(key = c.title) { AppCard { Text(c.title, style = MaterialTheme.typography.titleMedium, color = gc.main); c.items.forEach { Bullet(it) } } } }
        }
        "prompts" -> {
            var cat by rememberSaveable { mutableIntStateOf(0) }
            val cats = IncomeContent.prompts.map { it.category }.distinct()
            SubScreen("Шаблоны промптов", gc.main, back, "Замени [скобки] на свои данные") {
                item { ChipRow(cats, cat, gc.main) { cat = it } }
                IncomeContent.prompts.filter { it.category == cats[cat] }.forEach { p -> item(key = p.id) {
                    AppCard { Text(p.title, style = MaterialTheme.typography.titleMedium); Spacer(Modifier.height(6.dp)); Text(p.text, style = MaterialTheme.typography.bodyMedium); Spacer(Modifier.height(10.dp)); CopyButton(p.text, gc.main) }
                } }
            }
        }
        "ideas" -> IdeasScreen(data, env, gc, back)
        "posts" -> SubScreen("Посты и продвижение", gc.main, back) {
            item { SectionTitle("Шаблоны постов для Telegram") }
            IncomeContent.postTemplates.forEach { p -> item(key = p.id) {
                Expandable(p.title, color = gc.main) { Text(p.text, style = MaterialTheme.typography.bodyLarge); Spacer(Modifier.height(10.dp)); CopyButton(p.text, gc.main) }
            } }
            item { SectionTitle("Каналы продвижения") }
            IncomeContent.channels.forEach { c -> item(key = c.name) { AppCard(padding = 14.dp) { Text(c.name, style = MaterialTheme.typography.titleMedium, color = gc.main); Text(c.how, style = MaterialTheme.typography.bodyMedium) } } }
        }
        else -> {
            val ym = YearMonth.from(LocalDate.ofEpochDay(today))
            val month = Money.monthTotals(data.incomes, ym, 1).first().second
            GoalHome(Goal.INCOME, data, env, today, nav, extra = "Доход за ${Money.monthName(ym)}: ${Money.format(month, cur)}",
                tiles = listOf(
                    { m -> Tile("Клиенты", "${data.clients.count { it.status != ClientStatus.PAID }} в работе/сданы", Icons.Filled.People, gc.main, m) { nav.push(Route(Goal.INCOME, "clients")) } },
                    { m -> Tile("Доходы", Money.format(month, cur) + " в этом месяце", Icons.Filled.Payments, gc.main, m) { nav.push(Route(Goal.INCOME, "incomes")) } },
                    { m -> Tile("Вайб-кодинг", "${IncomeContent.lessons.size} уроков и шпаргалки", Icons.Filled.School, gc.main, m) { nav.push(Route(Goal.INCOME, "lessons")) } },
                    { m -> Tile("Промпты", "${IncomeContent.prompts.size} шаблонов: приложения, боты, игры", Icons.Filled.AutoAwesome, gc.main, m) { nav.push(Route(Goal.INCOME, "prompts")) } },
                    { m -> Tile("Идеи", "Вопросы заказчику и заметки", Icons.Filled.Lightbulb, gc.main, m) { nav.push(Route(Goal.INCOME, "ideas")) } },
                    { m -> Tile("Посты и продвижение", "Шаблоны и каналы", Icons.Filled.Campaign, gc.main, m) { nav.push(Route(Goal.INCOME, "posts")) } },
                ))
        }
    }
}

@Composable
private fun ClientsScreen(data: AppData, env: Env, today: Long, gc: GoalColors, back: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var order by rememberSaveable { mutableStateOf("") }
    var amount by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableIntStateOf(0) }
    val cur = data.settings.currency
    SubScreen("Клиенты", gc.main, back, "Оплаченные заказы автоматически попадают в доходы") {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ClientStatus.entries.forEach { st -> StatPill(data.clients.count { it.status == st }.toString(), st.title, gc.main, Modifier.weight(1f)) }
            }
        }
        item {
            Expandable("Новый клиент", color = gc.main, initiallyOpen = data.clients.isEmpty()) {
                Field(name, { name = it }, "Имя клиента"); Spacer(Modifier.height(8.dp))
                Field(order, { order = it }, "Что заказал"); Spacer(Modifier.height(8.dp))
                Field(amount, { amount = it }, "Сумма, $cur", number = true); Spacer(Modifier.height(10.dp))
                BigButton("Добавить", gc.main, icon = Icons.Filled.PersonAdd) {
                    if (name.isBlank()) { env.message("Введите имя клиента"); return@BigButton }
                    val a = amount.replace(',', '.').replace(" ", "").toDoubleOrNull() ?: 0.0
                    env.update { d -> d.withId { id -> copy(clients = clients + Client(id, name.trim(), order.trim(), a, ClientStatus.IN_WORK, today)) } }
                    name = ""; order = ""; amount = ""
                }
            }
        }
        item { ChipRow(listOf("Все") + ClientStatus.entries.map { it.title }, filter, gc.main) { filter = it } }
        val list = data.clients.filter { filter == 0 || it.status == ClientStatus.entries[filter - 1] }.sortedByDescending { it.id }
        list.forEach { c -> item(key = "c" + c.id) {
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(c.name, style = MaterialTheme.typography.titleMedium)
                        if (c.order.isNotBlank()) Text(c.order, style = MaterialTheme.typography.bodyMedium)
                    }
                    Text(Money.format(c.amount, cur), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = gc.main)
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    ClientStatus.entries.forEach { st -> Chip(st.title, c.status == st, gc.main) { env.update { d -> setStatus(d, c.id, st, today) } } }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { env.update { d -> d.copy(clients = d.clients.filter { it.id != c.id }) } }) { Icon(Icons.Filled.DeleteOutline, "Удалить", tint = P.c.textFaint) }
                }
            }
        } }
    }
}

/** При статусе «Оплачен» сумма клиента один раз добавляется в доходы; при отмене статуса — убирается. */
fun setStatus(d: AppData, clientId: Long, st: ClientStatus, today: Long): AppData {
    val c = d.clients.firstOrNull { it.id == clientId } ?: return d
    var n = d.copy(clients = d.clients.map { if (it.id == clientId) it.copy(status = st) else it })
    val has = n.incomes.any { it.clientId == clientId }
    if (st == ClientStatus.PAID && !has && c.amount > 0) n = n.withId { id -> copy(incomes = incomes + Income(id, today, c.amount, "${c.name}: ${c.order}".trimEnd(':', ' '), clientId)) }
    if (st != ClientStatus.PAID && has) n = n.copy(incomes = n.incomes.filter { it.clientId != clientId })
    return n
}

@Composable
private fun IncomesScreen(data: AppData, env: Env, today: Long, gc: GoalColors, back: () -> Unit) {
    val cur = data.settings.currency
    val ym = YearMonth.from(LocalDate.ofEpochDay(today))
    val totals = Money.monthTotals(data.incomes, ym, 6)
    var amount by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    SubScreen("Доходы", gc.main, back, "Сумма по месяцам") {
        item {
            AppCard {
                Text("ЭТОТ МЕСЯЦ", style = MaterialTheme.typography.labelMedium, color = gc.main)
                Text(Money.format(totals.last().second, cur), style = MaterialTheme.typography.displaySmall)
                Text("Всего за полгода: " + Money.format(totals.sumOf { it.second }, cur), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(14.dp))
                BarChart(totals.map { it.second.toFloat() }, totals.map { Money.monthName(it.first) }, gc.main, height = 140.dp)
            }
        }
        item {
            Expandable("Добавить доход", color = gc.main) {
                Field(amount, { amount = it }, "Сумма, $cur", number = true); Spacer(Modifier.height(8.dp))
                Field(note, { note = it }, "За что (шортс, бот, монтаж…)"); Spacer(Modifier.height(10.dp))
                BigButton("Сохранить", gc.main, icon = Icons.Filled.Save) {
                    val a = amount.replace(',', '.').replace(" ", "").toDoubleOrNull()
                    if (a == null || a <= 0) { env.message("Введите сумму числом"); return@BigButton }
                    env.update { d -> d.withId { id -> copy(incomes = incomes + Income(id, today, a, note.trim())) } }
                    amount = ""; note = ""
                }
            }
        }
        val list = data.incomes.sortedByDescending { it.day * 100000 + it.id }
        list.groupBy { YearMonth.from(LocalDate.ofEpochDay(it.day)) }.forEach { (m, items) ->
            item { SectionTitle("${Money.monthName(m)} ${m.year} · " + Money.format(items.sumOf { it.amount }, cur)) }
            items.forEach { i -> item(key = "i" + i.id) {
                AppCard(padding = 14.dp) { Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text(i.note.ifBlank { "Доход" }, style = MaterialTheme.typography.titleMedium); Text(Dates.short(i.day), style = MaterialTheme.typography.labelMedium, color = P.c.textFaint) }
                    Text("+" + Money.format(i.amount, cur), style = MaterialTheme.typography.titleMedium, color = gc.main)
                    IconButton(onClick = { env.update { d -> d.copy(incomes = d.incomes.filter { it.id != i.id }) } }) { Icon(Icons.Filled.DeleteOutline, "Удалить", tint = P.c.textFaint) }
                } }
            } }
        }
    }
}

@Composable
private fun IdeasScreen(data: AppData, env: Env, gc: GoalColors, back: () -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    SubScreen("Идеи", gc.main, back, "Ищи идеи в чужих проблемах") {
        item { AppCard { Text("Где искать идеи", style = MaterialTheme.typography.titleMedium, color = gc.main); IncomeContent.ideaTips.forEach { Bullet(it, gc.main) } } }
        item { SectionTitle("Чек-лист вопросов заказчику") }
        IncomeContent.clientQuestions.forEachIndexed { i, q -> item(key = "q$i") {
            val id = "q$i"
            CheckRow(q, "", id in data.questionChecks, gc.main) { env.update { d -> d.copy(questionChecks = if (id in d.questionChecks) d.questionChecks - id else d.questionChecks + id) } }
        } }
        item { SoftButton("Сбросить чек-лист для нового клиента", gc.main, icon = Icons.Filled.Refresh) { env.update { it.copy(questionChecks = emptySet()) } } }
        item { SectionTitle("Мои идеи") }
        item {
            AppCard {
                Field(text, { text = it }, "Идея: чья проблема и как её решить", singleLine = false)
                Spacer(Modifier.height(10.dp))
                BigButton("Записать идею", gc.main, icon = Icons.Filled.Add) {
                    if (text.isNotBlank()) { val t = text.trim(); env.update { d -> d.withId { id -> copy(ideas = ideas + IdeaNote(id, System.currentTimeMillis(), t)) } }; text = "" }
                }
            }
        }
        data.ideas.sortedByDescending { it.at }.forEach { n -> item(key = "n" + n.id) {
            AppCard(padding = 14.dp) { Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) { Text(n.text, style = MaterialTheme.typography.bodyLarge); Text(Dates.short(Dates.dayOf(n.at)), style = MaterialTheme.typography.labelMedium, color = P.c.textFaint) }
                IconButton(onClick = { env.update { d -> d.copy(ideas = d.ideas.filter { it.id != n.id }) } }) { Icon(Icons.Filled.DeleteOutline, "Удалить", tint = P.c.textFaint) }
            } }
        } }
    }
}
