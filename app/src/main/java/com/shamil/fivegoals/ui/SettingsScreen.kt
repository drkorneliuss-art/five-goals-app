package com.shamil.fivegoals.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.shamil.fivegoals.content.EnglishContent
import com.shamil.fivegoals.data.AppData
import com.shamil.fivegoals.data.Goal
import com.shamil.fivegoals.data.ThemeMode

@Composable
fun SettingsScreen(data: AppData, env: Env) {
    val s = data.settings
    val accent = goalColors(Goal.SPEECH, P.c.dark).main
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(18.dp, 14.dp, 18.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Настройки", style = MaterialTheme.typography.headlineMedium) }
        item { AppCard {
            Text("Тема", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            ChipRow(ThemeMode.entries.map { it.title }, s.theme.ordinal, accent) { i -> env.update { d -> d.copy(settings = d.settings.copy(theme = ThemeMode.entries[i])) } }
        } }
        item { SectionTitle("Напоминания") }
        if (!env.notificationsAllowed) item { Banner("Уведомления выключены — напоминания не придут.", P.c.gold, Icons.Filled.NotificationsOff); Spacer(Modifier.height(6.dp)); SoftButton("Разрешить уведомления", accent) { env.requestNotifications() } }
        if (!env.exactAlarms) item { Banner("Точные будильники не разрешены: напоминание может прийти с опозданием до 10 минут.", P.c.gold, Icons.Filled.Alarm); Spacer(Modifier.height(6.dp)); SoftButton("Разрешить точное время", accent) { env.openExactAlarmSettings() } }
        Goal.entries.forEach { g -> item(key = "r" + g.key) {
            val r = s.reminders[g] ?: com.shamil.fivegoals.data.Reminder()
            val gc = goalColors(g, P.c.dark)
            AppCard(padding = 14.dp) { Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(goalIcon(g), null, tint = gc.main)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f).clickable { env.pickTime(g) }) {
                    Text(g.title, style = MaterialTheme.typography.titleMedium)
                    Text("%02d:%02d · нажми, чтобы изменить".format(r.hour, r.minute), style = MaterialTheme.typography.labelMedium, color = if (r.enabled) gc.main else P.c.textFaint)
                }
                Switch(checked = r.enabled, onCheckedChange = { on ->
                    if (on) env.requestNotifications()
                    env.update { d -> d.copy(settings = d.settings.copy(reminders = d.settings.reminders + (g to r.copy(enabled = on)))) }
                }, colors = SwitchDefaults.colors(checkedTrackColor = gc.main))
            } }
        } }
        item { SectionTitle("Серии") }
        item { AppCard {
            Text("День засчитывается при выполнении от", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
            val opts = listOf(50, 60, 80, 100)
            ChipRow(opts.map { "$it%" }, opts.indexOf(s.streakThreshold).coerceAtLeast(0), accent) { i -> env.update { d -> d.copy(settings = d.settings.copy(streakThreshold = opts[i])) } }
        } }
        item { SectionTitle("Фитнес и доход") }
        item { AppCard {
            var start by remember { mutableStateOf(s.startWeight.toString()) }
            var target by remember { mutableStateOf(s.targetWeight.toString()) }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Field(start, { start = it; it.replace(',', '.').toDoubleOrNull()?.takeIf { v -> v in 30.0..300.0 }?.let { v -> env.update { d -> d.copy(settings = d.settings.copy(startWeight = v)) } } }, "Стартовый вес", Modifier.weight(1f), number = true)
                Field(target, { target = it; it.replace(',', '.').toDoubleOrNull()?.takeIf { v -> v in 30.0..300.0 }?.let { v -> env.update { d -> d.copy(settings = d.settings.copy(targetWeight = v)) } } }, "Цель, кг", Modifier.weight(1f), number = true)
            }
            Spacer(Modifier.height(12.dp))
            Text("Валюта доходов", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(6.dp))
            val cur = listOf("₽", "сомони", "$")
            ChipRow(cur, cur.indexOf(s.currency).coerceAtLeast(0), accent) { i -> env.update { d -> d.copy(settings = d.settings.copy(currency = cur[i])) } }
        } }
        item { SectionTitle("Данные") }
        item { AppCard {
            Text("Все данные хранятся только на телефоне. Регистрации и интернета не нужно.", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BigButton("Экспорт JSON", accent, Modifier.weight(1f), Icons.Filled.Upload) { env.exportJson() }
                SoftButton("Импорт", accent, Modifier.weight(1f), Icons.Filled.Download) { env.importJson() }
            }
            Spacer(Modifier.height(8.dp))
            Text("Аудиозаписи диктофона в резервную копию не входят (только отметки, клиенты, вес, слова и т. д.).", style = MaterialTheme.typography.labelMedium, color = P.c.textFaint)
        } }
        item { SectionTitle("О приложении") }
        item { AppCard {
            Text("5 целей · версия 1.0", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            listOf(
                "Вера: Коран (quran.com) и хадисы с указанием степени достоверности (sunnah.com). Сомнительное помечено — сверяйте с имамом.",
                "Хадж: Министерство хаджа и умры КСА (haj.gov.sa) и Минздрав КСА.",
                "Фитнес: ACSM, ВОЗ 2020, NSCA, ISSN. Перед тренировками — консультация врача.",
                EnglishContent.SOURCE_WORDS, EnglishContent.SOURCE_IPA, EnglishContent.SOURCE_EXAMPLES,
            ).forEach { Bullet(it) }
        } }
    }
}
