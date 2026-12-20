"""Draws the art of «Свет мой зеркальце» (Mirror) with the Codex CLI image tool.

Codex saves images into ~/.codex/generated_images/<session>/; the newest image of the session named in
the run's output is copied to art/sheets/<id>.png. Present sheets are skipped. Jobs run 4 at a time.

    python tools/gen_art.py               # everything missing
    python tools/gen_art.py glass frames  # only these
"""
import re
import shutil
import subprocess
import sys
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "art" / "sheets"
GEN = Path.home() / ".codex" / "generated_images"

HEAD = "Use your image generation tool to create ONE image. Do nothing else (no file copying, no code).\n\n"

STYLE = (
    "Style: a warm painterly gouache illustration like a fine 1950s-60s Eastern European fairy-tale book or a hand-painted classic animated film: "
    "soft brush texture, gentle candle and window light, rich but MUTED and faded palette (old silver, dull gold, cherry wood, bottle green, "
    "dusty rose, ochre, slate blue, old ivory), never neon, never candy-bright, never glossy 3D. "
    "Drawn by a skilled human illustrator, calm and believable, not a cartoon mascot and not a generated-looking picture. "
    "IMPORTANT for cutting out: every figure has a clean continuous dark outline and the paint stays strictly inside it; "
    "no splashes, no glow outside the outline, no ground shadow, no floor, no background texture."
)


def grid(cols, rows, pct=75):
    return (f"Layout: {cols} columns x {rows} rows of equal square cells on ONE flat, solid, perfectly uniform pure magenta (#FF00FF) background. "
            f"One figure per cell, centred, about {pct}% of the cell, with clear margin; nothing touches the cell borders. "
            "No text, no letters, no numbers, no grid lines, no cell frames, nothing else in the picture.")


def listed(items):
    return "\n".join(f"{i + 1}) {t}" for i, t in enumerate(items))


JOBS = {}

# ---------- the mirror itself: the glass with the spirit's face, and the frames it earns ----------

GLASS = (
    "Each figure is ONLY the oval glass of a magic wall mirror, upright, taller than wide (proportion about 3 wide : 4 tall), WITHOUT any frame: "
    "an old silvered mirror surface, cool grey-blue silver with soft foxing and faint age spots near the edge, a thin dark line around the oval. "
    "In the glass lives the MIRROR SPIRIT: a calm, noble, slightly ironic face formed of pale silver mist, like a reflection that is not yours: "
    "soft painted eyes with heavy lids, elegant arched brows, a fine nose and a small expressive mouth; no hair, no ears, no body, the face fades "
    "into the mist at its edges. Ageless, neither man nor woman, a little theatrical, like a wise old court lady or a vain poet."
)
FACES = """1) calm and friendly, looking at the viewer, a faint knowing smile
2) admiring and flattering: eyes closed in delight, brows raised, warm smile, a faint warm golden blush in the mist
3) remembering: eyes turned up and aside, the mist swirls softly in the upper part of the glass like a memory
4) jealous and sulking: face turned a little aside, eyes looking sideways, lips pursed, brows down
5) asleep: the glass misted over and dimmer, eyes peacefully closed, mouth relaxed
6) surprised: eyes wide, brows high, mouth a small round O"""

JOBS["glass"] = HEAD + f"""Image: a character sheet of the magic mirror's glass for a cosy app where a talking mirror remembers its owner's clothes.
{GLASS}
{STYLE}
{grid(3, 2, 85)}
Cells, left to right, top to bottom:
{FACES}
The SAME oval glass and the SAME face in every cell, same size and same position in the cell."""

FRAME_LEVELS = """1) a poor old frame of plain dark stained wood, chipped corners, a crack across the bottom, one small nail showing
2) a carved birch-wood frame in Russian folk style, simple carved leaves and small painted red-and-ochre flowers, warm honey colour
3) a cast bronze frame with soft green patina, simple ribbon moulding
4) a fine silver filigree frame, delicate lacy silver work, cool shine
5) a gilded baroque frame with carved acanthus leaves and a small carved crown on top, old dull gold
6) a royal enchanted frame of old dull gold set with a few cabochon gems (ruby, emerald, sapphire) and small seed pearls, a carved sun on top"""

