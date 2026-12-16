"""Build the Google Play images in docs/google_play_release/{en,vi}/ and check the listing texts.

    python build.py

Needs Pillow, and Chrome or Edge to draw the pages. See README.md.
"""
import re
import shutil
import subprocess
import sys
import tempfile
from pathlib import Path

from PIL import Image

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent.parent
OUT = ROOT / "docs" / "google_play_release"

BROWSERS = [
    shutil.which("chrome"), shutil.which("google-chrome"), shutil.which("chromium"),
    r"C:\Program Files\Google\Chrome\Application\chrome.exe",
    r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe",
    "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome",
]

# The first screenshot is landscape, the rest are portrait: (file name, raw screen, title, subtitle).
# Keep price, ranking and "no ads" wording out of the images: Play's metadata policy forbids it.
HERO = {
    "en": ("Know where<br>your money goes", "Track expenses, budgets and savings<br>in one private app."),
    "vi": ("Biết tiền<br>của bạn đi đâu", "Theo dõi chi tiêu, ngân sách và tiết kiệm<br>trong một ứng dụng riêng tư."),
}
SHOTS = {
    "en": [
        ("02-add", "add", "Add an expense<br>in seconds", "Smart suggestions fill in the rest"),
        ("03-analysis", ("analysis", "flow"), "Understand<br>your spending", "100+ charts by day, month or year, laid out your way",
         False, ("Breakdown", "Trends", "Calendar", "Cash flow", "Forecast")),
        ("04-budgets", "budget", "Stay on top of<br>your budgets", "See what you can still spend each day"),
        ("05-savings", "savings", "Reach your<br>savings goals", "Track your pace toward each monthly target"),
        ("06-draft", "draft", "Enter now,<br>save together", "Collect transactions in a draft and check them first"),
        ("07-private", "private", "Private<br>and offline", "Your data stays on your phone. Hide balances with a tap."),
        ("08-dark", "dark", "Easy on the eyes,<br>day and night", "Pick a theme color and turn on dark mode", True),
    ],
    "vi": [
        ("02-add", "add", "Ghi khoản chi<br>trong vài giây", "Gợi ý thông minh điền giúp phần còn lại"),
        ("03-analysis", ("analysis", "flow"), "Hiểu rõ<br>chi tiêu của bạn", "100+ biểu đồ theo ngày, tháng, năm, sắp xếp tùy bạn",
         False, ("Cơ cấu", "Xu hướng", "Lịch", "Dòng tiền", "Dự báo")),
        ("04-budgets", "budget", "Chủ động<br>với ngân sách", "Biết mỗi ngày còn được chi bao nhiêu"),
        ("05-savings", "savings", "Đạt mục tiêu<br>tiết kiệm", "Theo dõi tiến độ mục tiêu mỗi tháng"),
        ("06-draft", "draft", "Nhập trước,<br>lưu một lần", "Gom giao dịch vào bản nháp và kiểm tra trước khi lưu"),
        ("07-private", "private", "Riêng tư<br>và ngoại tuyến", "Dữ liệu nằm trên máy bạn. Ẩn số dư chỉ với một chạm."),
        ("08-dark", "dark", "Dịu mắt<br>cả ngày lẫn đêm", "Chọn màu chủ đạo và bật chế độ tối", True),
    ],
}

# Only the launcher icon's two colours, in lighter and darker shades: green 17694C, gold FFC93C.
CSS = """
* { box-sizing: border-box; margin: 0; }
html, body { overflow: hidden; }
body { width: var(--w); height: var(--h); position: relative; color: #FFF1C2;
  background: radial-gradient(circle at 70% 35%, #1F7C5B 0, #17694C 45%, #115239 100%);
  font-family: "Segoe UI", Roboto, "Noto Sans", Arial, sans-serif; }
.ring { position: absolute; border-radius: 50%; border: 3px solid #FFC93C; opacity: .16; }
h1 { color: #FFC93C; font-weight: 700; line-height: 1.12; letter-spacing: -.02em; }
.phone { --r: calc(var(--pw) * .115); width: var(--pw); padding: calc(var(--pw) * .021); border-radius: var(--r);
  background: #0A3626; box-shadow: 0 0 0 2px #D79A1E, 0 40px 70px rgba(3, 30, 20, .55), 0 12px 24px rgba(3, 30, 20, .4); }
body.dark { background: radial-gradient(circle at 70% 35%, #183A2E 0, #0F241C 45%, #08140F 100%); }
.phone img { display: block; width: 100%; border-radius: calc(var(--r) - var(--pw) * .021); }
"""

