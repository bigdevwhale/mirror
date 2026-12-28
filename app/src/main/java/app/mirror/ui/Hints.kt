package app.mirror.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.mirror.domain.L

/**
 * The first time you open a screen (or a sheet), the mirror says in two lines what it is for.
 * Seen hints are kept in State.seen as «hint:<key>»; settings can bring them back.
 */
private fun hintOf(app: App): Pair<String, String>? {
    val she = app.s.sex == 'f'
    fun g(f: String, m: String) = if (she) f else m
    val sh = app.sheet
    if (app.busy != null || sh is Sheet.Hello || sh is Sheet.Receipt || sh is Sheet.GemSet) return null
    if (sh != null) return when (sh) {
        is Sheet.Thing -> "tag" to L("Бирка вещи: где лежит (нажми – поменяешь), сколько раз надета и цена одного выхода. Квадратики внизу – месяцы года.",
            "The thing's tag: where it is kept (tap to change), how often it was worn and the cost per wear. The squares are the months.")
        Sheet.Sieve -> "sieve" to L("Отметь сколько угодно вариантов. Над полками они повиснут лентами с × – снимай по одной.",
            "Pick as many as you like. They hang above the shelves as tapes with × – take them off one by one.")
        is Sheet.Add -> "add" to L("Выбери вид, погоду и место. Если следующая вещь такая же, нажми «как у прошлой». Название можно не писать.",
            "Pick the kind, weather and place. If the next thing is much the same, tap «same as the last». The name can wait.")
        Sheet.TrunkAdd -> "trunkadd" to L("Нажимай вещи, которые возьмёшь, – они лягут в чемодан. Нажмёшь отмеченную – выложишь.", "Tap the things you'll take – they go into the trunk.")
        else -> null
    }
    if (app.mode == Mode.PICK) return "pick" to L("Нажми всё, что на тебе сегодня, и «показаться». Ленты сверху – виды вещей.",
        "Tap everything you wear today, then «show». The tapes above are the kinds of things.")
    return when (app.screen) {
        Screen.HOME -> if (app.mode == Mode.IDLE) "home" to L(
            "Я твоё зеркальце. «Покажись» – отметь, что ${g("надела", "надел")} сегодня, и я впишу день в летопись. Фотоаппарат – фото дня, катушка – настройки.",
            "I'm your mirror. «Show me» – mark what you wear today and I'll stitch the day into the diary. The camera – photo of the day, the spool – settings.") else null
        Screen.WARDROBE -> "wardrobe" to L("Твой шкаф. Нажми вещь – откроется бирка: где лежит и как часто носишь. Паутина и моль – вещь давно не ${g("надевала", "надевал")}. «Разбор» – что пора отпустить.",
            "Your wardrobe. Tap a thing to open its tag: where it's kept and how often you wear it. «Find» and «sort out» – search and filters.")
        Screen.CHRON -> if (stats) "totals" to L("Итоги за месяц или год: что носилось чаще, какие цвета, что лежит без дела.",
            "Totals for a month or a year: what was worn most, which colours, what lies idle.")
        else "chron" to L("Каждый день, когда ты показываешься, вышивается крестиком цветами твоих вещей. Камушек – портрет недели. Нажми день – увидишь образ.",
            "Every day you show yourself is cross-stitched in the colours of your things. A gem marks the week's portrait. Tap a day to see the look.")
        Screen.GALLERY -> if (galleryTab == 1) "frame" to L("За блеск рама растёт, за достижения в неё вставляются камни. Нажми гнездо – узнаешь, за что камень.",
            "Shine grows the frame, achievements set gems into it. Tap a socket to see what it's for.")
        else "gallery" to L("Раз в неделю выбирай свой лучший образ – я повешу его портретом. Нажми пустую раму с «+». Нажми портрет – увидишь тот день.",
            "Once a week pick your best look – I'll hang it as a portrait. Tap the empty frame with «+». Tap a portrait to see that day.")
        Screen.TRUNK -> "trunk" to L("Собираешься в дорогу? Выбери дни и погоду – я уложу вещи. Своё добавишь через «+ вещь».",
            "Going away? Pick the days and the weather – I'll pack. Add your own with «+ thing».")
    }
}

@Composable
fun FirstHint(app: App, modifier: Modifier = Modifier) {
    val h = hintOf(app)
    val key = h?.let { "hint:" + it.first }
    val show = key != null && key !in app.s.seen
    val top = app.sheet != null
    fun done() { key?.let { k -> app.update { it.copy(seen = it.seen + k) } } }
    // the whole screen dims, so the hint never mixes with the cards and buttons below it
    AnimatedVisibility(show, Modifier.fillMaxSize(), enter = fadeIn(), exit = fadeOut()) {
        Box(Modifier.fillMaxSize().background(Color(0xB0140806)).tap { done() }) {
            val text = h?.second ?: ""
            Column(
                Modifier.align(if (top) Alignment.TopCenter else Alignment.BottomCenter)
                    .then(if (top) Modifier.statusBarsPadding().padding(top = 12.dp) else Modifier.navigationBarsPadding().padding(bottom = 104.dp))
                    .padding(horizontal = 16.dp).shadow(18.dp, RoundedCornerShape(6.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF3A1712), Color(0xFF26100C))), RoundedCornerShape(6.dp))
                    .border(2.dp, Brush.verticalGradient(listOf(C.brassLight, C.brassDark)), RoundedCornerShape(6.dp))
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    Image(painterResource(Art.glass[0]), null, Modifier.size(52.dp).clip(CircleShape).border(2.dp, C.brass, CircleShape), contentScale = ContentScale.Crop)
                    HGap(12.dp)
                    Column(Modifier.weight(1f)) {
                        Text(L("Подсказка зеркальца", "The mirror's hint"), style = voice(15.sp, C.brassLight))
                        Gap(2.dp)
                        Text(text, style = body(16.sp, C.cream))
                    }
                }
                Gap(10.dp)
                Lacquer(L("понятно", "got it"), Modifier.align(Alignment.End), small = true) { done() }
            }
        }
    }
}