JOBS["frames"] = HEAD + f"""Image: a sheet of six oval wall mirror FRAMES for a cosy fairy-tale app, front view, upright, each taller than wide (about 3 wide : 4 tall).
VERY IMPORTANT: each frame is EMPTY: the oval opening inside the frame is filled with the same flat pure magenta (#FF00FF) as the background, no glass, no reflection, nothing inside the opening. The opening is a clean oval and takes about 70% of the frame's width.
{STYLE}
These are objects: NO faces, NO eyes, NO mouths anywhere on the frames.
{grid(3, 2, 82)}
Frames from humble to royal, left to right, top to bottom:
{FRAME_LEVELS}
All six frames have the same outer size and the same oval opening size."""

# ---------- demo wardrobe: clothes as painted flat cut-outs ----------

CLOTHES_STYLE = (
    "Each item is a piece of clothing shown flat and neat, front view, as if laid out or on an invisible hanger, painted believably with real fabric "
    "texture and folds (wool, denim, leather, knit), like an illustration in a fine vintage fashion catalogue. No person, no mannequin, no hanger, "
    "no labels with letters. These are objects: NO faces, NO eyes."
)
CLOTHES = {
    "clothes1": ["a long camel wool coat", "a beige trench coat with a belt", "a navy quilted down puffer jacket", "a chunky grey cable-knit sweater",
                 "a cream knitted cardigan with wooden buttons", "a crisp white button-down shirt", "a navy-and-white striped breton top", "a faded blue denim jacket",
                 "a pair of blue straight jeans", "a pair of black tailored trousers", "a pleated mustard midi skirt", "a bottle-green wrap dress"],
    "clothes2": ["a long red knitted scarf with fringe", "a grey knitted beanie hat with a pompom", "a black wool beret", "a pair of brown leather ankle boots",
                 "a pair of white canvas sneakers", "a pair of green rubber rain boots", "a small brown leather crossbody bag", "a pair of red woollen mittens",
                 "a pair of round tortoiseshell sunglasses", "a straw summer hat with a black ribbon", "a pair of beige linen shorts", "a pair of brown leather sandals"],
    "clothes3": ["a light summer dress with a small faded floral print", "a grey hooded sweatshirt", "a black leather biker jacket", "a burgundy turtleneck sweater",
                 "a brown tweed blazer", "a pair of brown corduroy trousers", "a plain white t-shirt", "a dusty-rose silk blouse",
                 "a black evening slip dress", "a pair of beige chinos", "a pair of polished brown oxford shoes", "a slate-blue knitted wool vest"],
}
for k, items in CLOTHES.items():
    JOBS[k] = HEAD + f"""Image: a sheet of twelve clothes for a cosy app that keeps a wardrobe.
{CLOTHES_STYLE}
{STYLE}
{grid(4, 3, 78)}
Items in order (left to right, top to bottom):
{listed(items)}"""

# ---------- icons, gems, portrait frames ----------

ICONS = ["a wooden coat hanger", "an old box camera on a small tripod", "a small leather travel suitcase", "an open tall wooden wardrobe with two doors",
         "a thick leather-bound chronicle book with a ribbon", "a wooden clothes brush", "a small golden crown", "an open black umbrella",
         "a sprig of dried lavender", "a cobweb in a corner (a quarter circle web)", "a small grey puff of dust", "a wooden spool of red thread with a needle",
         "an empty oval gilt portrait frame", "a lit candle in a brass holder", "a tailor's measuring tape rolled up", "a small dark-grey moth with wings spread (an insect, plain)"]
JOBS["icons"] = HEAD + f"""Image: a sheet of small interface icons for a cosy fairy-tale wardrobe app, painted like tiny spot illustrations.
Style: bold, simple, instantly readable at a very small size (32 pixels): ONE object per icon, big clear silhouette, strong dark-brown outline, flat soft gouache fill in a muted palette (cherry wood, dull gold, old silver, bottle green, dusty rose, slate blue), very little inner detail, no background, no shadow, no ground.
These are objects: NO faces and NO eyes on any object. No text, no letters, no numbers anywhere.
{grid(4, 4, 70)}
Icons in order (left to right, top to bottom):
{listed(ICONS)}"""

