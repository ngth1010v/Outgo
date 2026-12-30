"""Drive the emulator, take screenshots and mark them like the in-app guide images.

Used by guides.py; see README.md.
"""
import html
import io
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
from datetime import datetime, timezone
from pathlib import Path

from PIL import Image, ImageChops, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "app/src/main/res"
PKG = "io.github.ngth1010v.outgo.beta.debug"
WORK = Path(__file__).resolve().parent / "work"
# 24/11/2026 19:30 at UTC+7: the play-listing sample data ends there.
NOW_MS = int(datetime(2026, 11, 24, 12, 30, tzinfo=timezone.utc).timestamp() * 1000)

# Bottom bar, at 1080x2400.
BAR_Y = 2286
TAB = {"home": 96, "accounts": 246, "categories": 394, "add": 540, "analysis": 688, "history": 836, "settings": 984}

RED = (229, 57, 53)
STATUS_BAR = 72  # px cut off the top, at 1080x2400


def adb(*args, out=False):
    r = subprocess.run(["adb", *args], capture_output=True)
    if r.returncode:
        raise RuntimeError(f"adb {args}: {r.stderr.decode(errors='replace')}")
    return r.stdout if out else None


def sh(cmd):
    return adb("shell", cmd, out=True).decode("utf-8", errors="replace")


def wait(s=1.0):
    time.sleep(s)


# ---------- strings ----------

def _strings(folder):
    out = {}
    for e in ET.parse(RES / folder / "strings.xml").getroot().iter("string"):
        t = "".join(e.itertext())
        out[e.get("name")] = t.replace("\\'", "'").replace('\\"', '"').replace("\\n", "\n")
    return out


EN = _strings("values")
VI = _strings("values-vi")
# Names in the sample data (database seed and play-listing/sample_data.py), not in strings.xml.
DATA_VI = {
    "Food & drink": "Ăn uống", "Eating out": "Ăn ngoài", "Coffee": "Cà phê", "Groceries": "Đi chợ",
    "Housing": "Nhà ở", "Shopping": "Mua sắm", "Cash": "Tiền mặt", "Wallet": "Ví", "Bank": "Ngân hàng",
    "Checking": "Thẻ chính", "E-wallet": "Ví điện tử", "Spending": "Ví chi tiêu", "Emergency fund": "Quỹ dự phòng",
}
EN_BY_TEXT = {}
for k, v in EN.items():
    EN_BY_TEXT.setdefault(v, k)


