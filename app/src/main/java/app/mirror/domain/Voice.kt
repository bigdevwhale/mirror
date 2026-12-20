package app.mirror.domain

import app.mirror.data.Item
import app.mirror.data.Sky
import app.mirror.data.State

/** The six faces of the mirror spirit (Codex g_0…g_5). */
enum class Mood { CALM, ADMIRE, REMEMBER, JEALOUS, ASLEEP, SURPRISED }

data class Line(val mood: Mood, val text: String)

/**
 * What the mirror says. It speaks of itself in the neuter («я помню», «я бы надело»)
 * and to you as she or he (State.sex).
 */
object Voice {
    fun tStr(t: Int) = (if (t > 0) "+" else if (t < 0) "-" else "") + kotlin.math.abs(t) + "°"
    fun sky(s: Sky) = when (s) {
        Sky.CLEAR -> L("ясно", "clear"); Sky.CLOUD -> L("пасмурно", "cloudy"); Sky.RAIN -> L("дождь", "rain")
        Sky.SNOW -> L("снег", "snow"); Sky.FOG -> L("туман", "fog"); Sky.STORM -> L("гроза", "storm")
    }

    private fun State.g(f: String, m: String) = if (sex == 'f') f else m
    private fun Item.low() = if (Lang.ru) title.replaceFirstChar { it.lowercase() } else title.lowercase()
    fun pron(it: Item) = L(when (it.g) { 'f' -> "её"; 'p' -> "их"; else -> "его" }, if (it.g == 'p') "them" else "it")
    fun hangs(it: Item) = L(if (it.g == 'p') "висят" else "висит", if (it.g == 'p') "have hung" else "has hung")
    fun days(n: Int) = plural(n, "день", "дня", "дней", "day", "days")

    fun list(s: State, ids: List<String>): String {
        val n = ids.mapNotNull { s.item(it)?.low() }
        return when (n.size) { 0 -> ""; 1 -> n[0]; else -> n.dropLast(1).joinToString(", ") + L(" и ", " and ") + n.last() }
    }

    fun hour() = java.time.LocalTime.now().hour

    /** Lines for a quiet moment; tapping the glass walks through them. */
    fun idle(s: State, f: Facts, hour: Int = hour()): List<Line> {
        if (hour >= 23 || hour < 6) return listOf(Line(Mood.ASLEEP, L("…сплю. Приходи утром, свет мой.", "…asleep. Come back in the morning, my light.")))
        val out = mutableListOf<Line>()
        val hi = when { hour < 12 -> L("Доброе утро", "Good morning"); hour < 18 -> L("Добрый день", "Good afternoon"); else -> L("Добрый вечер", "Good evening") }
        if (!s.days.containsKey(Now.day)) out += Line(Mood.CALM, L("$hi, свет мой. На улице ${tStr(Now.t)}, ${sky(Now.sky)}. Покажешься?", "$hi, my light. It's ${tStr(Now.t)} and ${sky(Now.sky)} outside. Will you show yourself?"))
        else out += listOf(
            Line(Mood.ADMIRE, L("Сегодня ты всех милее. Я проверяло.", "Today you are the fairest of all. I checked.")),
            Line(Mood.ADMIRE, L("${s.g("Хороша", "Хорош")}. Можно и выходить.", "Looking good. Off you go.")),
        )[Now.day % 2]
        if (Now.sky == Sky.RAIN) out += Line(Mood.CALM, L("Дождь. Сапоги и зонт – и не спорь.", "Rain. Boots and an umbrella, and don't argue."))
        if (Now.need >= 4) out += Line(Mood.CALM, L("Мороз. Шапку не забудь – я всё вижу.", "Frost. Don't forget a hat – I see everything."))
        if (Now.need <= 1) out += Line(Mood.CALM, L("Тепло. Самое время для льна и сандалий.", "Warm. Linen and sandals weather."))
        val fz = f.forgotten
        if (fz.isNotEmpty()) {
            val it = fz.first(); val d = f.idle(it)
            out += Line(Mood.JEALOUS, L("${it.title} ${hangs(it)} без дела ${days(d)}. Я молчу. Я просто отражаю.", "${it.title} ${hangs(it)} idle for ${days(d)}. I say nothing. I only reflect."))
            if (fz.size >= 4) out += Line(Mood.JEALOUS, L("В шкафу пылится ${plural(fz.size, "вещь", "вещи", "вещей")}. А ты всё в одном и том же.", "${fz.size} things gather dust in the wardrobe. And you wear the same again."))
            val fresh = f.live.firstOrNull { Now.day - it.added < 45 && f.dust(it) == 0 && it.promise == null }
            if (fresh != null) out += Line(Mood.JEALOUS, L("${fresh.title} – это прекрасно. А ${it.low()}?", "${fresh.title} is lovely. And the ${it.low()}?"))
        }
        f.memories().firstOrNull()?.let { (_, d) ->
            out += Line(Mood.REMEMBER, L("Год назад в эту пору было ${tStr(d.t)}, и на тебе: ${list(s, d.items)}.", "A year ago this time it was ${tStr(d.t)}, and you wore: ${list(s, d.items)}."))
        }
        f.live.firstOrNull { it.promise != null && it.promise >= Now.day }?.let {
            out += Line(Mood.JEALOUS, L("Ты обещал${s.g("а", "")} надеть ${it.low()}. Я жду.", "You promised to wear the ${it.low()}. I'm waiting."))
        }
        return out
    }

