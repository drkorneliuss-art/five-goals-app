package com.shamil.fivegoals.content

import android.content.Context
import org.json.JSONObject

data class Word(val n: Int, val word: String, val ipa: String, val ru: String, val example: String, val exampleRu: String, val form: String, val tatoebaId: Long) {
    val tatoebaUrl: String get() = "https://tatoeba.org/ru/sentences/show/$tatoebaId"
}

data class GrammarLesson(val id: String, val title: String, val summary: String, val rules: List<String>, val examples: List<Pair<String, String>>)

object EnglishContent {
    const val SOURCE_WORDS = "Список слов: New General Service List (NGSL 1.2), Browne, Culligan & Phillips, 2013 — 1000 самых частотных слов по корпусу 273 млн слов. Лицензия CC BY-SA 4.0. newgeneralservicelist.com"
    const val SOURCE_IPA = "Транскрипция: CMU Pronouncing Dictionary (американское произношение), лицензия BSD, автоматически переведена в МФА."
    const val SOURCE_EXAMPLES = "Примеры с переводом: корпус Tatoeba.org (переводы сделаны людьми), лицензия CC BY 2.0 FR. Ссылка на каждое предложение — в карточке слова."
    const val SOURCE_TRANSLATIONS = "Переводы слов — основные значения, составлены для приложения и сверены с примерами."
    const val PLAN_3000 = "Дальше: после первой тысячи — слова 1001–2800 из NGSL (вместе они покрывают ~92% обычных текстов), затем до 3000 — частые фразовые глаголы и тематическая лексика (работа, стройка, путешествия)."

