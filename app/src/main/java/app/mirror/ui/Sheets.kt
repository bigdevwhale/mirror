package app.mirror.ui

import app.mirror.data.Seed
import app.mirror.setLanguage
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.mirror.BuildConfig
import app.mirror.domain.Frames
import app.mirror.domain.GEMS
import app.mirror.domain.L
import app.mirror.domain.Now
import app.mirror.domain.Voice

@Composable
fun Sheets(app: App) {
    when (val sh = app.sheet) {
        is Sheet.Thing -> Box(Modifier.fillMaxWidth().heightIn(max = 900.dp).verticalScroll(rememberScrollState()).navigationBarsPadding()) { ThingTag(app, sh.id) }
        is Sheet.Receipt -> ReceiptSheet(app, sh)
        is Sheet.GemSet -> GemSheet(app, sh.k)
        is Sheet.DayLook -> DaySheet(app, sh.day)
        is Sheet.Release -> ReleaseSheet(app, sh.id, sh.chain)
        is Sheet.Lend -> LendSheet(app, sh.id)
        is Sheet.Edit -> EditSheet(app, sh.id)
        Sheet.AddFrom -> AddFromSheet(app)
        is Sheet.Add -> androidx.compose.runtime.key(sh.draft.file) { AddSheet(app, sh.draft) }
        Sheet.Settings -> SettingsSheet(app)
        Sheet.Portrait -> PortraitSheet(app)
        is Sheet.Selfie -> SelfieSheet(app, sh.day)
        Sheet.Hello -> HelloSheet(app)
        Sheet.Sieve -> SieveSheet(app)
        Sheet.Lists -> ListsSheet(app)
        Sheet.TrunkAdd -> TrunkAddSheet(app)
        null -> {}
    }
}

/** What a look earned: a little letter from the mirror, sealed with red wax. */
@Composable
private fun ReceiptSheet(app: App, r: Sheet.Receipt) {
    Column(Modifier.fillMaxWidth().tap { }.navigationBarsPadding().padding(bottom = 76.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        // letter.webp is 553×900; its seal hangs below the paper, so the bottom slice is tall
        Column(Modifier.width(310.dp).rotate(-1.2f).painted(kit(Art.kLetter), .07f, .07f, .07f, .26f, byHeight = false)
            .padding(start = 34.dp, end = 34.dp, top = 30.dp, bottom = 132.dp)) {
            Text(Voice.fmt(r.day) + ", " + Voice.tStr(Now.t), style = body(13.sp, C.ink2, italic = true), modifier = Modifier.align(Alignment.End))
            Gap(6.dp)
            Text(L("Свет мой ", "My dear ") + (app.s.name.ifEmpty { L("ненаглядный", "one") }) + ",", style = voice(21.sp))
            Gap(10.dp)
            r.reward.rows.forEach { (t, n) -> Leader(t, "+$n", C.ink, letter = true) }
            Gap(4.dp)
            Leader(L("всего блеска", "shine in all"), "+${r.reward.total}", C.lacquer, letter = true)
            if (r.reward.levelUp) {
                Gap(10.dp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(painterResource(Art.frame[Frames.level(app.s.shine)]), null, Modifier.size(40.dp, 52.dp))
                    HGap(10.dp)
                    Text(L("У меня новая рама: ", "I have a new frame: ") + Frames.name(Frames.level(app.s.shine)).lowercase() + "!", style = body(15.sp, C.ink, italic = true))
                }
            }
            Gap(12.dp)
            Text(if (r.reward.rescued.isNotEmpty()) L("Пыль стряхнули – вещи дышат.", "Dust shaken off – the things can breathe.") else L("Записало в летопись. Красиво вышло.", "Written into the diary. Nicely done."), style = voice(18.sp))
            Gap(6.dp)
            Text(L("твоё зеркальце", "your mirror"), style = voice(16.sp, C.ink2), modifier = Modifier.align(Alignment.End))
        }
        Gap(10.dp)
        Lacquer(L("спасибо, зеркальце", "thank you, mirror")) { app.close() }
        if (app.s.selfies[r.day] == null) { Gap(4.dp); Stitched(L("сфотографироваться в этом", "take a photo in it"), color = C.cream) { app.replace(Sheet.Selfie(r.day)) } }
    }
}

@Composable
private fun GemSheet(app: App, k: Int) {
    val g = GEMS[k]
    PaperSheet {
        Caption(L("в раму вставлен камень", "a gem set into the frame"), color = C.lacquer)
        Gap(4.dp)
        Text(g.stone + " · " + g.title, style = display(30.sp))
        Gap(12.dp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(Art.gem[k]), null, Modifier.size(64.dp))
            HGap(14.dp)
            Column {
                Text(g.how + ".", style = body(15.sp))
                Gap(4.dp)
                Text(L("+25 блеска", "+25 shine").uppercase(), style = mono(10.sp, C.ink2, 1.sp))
            }
        }
        Gap(12.dp)
        Text(L("Я вставило камень в раму – посмотри, как сверкает.", "I've set the gem into my frame – look how it sparkles."), style = voice(18.sp))
        Gap(16.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Lacquer(L("посмотреть раму", "see the frame")) { app.close(); galleryTab = 1; app.screen = Screen.GALLERY }
            Stitched(L("потом", "later")) { app.close() }
        }
    }
}

