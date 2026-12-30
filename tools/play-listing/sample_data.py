"""Fill a freshly seeded Outgo database with the sample data the store screenshots show.

    python sample_data.py <outgo.sqlite> <en|vi>

Take the file from a fresh install of a debug build, in the right language (see README.md). It must
be new: the script adds to whatever is there. Balances and monthly totals come from the app's own
triggers. The data ends on 24/11/2026, 19:30, so set the emulator's clock to that.
"""
import random
import sqlite3
import sys
from datetime import datetime, timedelta, timezone

TZ = timezone(timedelta(hours=7))
NOW = datetime(2026, 11, 24, 19, 30, tzinfo=TZ)
MONTHS = [6, 7, 8, 9, 10, 11]

path, lang = sys.argv[1], sys.argv[2]
vi = lang == "vi"
rnd = random.Random(7)
db = sqlite3.connect(path)
db.execute("PRAGMA foreign_keys = ON")
assert db.execute("SELECT COUNT(*) FROM trade").fetchone()[0] == 0, "start from a fresh database"


def t(vi_text, en_text):
    return vi_text if vi else en_text


def money(usd, vnd_thousand):
    """Stored in hundredths of the currency unit."""
    return round(vnd_thousand * 1000 * 100) if vi else round(usd * 100)


def ms(d):
    return int(d.timestamp() * 1000)


created = ms(datetime(2026, 6, 1, 7, 0, tzinfo=TZ))


def icon(key):
    row = db.execute("SELECT id FROM icon WHERE asset_key = ?", (key,)).fetchone()
    if row:
        return row[0]
    return db.execute("INSERT INTO icon (kind, asset_key, created_at) VALUES (0, ?, ?)", (key, created)).lastrowid


def account(name, key, color, kind, order, subs):
    def insert(n, parent, k, o):
        return db.execute(
            "INSERT INTO account (parent_id, name, icon_id, balance, color, account_type, sort_order, archived,"
            " created_at, updated_at) VALUES (?, ?, ?, 0, ?, ?, ?, 0, ?, ?)",
            (parent, n, icon(k), color - (1 << 32), kind, o, created, created),
        ).lastrowid

    parent = insert(name, None, key, order)
    return parent, [insert(n, parent, k, i) for i, (n, k) in enumerate(subs)]


WALLET = 2
_, (CHECKING,) = account(t("Ngân hàng", "Bank"), "bank", 0xFF1586C8, 0, 1, [(t("Thẻ chính", "Checking"), "card")])
_, (EWALLET,) = account(t("Ví điện tử", "E-wallet"), "ewallet", 0xFF7A2EA4, 0, 2, [(t("Ví chi tiêu", "Spending"), "ewallet")])
FUND_P, (FUND,) = account(
    t("Quỹ dự phòng", "Emergency fund"), "emergency", 0xFF13939F, 1, 3, [(t("Sổ tiết kiệm", "Savings book"), "bank")]
)
TRIP_P, (TRIP,) = account(t("Du lịch", "Holiday"), "travel", 0xFFF27C13, 1, 4, [(t("Đà Lạt", "Beach trip"), "travel")])
for acc, target in ((FUND_P, money(400, 4000)), (TRIP_P, money(150, 1500))):
    db.execute("INSERT INTO savings_month (account_id, month_key, enabled, target) VALUES (?, 202606, 1, ?)", (acc, target))

# Seeded category ids, the same in both languages: Food 1 (Eating out 2, Coffee 3, Groceries 4),
# Transport 5 (Fuel 6, Bus 7), Housing 9, Shopping 15, Entertainment 18, ... (OutgoDatabase.seed).
for cat, limit in ((1, money(650, 5500)), (5, money(160, 1200)), (15, money(250, 2000)), (18, money(120, 1000))):
    bid = db.execute(
        "INSERT INTO budget (kind, category_id, sort_order, created_at, enabled) VALUES (0, ?, ?, ?, 1)", (cat, cat, created)
    ).lastrowid
    db.execute("INSERT INTO budget_month (budget_id, month_key, enabled, limit_amount) VALUES (?, 202606, 1, ?)", (bid, limit))

trades = []


def add(kind, amount, acc, cat, when, note=None, to=None):
    if when <= NOW:
        trades.append((when, kind, amount, acc, cat, to, note))


def at(month, day, hour, minute=0):
    return datetime(2026, month, day, hour, minute, tzinfo=TZ)


def vary(usd, vnd, spread=0.25):
    """A round-looking amount near the given one: to 0.25 $ or 1,000 VND."""
    f = 1 + rnd.uniform(-spread, spread)
    return money(round(usd * f * 4) / 4, round(vnd * f))


# Opening balances (adjustments), the evening before the first month.
opening = datetime(2026, 5, 31, 20, 0, tzinfo=TZ)
for acc, amount in (
    (WALLET, money(420, 3500)), (CHECKING, money(3200, 24000)), (EWALLET, money(260, 2000)),
    (FUND, money(1500, 15000)), (TRIP, money(200, 2000)),
):
    add(2, amount, acc, None, opening)

