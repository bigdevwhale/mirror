package app.mirror.ui

import app.mirror.R

/** A box inside a picture, as fractions of its width and height. */
data class Box4(val x: Float, val y: Float, val w: Float, val h: Float)

/** Drawables cut from the Codex sheets (written by tools/art_kt.py – do not edit by hand). */
object Art {
    /** The mirror spirit: calm, admire, remember, jealous, asleep, surprised. */
    val glass = intArrayOf(R.drawable.g_0, R.drawable.g_1, R.drawable.g_2, R.drawable.g_3, R.drawable.g_4, R.drawable.g_5)
    /** Mirror frames from cracked to royal, and the glass opening in each. */
    val frame = intArrayOf(R.drawable.fr_0, R.drawable.fr_1, R.drawable.fr_2, R.drawable.fr_3, R.drawable.fr_4, R.drawable.fr_5)
    val frameHole = listOf(Box4(0.1445f, 0.1193f, 0.7082f, 0.7701f), Box4(0.1433f, 0.145f, 0.7107f, 0.729f), Box4(0.146f, 0.1399f, 0.7052f, 0.7411f), Box4(0.1622f, 0.1559f, 0.6729f, 0.7045f), Box4(0.1714f, 0.172f, 0.6571f, 0.688f), Box4(0.1582f, 0.1904f, 0.6836f, 0.6593f))
    val portrait = intArrayOf(R.drawable.pf_0, R.drawable.pf_1, R.drawable.pf_2, R.drawable.pf_3, R.drawable.pf_4, R.drawable.pf_5)
    val portraitHole = listOf(Box4(0.1799f, 0.1548f, 0.6313f, 0.719f), Box4(0.153f, 0.1286f, 0.6966f, 0.7333f), Box4(0.116f, 0.2357f, 0.768f, 0.6667f), Box4(0.1653f, 0.1381f, 0.6667f, 0.7167f), Box4(0.131f, 0.1f, 0.7411f, 0.7976f), Box4(0.1429f, 0.1619f, 0.7143f, 0.6738f))
    /** The demo wardrobe c_0…c_35, in the order of DEFS. */
    val cloth = intArrayOf(R.drawable.c_0, R.drawable.c_1, R.drawable.c_2, R.drawable.c_3, R.drawable.c_4, R.drawable.c_5, R.drawable.c_6, R.drawable.c_7, R.drawable.c_8, R.drawable.c_9, R.drawable.c_10, R.drawable.c_11, R.drawable.c_12, R.drawable.c_13, R.drawable.c_14, R.drawable.c_15, R.drawable.c_16, R.drawable.c_17, R.drawable.c_18, R.drawable.c_19, R.drawable.c_20, R.drawable.c_21, R.drawable.c_22, R.drawable.c_23, R.drawable.c_24, R.drawable.c_25, R.drawable.c_26, R.drawable.c_27, R.drawable.c_28, R.drawable.c_29, R.drawable.c_30, R.drawable.c_31, R.drawable.c_32, R.drawable.c_33, R.drawable.c_34, R.drawable.c_35)
    /** hanger, camera, suitcase, wardrobe, chronicle, brush, crown, umbrella, lavender, cobweb, dust, spool, frame, candle, tape, moth */
    val icon = intArrayOf(R.drawable.i_0, R.drawable.i_1, R.drawable.i_2, R.drawable.i_3, R.drawable.i_4, R.drawable.i_5, R.drawable.i_6, R.drawable.i_7, R.drawable.i_8, R.drawable.i_9, R.drawable.i_10, R.drawable.i_11, R.drawable.i_12, R.drawable.i_13, R.drawable.i_14, R.drawable.i_15)
    val gem = intArrayOf(R.drawable.gm_0, R.drawable.gm_1, R.drawable.gm_2, R.drawable.gm_3, R.drawable.gm_4, R.drawable.gm_5, R.drawable.gm_6, R.drawable.gm_7, R.drawable.gm_8, R.drawable.gm_9, R.drawable.gm_10, R.drawable.gm_11, R.drawable.gm_12, R.drawable.gm_13, R.drawable.gm_14, R.drawable.gm_15)
    /** categories 0-5, warmth 6-11 (hot→frost), all year 12, places 13-20, wash 21, lent 22, search 23 */
    val icon2 = intArrayOf(R.drawable.j_0, R.drawable.j_1, R.drawable.j_2, R.drawable.j_3, R.drawable.j_4, R.drawable.j_5, R.drawable.j_6, R.drawable.j_7, R.drawable.j_8, R.drawable.j_9, R.drawable.j_10, R.drawable.j_11, R.drawable.j_12, R.drawable.j_13, R.drawable.j_14, R.drawable.j_15, R.drawable.j_16, R.drawable.j_17, R.drawable.j_18, R.drawable.j_19, R.drawable.j_20, R.drawable.j_21, R.drawable.j_22, R.drawable.j_23)
    /** extra icons for the user's own kinds, occasions and places */
    val icon3 = intArrayOf(R.drawable.m_0, R.drawable.m_1, R.drawable.m_2, R.drawable.m_3, R.drawable.m_4, R.drawable.m_5, R.drawable.m_6, R.drawable.m_7, R.drawable.m_8, R.drawable.m_9, R.drawable.m_10, R.drawable.m_11, R.drawable.m_12, R.drawable.m_13, R.drawable.m_14, R.drawable.m_15, R.drawable.m_16, R.drawable.m_17, R.drawable.m_18, R.drawable.m_19, R.drawable.m_20, R.drawable.m_21, R.drawable.m_22, R.drawable.m_23)
    val kHolder = R.drawable.k_holder
    val room = R.drawable.bg_room
    val night = R.drawable.bg_night
    val wardrobe = R.drawable.bg_wardrobe
    val gallery = R.drawable.bg_gallery
    val trunk = R.drawable.bg_trunk
    val dock = R.drawable.dock
    /** the cream cards of the five drawers */
    val dockCards = listOf(Box4(0.0521f, 0.2598f, 0.125f, 0.2362f), Box4(0.2464f, 0.2638f, 0.1236f, 0.2323f), Box4(0.4393f, 0.2638f, 0.1236f, 0.2323f), Box4(0.6336f, 0.2638f, 0.1214f, 0.2323f), Box4(0.8264f, 0.2598f, 0.1229f, 0.2362f))
    const val DOCK_RATIO = 5.5118f
    val tag = R.drawable.tag
    /** the painted UI kit: enamel plate, silk ribbon, measuring tape, pin, letter, visiting card, linen */
    val kPlate = R.drawable.k_plate
    val kRibbon = R.drawable.k_ribbon
    val kTape = R.drawable.k_tape
    val kPin = R.drawable.k_pin
    val kLetter = R.drawable.k_letter
    val kCard = R.drawable.k_card
    val kCloth = R.drawable.k_cloth
}