GEMS = ["a round red ruby cabochon in a gold bezel", "an emerald-cut green emerald in a gold claw setting", "an oval deep blue sapphire in a silver bezel",
        "a purple amethyst drop", "a honey amber cabochon with a tiny leaf inside", "a single white pearl", "a milky moonstone with a blue sheen",
        "a dark red garnet cluster", "a sky-blue turquoise cabochon with dark veins", "a green jade disc with a hole", "an opal with soft play of colour",
        "a golden topaz", "a black onyx oval", "a pink coral branch bead", "a banded green malachite cabochon", "a pale yellow citrine"]
JOBS["gems"] = HEAD + f"""Image: a sheet of sixteen precious stones and inlays that get set into a magic mirror's frame as rewards in a cosy fairy-tale app.
{STYLE}
These are objects: NO faces, NO eyes. Each stone seen from the front, jewellery-catalogue clear, softly painted, not glossy 3D.
{grid(4, 4, 62)}
Stones in order (left to right, top to bottom):
{listed(GEMS)}"""

PORTRAITS = ["an oval gilt portrait frame with carved laurel", "a rectangular dark walnut portrait frame with a thin gold inner edge",
             "a small round brass frame with a ribbon bow on top", "a rectangular silver frame with beaded edge",
             "an arched-top cherry wood frame", "a square painted folk frame with small flowers in the corners"]
JOBS["portraits"] = HEAD + f"""Image: a sheet of six EMPTY picture frames for a portrait gallery in a cosy fairy-tale app, front view.
VERY IMPORTANT: the opening of every frame is filled with the same flat pure magenta (#FF00FF) as the background; nothing inside the opening.
{STYLE}
These are objects: NO faces, NO eyes.
{grid(3, 2, 80)}
Frames in order (left to right, top to bottom):
{listed(PORTRAITS)}"""

# ---------- backgrounds ----------

SCENE = (
    "Style: a warm painterly gouache illustration like a hand-painted background of a classic Eastern European animated fairy-tale film: soft brush "
    "texture, believable light and depth, muted faded palette (cherry wood, old silver, dull gold, bottle green, dusty rose, slate blue, old ivory). "
    "Calm and quiet. Nothing random added for decoration: no swirls, no sparkles, no rays, not every surface decorated."
)
BG = "Image: a background for a calm mobile app screen, portrait 9:16, filling the whole image edge to edge (no frame, no border).\n"
JOBS["room"] = HEAD + BG + f"""Scene: a quiet old bedroom wall in soft morning light, seen straight from the front. Faded dusty-rose wallpaper with a small old pattern on the upper part, dark cherry wood wainscot panelling below. The whole upper-middle of the wall (from 8% to 62% of the height, centre) is PLAIN EMPTY wall: a large mirror will be hung there later, so nothing is there, no mirror, no picture, no nail. At about 70% of the height the top of an old cherry wood dresser runs across the picture; on it, only at the far left a small glass perfume bottle and at the far right a brass candlestick with an unlit candle; the middle of the dresser top is empty. Soft window light falls from the left.
{SCENE}
No mirror, no people, no animals, no text."""
JOBS["night"] = HEAD + BG + f"""Scene: the same kind of quiet old bedroom wall at night, seen straight from the front: dark dusty-rose wallpaper, cherry wood wainscot, the top of a dresser at about 70% of the height with ONE lit candle in a brass holder at the right end giving a small warm light; blue moonlight from the left. The upper-middle of the wall (8% to 62% of the height, centre) is PLAIN EMPTY wall in soft darkness, nothing hangs there.
{SCENE} Deep blue and warm amber, low contrast.
No mirror, no people, no text."""
JOBS["wardrobe"] = HEAD + BG + f"""Scene: the inside of a big old cherry wood wardrobe, seen straight from the front, both doors open at the left and right edges (only the inner edge of each door visible, with a small brass key in the right door). Inside: a round wooden hanging rail runs across the whole width at about 18% of the height with NOTHING hanging on it; a wide empty wooden shelf at about 58% of the height and another empty shelf at about 84%. The back wall is faded bottle-green paper. A sprig of lavender tied with string hangs from the rail at the far left. Warm soft light from the top.
{SCENE}
No clothes, no hangers, no shoes, no boxes, no people, no text."""
JOBS["gallery"] = HEAD + BG + f"""Scene: a long quiet wall of an old manor gallery, seen straight from the front: dark bottle-green damask wallpaper with a soft faded pattern, a carved cherry wood rail at the bottom, a brass picture light glow at the top. The wall is EMPTY: no pictures, no frames (portraits will be placed later).
{SCENE}
No people, no frames, no text."""
JOBS["trunk"] = HEAD + BG + f"""Scene: an old open travel trunk seen from above at a slight angle, filling the whole picture: inside lined with faded striped ticking fabric in ochre and slate blue, leather straps lying open at the sides, brass corners, the lid at the top edge with a pocket. The inside of the trunk is EMPTY (clothes will be placed in it later).
{SCENE}
No clothes, no labels with letters, no people, no text."""