    fun ask() = Line(Mood.CALM, L("Ну-ка, покажись. Что сегодня на тебе?", "Come on, show yourself. What are you wearing today?"))
    fun empty() = Line(Mood.JEALOUS, L("Пустое зеркало не впечатляет. Выбери хоть что-нибудь.", "An empty mirror impresses no one. Pick something."))

    fun spotted(it: Item) = Line(Mood.SURPRISED, L("Неужели! ${it.title}! Я думало, ${pron(it)} съела моль.", "At last! The ${it.low()}! I thought the moths had eaten ${pron(it)}."))

    fun shown(s: State, rescued: Item?): Line = if (rescued != null)
        Line(Mood.SURPRISED, L("Ты ${s.g("достала", "достал")} ${rescued.low()}! Я чуть не треснуло от радости.", "You brought out the ${rescued.low()}! I nearly cracked with joy."))
    else listOf(
        Line(Mood.ADMIRE, L("Ах! Вот это я понимаю.", "Ah! Now that's something.")),
        Line(Mood.ADMIRE, L("Всех милее. Даже спорить не буду.", "Fairest of all. I won't even argue.")),
        Line(Mood.ADMIRE, L("Повернись-ка. Ещё. Хорошо!", "Turn around. Again. Lovely!")),
        Line(Mood.ADMIRE, L("В таком виде – хоть на бал.", "Dressed like that – off to the ball.")),
        Line(Mood.ADMIRE, L("Я бы на твоём месте тоже собой любовалось.", "In your place I would admire myself too.")),
    )[Now.day % 5]

    fun suggest(s: State, f: Facts, ids: List<String>): Line {
        val fz = ids.mapNotNull { s.item(it) }.firstOrNull { f.dust(it) > 0 }
        val why = if (fz != null) {
            val zd = L(when (fz.g) { 'f' -> "заждалась"; 'm' -> "заждался"; 'n' -> "заждалось"; else -> "заждались" }, "has waited long enough")
            L("И ${fz.low()} – давно $zd.", "And the ${fz.low()} $zd.")
        } else listOf(L("Тепло, удобно и не как вчера.", "Warm, comfy and not like yesterday."), L("Скромно, но со вкусом.", "Modest, but with taste."), L("Поверь отражению.", "Trust the reflection."))[Now.day % 3]
        return Line(if (fz != null) Mood.REMEMBER else Mood.CALM, L("${tStr(Now.t)}, ${sky(Now.sky)}. На твоём месте я бы надело вот это. $why", "${tStr(Now.t)}, ${sky(Now.sky)}. In your place I would wear this. $why"))
    }

