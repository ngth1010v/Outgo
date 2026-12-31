"""Retake the in-app guide images (res/drawable-nodpi and drawable-vi-nodpi, guide_*.webp).

    python guides.py [en|vi|all] [guide names...]

See README.md for the emulator it needs.
"""
import sys

from guide_lib import BAR_Y, TAB, Device, Guide, center, seed, sh, wait

G = {}
TOGGLE = (44, 202, 1036, 303)  # Expense / Income / Transfer


def guide(fn):
    G[fn.__name__] = fn
    return fn


# ---------- helpers ----------

def amount_box(d):
    """The amount, with the category under it."""
    b = d.find("Expense")
    return (40, b[3] + 60, 1040, b[3] + 430)


def add_screen(d):
    """Fresh Add screen: the app opens there with the amount focused."""
    d.tab("add")


def keyboard(d):
    return "mInputShown=true" in sh("dumpsys input_method | grep mInputShown")


def hide_keyboard(d):
    # The nav bar's hide-keyboard button, not Back: Back would also close a bottom sheet.
    if keyboard(d):
        d.tap((160, 2335), 1.0)


def type_amount(d, s):
    if not keyboard(d):
        d.tap((540, 450))
    d.type(s)


def T(d, en, vi):
    return en if d.lang == "en" else vi


