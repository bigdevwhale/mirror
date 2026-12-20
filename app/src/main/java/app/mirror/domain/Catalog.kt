package app.mirror.domain

import java.time.LocalDate

object Lang { var ru = true }

fun L(ru: String, en: String) = if (Lang.ru) ru else en

/** Russian plural: 1 день, 2 дня, 5 дней. English takes the first two forms. */
fun plural(n: Int, one: String, few: String, many: String, enOne: String = one, enMany: String = many): String {
    if (!Lang.ru) return "$n ${if (n == 1) enOne else enMany}"
    val m = n % 10; val h = n % 100
    return "$n " + when { m == 1 && h != 11 -> one; m in 2..4 && (h < 10 || h >= 20) -> few; else -> many }
}

enum class Cat(val ru: String, val en: String, val slot: Int) {
    OUTER("Верхнее", "Outerwear", 0), TOP("Верх", "Tops", 1), BOTTOM("Низ", "Bottoms", 2),
    DRESS("Платья", "Dresses", 3), SHOES("Обувь", "Shoes", 4), ACC("Аксессуары", "Accessories", 5);
    val label get() = L(ru, en)
}

/** Where a thing is kept, so it can be found without digging. `icon` indexes Art.icon2. */
enum class Place(val ru: String, val ruAt: String, val en: String, val enAt: String, val icon: Int) {
    WARDROBE("Шкаф", "в шкафу", "Wardrobe", "in the wardrobe", 13),
    DRAWERS("Комод", "в комоде", "Chest of drawers", "in the chest of drawers", 14),
    MEZZ("Антресоль", "на антресоли", "Top shelf", "on the top shelf", 15),
    UNDERBED("Под кроватью", "в коробке под кроватью", "Under the bed", "in the box under the bed", 16),
    HALL("Прихожая", "в прихожей", "Hallway", "in the hallway", 17),
    STORE("Кладовка", "в кладовке", "Storeroom", "in the storeroom", 18),
    BAG("Кофр", "в кофре", "Storage bag", "in the storage bag", 19),
    AWAY("У родителей", "у родителей", "At my parents'", "at my parents'", 20);
    val label get() = L(ru, en)
    val at get() = L(ruAt, enAt)
}

/** Icons of Art.icon2: the six categories, then warmth 0…5, then «all year». */
fun Cat.icon() = ordinal
fun warmthIcon(w: Int) = if (w < 0) 12 else 6 + w.coerceIn(0, 5)

/** Colour families: a wish asks for one, the rainbow gem counts them. */
enum class Fam(val ru: String, val en: String) {
    RED("красное", "red"), PINK("розовое", "pink"), YELLOW("жёлтое", "yellow"), GREEN("зелёное", "green"), BLUE("синее", "blue"),
    BROWN("коричневое", "brown"), BEIGE("бежевое", "beige"), WHITE("светлое", "light"), GREY("серое", "grey"), BLACK("чёрное", "black");
    val label get() = L(ru, en)

    companion object {
        fun of(rgb: Int): Fam {
            val r = (rgb shr 16 and 255) / 255f; val g = (rgb shr 8 and 255) / 255f; val b = (rgb and 255) / 255f
            val mx = maxOf(r, g, b); val mn = minOf(r, g, b); val l = (mx + mn) / 2; val d = mx - mn
            if (l < .18f) return BLACK
            if (d < .08f) return if (l > .78f) WHITE else GREY
            var h = when (mx) { r -> ((g - b) / d) % 6; g -> (b - r) / d + 2; else -> (r - g) / d + 4 } * 60
            if (h < 0) h += 360
            return when {
                h < 15 || h >= 340 -> if (l > .7f) PINK else RED
                h < 45 -> if (l > .6f) BEIGE else BROWN
                h < 70 -> YELLOW
                h < 170 -> GREEN
                h < 260 -> BLUE
                else -> PINK
            }
        }
    }
}