class Device:
    def __init__(self, lang):
        self.lang = lang
        self.ui = None

    # ----- text -----
    def L(self, text):
        """The English UI text in this device's language (by its string key), or the text itself."""
        if self.lang == "en":
            return text
        if text in DATA_VI:
            return DATA_VI[text]
        key = EN_BY_TEXT.get(text)
        return VI.get(key, text) if key else text

    def dump(self):
        for _ in range(3):
            try:
                sh("uiautomator dump /sdcard/ui.xml")
                x = adb("exec-out", "cat /sdcard/ui.xml", out=True).decode("utf-8")
                self.ui = [
                    (html.unescape(m.group(1)), html.unescape(m.group(2)), tuple(map(int, m.group(3, 4, 5, 6))))
                    for m in re.finditer(
                        r'<node [^>]*?text="([^"]*)"[^>]*?content-desc="([^"]*)"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', x)
                ]
                return self.ui
            except Exception:
                wait(1)
        raise RuntimeError("uiautomator dump failed")

    def find(self, text, i=0, exact=True, tr=True):
        """Bounds of the i-th node whose text (or content description) is the text; i=-1 for the last."""
        t = self.L(text) if tr else text
        for _ in range(3):
            hits = [b for (tx, cd, b) in self.dump() if ((tx == t or cd == t) if exact else (t in tx or t in cd))]
            if hits:
                return hits[i]
            wait(1)
        raise LookupError(f"{t!r} not on screen")

    def has(self, text):
        t = self.L(text)
        return any(tx == t or cd == t for tx, cd, _ in self.dump())

    # ----- input -----
    def look(self):
        """The screen, small and grey: enough to tell a change from a blinking cursor."""
        return self.shot().crop((0, 110, 1080, 2400)).convert("L").resize((108, 229))

    def settle(self, limit=8):
        """Wait until two looks in a row are the same: a slow emulator outlasts a fixed wait."""
        last, same, end = self.look(), 0, time.time() + limit
        while same < 1 and time.time() < end:
            wait(0.4)
            now = self.look()
            same = same + 1 if changed(last, now) < 16 else 0
            last = now

    def tap(self, xy, after=1.2):
        sh(f"input tap {xy[0]} {xy[1]}")
        wait(after)
        self.settle()

    def press(self, xy, ms=900):
        sh(f"input swipe {xy[0]} {xy[1]} {xy[0]} {xy[1]} {ms}")

    def type(self, s, after=0.8):
        for part in re.split(r"(\.)", s):
            if part == ".":
                sh("input keyevent KEYCODE_PERIOD")
            elif part:
                sh(f"input text {part.replace(' ', '%s')!s}")
        wait(after)

    def type_word(self, s):
        """Type a word into the focused field. Gboard's Vietnamese Telex turns "logo" into "lôg"
        and "Visa" into "Vía"; typing the mark's key twice undoes the mark, so retry that way."""
        escaped = re.sub(r"([aeo])([^aeo]*)\1", r"\1\2\1\1", s)
        escaped = re.sub(r"([sfrxj])", r"\1\1", escaped)
        for attempt in (s, escaped):
            self.type(attempt)
            if any(tx == s for tx, _, _ in self.dump()):
                return
            for _ in range(len(attempt) + 2):
                sh("input keyevent KEYCODE_DEL")
        raise RuntimeError(f"could not type {s!r}")

    def back(self, after=1.0):
        sh("input keyevent BACK")
        wait(after)

    def tab(self, name, after=1.5):
        before = self.look()
        self.tap((TAB[name], BAR_Y), after)
        if changed(before, self.look()) < 16:  # already there, or the tap was lost
            self.tap((TAB[name], BAR_Y), after)

    def scroll(self, y1, y2, ms=1500, after=1.5, x=540):
        sh(f"input swipe {x} {y1} {x} {y2} {ms}")
        wait(after)

    def clock(self):
        sh(f"cmd alarm set-time {NOW_MS}")

    def shot(self):
        return Image.open(io.BytesIO(adb("exec-out", "screencap -p", out=True))).convert("RGB")


def changed(a, b):
    """How many pixels of two looks differ."""
    return sum(ImageChops.difference(a, b).histogram()[12:])