# ---------- UI objects: the chest of drawers that is the bottom menu, the hang tag of a thing ----------
JOBS["dock"] = HEAD + f"""Image: ONE very wide, low object for the bottom menu of a cosy fairy-tale wardrobe app: the front of a long low cherry-wood chest with FIVE small drawers side by side in one row, front view, perfectly straight and symmetric. All five drawers are the same width, closed and flush. Each drawer front has a WIDE EMPTY brass card-holder frame (a label frame like on an old library card catalogue) taking about 75% of the drawer width and about 40% of the drawer height, with a plain cream card inside (no letters), placed in the upper half; below it a small round brass knob. A thin moulded wooden top edge runs along the whole chest, NO feet, a flat plinth at the bottom. The object is about 4.5 times wider than tall and fills about 96% of the image width.
{STYLE}
These are objects: NO faces, NO eyes. No text, no letters, no numbers on the cards.
Background: ONE flat, solid, perfectly uniform pure magenta (#FF00FF) colour around the object. Nothing else in the picture."""

JOBS["tag"] = HEAD + f"""Image: ONE large blank hang tag of a piece of clothing, upright, front view, centred, filling about 80% of the image height: a tall rectangular tag of thick brown kraft card with the two top corners clipped off, a round reinforced brass-rimmed eyelet near the top, a loop of twisted cream cotton string going up from the eyelet; the card has a faint fibre texture, a thin printed double border line in dark brown and a few tiny worn spots. The whole inside of the tag is EMPTY plain card (text will be printed there later).
{STYLE}
No text, no letters, no numbers, no logo. Background: ONE flat, solid, perfectly uniform pure magenta (#FF00FF) colour around the tag."""


# ---------- the UI kit: painted controls (text is printed over them in code) ----------

KIT_TAIL = ("\n{STYLE}\nThese are objects: NO faces, NO eyes. No text, no letters, no numbers anywhere. "
            "Background: ONE flat, solid, perfectly uniform pure magenta (#FF00FF) colour around the object. Nothing else in the picture.")

def kit(body):
    return HEAD + body + KIT_TAIL.replace("{STYLE}", STYLE)