# The dark variant (08-dark) swaps the green page for a near-black one.
DARK = '<script>document.body.classList.add("dark")</script>'


def portrait(lang, raw, title, subtitle, dark=False, chips=()):
    """[raw] is one screen, or a pair tilted toward each other in 3D, the second laid over the first."""
    raws = raw if isinstance(raw, tuple) else (raw,)
    imgs = [(HERE / "raw" / lang / f"{r}.png").as_uri() for r in raws]
    if len(imgs) == 1:
        phones = f'<div class="phone" style="--pw: 660px; left: 210px; top: 394px"><img src="{imgs[0]}"></div>'
    else:
        phones = "".join(
            f'<div class="phone pair" style="--pw: 480px; left: {left}px; top: {top}px; transform: {tilt}"><img src="{img}"></div>'
            for img, left, top, tilt in zip(imgs, (150, 450), (540, 640), (
                "perspective(2400px) rotateY(16deg) rotateX(4deg) rotateZ(-4deg)",
                "perspective(2400px) rotateY(-16deg) rotateX(4deg) rotateZ(4deg)",
            ))
        )
    # A row of short tags under the subtitle fills the gap above the phones.
    chip_row = f'<div class="chips">{"".join(f"<span>{c}</span>" for c in chips)}</div>' if chips else ""
    # The title and subtitle end above 384 px, so the taglines stay under Play's 20% of the image; the tags are extra.
    return f"""{DARK if dark else ""}<style>
    .ring {{ width: 1240px; height: 1240px; left: -80px; top: 520px; }}
    .text {{ position: absolute; top: 74px; left: 50px; right: 50px; text-align: center; }}
    h1 {{ font-size: 94px; }}
    p {{ margin-top: 22px; font-size: 37px; line-height: 1.3; white-space: nowrap; }}
    .phone {{ position: absolute; }}
    .chips {{ display: flex; justify-content: center; gap: 14px; margin-top: 34px; }}
    .chips span {{ padding: 8px 22px; border-radius: 99px; border: 2px solid rgba(255, 201, 60, .55);
      background: rgba(255, 201, 60, .1); color: #FFC93C; font-size: 28px; font-weight: 600; }}
    .pair {{ box-shadow: 0 0 0 2px #D79A1E, -40px 50px 80px rgba(3, 30, 20, .6), -10px 16px 28px rgba(3, 30, 20, .45); }}
    </style>
    <div class="ring"></div>
    <div class="text"><h1>{title}</h1><p>{subtitle}</p>{chip_row}</div>
    {phones}"""