/** When a thing is worn: -1 all year, 0 summer … 5 frost. */
object Warmth {
    private val RU = listOf("лето", "тёплые дни", "межсезонье", "осень и весна", "холода", "мороз")
    private val EN = listOf("summer", "warm days", "in-between", "autumn & spring", "cold", "frost")
    fun label(w: Int) = if (w < 0) L("круглый год", "all year") else (if (Lang.ru) RU else EN)[w.coerceIn(0, 5)]
    val all = (0..5).toList() + listOf(-1)
}

/** How warm the day asks you to dress: 0 hot … 5 frost. */
fun need(t: Int) = when { t < -8 -> 5; t < 0 -> 4; t < 8 -> 3; t < 15 -> 2; t < 22 -> 1; else -> 0 }

enum class Season(val ru: String, val ruOf: String, val ruIn: String, val en: String) {
    WINTER("зима", "зимы", "зимой", "winter"), SPRING("весна", "весны", "весной", "spring"),
    SUMMER("лето", "лета", "летом", "summer"), AUTUMN("осень", "осени", "осенью", "autumn");

    companion object {
        fun of(d: LocalDate) = when (d.monthValue) { 12, 1, 2 -> WINTER; 3, 4, 5 -> SPRING; 6, 7, 8 -> SUMMER; else -> AUTUMN }
    }
}

/** Moscow-ish monthly means: the demo history and a forecast when the phone is offline. */
object Climate {
    private val MEAN = doubleArrayOf(-6.5, -6.0, -1.0, 6.5, 13.0, 17.0, 19.0, 17.0, 11.0, 5.0, -1.0, -5.0)
    fun at(d: LocalDate): Double {
        val m = d.monthValue - 1; val f = (d.dayOfMonth - 15) / 30.0
        val n = if (f >= 0) (m + 1) % 12 else (m + 11) % 12
        return MEAN[m] + (MEAN[n] - MEAN[m]) * kotlin.math.abs(f)
    }
}

/** The demo wardrobe: one entry per Codex drawing c_0…c_35. */
data class Def(val ru: String, val en: String, val cat: Cat, val w: Int, val fam: Fam, val g: Char, val price: Int, val col: Long, val occ: Boolean = false)