for m in MONTHS:
    days = 30 if m in (6, 9, 11) else 31
    add(1, money(3100, 22000), CHECKING, 41, at(m, 1, 9), t("Lương tháng", "Monthly pay"))
    if m % 2 == 0 or m == 11:
        add(1, vary(280, 2500), CHECKING, 48, at(m, 12, 18, 20), t("Thiết kế logo", "Logo design"))
    add(1, vary(9, 95, 0.1), FUND, 46, at(m, 20, 8))
    add(0, money(950, 5500), CHECKING, 10, at(m, 2, 10, 15))
    add(0, vary(62, 620), CHECKING, 11, at(m, 5, 19, 40))
    add(0, vary(18, 110), CHECKING, 12, at(m, 5, 19, 45))
    add(0, money(40, 250), CHECKING, 13, at(m, 6, 12, 5))
    add(0, money(25, 120), CHECKING, 14, at(m, 6, 12, 8))
    add(4, money(260, 2600), CHECKING, None, at(m, 3, 8, 30), to=FUND)
    add(4, vary(150, 1500, 0.08), CHECKING, None, at(m, 16, 8, 30), to=FUND)
    add(4, money(120, 1200) if m == 11 else money(160, 1600), CHECKING, None, at(m, 4, 21), to=TRIP)
    add(4, money(140, 1500), CHECKING, None, at(m, 3, 17), to=WALLET)
    add(4, money(260, 2600), CHECKING, None, at(m, 2, 11), to=EWALLET)
    add(4, money(120, 1200), CHECKING, None, at(m, 15, 11), to=EWALLET)
    add(0, vary(55, 450), CHECKING, 16, at(m, 9, 15, 30), t("Áo khoác", "Jacket"))
    add(0, vary(38, 320), EWALLET, 17, at(m, 18, 20, 10), t("Đèn bàn", "Desk lamp"))
    add(0, vary(22, 180, 0.1), EWALLET, 19, at(m, 14, 20), t("Xem phim cuối tuần", "Weekend movie"))
    add(0, vary(28, 260), WALLET, 20, at(m, 21, 21), t("Gặp bạn bè", "With friends"))
    add(0, vary(20, 150), WALLET, 22, at(m, 11, 17, 25))
    add(0, vary(24, 210), CHECKING, 26, at(m, 19, 13, 10), t("Sách mới", "New novel"))
    add(0, vary(30, 200), WALLET, 29, at(m, 8, 16, 45))
    add(0, vary(45, 500), CHECKING, 34, at(m, 13, 18, 30), t("Quà sinh nhật", "Birthday gift"))
    for d in range(1, days + 1):
        wd = at(m, d, 0).weekday()
        if wd < 5:
            add(0, vary(4.5, 45, 0.15), EWALLET, 3, at(m, d, 8, 5 + d % 20), t("Cà phê sữa", "Latte"))
            if d % 2 == 0:
                add(0, vary(2.75, 25, 0.1), EWALLET, 7, at(m, d, 18, 10 + d % 30))
        if wd in (1, 3, 5):
            add(0, vary(13, 85), WALLET if wd == 5 else EWALLET, 2, at(m, d, 12, 10 + d % 40), t("Ăn trưa", "Lunch"))
        if wd in (2, 6):
            add(0, vary(34, 290), CHECKING, 4, at(m, d, 17, 20 + d % 30), t("Siêu thị", "Supermarket"))
        if wd == 5 and d % 14 < 8:
            add(0, vary(32, 95, 0.1), CHECKING, 6, at(m, d, 9, 30))

for when, kind, amount, acc, cat, to, note in sorted(trades, key=lambda x: x[0]):
    db.execute(
        "INSERT INTO trade (type, amount, account_id, category_id, to_account_id, occurred_at, month_key, note,"
        " created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
        (kind, amount, acc, cat, to, ms(when), when.year * 100 + when.month, note, ms(when), ms(when)),
    )

cards = [
    "EXPENSE_CATEGORY_SHARE", "EXPENSE_CATEGORY_MONTHS", "TRADE_CALENDAR", "TRADE_CASH_FLOW", "SAVING_BURNUP",
    "BUDGET_BURNDOWN", "ACCOUNT_DAILY", "TRADE_WEEK", "SUMMARY",
]
for key, value in {
    "currency": t("₫", "$"),
    "decimals": t("0", "2"),
    "number_style": t("dot_comma", "comma_dot"),
    "locale": lang,
    "app_mode": "expert",
    "mode_pending": "0",
    "tour_pending": "0",
    "analysis_layout_month": ";".join(f"{c}.ALL.........." for c in cards),
    # Without these, the app puts its Accounts and Categories charts on top of the layout above.
    "analysis_layout_month_balance_added": "1",
    "analysis_layout_month_category_added": "1",
}.items():
    db.execute("INSERT OR REPLACE INTO setting (key, value) VALUES (?, ?)", (key, value))

db.commit()
assert not db.execute("PRAGMA foreign_key_check").fetchall()
for name, balance in db.execute("SELECT name, balance / 100.0 FROM account WHERE parent_id IS NOT NULL"):
    assert balance > 0, f"{name} went negative: {balance}"
    print(f"{name}: {balance:,.2f}")
db.close()
