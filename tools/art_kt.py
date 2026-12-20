"""Writes app/src/main/java/app/mirror/ui/Art.kt from the cut drawables and design/art/meta.json.

    python tools/art_kt.py
"""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
META = json.loads((ROOT / "design" / "art" / "meta.json").read_text())
OUT = ROOT / "app" / "src" / "main" / "java" / "app" / "mirror" / "ui" / "Art.kt"


def seq(p, n):
    return ", ".join(f"R.drawable.{p}{i}" for i in range(n))


def box(b):
    return f"Box4({b['x']}f, {b['y']}f, {b['w']}f, {b['h']}f)"


lines = [
    "package app.mirror.ui",
    "",
    "import app.mirror.R",
    "",
    "/** A box inside a picture, as fractions of its width and height. */",
    "data class Box4(val x: Float, val y: Float, val w: Float, val h: Float)",
    "",
    "/** Drawables cut from the Codex sheets (written by tools/art_kt.py – do not edit by hand). */",
    "object Art {",
    "    /** The mirror spirit: calm, admire, remember, jealous, asleep, surprised. */",
    f"    val glass = intArrayOf({seq('g_', 6)})",
    "    /** Mirror frames from cracked to royal, and the glass opening in each. */",
    f"    val frame = intArrayOf({seq('fr_', 6)})",
    "    val frameHole = listOf(" + ", ".join(box(META[f'fr_{i}']) for i in range(6)) + ")",
    f"    val portrait = intArrayOf({seq('pf_', 6)})",
    "    val portraitHole = listOf(" + ", ".join(box(META[f'pf_{i}']) for i in range(6)) + ")",
    "    /** The demo wardrobe c_0…c_35, in the order of DEFS. */",
    f"    val cloth = intArrayOf({seq('c_', 36)})",
    "    /** hanger, camera, suitcase, wardrobe, chronicle, brush, crown, umbrella, lavender, cobweb, dust, spool, frame, candle, tape, moth */",
    f"    val icon = intArrayOf({seq('i_', 16)})",
    f"    val gem = intArrayOf({seq('gm_', 16)})",
    "    /** categories 0-5, warmth 6-11 (hot→frost), all year 12, places 13-20, wash 21, lent 22, search 23 */",
    f"    val icon2 = intArrayOf({seq('j_', 24)})",
    "    /** extra icons for the user's own kinds, occasions and places */",
    f"    val icon3 = intArrayOf({seq('m_', 24)})",
    "    val kHolder = R.drawable.k_holder",
    "    val room = R.drawable.bg_room",
    "    val night = R.drawable.bg_night",
    "    val wardrobe = R.drawable.bg_wardrobe",
    "    val gallery = R.drawable.bg_gallery",
    "    val trunk = R.drawable.bg_trunk",
    "    val dock = R.drawable.dock",
    "    /** the cream cards of the five drawers */",
    "    val dockCards = listOf(" + ", ".join(f"Box4({b[0]}f, {b[1]}f, {b[2]}f, {b[3]}f)" for b in META["dock"]) + ")",
    f"    const val DOCK_RATIO = {META['dock_ratio'] if 'dock_ratio' in META else 0}f",
    "    val tag = R.drawable.tag",
    "    /** the painted UI kit: enamel plate, silk ribbon, measuring tape, pin, letter, visiting card, linen */",
] + [f"    val k{k[2:].capitalize()} = R.drawable.{k}" for k in ("k_plate", "k_ribbon", "k_tape", "k_pin", "k_letter", "k_card", "k_cloth")] + [
    "}",
    "",
]
OUT.write_text("\n".join(lines), encoding="utf-8")
print("wrote", OUT)