JOBS["k_plate"] = kit("Image: ONE long horizontal door name-plate used as a button, front view, perfectly straight and symmetric, centred, filling about 92% of the image width: a flat plate of deep cherry-red old enamel inside a thin raised frame of worn dull-gold brass, the two short ends rounded into gentle half-ovals, each end with a tiny brass screw head. The middle 70% of the plate is perfectly EVEN plain enamel with the same straight frame top and bottom (it will be stretched sideways), only a faint soft light reflection along the top edge. The plate is about 5 times wider than tall.")
JOBS["k_ribbon"] = kit("Image: ONE horizontal silk ribbon used as a button, front view, perfectly straight and symmetric, centred, filling about 94% of the image width: a flat band of faded dusty-rose (old rose) silk with a slight sheen and a thin darker woven edge line along the top and bottom; at BOTH ends the ribbon folds back once and ends in a forked swallow-tail cut. The middle 70% is a perfectly EVEN flat straight band (it will be stretched sideways), no wrinkles in the middle. The ribbon is about 6 times wider than tall.")
JOBS["k_tape"] = kit("Image: ONE straight horizontal piece of an old tailor's cloth measuring tape, front view, perfectly straight, centred, filling about 94% of the image width: soft yellowed cream oilcloth tape with slightly worn darker edges, a row of fine thin black tick marks along the top edge and along the bottom edge ONLY (short ticks, no digits, the middle band left empty), both ends cut straight with a few loose threads. The whole length is perfectly EVEN (it will be stretched sideways). The tape is about 6 times wider than tall.")
JOBS["k_pin"] = kit("Image: ONE dressmaker's straight pin, lying diagonally from upper-left to lower-right, filling about 80% of the image: a thin polished steel shaft with a sharp point at the lower right and a round pearl-white glass head with a soft highlight at the upper left. Simple, elegant, a clean dark outline.")
JOBS["k_letter"] = kit("Image: ONE small sheet of old ivory letter paper, upright, front view, centred, filling about 88% of the image height: the paper has softly deckled torn-like hand-made edges, a very thin faded gilt line just inside the edge, faint paper fibre texture, completely EMPTY inside; at the bottom centre, half on the paper, a round deep-red wax seal with an embossed small oval hand mirror motif and a short piece of faded green silk ribbon under the seal. Proportion about 3 wide : 4 tall.")
JOBS["k_card"] = kit("Image: ONE horizontal antique visiting card, front view, perfectly straight, centred, filling about 92% of the image width: thick cream-ivory card with a thin bevelled gilt edge all around, rounded corners, a tiny delicate engraved flourish in each of the four corners in faded silver-grey, faint paper texture, the whole inside EMPTY plain card. The card is about 3 times wider than tall.")
JOBS["k_cloth"] = kit("Image: ONE wide flat rectangle of fabric seen straight from the front, filling about 94% of the image width: soft unbleached cream-beige linen with a visible fine weave texture; along its TOP edge the fabric is folded over into a neat hem sewn with a row of small cherry-red running stitches; the other three edges are cut straight and clean. The fabric lies perfectly flat, evenly lit, no folds or wrinkles, completely empty. Proportion about 3 wide : 2 tall.")


ICONS2 = [
    # what it is
    "a long camel wool coat on a wooden hanger (outerwear)",
    "a neatly folded knitted sweater, seen from the front (tops)",
    "a pair of folded trousers, folded once (bottoms)",
    "a simple green dress on a wooden hanger (dresses)",
    "a pair of brown leather ankle boots side by side (shoes)",
    "a knitted hat with a pompom and a scarf (accessories)",
    # when to wear: hot to frost, then all year
    "a round warm golden sun with short rays (summer heat)",
    "a small sun half behind a soft white cloud (warm days)",
    "a soft grey cloud with a gentle breeze line and one green leaf (in-between weather)",
    "a closed folded umbrella with a falling orange leaf (autumn and spring)",
    "one large pale-blue snowflake (cold)",
    "a snowflake over a little row of icicles (hard frost)",
    "a small round wreath made of four parts: a green leaf, a flower, an orange leaf and a snowflake (all year round)",
    # where it is kept
    "a tall cherry-wood wardrobe with two closed doors (wardrobe)",
    "a low chest of drawers with three drawers and brass knobs (chest of drawers)",
    "a high wall cupboard shelf under a ceiling with a cardboard box on it (top shelf, mezzanine)",
    "a flat cardboard storage box under the edge of a bed (box under the bed)",
    "a wooden hallway coat rack on the wall with a coat and a hat on its hooks (hallway rack)",
    "a storeroom shelving unit with boxes and a basket (storeroom)",
    "a zipped fabric garment storage bag with a small window, folded clothes inside (storage bag)",
    "a small wooden country cottage with a red roof (at the parents' / summer house)",
    # extra
    "a round enamel washing basin with soap foam (in the wash)",
    "a small parcel wrapped in brown paper and tied with string (lent to a friend)",
    "a brass magnifying glass (search)",
]
JOBS["icons2"] = HEAD + f"""Image: a sheet of small interface icons for a cosy fairy-tale wardrobe app, painted like tiny spot illustrations.
Style: bold, simple, instantly readable at a very small size (32 pixels): ONE object per icon, big clear silhouette, strong dark-brown outline, flat soft gouache fill in a muted palette (cherry wood, dull gold, old silver, bottle green, dusty rose, slate blue, ochre), very little inner detail, no background, no shadow, no ground. All 24 icons in exactly the same style and line weight, as one matching set.
These are objects: NO faces and NO eyes on any object, no people. No text, no letters, no numbers anywhere.
{grid(6, 4, 68)}
Icons in order (left to right, top to bottom):
{listed(ICONS2)}"""