@Composable
private fun SettingsSheet(app: App) {
    val s = app.s
    var name by remember { mutableStateOf(s.name) }
    PaperSheet {
        Text(L("Настройки", "Settings"), style = display(30.sp))
        Gap(6.dp)
        Caption(L("как тебя зовут", "your name"))
        Field(name, L("Имя", "Name")) { name = it; app.update { st -> st.copy(name = it.trim()) } }
        Gap(10.dp)
        Caption(L("зеркальце обращается к тебе", "the mirror speaks to you as"))
        FlowRow2 {
            Woven(L("она", "she"), s.sex == 'f') { app.update { it.copy(sex = 'f') } }
            Woven(L("он", "he"), s.sex == 'm') { app.update { it.copy(sex = 'm') } }
        }
        Gap(10.dp)
        Caption(L("язык", "language"))
        FlowRow2 {
            Woven(L("как в телефоне", "phone's"), false) { setLanguage("") }
            Woven("русский", Lang2.ru) { setLanguage("ru") }
            Woven("English", !Lang2.ru) { setLanguage("en") }
        }
        Gap(6.dp)
        Kraft(L("мои списки, отделы и полки", "my lists, sections, shelves"), small = true) { app.replace(Sheet.Lists) }
        Gap(10.dp)
        Caption(L("погода", "weather"))
        Text(if (Now.live) L("Open-Meteo, по месту, где ты сейчас.", "Open-Meteo, where you are now.") else L("Без сети и места – по климату средней полосы.", "No network or place – a typical climate."), style = body(14.sp, C.ink2, italic = true))
        Gap(4.dp)
        Kraft(L("узнать погоду здесь", "use my location"), small = true) { app.askLocation() }
        Gap(10.dp)
        Caption(L("копия шкафа", "wardrobe copy"))
        Text(L("Один файл со всеми вещами, фото и летописью. Пригодится для нового телефона.", "One file with every thing, photo and diary page. Handy for a new phone."), style = body(14.sp, C.ink2, italic = true))
        Gap(4.dp)
        var sure by remember { mutableStateOf(false) }
        if (!sure) FlowRow2 {
            Kraft(L("сохранить в файл", "save to a file"), small = true) { app.saveCopy() }
            Kraft(L("восстановить", "restore"), small = true) { if (s.items.isEmpty() && s.days.isEmpty()) app.restoreCopy() else sure = true }
        } else {
            Text(L("Всё, что сейчас в шкафу и летописи, заменится копией из файла.", "Everything now in the wardrobe and the diary will be replaced by the copy."), style = body(15.sp, C.lacquer))
            Gap(4.dp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Kraft(L("выбрать файл", "choose the file"), small = true) { sure = false; app.restoreCopy() }
                HGap(14.dp)
                Stitched(L("отмена", "cancel"), color = C.ink2) { sure = false }
            }
        }
        Gap(14.dp)
        Stitched(L("показать подсказки заново", "show the hints again"), color = C.ink2) { app.update { it.copy(seen = it.seen.filterNot { k -> k.startsWith("hint:") }.toSet()) }; app.close() }
        Gap(6.dp)
        Caption(L("StillCraft", "StillCraft"))
        val uri = androidx.compose.ui.platform.LocalUriHandler.current
        Community.links().forEach { (ic, t, url) ->
            Row(Modifier.fillMaxWidth().tap { runCatching { uri.openUri(url) } }.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(ic), null, Modifier.size(28.dp))
                HGap(10.dp)
                Text(t, style = body(16.sp, C.ink))
            }
        }
        Gap(10.dp)
        Text(L("Свет мой зеркальце ", "Mirror, Mirror ") + BuildConfig.VERSION_NAME + L(" · бесплатно и без рекламы", " · free, no ads"), style = body(13.sp, C.ink2, italic = true))
        Gap(4.dp)
        Text(L("Всё хранится только в этом телефоне. Фото вещей не покидают его.", "Everything stays on this phone. Photos of your things never leave it."), style = mono(9.5.sp, C.ink2, .4.sp))
        if (BuildConfig.DEBUG || BuildConfig.DEMO) {
            Gap(10.dp)
            Stitched(L("заново: демо-шкаф", "reset: demo wardrobe"), color = C.lacquer) { app.update { Seed.demo() }; app.close(); app.toIdle() }
        }
    }
}