    fun memory(s: State, day: Int, d: app.mirror.data.Day): Line {
        val dt = date(day)
        return Line(Mood.REMEMBER, L("${dt.dayOfMonth} ${MONTHS_OF[dt.monthValue - 1]} прошлого года, ${tStr(d.t)}. ${d.note?.let { "$it! " } ?: ""}Вот что на тебе было.",
            "${MONTHS_EN[dt.monthValue - 1]} ${dt.dayOfMonth} last year, ${tStr(d.t)}. ${d.note?.let { "$it! " } ?: ""}This is what you wore."))
    }

    fun noMemory() = Line(Mood.REMEMBER, L("Год назад меня ещё не было. Спроси через год.", "A year ago I wasn't here yet. Ask me in a year."))

    fun season(s: State, season: Season) = Line(Mood.REMEMBER, L(
        "Открытие сезона! ${when (season) { Season.WINTER -> "Пришла зима"; Season.SPRING -> "Пришла весна"; Season.SUMMER -> "Пришло лето"; Season.AUTUMN -> "Пришла осень" }}. Год назад ${season.ruIn} ты чаще всего ${s.g("носила", "носил")} вот это – помнишь?",
        "The season opens! ${season.en.replaceFirstChar { it.uppercase() }} is here. Last ${season.en} you wore this most – remember?"))

    fun thing(s: State, f: Facts, it: Item): Line {
        val w = f.wearsOf(it.id).size
        return when {
            f.dust(it) > 0 -> Line(Mood.JEALOUS, L("${it.title} ${if (it.g == 'p') "ждут" else "ждёт"} тебя ${days(f.idle(it))}. Наденешь – спасёшь от моли.", "The ${it.low()} has waited ${days(f.idle(it))} for you. Wear it and save it from the moths."))
            !fits(it) -> Line(Mood.CALM, L("Не по погоде. Пусть ${if (it.g == 'p') "отдыхают" else "отдыхает"} до своего сезона: ${Warmth.label(it.w)}.", "Not for this weather. Let it rest till its season: ${Warmth.label(it.w)}."))
            w > 40 -> Line(Mood.ADMIRE, L("$w выходов – я ${pron(it)} уже узнаю по шагам.", "$w outings – I know ${pron(it)} by the footsteps."))
            Now.day - it.added < 45 -> Line(Mood.CALM, L("Новенькое. Посмотрим, задержится ли.", "Brand new. We'll see if it stays."))
            else -> Line(Mood.CALM, L("Хорошая вещь. Я ${pron(it)} помню.", "A good thing. I remember ${pron(it)}."))
        }
    }

    fun wishHint(w: Wish, done: Boolean) = if (done) Line(Mood.ADMIRE, L("Исполнено. Я довольно, как кот на солнце.", "Granted. I'm as pleased as a cat in the sun."))
    else Line(Mood.CALM, L("Моё желание на сегодня: ${w.text.replaceFirstChar { it.lowercase() }}. За это – двадцать капель блеска.", "My wish for today: ${w.text.replaceFirstChar { it.lowercase() }}. Twenty drops of shine for it."))

    val MONTHS_OF = listOf("января", "февраля", "марта", "апреля", "мая", "июня", "июля", "августа", "сентября", "октября", "ноября", "декабря")
    val MONTHS_EN = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
    val MONTHS_RU = listOf("Январь", "Февраль", "Март", "Апрель", "Май", "Июнь", "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь")
    fun month(m: Int) = L(MONTHS_RU[m - 1], MONTHS_EN[m - 1])
    fun fmt(day: Int): String { val d = date(day); return L("${d.dayOfMonth} ${MONTHS_OF[d.monthValue - 1]}", "${MONTHS_EN[d.monthValue - 1]} ${d.dayOfMonth}") }
    fun weekday(day: Int) = date(day).dayOfWeek.value.let { L(listOf("понедельник", "вторник", "среда", "четверг", "пятница", "суббота", "воскресенье")[it - 1], listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")[it - 1]) }
}