def hero(lang, icon):
    title, subtitle = HERO[lang]
    img = (HERE / "raw" / lang / "home.png").as_uri()
    # Copies of the phone's outline stacked behind it give the tilted phone its thickness.
    edge = "".join(f'<i style="transform: translateZ(-{z}px)"></i>' for z in range(1, 27))
    return f"""<style>
    .ring {{ width: 1060px; height: 1060px; left: 950px; top: 10px; }}
    .text {{ position: absolute; left: 130px; top: 0; width: 1020px; height: 1080px;
      display: flex; flex-direction: column; justify-content: center; }}
    .brand {{ display: flex; align-items: center; gap: 28px; margin-bottom: 50px; font-size: 64px; font-weight: 600; }}
    .brand svg {{ width: 120px; height: 120px; border-radius: 28px; box-shadow: 0 0 0 2px #D79A1E, 0 12px 28px rgba(3, 30, 20, .45); }}
    h1 {{ font-size: 110px; }}
    p {{ margin-top: 36px; font-size: 44px; line-height: 1.4; }}
    .scene {{ position: absolute; left: 1260px; top: 62px; perspective: 2200px; }}
    .tilt {{ position: relative; transform-style: preserve-3d; transform: rotateX(8deg) rotateY(-24deg) rotateZ(4deg); }}
    .tilt i {{ position: absolute; inset: 0; border-radius: calc(425px * .115); background: #0A3626; box-shadow: 0 0 0 2px #8A6312; }}
    .tilt i:last-of-type {{ box-shadow: 0 0 0 2px #8A6312, -50px 60px 80px 10px rgba(3, 30, 20, .6); }}
    .phone {{ --pw: 425px; position: relative; box-shadow: 0 0 0 2px #FFC93C; }}
    </style>
    <div class="ring"></div>
    <div class="text"><div class="brand">{icon}<span>Outgo</span></div><h1>{title}</h1><p>{subtitle}</p></div>
    <div class="scene"><div class="tilt">{edge}<div class="phone"><img src="{img}"></div></div></div>"""


# The feature graphic's title, with the highlighted words in <em>, and its floating transactions:
# (asset icon, category colour, name, amount, x, y, card's tilt in degrees).
FEATURE = {
    "en": ("Know where<br>your money <em>goes</em>", [
        ("coffee", "#C8323C", "Coffee", "-4.50$"),
        ("rent", "#F6B132", "Rent", "-950.00$"),
        ("bus", "#1586C8", "Bus", "-1.25$"),
        ("shopping", "#7A2EA4", "Shopping", "-94.50$"),
    ]),
    "vi": ("Biết tiền<br>của bạn <em>đi đâu</em>", [
        ("coffee", "#C8323C", "Cà phê", "-45.000₫"),
        ("rent", "#F6B132", "Tiền nhà", "-5.500.000₫"),
        ("bus", "#1586C8", "Xe buýt", "-7.000₫"),
        ("shopping", "#7A2EA4", "Mua sắm", "-950.000₫"),
    ]),
}
# Where each card floats, and how it is tilted: (left, top, rotateY, rotateZ).
CARDS = [(640, 92, -5), (676, 166, 3), (630, 240, -2), (668, 314, 4)]


def feature(lang, _icon):
    """No phone and no app icon here: Play advises against both in a feature graphic."""
    title, items = FEATURE[lang]
    icons = HERE.parent.parent / "app" / "src" / "main" / "assets" / "icons"
    cards = "".join(
        f'<div class="card" style="left: {x}px; top: {y}px; transform: perspective(900px) rotateY(-14deg) rotateZ({rz}deg)">'
        f'<i style="background: {color}; -webkit-mask-image: url({(icons / f"{key}.png").as_uri()})"></i>'
        f'<span>{name}</span><strong>{amount}</strong></div>'
        for (key, color, name, amount), (x, y, rz) in zip(items, CARDS)
    )
    # Guilloche: ellipses turned around one centre, like the pattern on a banknote.
    guilloche = "".join(
        f'<ellipse cx="790" cy="250" rx="250" ry="90" transform="rotate({a} 790 250)"/>' for a in range(0, 180, 6)
    )
    return f"""<style>
    svg {{ position: absolute; inset: 0; }}
    h1 {{ position: absolute; left: 64px; top: 0; height: 500px; display: flex; align-items: center; font-size: 60px; }}
    h1 em {{ font-style: normal; background: linear-gradient(100deg, #FFE7A0, #FFC93C 45%, #F29A1D);
      -webkit-background-clip: text; color: transparent; filter: drop-shadow(0 3px 10px rgba(255, 201, 60, .35)); }}
    .card {{ position: absolute; width: 250px; display: flex; align-items: center; gap: 12px; padding: 14px 18px;
      border-radius: 16px; background: #F7F8F2; color: #1B2420; font-size: 18px; white-space: nowrap;
      box-shadow: -14px 20px 32px rgba(3, 30, 20, .5), -3px 6px 10px rgba(3, 30, 20, .3); }}
    .card i {{ width: 24px; height: 24px; -webkit-mask-size: contain; }}
    .card span {{ font-weight: 600; }}
    .card strong {{ margin-left: auto; color: #B3261E; font-weight: 600; }}
    </style>
    <svg width="1024" height="500">
      <defs><linearGradient id="gold" x1="0" x2="1" y1="0" y2="1">
        <stop offset="0" stop-color="#FFE7A0"/><stop offset=".5" stop-color="#FFC93C"/><stop offset="1" stop-color="#D79A1E"/>
      </linearGradient></defs>
      <g fill="none" stroke="#FFC93C" stroke-width="1" opacity=".09">{guilloche}</g>
      <g fill="none" stroke="url(#gold)">
        <circle cx="790" cy="250" r="190" stroke-width="2" opacity=".4"/>
        <circle cx="790" cy="250" r="235" stroke-width="1.5" opacity=".22"/>
        <circle cx="790" cy="250" r="285" stroke-width="1.2" opacity=".12"/>
      </g>
    </svg>
    {cards}
    <h1><span>{title}</span></h1>"""