def icon(d, label, i=0):
    """A quick pick's icon, above its label."""
    b = d.find(label, i)
    return ((b[0] + b[2]) // 2, b[1] - 75)


def row(d, label, x0=40, x1=1040, below=140):
    """A labelled field: the label and the box under it."""
    b = d.find(label)
    return (x0, b[1], x1, b[3] + below)


def switch(d, label, x=968, i=0):
    b = d.find(label, i)
    return (x, (b[1] + b[3]) // 2)


def findp(d, en, vi, i=0):
    """A node whose text contains this language's text."""
    return d.find(T(d, en, vi), i, exact=False)


def arrow(d, label):
    """The > at the end of a list row."""
    b = d.find(label)
    return (942, (b[1] + b[3]) // 2)


def filled(b):
    """A filled text field, from its label, which then sits on the top border."""
    y = (b[1] + b[3]) // 2
    return (42, y, 1038, y + 147)


def name_field(d, label, text, n, g):
    """Type a name into an editor's name field and mark it."""
    b = d.find(label)
    d.tap(center(b), 1.0)
    d.type_word(text)
    # Gboard can show the clipboard over the keyboard: keep it out of the pictures.
    hide_keyboard(d)
    g.frame(1300, [("box", n, (42, b[1] - 50, 1038, b[3] + 50))])


def pick_icon(d, g, n, group, row=0, col=0):
    """Select icon, then the icon at (row, col) of a group in the sheet: both taps marked n."""
    g.tap(n, "Select icon", after=2.0)
    # Drag the grid up once: the sheet opens fully, so the group's rows fit on screen.
    sh("input swipe 540 2150 540 1750 600")
    wait(1.5)
    chips_y = d.find("Choose an icon")[3] + 200  # the group chips, under "Import from device"
    t = d.L(group)
    for _ in range(6):
        chip = [b for tx, _, b in d.dump() if tx == t and b[1] < chips_y < b[3]]
        if chip:
            break
        sh(f"input swipe 900 {chips_y} 300 {chips_y} 400")
        wait(1)
    d.tap(center(chip[0]), 1.5)  # scrolls the grid to the group
    h = [b for tx, _, b in d.dump() if tx == t and b[1] > chips_y + 60][0]
    xy = (125 + 166 * col, h[3] + 80 + 138 * row)
    assert xy[1] < 2200, f"{group} row {row} is off screen"
    g.tap(n, xy, after=1.5)


def from_home(d):
    """Sample data, on Home."""
    seed(d)
    hide_keyboard(d)
    d.tab("home")
    d.tab("home")  # the first tap after launch is sometimes lost
    if not d.has("Free balance"):  # the first tap after launch is sometimes lost
        d.tab("home")


# ---------- welcome tour ----------

@guide
def tour_add(d):
    g = Guide(d, "tour_add")
    seed(d)
    g.frame(900)
    d.type("5")
    g.frame(1500, [("box", 1, amount_box(d))])
    hide_keyboard(d)
    g.frame(700)
    g.tap(2, "Coffee", i=-1)
    acc = d.find("Account")
    field = (acc[0], acc[1], 1040, acc[3] + 140)
    g.frame(1500, [("box", 3, field)])
    g.tap(4, "Save", after=1.0)
    g.frame()
    g.save()


# ---------- transactions ----------

@guide
def add(d):
    g = Guide(d, "add_1")
    from_home(d)
    g.frame()
    g.tab(1, "add")
    g.frame(1300, [("box", 2, TOGGLE)])
    type_amount(d, "5")
    g.frame(1300, [("box", 3, amount_box(d))])
    hide_keyboard(d)
    g.frame()
    g.save(1500)

    g = Guide(d, "add_2")
    g.frame()
    g.tap(4, icon(d, "Coffee", -1))
    g.frame()
    acc = d.find("Account")
    g.tap(5, (540, acc[3] + 70), after=1.5)
    g.frame(1100)
    d.tap(icon(d, "Wallet", -1), 1.5)
    g.frame()
    g.tap(6, "Save", after=1.0)
    g.frame()
    g.save()


@guide
def transfer(d):
    g = Guide(d, "transfer_1")
    from_home(d)
    g.frame()
    g.tab(1, "add")
    g.frame()
    g.tap(2, "Transfer")
    type_amount(d, "50")
    g.frame(1300, [("box", 3, amount_box(d))])
    hide_keyboard(d)
    g.frame()
    g.save(1500)

    g = Guide(d, "transfer_2")
    g.frame()
    g.tap(4, icon(d, "Checking", 1))
    g.frame()
    g.tap(5, icon(d, "Wallet", -1))
    g.frame()
    g.tap(6, "Save", after=1.0)
    g.frame()
    g.save()


@guide
def draft(d):
    g = Guide(d, "draft_1")
    from_home(d)
    g.frame()
    g.tab(1, "add")
    type_amount(d, "5")
    hide_keyboard(d)
    d.tap(icon(d, "Coffee", -1))
    acc = d.find("Account")
    g.frame(1500, [("box", 2, (40, amount_box(d)[1], 1040, acc[3] + 140))])
    g.tap(3, "Add to draft", after=1.5)
    g.frame()
    g.save(1500)

    g = Guide(d, "draft_2")
    type_amount(d, "12")
    hide_keyboard(d)
    d.tap(icon(d, "Eating out", -1))
    g.frame()
    g.tap(4, "Add to draft", after=1.5)
    g.frame()
    wait(4)  # the snackbar goes
    g.tap(5, T(d, "Draft (2) ›", "Nháp (2) ›"), after=1.5)
    g.frame(1100)
    g.tap(6, T(d, "Save to history (2)", "Lưu vào lịch sử (2)"), after=1.5)
    hide_keyboard(d)
    g.frame()
    g.save()


@guide
def predict(d):
    g = Guide(d, "predict")
    seed(d)
    type_amount(d, "5")
    hide_keyboard(d)
    g.frame(0, [("box", 0, row(d, "Account"))])
    g.save(0)


@guide
def exempt(d):
    g = Guide(d, "exempt")
    from_home(d)
    g.frame()
    g.tab(1, "add")
    type_amount(d, "5")
    hide_keyboard(d)
    d.tap(icon(d, "Coffee", -1))
    acc = d.find("Account")
    g.frame(1500, [("box", 2, (40, amount_box(d)[1], 1040, acc[3] + 140))])
    g.tap(3, switch(d, "Don't count toward budgets"))
    g.frame()
    g.tap(4, "Save", after=1.0)
    g.frame()
    g.save()


# ---------- accounts ----------

@guide
def accounts(d):
    g = Guide(d, "accounts")
    seed(d)
    hide_keyboard(d)
    d.tab("accounts")
    d.tab("accounts")  # the first tap after launch is sometimes lost
    d.tap(arrow(d, "Bank"))
    marks = [("box", 0, findp(d, "Add subaccount", "Thêm tài khoản con")), ("box", 0, findp(d, "Add account", "Thêm tài khoản", -1))]
    g.frame(0, marks)
    g.save(0)


@guide
def account_add(d):
    g = Guide(d, "account_add")
    from_home(d)
    g.frame()
    g.tab(1, "accounts")
    g.frame()
    g.tap(2, center(findp(d, "Add account", "Thêm tài khoản")), after=1.5)
    name_field(d, "Account name", "Momo", 3, g)
    pick_icon(d, g, 4, "Money & income", 1, 0)
    g.tap(5, "Save", after=1.5)
    g.frame()
    g.save()

    g = Guide(d, "account_sub")
    g.frame()
    g.tap(1, arrow(d, "Bank"))
    g.frame()
    g.tap(2, center(findp(d, "Add subaccount", "Thêm tài khoản con")), after=1.5)
    name_field(d, "Account name", "Visa", 3, g)
    g.tap(4, "Save", after=1.5)
    g.frame()
    g.save()


@guide
def privacy(d):
    g = Guide(d, "privacy_1")
    from_home(d)
    g.frame()
    g.tab(1, "accounts")
    g.frame()
    g.tap(2, "Bank", after=1.5)
    g.frame()
    g.save(1500)

    g = Guide(d, "privacy_2")
    g.frame()
    g.tap(3, switch(d, "Hide balance", 955))
    g.frame()
    g.tap(4, "Save", after=1.5)
    g.frame()
    g.save()


@guide
def savings(d):
    g = Guide(d, "savings_1")
    from_home(d)
    g.frame()
    g.tab(1, "accounts")
    g.frame()
    g.tap(2, "E-wallet", after=1.5)
    g.frame()
    b = d.find("Savings")
    g.frame(1300, [("box", 3, (b[0] - 140, b[1] - 20, b[2] + 140, b[3] + 20))])
    d.tap(center(b), 1.5)
    g.tap(0, "Confirm", after=1.5)  # its subaccounts become savings accounts too
    g.frame()
    g.save(1500)

    g = Guide(d, "savings_2")
    g.frame()
    g.frame(1300, [("arrow", (540, 1800), (540, 700))])
    d.scroll(1800, 700)
    g.frame(300)
    g.tap(4, switch(d, "Savings target"))
    for _ in range(3):  # the field opens under the switch, maybe off screen
        if any(d.L("Monthly savings target") in t for t, _, _ in d.dump()):
            break
        d.scroll(1600, 1100)
    b = d.find("Monthly savings target", exact=False)
    d.tap(center(b), 1.0)
    d.type(T(d, "100", "3000000"))
    hide_keyboard(d)
    d.scroll(1600, 1100)
    b = d.find("Monthly savings target", exact=False)
    g.frame(1300, [("box", 5, filled(b))])
    g.tap(6, "Save", after=1.5)
    g.frame()
    g.save()


@guide
def savings_3(d):
    g = Guide(d, "savings_3")
    seed(d)
    hide_keyboard(d)
    d.tab("accounts")
    d.tab("accounts")  # the first tap after launch is sometimes lost
    g.frame()
    g.tab(7, "home")
    d.scroll(1900, 900)
    g.frame()
    b = d.find("Emergency fund", -1)
    g.tap(8, (540, b[3] + 60), after=1.5)
    g.frame()
    g.save()


# ---------- categories ----------

def drag(g, n, start, end, steps=4, n_end=None):
    """Press and hold, then drag: a frame on the press, a few on the way, one before letting go."""
    d = g.dev
    sh(f"input motionevent DOWN {start[0]} {start[1]}")
    wait(1.0)
    g.frame(1300, [("tap", n, start)])
    for k in range(1, steps + 1):
        x = start[0] + (end[0] - start[0]) * k // steps
        y = start[1] + (end[1] - start[1]) * k // steps
        sh(f"input motionevent MOVE {x} {y}")
        wait(0.4)
        g.frame(300 if k < steps else 1300, [("tap", n_end if k == steps else 0, (x, y))])
    sh(f"input motionevent UP {end[0]} {end[1]}")
    wait(1.5)


@guide
def category_add(d):
    g = Guide(d, "category_add")
    from_home(d)
    g.frame()
    g.tab(1, "categories")
    g.frame(1300, [("arrow", (540, 1900), (540, 700))])
    for _ in range(3):
        d.scroll(1900, 500, 400, 0.6)
    wait(1)
    g.tap(2, center(findp(d, "Add category", "Thêm danh mục")), after=1.5)
    name_field(d, "Category name", "Gym", 3, g)
    pick_icon(d, g, 4, "Fun & sports", 0, 0)
    g.tap(5, "Save", after=1.5)
    g.frame()
    g.save()

    g = Guide(d, "category_sub")
    d.scroll(600, 1900, 400, 0.6)
    d.scroll(600, 1900, 400, 0.6)
    d.scroll(600, 1900, 400, 1.0)
    g.frame()
    g.tap(1, arrow(d, "Shopping"))
    g.frame()
    g.tap(2, center(findp(d, "Add subcategory", "Thêm danh mục con")), after=1.5)
    name_field(d, "Category name", "Online", 3, g)
    g.tap(4, "Save", after=1.5)
    g.frame()
    g.save()


@guide
def budget(d):
    g = Guide(d, "budget_1")
    from_home(d)
    g.frame()
    g.tab(1, "categories")
    g.frame()
    g.tap(2, "Housing", after=1.5)
    g.frame()
    g.save(1500)

    g = Guide(d, "budget_2")
    g.frame()
    g.tap(3, switch(d, "Monthly budget", 987))
    b = d.find("Monthly budget limit", exact=False)
    d.tap(center(b), 1.0)
    d.type(T(d, "1200", "8000000"))
    hide_keyboard(d)
    b = d.find("Monthly budget limit", exact=False)
    g.frame(1300, [("box", 4, filled(b))])
    g.tap(5, "Save", after=1.5)
    g.frame()
    g.save()

    g = Guide(d, "budget_3")
    g.frame()
    g.tab(6, "home")
    g.frame()
    b = d.find("Food & drink", -1)
    g.tap(7, (540, b[3] + 60), after=1.5)
    g.frame()
    g.save()


@guide
def icon_guide(d):
    g = Guide(d, "icon_1")
    from_home(d)
    g.frame()
    g.tab(1, "categories")
    g.frame()
    g.tap(2, "Shopping", after=1.5)
    g.frame()
    g.save(1500)

    g = Guide(d, "icon_2")
    g.frame()
    g.tap(3, "Select icon", after=2.0)
    g.frame(1100)
    g.frame(2200, [("tap", 4, center(d.find("Import from device", exact=False)))])
    g.save()


@guide
def reorder(d):
    g = Guide(d, "reorder")
    from_home(d)
    g.frame()
    g.tab(1, "accounts")
    g.frame()
    a, b = d.find("Cash"), d.find("Bank")
    start = (300, (a[1] + a[3]) // 2)
    drag(g, 2, start, (300, (b[1] + b[3]) // 2 + 60), 4, 3)
    g.frame()
    g.save()


# ---------- tracking ----------

@guide
def home(d):
    g = Guide(d, "home")
    seed(d)
    hide_keyboard(d)
    d.tab("home")
    d.tab("home")  # the first tap after launch is sometimes lost
    g.frame(0)
    g.save(0)


@guide
def analysis(d):
    g = Guide(d, "analysis")
    seed(d)
    hide_keyboard(d)
    d.tab("analysis", 3)
    d.tab("analysis", 3)  # the first tap after launch is sometimes lost
    g.frame(0)
    g.save(0)


@guide
def review(d):
    g = Guide(d, "history")
    from_home(d)
    g.frame()
    g.tab(1, "history")
    g.frame()
    g.tap(2, "Eating out", after=1.5)
    g.frame()
    g.save()

    g = Guide(d, "review_analysis")
    d.back()
    d.tab("home")
    g.frame()
    g.tab(1, "analysis", after=3)
    g.frame()
    g.tap(2, "Previous month", after=2.5)
    g.frame()
    g.tap(3, "Year", after=2.5)
    g.frame()
    g.save()


@guide
def filter_guide(d):
    g = Guide(d, "filter_1")
    from_home(d)
    g.frame()
    g.tab(1, "history")
    g.frame()
    g.tap(2, center(d.find("Filter")), after=1.5)
    g.frame(1100)
    g.save(1500)

    g = Guide(d, "filter_2")
    b = d.find("Note contains")
    d.tap(center(b), 1.0)
    d.type_word("logo")
    hide_keyboard(d)
    b = d.find("Note contains")
    g.frame(1300, [("box", 3, filled(b))])
    g.tap(4, (540, 400), after=1.5)
    g.frame()
    g.save()


def card_head(d, i=0):
    """The title row of the i-th chart card on screen (by its gear)."""
    gears = [b for t, c, b in d.dump() if c == d.L("Chart settings")]
    return gears[i]


@guide
def charts(d):
    g = Guide(d, "chart_add")
    from_home(d)
    g.frame()
    g.tab(1, "analysis", after=3)
    g.frame(1300, [("arrow", (540, 1900), (540, 700))])
    for _ in range(12):
        d.scroll(1900, 300, 250, 0.4)
    wait(1.5)
    g.tap(2, center(findp(d, "Add chart", "Thêm biểu đồ")), after=2)
    g.frame(1100)
    b = d.find("Account balance by day", exact=False) if False else None
    sheet = [x for x in d.dump() if x[0] and x[2][1] > 1300]
    target = sheet[4][2]
    g.tap(3, center(target), after=2)
    g.frame()
    g.save()

    g = Guide(d, "chart_options")
    d.tab("home")
    d.tab("analysis", 3)
    for _ in range(14):
        d.scroll(700, 2000, 250, 0.4)
    wait(1)
    g.frame()
    gear = center(card_head(d))
    g.tap(1, gear, after=2)
    g.frame()
    g.save()
    d.back()

    g = Guide(d, "chart_move")
    g.frame()
    gear = card_head(d)
    title = (400, (gear[1] + gear[3]) // 2)
    second = card_head(d, 1)
    drag(g, 1, title, (400, second[3] + 120), 4, 2)
    g.frame()
    g.save()

    g = Guide(d, "chart_remove")
    for _ in range(4):
        d.scroll(700, 2000, 250, 0.4)
    wait(1)
    g.frame()
    gear = card_head(d)
    title = (400, (gear[1] + gear[3]) // 2)
    drag(g, 1, title, (1060, title[1] + 60), 4, 2)
    g.frame()
    g.save()


# ---------- settings ----------

def settings_until(d, text):
    """Settings, scrolled until the text is in the upper part of the screen."""
    for _ in range(12):
        try:
            b = d.find(text)
            if b[1] < 1500:
                return b
        except LookupError:
            pass
        d.scroll(1800, 1000, 600, 1.0)
    return d.find(text)


@guide
def settings(d):
    g = Guide(d, "settings")
    seed(d)
    hide_keyboard(d)
    d.tab("settings")
    b = settings_until(d, "How to use the app")
    g.frame(0, [("box", 0, (30, b[1] - 20, 1050, b[3] + 70))])
    g.save(0)


@guide
def predict_setting(d):
    g = Guide(d, "predict_setting")
    from_home(d)
    g.frame()
    g.tab(1, "settings")
    a = settings_until(d, "Predict transaction")
    c = d.find(T(d, "Minimum confidence", "Độ tin cậy tối thiểu"), exact=False)
    g.frame(2200, [("box", 2, (30, a[1] - 20, 1050, c[3] + 120))])
    g.save()


@guide
def backup(d):
    for n, row_text in ((1, "Export backup"), (2, "Restore from backup")):
        g = Guide(d, f"backup_{n}")
        from_home(d)
        g.frame()
        g.tab(1, "settings")
        b = settings_until(d, row_text)
        g.frame(2200, [("box", 2, (30, b[1] - 20, 1050, b[3] + 70))])
        g.save()


# ---------- simple mode ----------

def simple_seed(d, tab=None):
    """Sample data in simple mode, on a tab (by its label: simple mode's bar has six, spaced otherwise)."""
    seed(d, ["UPDATE setting SET value = 'simple' WHERE key = 'app_mode'"])
    if tab:
        hide_keyboard(d)
        for _ in range(2):  # the first tap after launch is sometimes lost
            d.tap(center(d.find(tab, -1)), 2.0)


@guide
def simple_add(d):
    g = Guide(d, "simple_add")
    simple_seed(d)
    g.frame(900)
    type_amount(d, "5")
    g.frame(1500, [("box", 1, (40, 310, 1040, 640))])
    hide_keyboard(d)
    g.frame(700)
    g.tap(2, icon(d, "Coffee", -1))
    g.frame(700)
    g.tap(3, "Save", after=1.0)
    g.frame()
    g.save()


@guide
def simple_home(d):
    g = Guide(d, "simple_home")
    simple_seed(d, "Home")
    g.frame(0)
    g.save(0)


@guide
def simple_analysis(d):
    g = Guide(d, "simple_analysis")
    simple_seed(d, "Analysis")
    g.frame(0)
    g.save(0)


@guide
def simple_settings(d):
    g = Guide(d, "simple_settings")
    simple_seed(d, "Settings")
    b = settings_until(d, "How to use the app")
    g.frame(0, [("box", 0, (30, b[1] - 20, 1050, b[3] + 70))])
    g.save(0)


# ---------- app mode ----------

def bar(d, label):
    """A bottom bar icon by its label: simple mode's bar has six, spaced otherwise."""
    x, _ = center(d.find(label, -1))
    return (x, BAR_Y)


def set_mode(d, label):
    """Settings, App mode, then the mode."""
    d.tap(bar(d, "Settings"), 1.5)
    d.tap(center(d.find("App mode")), 1.5)
    d.tap(center(d.find(label, -1)), 2.5)


@guide
def modes(d):
    g = Guide(d, "modes_simple")
    simple_seed(d)
    hide_keyboard(d)
    save = d.find("Save")
    g.frame(2200, [("box", 1, (40, 310, 1040, save[1] - 60))])
    d.tap(bar(d, "Home"), 2.0)
    top, end = d.find("Spent this month"), d.find("Left in budgets")
    g.frame(2200, [("box", 2, (40, top[1] - 20, 1040, end[3] + 80))])
    g.save()

    g = Guide(d, "modes_expert")
    seed(d)
    hide_keyboard(d)
    g.frame(1800, [("box", 1, TOGGLE)])
    acc = d.find("Account")
    g.frame(1800, [("box", 2, (acc[0], acc[1], 1040, acc[3] + 140))])
    g.tab(3, "accounts")
    g.frame()
    g.save()


@guide
def mode_switch(d):
    for name, label in (("mode_to_simple", "Simple mode"), ("mode_to_expert", "Expert mode")):
        g = Guide(d, name)
        if label == "Simple mode":
            from_home(d)
        else:
            simple_seed(d, "Home")
        g.frame()
        g.tap(1, bar(d, "Settings"), after=1.5)
        g.frame()
        g.tap(2, "App mode", after=1.5)
        g.frame(1100)
        g.tap(3, label, after=2.5, i=-1)
        g.frame()
        g.save()


@guide
def mode_data(d):
    g = Guide(d, "mode_data")
    from_home(d)
    whole = (24, 330, 1040, 2190)
    for n, label in ((1, None), (2, "Simple mode"), (3, "Expert mode")):
        if label:
            set_mode(d, label)
        d.tap(bar(d, "History"), 2.0)
        for _ in range(3):  # back to the top, then down to the days with an income
            d.scroll(700, 2000, 250, 0.4)
        d.scroll(2000, 800)
        g.frame(2200, [("box", n, whole)])
    g.save()


@guide
def mode_cash(d):
    g = Guide(d, "mode_cash")
    simple_seed(d)
    type_amount(d, T(d, "5", "45000"))
    hide_keyboard(d)
    d.tap(icon(d, "Coffee", -1))
    d.tap(center(d.find("Save")), 1.5)
    set_mode(d, "Expert mode")
    d.tab("home")
    g.frame()
    g.tab(1, "accounts")
    g.frame()
    for _ in range(4):
        if d.has(T(d, "Cash 2", "Tiền mặt 2")):
            break
        d.scroll(1700, 900)
    b = d.find(T(d, "Cash 2", "Tiền mặt 2"))
    g.frame(2200, [("box", 2, (30, b[1] - 40, 1040, b[3] + 40))])
    g.save()


@guide
def display(d):
    g = Guide(d, "display_1")
    from_home(d)
    g.frame()
    g.tab(1, "settings")
    g.frame()
    for n, label in ((2, "Theme color"), (3, "Dark mode")):
        b = d.find(label)
        g.frame(1500, [("box", n, (30, b[1] - 30, 1040, b[3] + 30))])
    g.save()

    g = Guide(d, "display_2")
    g.frame()
    g.tap(4, switch(d, "Custom font size"), after=2.5)
    g.frame()
    b = findp(d, "Font size: ", "Cỡ chữ: ")
    g.frame(1500, [("box", 5, (30, b[1] - 20, 1040, b[3] + 150))])
    g.save()


if __name__ == "__main__":
    langs = {"en": ["en"], "vi": ["vi"], "all": ["en", "vi"]}[sys.argv[1] if len(sys.argv) > 1 else "all"]
    names = sys.argv[2:] or list(G)
    for lang in langs:
        d = Device(lang)
        for n in names:
            G[n](d)