def center(b):
    return ((b[0] + b[2]) // 2, (b[1] + b[3]) // 2)


# ---------- marks ----------

_FONT = None


def font():
    global _FONT
    if _FONT is None:
        for f in ("C:/Windows/Fonts/segoeuib.ttf", "C:/Windows/Fonts/arialbd.ttf"):
            try:
                _FONT = ImageFont.truetype(f, 36)
                break
            except OSError:
                pass
        _FONT = _FONT or ImageFont.load_default()
    return _FONT


def badge(d, xy, n):
    x, y = xy
    r = 30
    d.ellipse((x - r, y - r, x + r, y + r), fill=RED, outline="white", width=4)
    d.text((x, y + 1), str(n), fill="white", font=font(), anchor="mm")


def draw_marks(im, marks):
    over = Image.new("RGBA", im.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(over)
    for m in marks:
        kind = m[0]
        if kind == "tap":  # ("tap", n, (x, y))
            _, n, (x, y) = m
            r = 44
            d.ellipse((x - r, y - r, x + r, y + r), fill=RED + (110,), outline=RED + (255,), width=5)
            if n:
                badge(d, (x + 38, y - 40), n)
        elif kind == "box":  # ("box", n, bounds)
            _, n, (l, t, r_, b) = m
            p = 10
            d.rounded_rectangle((l - p, t - p, r_ + p, b + p), radius=18, outline=RED + (255,), width=7)
            if n:
                badge(d, (r_ + p - 4, t - p + 4), n)
        elif kind == "arrow":  # ("arrow", (x1, y1), (x2, y2)) from where the finger starts to where it ends
            _, (x1, y1), (x2, y2) = m
            d.line((x1, y1, x2, y2), fill=RED + (255,), width=9)
            d.ellipse((x1 - 22, y1 - 22, x1 + 22, y1 + 22), fill=RED + (255,))
            import math
            a = math.atan2(y2 - y1, x2 - x1)
            h = 40
            pts = [(x2 + 6 * math.cos(a), y2 + 6 * math.sin(a)),
                   (x2 - h * math.cos(a - 0.45), y2 - h * math.sin(a - 0.45)),
                   (x2 - h * math.cos(a + 0.45), y2 - h * math.sin(a + 0.45))]
            d.polygon(pts, fill=RED + (255,))
    return Image.alpha_composite(im.convert("RGBA"), over).convert("RGB")


# ---------- guide ----------

class Guide:
    def __init__(self, dev, name):
        self.dev, self.name, self.frames = dev, name, []

    def frame(self, ms=700, marks=(), im=None):
        im = im or self.dev.shot()
        self.frames.append((draw_marks(im, marks), ms))
        return im

    # A marked frame, then the tap.
    def tap(self, n, target, ms=1300, after=1.2, i=0, mark=None):
        d = self.dev
        xy = target if isinstance(target, tuple) else center(d.find(target, i))
        self.frame(ms, [("tap", n, mark or xy)])
        d.tap(xy, after)
        return xy

    def tab(self, n, name, ms=1300, after=1.5):
        self.frame(ms, [("tap", n, (TAB[name], BAR_Y))])
        self.dev.tab(name, after)

    def save(self, last_ms=2200):
        assert self.frames, self.name
        frames = [(im, ms) for im, ms in self.frames]
        frames[-1] = (frames[-1][0], last_ms)
        out = []
        for im, _ in frames:
            im = im.copy()
            # The status bar is drawn over the page: paint its icons over with the page colour.
            ImageDraw.Draw(im).rectangle((0, 0, 1080, 108), fill=im.getpixel((4, 108)))
            im = im.crop((0, STATUS_BAR, 1080, 2400)).resize((540, 1164), Image.LANCZOS)
            # About 256 colours keep the flat fills exact and make lossless WebP small.
            out.append(im.quantize(256, method=Image.Quantize.FASTOCTREE, dither=Image.Dither.NONE).convert("RGB"))
        folder = RES / ("drawable-nodpi" if self.dev.lang == "en" else "drawable-vi-nodpi")
        path = folder / f"guide_{self.name}.webp"
        if len(out) == 1:
            out[0].save(path, lossless=True, quality=100, method=6)
        else:
            out[0].save(path, save_all=True, append_images=out[1:], duration=[ms for _, ms in frames],
                        loop=0, lossless=True, quality=100, method=6)
        WORK.mkdir(exist_ok=True)
        sheet = Image.new("RGB", (270 * len(out), 582))
        for k, im in enumerate(out):
            sheet.paste(im.resize((270, 582)), (270 * k, 0))
        sheet.save(WORK / f"{self.dev.lang}_{self.name}.png")
        print(f"{self.dev.lang} {self.name}: {len(out)} frames, {path.stat().st_size // 1024} KB", flush=True)


# ---------- device state ----------

def seed(dev, extra_sql=()):
    """Fresh app data with the play-listing sample data, in the device's language, opened on Add."""
    loc = "en-US" if dev.lang == "en" else "vi-VN"
    dev.clock()
    sh(f"pm clear {PKG}")
    sh(f"cmd locale set-app-locales {PKG} --locales {loc}")
    sh(f"am start -W -n {PKG}/io.github.ngth1010v.outgo.MainActivity")
    wait(5)
    sh(f"am force-stop {PKG}")
    WORK.mkdir(exist_ok=True)
    db = WORK / f"outgo_{dev.lang}.sqlite"
    for p in (db, Path(str(db) + "-wal"), Path(str(db) + "-shm")):
        p.unlink(missing_ok=True)
    db.write_bytes(adb("exec-out", f"run-as {PKG} cat databases/outgo.sqlite", out=True))
    Path(str(db) + "-wal").write_bytes(adb("exec-out", f"run-as {PKG} cat databases/outgo.sqlite-wal", out=True))
    subprocess.run([sys.executable, str(ROOT / "tools/play-listing/sample_data.py"), str(db), dev.lang],
                   check=True, capture_output=True, env={**__import__("os").environ, "PYTHONIOENCODING": "utf-8"})
    if extra_sql:
        import sqlite3
        c = sqlite3.connect(db)
        for q in extra_sql:
            c.execute(q)
        c.commit()
        c.close()
    adb("push", str(db), "/data/local/tmp/outgo.sqlite")
    sh(f"run-as {PKG} rm -f databases/outgo.sqlite-wal databases/outgo.sqlite-shm")
    sh(f"run-as {PKG} sh -c 'cat /data/local/tmp/outgo.sqlite > databases/outgo.sqlite'")
    sh("rm /data/local/tmp/outgo.sqlite")
    dev.clock()
    sh(f"am start -W -n {PKG}/io.github.ngth1010v.outgo.MainActivity")
    wait(4)
    dev.settle()