def render(browser, body, size, out, scale=1.0, mode="RGB"):
    w, h = size
    html = f'<!doctype html><meta charset="utf-8"><style>{CSS} body {{ --w: {w}px; --h: {h}px; }}</style><body>{body}'
    out.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(ignore_cleanup_errors=True) as tmp:
        page, png = Path(tmp, "page.html"), Path(tmp, "page.png")
        page.write_text(html, encoding="utf-8")
        # Headless Chrome's viewport is a little shorter than its window: draw a taller one and crop it.
        subprocess.run(
            [browser, "--headless", "--disable-gpu", "--hide-scrollbars", "--allow-file-access-from-files",
             f"--user-data-dir={Path(tmp, 'profile')}", f"--force-device-scale-factor={scale}",
             f"--window-size={w},{h + 200}", f"--screenshot={png}", page.as_uri()],
            check=True, capture_output=True, timeout=90,
        )
        with Image.open(png) as im:
            im.crop((0, 0, round(w * scale), round(h * scale))).convert(mode).save(out, optimize=True)
    print(out.relative_to(ROOT))


def check_listing(path):
    """Every "(max N characters)" heading's code block must fit."""
    text = path.read_text(encoding="utf-8")
    fields = re.findall(r"^#+ ([^\n]+?) \(max ([\d,]+) characters\)$.*?^```\n(.*?)\n```$", text, re.M | re.S)
    assert len(fields) == text.count(" characters)\n"), f"{path}: a limited field has no code block"
    for name, limit, value in fields:
        limit = int(limit.replace(",", ""))
        assert len(value) <= limit, f"{path}: {name} has {len(value)} characters, the limit is {limit}"
        print(f"  {name}: {len(value)}/{limit}")


def main():
    browser = next((b for b in BROWSERS if b and Path(b).exists()), None)
    if not browser:
        sys.exit("Chrome or Edge not found")
    # icon.svg is the whole 108dp adaptive icon. A launcher shows its middle 72dp, so Play's icon does too.
    icon = (ROOT / "docs" / "icon.svg").read_text(encoding="utf-8")
    assert 'viewBox="0 0 512 512"' in icon
    icon = icon.replace('viewBox="0 0 512 512"', 'viewBox="85.333 85.333 341.333 341.333"')
    for lang in ("en", "vi"):
        out = OUT / lang
        render(browser, icon, (512, 512), out / "icon" / "icon-512x512.png", mode="RGBA")
        render(browser, feature(lang, icon), (1024, 500), out / "feature-graphic" / "feature-graphic-1024x500.png")
        render(browser, hero(lang, icon), (1920, 1080), out / "screenshots" / "01-intro.png", scale=1.5)
        for name, *shot in SHOTS[lang]:
            render(browser, portrait(lang, *shot), (1080, 1920), out / "screenshots" / f"{name}.png", scale=1.5)
        check_listing(out / "listing.md")


if __name__ == "__main__":
    main()