val DEFS = listOf(
    Def("Верблюжье пальто", "Camel coat", Cat.OUTER, 4, Fam.BROWN, 'n', 18900, 0xFFB07A3C),
    Def("Бежевый тренч", "Beige trench", Cat.OUTER, 3, Fam.BEIGE, 'm', 12500, 0xFFCDB07C),
    Def("Синий пуховик", "Navy puffer", Cat.OUTER, 5, Fam.BLUE, 'm', 14900, 0xFF2B3450),
    Def("Свитер с косами", "Cable-knit sweater", Cat.TOP, 4, Fam.GREY, 'm', 4200, 0xFF9B958C),
    Def("Кремовый кардиган", "Cream cardigan", Cat.TOP, 3, Fam.WHITE, 'm', 3900, 0xFFEADCC0),
    Def("Белая рубашка", "White shirt", Cat.TOP, 2, Fam.WHITE, 'f', 2900, 0xFFF1ECE2),
    Def("Тельняшка", "Breton top", Cat.TOP, 2, Fam.BLUE, 'f', 1900, 0xFF2D3A5C),
    Def("Джинсовка", "Denim jacket", Cat.OUTER, 2, Fam.BLUE, 'f', 5400, 0xFF6D8DB3),
    Def("Голубые джинсы", "Blue jeans", Cat.BOTTOM, 2, Fam.BLUE, 'p', 4900, 0xFF5878A6),
    Def("Чёрные брюки", "Black trousers", Cat.BOTTOM, 2, Fam.BLACK, 'p', 5900, 0xFF2B2724),
    Def("Юбка-плиссе", "Pleated skirt", Cat.BOTTOM, 2, Fam.YELLOW, 'f', 3600, 0xFFD29B2C),
    Def("Зелёное платье", "Green wrap dress", Cat.DRESS, 2, Fam.GREEN, 'n', 6900, 0xFF4A6A3A),
    Def("Красный шарф", "Red scarf", Cat.ACC, 4, Fam.RED, 'm', 1500, 0xFFB03A30),
    Def("Шапка с помпоном", "Bobble hat", Cat.ACC, 5, Fam.GREY, 'f', 1200, 0xFF9A958E),
    Def("Чёрный берет", "Black beret", Cat.ACC, 3, Fam.BLACK, 'm', 1800, 0xFF222222),
    Def("Рыжие ботинки", "Tan boots", Cat.SHOES, 4, Fam.BROWN, 'p', 9900, 0xFF8A4E24),
    Def("Белые кеды", "White sneakers", Cat.SHOES, 1, Fam.WHITE, 'p', 4500, 0xFFEEE6D6),
    Def("Резиновые сапоги", "Rain boots", Cat.SHOES, 2, Fam.GREEN, 'p', 2900, 0xFF4F6A3C),
    Def("Сумка через плечо", "Crossbody bag", Cat.ACC, -1, Fam.BROWN, 'f', 7900, 0xFF8A4E28),
    Def("Красные варежки", "Red mittens", Cat.ACC, 5, Fam.RED, 'p', 900, 0xFFB0362E),
    Def("Черепаховые очки", "Tortoiseshell sunglasses", Cat.ACC, 0, Fam.BROWN, 'p', 2500, 0xFF7A4A24),
    Def("Соломенная шляпа", "Straw hat", Cat.ACC, 0, Fam.BEIGE, 'f', 2200, 0xFFD9B26A),
    Def("Льняные шорты", "Linen shorts", Cat.BOTTOM, 0, Fam.BEIGE, 'p', 2400, 0xFFD9CCAE),
    Def("Сандалии", "Sandals", Cat.SHOES, 0, Fam.BROWN, 'p', 3200, 0xFF8A5230),
    Def("Платье в цветочек", "Floral sundress", Cat.DRESS, 0, Fam.WHITE, 'n', 3900, 0xFFEFE0C4),
    Def("Серое худи", "Grey hoodie", Cat.TOP, 3, Fam.GREY, 'n', 3500, 0xFF8F8C88),
    Def("Косуха", "Leather jacket", Cat.OUTER, 3, Fam.BLACK, 'f', 16900, 0xFF2A2420),
    Def("Бордовая водолазка", "Burgundy turtleneck", Cat.TOP, 3, Fam.RED, 'f', 2800, 0xFF7A2A2C),
    Def("Твидовый пиджак", "Tweed blazer", Cat.OUTER, 2, Fam.BROWN, 'm', 9800, 0xFF7A5A3A),
    Def("Вельветовые брюки", "Corduroy trousers", Cat.BOTTOM, 3, Fam.BROWN, 'p', 4600, 0xFF7A4A22),
    Def("Белая футболка", "White T-shirt", Cat.TOP, 0, Fam.WHITE, 'f', 1200, 0xFFF3EFE6),
    Def("Шёлковая блузка", "Silk blouse", Cat.TOP, 1, Fam.PINK, 'f', 5200, 0xFFD29A8C),
    Def("Вечернее платье", "Evening dress", Cat.DRESS, 1, Fam.BLACK, 'n', 8900, 0xFF1F1C1E, occ = true),
    Def("Бежевые чиносы", "Beige chinos", Cat.BOTTOM, 1, Fam.BEIGE, 'p', 3800, 0xFFCDB68A),
    Def("Оксфорды", "Oxfords", Cat.SHOES, 2, Fam.BROWN, 'p', 11900, 0xFF8A4A26),
    Def("Вязаный жилет", "Knitted vest", Cat.TOP, 3, Fam.BLUE, 'm', 2700, 0xFF5F6F86),
)