/** First start: who stands before the mirror. */
@Composable
private fun HelloSheet(app: App) {
    var name by remember { mutableStateOf("") }
    var sex by remember { mutableStateOf('f') }
    PaperSheet {
        Text(L("Свет мой, зеркальце…", "Mirror, mirror…"), style = display(32.sp))
        Gap(8.dp)
        Text(L("Я – твоё зеркальце. Буду помнить всё, что ты носишь: что надето сегодня, что висит без дела и в чём ты ходила прошлой весной.", "I am your mirror. I'll remember everything you wear: today's look, what hangs idle, and what you wore last spring."), style = voice(18.sp))
        Gap(12.dp)
        Caption(L("как к тебе обращаться", "what shall I call you"))
        Field(name, L("Имя", "Name")) { name = it }
        FlowRow2 {
            Woven(L("она", "she"), sex == 'f') { sex = 'f' }
            Woven(L("он", "he"), sex == 'm') { sex = 'm' }
        }
        Gap(16.dp)
        Lacquer(L("начнём", "let's begin"), Modifier.fillMaxWidth()) {
            app.update { it.copy(name = name.trim(), sex = sex, onboarded = true) }
            app.close(); app.idle()
            app.open(Sheet.AddFrom)
        }
        Gap(8.dp)
        Stitched(L("у меня есть копия шкафа", "I have a wardrobe copy"), color = C.ink2) { app.restoreCopy() }
    }
}

@Composable
fun Tilted(content: @Composable () -> Unit) = Box(Modifier.rotate(-1f)) { content() }


/** The user's own entries of every list, gathered in one place. */
@Composable
private fun ListsSheet(app: App) {
    PaperSheet(maxHeight = 780.dp) {
        Text(L("Мои списки", "My lists"), style = display(30.sp))
        Text(L("Свои виды вещей, случаи, места и отделы шкафа – со своими значками. Ненужное можно скрыть, а полки разложить по-своему.", "Your own kinds, occasions, places and wardrobe sections, with icons. Hide what you don't need and arrange the shelves your way."), style = body(14.sp, C.ink2, italic = true))
        MineSettings(app)
    }
}

/** The StillCraft bot and site: deep links file a bug or an idea for this app or follow its releases. */
object Community {
    private const val BOT = "https://t.me/ArcaneWhisperBot?start="
    const val SLUG = "mirror"
    fun links() = listOf(
        Triple(Art.icon[15], L("Сообщить об ошибке", "Report a bug"), "${BOT}bug_$SLUG"),
        Triple(Art.icon[13], L("Предложить идею", "Suggest an idea"), "${BOT}wish_$SLUG"),
        Triple(Art.icon[4], L("Следить за обновлениями", "Follow updates"), "${BOT}f_$SLUG"),
        Triple(Art.icon[11], L("Чат StillCraft в Telegram", "StillCraft chat on Telegram"), "https://t.me/+Q4gFEDk8O842OGVi"),
        Triple(Art.icon[6], L("Поддержать проект", "Support the project"), "https://bigdevwhale.github.io/stillcraft/support/"),
    )
}