    fun parse(json: String): List<Word> {
        val arr = JSONObject(json).getJSONArray("words")
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Word(o.getInt("n"), o.getString("w"), o.getString("ipa"), o.getString("ru"), o.getString("ex"), o.getString("exRu"), o.getString("form"), o.getLong("tatoeba"))
        }
    }

    @Volatile private var cache: List<Word>? = null
    fun words(context: Context): List<Word> = cache ?: synchronized(this) {
        cache ?: parse(context.assets.open("english_1000.json").bufferedReader().use { it.readText() }).also { cache = it }
    }

    val listeningTips = listOf(
        "1–3 мин: включи видео без субтитров и пойми общую тему — кто, где, о чём.",
        "4–8 мин: тот же фрагмент с английскими субтитрами — выпиши 3–5 знакомых слов из своих уроков.",
        "9–12 мин: «теневое чтение» (shadowing) — повторяй фразы за диктором вслух сразу после него.",
        "13–15 мин: перескажи по-английски 2–3 предложения или запиши их на диктофон.",
        "Ищи: слова из последних уроков, вопросы (Do you…? What…?), отрицания (don't, didn't), времена глаголов.",
        "Не пытайся понять каждое слово — 60–70% понимания уже отлично для начала.",
    )

    val listeningWhere = listOf(
        "BBC Learning English — 6 Minute English (подкаст и YouTube, бесплатно)",
        "VOA Learning English — новости медленным английским (learningenglish.voanews.com)",
        "YouTube: English with Lucy, Easy English (уличные интервью с субтитрами)",
        "Мультфильмы и детские серии — простая речь (Peppa Pig, Bluey), можно смотреть вместе с Саидой",
        "Подкасты в Spotify / YouTube: «Learn English with Tea Time», «All Ears English»",
        "Видео по своим интересам на английском: стройка, ремонт, крипто, монтаж — со включёнными субтитрами",
    )

    val grammar = listOf(
        GrammarLesson("g.order", "Порядок слов", "В английском порядок слов строгий: подлежащее → сказуемое → дополнение → место → время.",
            listOf("Подлежащее обязательно: It is cold. (не «Is cold»)", "Место и время — в конце: I work at home every day.", "Наречия частоты — перед глаголом: I always drink tea.", "С глаголом be — после него: He is always late."),
            listOf("I build houses." to "Я строю дома.", "She reads books in the evening." to "Она читает книги вечером.", "We often play football on Sunday." to "Мы часто играем в футбол в воскресенье.", "It is late." to "Поздно.")),
        GrammarLesson("g.presentSimple", "Present Simple — обычные действия", "Привычки, факты, расписание. Слова-подсказки: every day, usually, often, always.",
            listOf("I / you / we / they + глагол: I work.", "He / she / it + глагол + s: She works.", "Вопрос: Do / Does + подлежащее + глагол?", "Отрицание: don't / doesn't + глагол."),
            listOf("I work every day." to "Я работаю каждый день.", "He lives in Dushanbe." to "Он живёт в Душанбе.", "Do you speak English?" to "Ты говоришь по-английски?", "She doesn't eat meat." to "Она не ест мясо.")),
        GrammarLesson("g.presentCont", "Present Continuous — прямо сейчас", "Действие идёт в момент речи. Подсказки: now, right now, at the moment.",
            listOf("am / is / are + глагол-ing.", "Вопрос: Are you working?", "Отрицание: I'm not working.", "Глаголы know, like, want обычно не ставят в -ing."),
            listOf("I am learning English now." to "Я сейчас учу английский.", "She is cooking dinner." to "Она готовит ужин.", "Are you listening?" to "Ты слушаешь?", "They aren't sleeping." to "Они не спят.")),
        GrammarLesson("g.pastSimple", "Past Simple — прошлое", "Законченное действие в прошлом. Подсказки: yesterday, last week, ago, in 2020.",
            listOf("Правильные глаголы + ed: work → worked.", "Неправильные — учить: go → went, see → saw, buy → bought.", "Вопрос: Did + подлежащее + глагол (без ed)?", "Отрицание: didn't + глагол."),
            listOf("I worked yesterday." to "Я работал вчера.", "We went to the market." to "Мы ходили на рынок.", "Did you call him?" to "Ты ему звонил?", "She didn't come." to "Она не пришла.")),
        GrammarLesson("g.future", "Future Simple и to be going to", "Будущее: will — решение в момент речи и прогноз; be going to — план.",
            listOf("will + глагол: I will help you.", "be going to + глагол: I'm going to buy a car.", "Вопрос: Will you…? / Are you going to…?", "Отрицание: won't = will not."),
            listOf("I will call you tomorrow." to "Я позвоню тебе завтра.", "It will rain." to "Будет дождь.", "We are going to build a house." to "Мы собираемся построить дом.", "He won't be late." to "Он не опоздает.")),
        GrammarLesson("g.presentPerfect", "Present Perfect — результат к настоящему", "Важен результат, а не время: «уже сделал», «никогда не был». Подсказки: already, just, ever, never, yet.",
            listOf("have / has + 3-я форма глагола: I have finished.", "Вопрос: Have you ever…?", "Отрицание: I haven't … yet.", "С конкретным временем (yesterday) — нельзя, нужен Past Simple."),
            listOf("I have finished the project." to "Я закончил проект.", "Have you ever been to London?" to "Ты когда-нибудь был в Лондоне?", "She has just left." to "Она только что ушла.", "I haven't eaten yet." to "Я ещё не ел.")),
        GrammarLesson("g.questions", "Вопросы", "Вспомогательный глагол ставится перед подлежащим. Вопросительное слово — в самое начало.",
            listOf("Общий вопрос: Do you…? Is he…? Can she…? Did they…?", "Специальный: Wh-слово + вспомогательный + подлежащее + глагол.", "What — что, Where — где, When — когда, Why — почему, How — как, Who — кто, How much — сколько.", "Вопрос к подлежащему без do: Who called you?"),
            listOf("Where do you live?" to "Где ты живёшь?", "What are you doing?" to "Что ты делаешь?", "Why did he leave?" to "Почему он ушёл?", "How much does it cost?" to "Сколько это стоит?")),
        GrammarLesson("g.negatives", "Отрицания", "В английском одно отрицание в предложении (в отличие от русского «никто ничего не сказал»).",
            listOf("be + not: I'm not tired. He isn't here.", "do / does / did + not: I don't know.", "can't, won't, haven't — сокращения.", "Nobody / nothing / never уже отрицательные: I know nothing (не «I don't know nothing»)."),
            listOf("I don't understand." to "Я не понимаю.", "He can't swim." to "Он не умеет плавать.", "We didn't see it." to "Мы этого не видели.", "Nobody knows." to "Никто не знает.")),
        GrammarLesson("g.articles", "Артикли a / an / the", "a/an — «один из, какой-то», the — «тот самый, известный».",
            listOf("a — перед согласным звуком: a car; an — перед гласным: an apple, an hour.", "the — когда понятно, о чём речь: the sun, the door (эта дверь).", "Без артикля: множественное и неисчисляемое в общем смысле: I like tea. Dogs are friendly.", "С именами, городами, странами обычно нет артикля: in Tajikistan."),
            listOf("I have a son and a daughter." to "У меня есть сын и дочь.", "Close the door, please." to "Закрой дверь, пожалуйста.", "The sun is hot." to "Солнце горячее.", "I need an hour." to "Мне нужен час.")),
        GrammarLesson("g.modals", "Can, must, should", "Модальные глаголы: после них глагол без to и без s.",
            listOf("can — могу/умею: I can drive.", "must — должен (сильно): You must stop.", "should — стоит, следует (совет): You should rest.", "Вопрос — перенос вперёд: Can you help me?"),
            listOf("I can speak a little English." to "Я немного говорю по-английски.", "You should sleep more." to "Тебе стоит больше спать.", "We must finish today." to "Мы должны закончить сегодня.", "Can I ask a question?" to "Можно задать вопрос?")),
    )

    val grammarSource = "Правила по материалам: Cambridge Dictionary — English Grammar Today (dictionary.cambridge.org/grammar), British Council LearnEnglish — Grammar (learnenglish.britishcouncil.org). Примеры составлены для приложения."
}
