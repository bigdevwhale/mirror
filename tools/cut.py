"""Cuts the Mirror's Codex sheets (art/sheets) into the prototype's pictures (design/art).

    python tools/cut.py            # everything
    python tools/cut.py glass      # only these sheets

glass (3x2) g_0..5: calm, admiring, remembering, jealous, asleep, surprised.
frames (3x2) fr_0..5 humble → royal; portraits (3x2) pf_0..5. Their openings go to design/art/meta.json.
clothes1..3 (4x3) c_0..35, icons (4x4) i_0..15, gems (4x4) gm_0..15, backgrounds bg_<name>.
"""
import json
import sys
from pathlib import Path

import numpy as np
from PIL import Image
from scipy import ndimage

ROOT = Path(__file__).resolve().parent.parent
SHEETS = ROOT / "art" / "sheets"
OUT = ROOT / "design" / "art"
MAX = 640


def dist(arr):
    """How far each pixel is from pure magenta (0 = exactly #FF00FF)."""
    r, g, b = arr[..., 0].astype(float), arr[..., 1].astype(float), arr[..., 2].astype(float)
    return np.sqrt((255 - r) ** 2 + g ** 2 + (255 - b) ** 2)


def key(im, flood=True):
    arr = np.array(im.convert("RGBA"))
    d = dist(arr)
    near = d < 100          # could be background (tighter than Inkling's: lavender and pink fur sit near magenta)
    if flood:
        lab, _ = ndimage.label(near)
        edge = set(np.unique(np.concatenate([lab[0], lab[-1], lab[:, 0], lab[:, -1]]))) - {0}
        bg = np.isin(lab, list(edge))
        # background shut inside a shape (between an arm and a bag): pure magenta patches of some size
        lab2, n2 = ndimage.label(d < 32)
        if n2:
            sizes = ndimage.sum(np.ones_like(lab2), lab2, range(n2 + 1))
            holes = np.isin(lab2, [k for k in range(1, n2 + 1) if sizes[k] >= 25])
            bg = bg | ndimage.binary_dilation(holes, iterations=2) & near
    else:
        bg = d < 110
    alpha = arr[..., 3].astype(float)
    alpha[bg & (d < 65)] = 0
    fringe = bg & (d >= 65)
    # pull the pink out of the fringe and fade it
    k = np.clip((100 - d) / 35, 0, 1)
    for c in (0, 2):
        ch = arr[..., c].astype(float)
        arr[..., c] = np.where(fringe, ch - (ch - arr[..., 1]) * k, ch).astype(np.uint8)
    alpha = np.where(fringe, alpha * (1 - k), alpha)
    # pixels next to the cut-out that still look pink lose their tint too
    grown = ndimage.binary_dilation(alpha == 0, iterations=1) & (alpha > 0) & (d < 120)
    for c in (0, 2):
        ch = arr[..., c].astype(float)
        arr[..., c] = np.where(grown, np.minimum(ch, arr[..., 1] + 40), ch).astype(np.uint8)
    # watercolour edges keep a pink cast: within a few pixels of the cut, pull magenta-ish pixels to grey and fade them
    arr[..., 3] = alpha.astype(np.uint8)
    r, g, b = (arr[..., i].astype(float) for i in range(3))
    m = np.minimum(r, b) - g
    band = ndimage.binary_dilation(arr[..., 3] < 20, iterations=6) & (arr[..., 3] > 0)
    # near the cut any pink cast goes; inside a figure only strong magenta (lilac fur and rosy cheeks stay)
    pink = (band & (m > 18)) | ((arr[..., 3] > 0) & (m > 48))
    k = np.clip((m - 18) / 70, 0, 1)
    for c, ch in ((0, r), (2, b)):
        arr[..., c] = np.where(pink, ch - (ch - g) * np.maximum(k, 0.6), ch).astype(np.uint8)
    a = arr[..., 3].astype(float)
    arr[..., 3] = np.where(pink, a * (1 - 0.85 * k), a).astype(np.uint8)
    # bits of pure background shut inside a figure (a lens, a gap under an arm)
    left = (r > 190) & (b > 190) & (g < 100)
    arr[..., 3] = np.where(left, 0, arr[..., 3]).astype(np.uint8)
    return Image.fromarray(arr)


def border_clean(cell):
    """Drops bits of the neighbouring cells: anything opaque that touches the cell's edge."""
    import numpy as np
    from scipy import ndimage
    arr = np.array(cell)
    lab, n = ndimage.label(arr[:, :, 3] > 30)
    edge = set(np.unique(np.concatenate([lab[0], lab[-1], lab[:, 0], lab[:, -1]]))) - {0}
    sizes = ndimage.sum(np.ones_like(lab), lab, range(n + 1))
    big = max(range(1, n + 1), key=lambda k: sizes[k]) if n else 0
    for k in edge:
        if k != big:
            arr[lab == k, 3] = 0
    return Image.fromarray(arr)