ICONS3 = [
    # more kinds of things
    "a striped one-piece swimsuit", "folded striped pyjamas", "a sports t-shirt with a stripe and a small towel", "a dark suit jacket with a tie",
    "a small leather handbag", "a gold ring with a small stone", "round glasses", "a pair of knitted mittens",
    "a pair of striped socks", "a leather belt rolled up", "a silk neck tie", "a pair of trainers (sneakers)",
    # more occasions and times
    "a beach umbrella over a little sand", "a leather briefcase (office)", "a gift box with a bow (celebration)", "a snowy mountain peak with skis (ski trip)",
    "a dumbbell (gym)", "a garden spade and watering can (country garden)", "a crescent moon with a star (evening out)", "a small house (at home)",
    # more storage
    "a woven wicker basket", "a wall hook with a hanging bag", "a closed cardboard box", "a red heart (favourites)",
]
JOBS["icons3"] = HEAD + f"""Image: a sheet of small interface icons for a cosy fairy-tale wardrobe app, painted like tiny spot illustrations.
Style: bold, simple, instantly readable at a very small size (32 pixels): ONE object per icon, big clear silhouette, strong dark-brown outline, flat soft gouache fill in a muted palette (cherry wood, dull gold, old silver, bottle green, dusty rose, slate blue, ochre), very little inner detail, no background, no shadow, no ground. All 24 icons in exactly the same style and line weight, as one matching set.
These are objects: NO faces and NO eyes on any object, no people. No text, no letters, no numbers anywhere.
{grid(6, 4, 68)}
Icons in order (left to right, top to bottom):
{listed(ICONS3)}"""

JOBS["k_holder"] = kit("Image: ONE small horizontal brass label holder like on an old library card-catalogue drawer, front view, perfectly straight and symmetric, centred, filling about 92% of the image width: a thin frame of worn dull-gold brass with a small round screw at each short end and a slightly curved lip at the bottom, holding a plain cream card (completely blank). The middle 70% is perfectly EVEN (it will be stretched sideways). About 4 times wider than tall.")


def image_of(output):
    m = re.search(r"session id:\s*([0-9a-f-]+)", output)
    if not m:
        return None
    pngs = sorted((GEN / m.group(1)).glob("*.png"), key=lambda p: p.stat().st_mtime)
    return pngs[-1] if pngs else None


def run(name):
    dst = OUT / f"{name}.png"
    if dst.exists():
        print("skip", name, flush=True)
        return
    cmd = [shutil.which("codex.cmd") or shutil.which("codex") or "codex", "exec", "--skip-git-repo-check", "--sandbox", "read-only", "-"]
    r = None
    for _ in range(2):
        r = subprocess.run(cmd, input=JOBS[name], text=True, encoding="utf-8", errors="replace", capture_output=True, cwd=str(ROOT))
        p = image_of((r.stdout or "") + (r.stderr or ""))
        if p is not None:
            shutil.copy(p, dst)
            print("ok", name, flush=True)
            return
    print("FAIL", name, (r.stdout or "")[-300:], (r.stderr or "")[-300:], flush=True)


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    want = sys.argv[1:]
    names = [k for k in JOBS if k in want] if want else list(JOBS)
    with ThreadPoolExecutor(4) as ex:
        list(ex.map(run, names))


if __name__ == "__main__":
    main()
