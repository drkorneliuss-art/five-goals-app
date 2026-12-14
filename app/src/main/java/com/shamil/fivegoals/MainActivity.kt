package com.shamil.fivegoals

import android.Manifest
import android.app.AlarmManager
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings as ASettings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.shamil.fivegoals.audio.Player
import com.shamil.fivegoals.audio.Speaker
import com.shamil.fivegoals.audio.VoiceRecorder
import com.shamil.fivegoals.content.EnglishContent
import com.shamil.fivegoals.data.*
import com.shamil.fivegoals.logic.Dates
import com.shamil.fivegoals.reminders.ReminderScheduler
import com.shamil.fivegoals.ui.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

class MainActivity : ComponentActivity() {
    private lateinit var store: Store
    private lateinit var recorder: VoiceRecorder
    private val player = Player()
    private var speaker: Speaker? = null
    private val snackbar = SnackbarHostState()
    private val nav = Nav()
    private var tab by mutableStateOf(Tab.TODAY)
    private var today by mutableLongStateOf(Dates.today())
    private var pendingKind: String? = null
    private val env = AppEnv()

    private val micPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        val k = pendingKind; pendingKind = null
        if (ok && k != null) env.startRecording(k) else if (!ok) env.message("Без доступа к микрофону запись невозможна")
    }
    private val notifPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { refreshStatus() }
    private val exportDoc = registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri -> uri?.let { doExport(it) } }
    private val importDoc = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let { doImport(it) } }

    inner class AppEnv : Env() {
        override fun startRecording(kind: String) {
            if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                pendingKind = kind; micPermission.launch(Manifest.permission.RECORD_AUDIO); return
            }
            stopPlaying()
            if (recorder.start()) recordingKind = kind else message("Не удалось начать запись")
        }
        override fun stopRecording() {
            val kind = recordingKind ?: "speech"
            recordingKind = null
            val res = recorder.stop() ?: run { message("Запись не сохранилась"); return }
            val day = today
            store.update { d -> d.withId { id -> copy(recordings = recordings + Recording(id, res.first, System.currentTimeMillis(), res.second, kind = kind)) }
                .markDone(day, if (kind == "english") "en.read" else "speech.record") }
        }
        override fun play(r: Recording) {
            val f = File(recorder.dir(), r.file)
            if (!f.exists()) { message("Файл записи не найден"); return }
            playing = r.file
            player.play(f) { playing = null }
        }
        override fun stopPlaying() { player.stop(); playing = null }
        override fun deleteRecording(r: Recording) {
            if (playing == r.file) stopPlaying()
            File(recorder.dir(), r.file).delete()
            store.update { d -> d.copy(recordings = d.recordings.filter { it.id != r.id }) }
        }
        override fun speak(text: String, slow: Boolean) {
            val s = speaker ?: return
            if (s.missingVoice) { ttsMissing = true; message("Установите английский голос в настройках синтеза речи Android"); return }
            if (!s.ready) { message("Голос ещё загружается…"); return }
            s.say(text, slow)
        }
        override fun pickTime(goal: Goal) {
            val r = store.data.value.settings.reminders[goal] ?: Reminder()
            TimePickerDialog(this@MainActivity, { _, h, m ->
                requestNotifications()
                update { d -> d.copy(settings = d.settings.copy(reminders = d.settings.reminders + (goal to Reminder(true, h, m)))) }
                message("Напоминание «${goal.title}» в %02d:%02d".format(h, m))
            }, r.hour, r.minute, true).show()
        }
        override fun exportJson() { exportDoc.launch("5-celey-backup-${java.time.LocalDate.now()}.json") }
        override fun importJson() { importDoc.launch(arrayOf("application/json", "text/plain", "*/*")) }
        override fun requestNotifications() {
            if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
                notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        override fun openExactAlarmSettings() {
            if (Build.VERSION.SDK_INT >= 31) runCatching { startActivity(Intent(ASettings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName"))) }
        }
        override fun message(text: String) { lifecycleScope.launch { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar(text) } }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = Store.get(this)
        recorder = VoiceRecorder(this)
        speaker = Speaker(this)
        env.words = runCatching { EnglishContent.words(this) }.getOrDefault(emptyList())
        env.update = { f ->
            val before = store.data.value.settings.reminders
            store.update(f)
            if (store.data.value.settings.reminders != before) ReminderScheduler.rescheduleAll(applicationContext)
        }
        ReminderScheduler.ensureChannel(this)
        ReminderScheduler.rescheduleAll(applicationContext)
        handleIntent(intent)
        setContent {
            val data by store.data.collectAsStateWithLifecycle()
            val dark = when (data.settings.theme) { ThemeMode.SYSTEM -> isSystemInDarkTheme(); ThemeMode.DARK -> true; ThemeMode.LIGHT -> false }
            DisposableEffect(dark) {
                enableEdgeToEdge(
                    statusBarStyle = if (dark) SystemBarStyle.dark(AColor.TRANSPARENT) else SystemBarStyle.light(AColor.TRANSPARENT, AColor.TRANSPARENT),
                    navigationBarStyle = if (dark) SystemBarStyle.dark(AColor.TRANSPARENT) else SystemBarStyle.light(AColor.TRANSPARENT, AColor.TRANSPARENT))
                onDispose {}
            }
            LaunchedEffect(Unit) { while (true) { delay(30_000); val t = Dates.today(); if (t != today) today = t } }
            FiveGoalsTheme(dark) { FiveGoalsApp(data, env, today, nav, tab, { tab = it }, snackbar) }
        }
    }

    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); handleIntent(intent) }

    private fun handleIntent(i: Intent?) {
        val key = i?.getStringExtra(ReminderScheduler.EXTRA_GOAL) ?: return
        val g = Goal.entries.firstOrNull { it.key == key } ?: return
        nav.stack.clear(); nav.push(Route(g))
    }

    override fun onResume() {
        super.onResume()
        today = Dates.today()
        refreshStatus()
        speaker?.let { if (it.missingVoice) env.ttsMissing = true }
    }

    private fun refreshStatus() {
        env.notificationsAllowed = NotificationManagerCompat.from(this).areNotificationsEnabled()
        env.exactAlarms = ReminderScheduler.canExact(this)
    }

    override fun onStop() {
        super.onStop()
        if (env.recordingKind != null) env.stopRecording()
        env.stopPlaying()
    }

    override fun onDestroy() { super.onDestroy(); speaker?.shutdown() }

    private fun doExport(uri: Uri) = runCatching {
        contentResolver.openOutputStream(uri, "wt")!!.use { it.write(AppJson.encode(store.data.value).toByteArray()) }
    }.onSuccess { env.message("Резервная копия сохранена") }.onFailure { env.message("Не удалось сохранить файл") }

    private fun doImport(uri: Uri) = runCatching {
        val text = contentResolver.openInputStream(uri)!!.bufferedReader().use { it.readText() }
        AppJson.decode(text)
    }.onSuccess { d -> store.replace(d); ReminderScheduler.rescheduleAll(applicationContext); env.message("Данные восстановлены") }
     .onFailure { env.message("Это не резервная копия «5 целей»") }
}