def frames(sheet, cols, rows, mx=MAX):
    im = key(Image.open(sheet))
    w, h = im.size
    cw, ch = w / cols, h / rows
    out = []
    for j in range(rows):
        for i in range(cols):
            cell = border_clean(im.crop((int(i * cw), int(j * ch), int((i + 1) * cw), int((j + 1) * ch))))
            box = cell.getchannel("A").point(lambda v: 255 if v > 30 else 0).getbbox()
            cell = cell.crop(box) if box else cell
            s = mx / max(cell.size)
            if s < 1:
                cell = cell.resize((max(1, round(cell.width * s)), max(1, round(cell.height * s))), Image.LANCZOS)
            out.append(cell)
    return out


def opening(im):
    """The see-through opening of a frame, as fractions of the picture: the clear area around the centre."""
    a = np.array(im.getchannel("A")) < 40
    lab, _ = ndimage.label(a)
    h, w = a.shape
    k = lab[h // 2, w // 2]
    if not k:
        return None
    ys, xs = np.nonzero(lab == k)
    return {"x": round(xs.min() / w, 4), "y": round(ys.min() / h, 4), "w": round((xs.max() - xs.min() + 1) / w, 4), "h": round((ys.max() - ys.min() + 1) / h, 4)}


def save(im, name, q=90):
    im.save(OUT / f"{name}.webp", "WEBP", quality=q, method=6)


def grid(name, cols, rows, prefix, size, want, start=0):
    f = SHEETS / f"{name}.png"
    if not f.exists() or (want and name not in want):
        return []
    out = frames(f, cols, rows)
    for n, fr in enumerate(out):
        fr.thumbnail((size, size), Image.LANCZOS)
        save(fr, f"{prefix}{start + n}")
    print(name)
    return out


def four_rows(g):
    """The painted wardrobe has two boards; the app wants three, for a row of small things (#11): the space under the
    first board is put together again from the same board and the same green wall, a little lower each."""
    w, h = g.size
    out = g.copy()
    y = round(.612 * h)
    for a, b, to in [(.612, .777, .690), (.777, .853, .745), (.612, .777, .798), (.777, .853, .853)]:
        t = round(to * h)
        out.paste(g.crop((0, round(a * h), w, round(b * h))).resize((w, t - y), Image.LANCZOS), (0, y))
        y = t
    return out


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    want = set(sys.argv[1:])
    mf = OUT / "meta.json"
    meta = json.loads(mf.read_text()) if mf.exists() else {}
    grid("glass", 3, 2, "g_", 560, want)
    for name, prefix, size in (("frames", "fr_", 720), ("portraits", "pf_", 420)):
        for n, fr in enumerate(grid(name, 3, 2, prefix, size, want)):
            meta[f"{prefix}{n}"] = opening(fr)
    for k in range(3):
        grid(f"clothes{k + 1}", 4, 3, "c_", 300, want, start=k * 12)
    grid("icons", 4, 4, "i_", 128, want)
    grid("gems", 4, 4, "gm_", 120, want)
    grid("icons2", 6, 4, "j_", 128, want)
    grid("icons3", 6, 4, "m_", 128, want)
    for one, size in (("dock", 1400), ("tag", 900), ("k_plate", 900), ("k_ribbon", 900), ("k_tape", 900), ("k_pin", 200), ("k_letter", 900), ("k_card", 900), ("k_cloth", 1000), ("k_holder", 600)):
        f = SHEETS / f"{one}.png"
        if f.exists() and (not want or one in want):
            im = key(Image.open(f))
            im = im.crop(im.getchannel("A").point(lambda v: 255 if v > 30 else 0).getbbox())
            im.thumbnail((size, size), Image.LANCZOS)
            save(im, one)
            if one == "dock":  # the cream cards of the five drawers, as fractions of the picture
                a = np.array(im.convert("RGB")).astype(int)
                cream = (a[..., 0] > 205) & (a[..., 1] > 190) & (a[..., 2] > 140)
                lab, n = ndimage.label(cream)
                boxes = sorted((sl for sl in ndimage.find_objects(lab) if (sl[1].stop - sl[1].start) > im.width * .06), key=lambda sl: sl[1].start)
                meta["dock"] = [[round(sl[1].start / im.width, 4), round(sl[0].start / im.height, 4), round((sl[1].stop - sl[1].start) / im.width, 4), round((sl[0].stop - sl[0].start) / im.height, 4)] for sl in boxes]
            if one == "tag" or one.startswith("k_"):
                meta[one] = [im.width, im.height]
            print(one)
    for bg in ["room", "night", "wardrobe", "gallery", "trunk"]:
        f = SHEETS / f"{bg}.png"
        if f.exists() and (not want or bg in want):
            g = Image.open(f).convert("RGB")
            g = g.resize((900, round(900 * g.height / g.width)), Image.LANCZOS)
            if bg == "wardrobe":
                g = four_rows(g)
            save(g, f"bg_{bg}", 80)
            print(bg)
    mf.write_text(json.dumps(meta, indent=1))
    (OUT / "meta.js").write_text("window.META = " + json.dumps(meta) + ";\n")


if __name__ == "__main__":
    main()
