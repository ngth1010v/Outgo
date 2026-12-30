"""Retake the screens in raw/{en,vi} and the README's pictures in docs/ on a running emulator.

    python shots.py [en|vi|all] [group ...]     groups: main, add, draft, dark

See README.md for the emulator it needs. It clears the app's data.
"""
import sys
from pathlib import Path

from PIL import Image, ImageDraw

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parent / "guide-images"))
from guide_lib import ROOT, Device, center, seed, sh, wait  # noqa: E402
from guides import T, hide_keyboard, icon, type_amount  # noqa: E402

DOCS = ROOT / "docs"
# The README's name for each English raw screen.
README = {
    "add": "add", "home": "home", "analysis": "analysis-categories", "flow": "analysis",
    "savings": "accounts", "budget": "categories", "draft": "draft", "history": "history",
}


def demo(on):
    """A clean status bar: 19:30, full battery and Wi-Fi, no notifications."""
    send = "am broadcast -a com.android.systemui.demo -e command "
    if not on:
        return sh(send + "exit")
    sh("settings put global sysui_demo_allowed 1")
    for c in ("enter", "clock -e hhmm 1930", "battery -e level 100 -e plugged false",
              "network -e wifi show -e level 4 -e fully true -e mobile hide", "notifications -e visible false"):
        sh(send + c)


def screen(d):
    im = d.shot()
    # Some status icons stay next to the clock in demo mode: paint them over with the page colour.
    ImageDraw.Draw(im).rectangle((124, 20, 800, 105), fill=im.getpixel((500, 112)))
    return im


def save(d, name, im=None):
    im = im or screen(d)
    if name != "history":  # only the README shows it
        im.save(HERE / "raw" / d.lang / f"{name}.png", optimize=True)
    if d.lang == "en" and name in README:
        im.resize((540, 1200), Image.LANCZOS).save(DOCS / f"{README[name]}.png", optimize=True)
    print(d.lang, name, flush=True)


def tab(d, name, after=2.5):
    d.tab(name)
    d.tab(name, after)  # the first tap after launch is sometimes lost


def open_chart(d, name):
    """Open a budget's or savings account's chart, by the bar under its name."""
    x, y = center(d.find(name))
    d.tap((980, y + 122), 2.5)


def main_screens(d):
    seed(d)
    demo(True)
    hide_keyboard(d)
    tab(d, "home")
    save(d, "home")
    tab(d, "history")
    save(d, "history")
    tab(d, "categories")
    open_chart(d, "Food & drink")
    save(d, "budget")
    tab(d, "accounts")
    open_chart(d, "Emergency fund")
    save(d, "savings")
    tab(d, "analysis", 4)
    save(d, "analysis")
    for _ in range(12):
        hits = [b for t, _, b in d.dump() if t == d.L("Cash flow")]
        if hits and hits[0][1] < 480:
            break
        # Close to it, drag the title just under the header.
        d.scroll(1700, 1700 - min(1000, hits[0][1] - 400 if hits else 1000), 1500, 1.0)
    wait(2)
    save(d, "flow")
    tab(d, "home")
    for eye in [b for _, c, b in d.dump() if c.startswith(T(d, "Hide ", "Ẩn "))]:
        d.tap(center(eye), 0.6)
    wait(1.5)  # the last tap's ripple fades
    save(d, "private")


def add_screen(d):
    seed(d)
    demo(True)
    wait(1)
    frames = [(screen(d), 1200)]
    amount = T(d, "4.5", "45000")
    type_amount(d, amount[0])
    frames.append((screen(d), 700))
    d.type(amount[1:])
    frames.append((screen(d), 900))
    hide_keyboard(d)
    d.tap(icon(d, "Coffee", -1))
    frames.append((screen(d), 1200))
    save(d, "add", frames[-1][0])
    if d.lang != "en":
        return
    d.tap(center(d.find("Save")), 1.0)
    frames.append((screen(d), 1800))
    ims = [im.resize((360, 800), Image.LANCZOS).quantize(256, dither=Image.Dither.NONE) for im, _ in frames]
    ims[0].save(DOCS / "add-expense.gif", save_all=True, append_images=ims[1:], duration=[ms for _, ms in frames], loop=0, optimize=True)


def draft_screen(d):
    seed(d)
    demo(True)
    for en, vi, usd, vnd in (
        ("Groceries", "Đi chợ", "28", "320000"), ("Bus / Taxi", "Xe buýt / Taxi", "4", "25000"),
        ("Eating out", "Ăn ngoài", "13", "85000"), ("Coffee", "Cà phê", "5", "45000"),
        ("Household", "Đồ gia dụng", "36", "180000"), ("Fuel", "Xăng xe", "32", "95000"),
    ):
        type_amount(d, T(d, usd, vnd))
        hide_keyboard(d)
        d.tap(icon(d, T(d, en, vi), -1))
        d.tap(center(d.find("Add to draft")), 1.5)
        hide_keyboard(d)
    wait(4)  # the snackbar goes
    d.tap(center(d.find(T(d, "Draft (6) ›", "Nháp (6) ›"))), 2.5)
    save(d, "draft")


def dark_screen(d):
    seed(d, ["INSERT OR REPLACE INTO setting (key, value) VALUES ('theme_mode', 'dark')"])
    demo(True)
    wait(2)
    hide_keyboard(d)
    tab(d, "analysis", 4)
    save(d, "dark")


GROUPS = {"main": main_screens, "add": add_screen, "draft": draft_screen, "dark": dark_screen}

if __name__ == "__main__":
    langs = {"en": ["en"], "vi": ["vi"], "all": ["en", "vi"]}[sys.argv[1] if len(sys.argv) > 1 else "all"]
    try:
        for lang in langs:
            for group in sys.argv[2:] or GROUPS:
                GROUPS[group](Device(lang))
    finally:
        demo(False)
