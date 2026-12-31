# Outgo — Kiến trúc hệ thống

> App Android quản lý chi tiêu: **nhẹ, mở nhanh, mở ra là vào thẳng màn "Thêm giao dịch"**.
> Toàn bộ dữ liệu người dùng nằm trong **một file SQLite duy nhất** để backup/restore chỉ bằng một lần copy.

## Mục lục

1. [Mục tiêu & ràng buộc](#1-mục-tiêu--ràng-buộc)
2. [Các quyết định chính](#2-các-quyết-định-chính)
3. [Tổng quan kiến trúc](#3-tổng-quan-kiến-trúc)
4. [Khởi động nhanh](#4-khởi-động-nhanh)
5. [Dữ liệu: một file SQLite](#5-dữ-liệu-một-file-sqlite)
6. [Navigation](#6-navigation)
7. [Các màn hình](#7-các-màn-hình)
8. [Icon: import PNG khi đang chạy](#8-icon-import-png-khi-đang-chạy)
9. [Backup & Restore](#9-backup--restore)
10. [Lịch sử giao dịch lớn](#10-lịch-sử-giao-dịch-lớn)
11. [Hiệu năng: chỉ tiêu & kỹ thuật](#11-hiệu-năng-chỉ-tiêu--kỹ-thuật)
12. [Kiểm thử](#12-kiểm-thử)
13. [Lộ trình](#13-lộ-trình)
14. [Giả định & câu hỏi mở](#14-giả-định--câu-hỏi-mở)

---

## 1. Mục tiêu & ràng buộc

| # | Yêu cầu | Hệ quả thiết kế |
|---|---------|-----------------|
| R1 | Một file `.sqlite` chứa toàn bộ dữ liệu người dùng | Icon người dùng import lưu dạng **BLOB trong DB**; setting cũng lưu trong DB |
| R2 | Mở app thật nhanh | Không dùng DI framework, không dùng thư viện chart/ảnh, có Baseline Profile, frame đầu tiên **không chờ DB** |
| R3 | Mở ra vào thẳng màn Trade | `startDestination = Trade` |
| R4 | Nhiều tài khoản, danh mục cha/con, budget, mục tiêu tiết kiệm | Schema quan hệ, xem [§5](#5-dữ-liệu-một-file-sqlite) |
| R5 | Lịch sử giao dịch lớn | Số liệu tổng hợp do **trigger** tự cập nhật, danh sách phân trang theo **keyset** |
| R6 | Icon PNG import khi đang chạy | Pipeline chuẩn hoá, dedupe bằng SHA-256, cache bitmap trong RAM |
| R7 | Tập trung vào chi | Mặc định là **Chi**, budget chỉ áp cho danh mục chi |

**Ngoài phạm vi (v1):** đồng bộ cloud, nhiều loại tiền, chuyển tiền giữa tài khoản, giao dịch định kỳ, trang Analysis.

---

## 2. Các quyết định chính

| Hạng mục | Lựa chọn | Lý do |
|----------|----------|-------|
| Ngôn ngữ / UI | Kotlin 2.x + Jetpack Compose (Material 3) | Một Activity, không có XML inflate, dễ đo và tối ưu bằng Baseline Profile |
| DB | Room trên **SQLite có sẵn của Android** | Không kèm thư viện native nên APK nhẹ và khởi động nhanh |
| minSdk | **30** (Android 11, SQLite ≥ 3.28) | Có sẵn `VACUUM INTO` (3.27), row-value (3.15), window function (3.25) |
| DI | Thủ công (`AppContainer`, khởi tạo `lazy`) | Hilt/Koin tốn thời gian ở bước khởi động |
| Navigation | Navigation Compose (route type-safe) | Chuẩn, hỗ trợ lưu/khôi phục state của từng tab |
| Bất đồng bộ | Coroutines + Flow | Room trả về `Flow` và tự phát lại khi bảng thay đổi |
| Chart | Tự vẽ bằng Compose `Canvas` | Chỉ có 1 dạng chart, thêm thư viện là thừa |
| Ảnh icon | Tự giải mã + `LruCache<Long, ImageBitmap>` | Coil/Glide quá nặng cho vài chục icon 128px |
| Icon điều hướng | Phosphor SVG chuyển thành VectorDrawable lúc build | Không dùng `material-icons-extended` (rất nặng) |
| Tiền | `Long` theo đơn vị 1/100 (schema 21+: 4,50$ = 450; 45.000₫ = 4.500.000) | Không có sai số dấu phẩy động; nhập được 2 số lẻ. Luôn hiển thị `<số><ký hiệu>`, không cách, với mọi loại tiền (`Money.format`) |
| Thời gian | `occurred_at` (epoch ms UTC) + `month_key` (yyyyMM, giờ địa phương) | Truy vấn theo tháng bằng số nguyên, có index |
| Module | 1 module `:app` + `:baselineprofile` | App nhỏ, tách nhiều module chỉ thêm độ phức tạp |

---

## 3. Tổng quan kiến trúc

### 3.1 Các lớp

```mermaid
flowchart TB
    subgraph UI["UI layer — Compose"]
        direction LR
        TradeS["TradeScreen"]
        HomeS["HomeScreen"]
        BalS["BalanceScreen"]
        CatS["CategoryScreen"]
        HistS["HistoryScreen"]
        SetS["SettingScreen"]
    end

    subgraph VM["State layer — ViewModel + StateFlow"]
        direction LR
        TradeVM
        HomeVM
        BalVM["BalanceVM"]
        CatVM["CategoryVM"]
        HistVM["HistoryVM"]
        SetVM["SettingVM"]
    end

    subgraph DATA["Data layer — Repository"]
        direction LR
        TradeRepo
        AccountRepo
        CategoryRepo
        BudgetRepo
        IconStore
        BackupManager
        SettingRepo
    end

    subgraph STORE["Storage"]
        direction LR
        Room[("outgo.sqlite<br/>Room + triggers")]
        Assets[/"assets/icons<br/>icon có sẵn"/]
        Prefs[/"SharedPreferences<br/>chỉ cache lúc khởi động"/]
    end

    UI -- "event" --> VM
    VM -- "UiState (StateFlow)" --> UI
    VM --> DATA
    DATA --> Room
    IconStore --> Assets
    SettingRepo -. "mirror theme" .-> Prefs
```

**Nguyên tắc:**

- **Dữ liệu chỉ chảy một chiều:** UI gửi event, ViewModel xử lý và phát ra `UiState`.
- Repository chỉ trả `Flow` hoặc `suspend fun`, không bao giờ chạy trên main thread.
- **Không có lớp UseCase riêng.** Logic nghiệp vụ nằm trong Repository, còn phần liên quan đến số dư và thống kê nằm trong **trigger SQL**.
- `SharedPreferences` **không** chứa dữ liệu người dùng. Nó chỉ giữ bản sao của theme và locale để frame đầu vẽ đúng màu mà không phải mở DB.

### 3.2 Cấu trúc package

```text
app/src/main/java/io/github/ngth1010v/outgo/
├── OutgoApp.kt                 # Application: tạo AppContainer, mở DB trước ở background
├── MainActivity.kt             # single activity, setContent { OutgoRoot() }
├── di/AppContainer.kt          # DI thủ công, mọi thứ đều lazy
├── data/
│   ├── db/                     # OutgoDatabase, Entities, DAOs, Migrations, Triggers.kt
│   ├── repo/                   # TradeRepo, AccountRepo, CategoryRepo, BudgetRepo, SettingRepo
│   ├── icon/                   # IconStore, IconImporter, IconCache
│   └── backup/                 # BackupManager, RestoreValidator
├── ui/
│   ├── nav/                    # Routes, OutgoNavHost, BottomBar
│   ├── theme/                  # màu, typography, BudgetColors
│   ├── component/              # AmountField, IconGrid, BudgetProgress, PlusRow, EditSheet
│   ├── trade/  home/  balance/  category/  history/  analysis/  setting/  guide/
└── util/                       # MoneyFormat, MonthKey, Clock
app/src/main/assets/icons/      # icon có sẵn (PNG)
app/src/main/res/drawable/      # ph_*.xml (Phosphor vector cho bottom bar)
baselineprofile/                # Macrobenchmark + BaselineProfileGenerator
```

### 3.3 Đồ thị phụ thuộc (DI thủ công)

```mermaid
flowchart LR
    App["OutgoApp"] --> C["AppContainer"]
    C -->|lazy| DB[("OutgoDatabase")]
    C -->|lazy| IC["IconCache"]
    DB --> TR["TradeRepo"] & AR["AccountRepo"] & CR["CategoryRepo"] & BR["BudgetRepo"] & SR["SettingRepo"]
    DB --> IS["IconStore"]
    IC --> IS
    DB --> BM["BackupManager"]
    TR & AR & CR --> TVM["TradeVM"]
    AR & BR & TR --> HVM["HomeVM"]
```

---

## 4. Khởi động nhanh

### 4.1 Chiến lược

Vấn đề chính của cold start là **Compose phải biên dịch JIT lần đầu** và **việc mở DB**. Cách xử lý:

1. **Baseline Profile + Startup Profile.** Các đường code của màn Trade được biên dịch AOT sẵn, giảm khoảng 30–40% thời gian frame đầu.
2. **Frame đầu không phụ thuộc DB.** Màn Trade gồm các phần tĩnh (nút Thu/Chi, ô tiền `0`, ngày giờ hiện tại) và các **ô giữ chỗ có kích thước cố định** cho lưới danh mục. Khi dữ liệu về, giao diện không bị nhảy layout.
3. **Mở DB song song.** `OutgoApp.onCreate` chạy `appScope.launch(IO) { db.openHelper.writableDatabase }` trong lúc Activity dựng UI.
4. **Một truy vấn duy nhất cho màn Trade.** Danh mục gần đây, danh mục dùng nhiều và danh sách tài khoản được lấy trong một transaction đọc.
5. **Không có công việc thừa trong `Application`:** không dùng App Startup, không khởi tạo WorkManager, không bật analytics.
6. Build với R8 full mode, `isShrinkResources = true`, chỉ giữ ngôn ngữ `vi`/`en`.

### 4.2 Trình tự cold start

```mermaid
sequenceDiagram
    autonumber
    participant OS as Android
    participant App as OutgoApp
    participant IO as IO thread
    participant Act as MainActivity
    participant VM as TradeVM
    participant DB as outgo.sqlite

    OS->>App: onCreate()
    App->>App: AppContainer (lazy, gần như 0ms)
    App-)IO: prewarm: mở DB (WAL)
    IO->>DB: open + PRAGMA
    OS->>Act: onCreate()
    Act->>Act: đọc theme từ Prefs (đồng bộ, rất nhỏ)
    Act->>Act: setContent → NavHost(start = Trade)
    Act->>VM: tạo ViewModel
    VM-)IO: loadPickerData(type = EXPENSE)
    Act-->>OS: Frame đầu (UI tĩnh + ô giữ chỗ)
    Note over Act,OS: TTFF — mục tiêu < 400ms
    IO->>DB: recent5 + top5 + accounts (1 transaction)
    DB-->>VM: PickerData
    VM-->>Act: UiState.Ready
    Act->>OS: reportFullyDrawn()
    Note over Act,OS: TTFD — mục tiêu < 600ms
```

### 4.3 Ngân sách thời gian (máy tầm trung, cold start)

```mermaid
gantt
    title Ngân sách cold start (ms)
    dateFormat x
    axisFormat %L
    section Hệ thống
    Tạo process + bindApplication :a1, 0, 150
    section App
    OutgoApp.onCreate             :a2, 150, 170
    Activity + setContent         :a3, 170, 280
    Compose frame đầu             :a4, 280, 380
    section Nền
    Mở DB (song song)             :b1, 170, 260
    Truy vấn picker               :b2, 280, 320
    section Hoàn tất
    Hiển thị dữ liệu + fullyDrawn :a5, 380, 450
```

---

## 5. Dữ liệu: một file SQLite

### 5.1 File và tên

- Đường dẫn: `/data/data/<app id>/databases/outgo.sqlite`, với app id là `io.github.ngth1010v.outgo` (bản Google Play) hoặc `io.github.ngth1010v.outgo.beta` (bản beta APK trên GitHub).
- `PRAGMA application_id = 0x4F55544F` (chữ "OUTO") dùng để nhận diện file khi restore.
- `PRAGMA user_version` do Room quản lý, là **phiên bản schema**.
- `journal_mode = WAL`, `synchronous = NORMAL`, `foreign_keys = ON`.

> **Về chữ "một file":** khi app đang chạy, WAL tạo thêm hai file tạm `-wal` và `-shm`. Đây là file vận hành, **không phải dữ liệu riêng**. Khi backup, app dùng `VACUUM INTO` nên file xuất ra **luôn là một file duy nhất và nhất quán** (xem [§9](#9-backup--restore)).

### 5.2 Sơ đồ quan hệ

```mermaid
erDiagram
    ICON ||--o{ ACCOUNT : "icon_id"
    ICON ||--o{ CATEGORY : "icon_id"
    ICON ||--o{ BUDGET : "icon_id"
    CATEGORY ||--o{ CATEGORY : "parent_id"
    ACCOUNT ||--o{ TRADE : "account_id"
    CATEGORY ||--o{ TRADE : "category_id (con)"
    CATEGORY ||--o{ CATEGORY_MONTH_STAT : "tổng theo tháng"
    CATEGORY ||--o| BUDGET : "LIMIT"
    ACCOUNT ||--o{ BUDGET : "SAVING"

    ICON {
        int id PK
        int kind "0 BUILTIN, 1 USER"
        text asset_key "BUILTIN"
        blob png "USER, <= 128px"
        text sha256 UK
        int created_at
    }
    ACCOUNT {
        int id PK
        text name
        int icon_id FK
        int balance "trigger duy trì"
        int sort_order
        int archived
        int created_at
        int updated_at
    }
    CATEGORY {
        int id PK
        int parent_id FK "NULL = cha"
        int type "0 EXPENSE, 1 INCOME"
        text name
        int icon_id FK
        int color "ARGB cho chart"
        int sort_order
        int use_count "trigger duy trì"
        int last_used_at "trigger duy trì"
        int archived
        int created_at
    }
    TRADE {
        int id PK
        int type "0 EXP, 1 INC, 2 ADJ_IN, 3 ADJ_OUT"
        int amount "luôn > 0"
        int account_id FK
        int category_id FK "NULL nếu ADJ"
        int occurred_at "epoch ms"
        int month_key "yyyyMM"
        text note
        int created_at
        int updated_at
    }
    CATEGORY_MONTH_STAT {
        int category_id PK
        int month_key PK
        int total
        int trade_count
    }
    BUDGET {
        int id PK
        int kind "0 LIMIT, 1 SAVING"
        text name "SAVING"
        int icon_id FK
        int category_id FK "LIMIT, UNIQUE"
        int limit_amount "LIMIT, theo tháng"
        int account_id FK "SAVING"
        int target_amount "SAVING"
        int deadline "SAVING, nullable"
        int sort_order
        int created_at
    }
    SETTING {
        text key PK
        text value
    }
```

**Quy tắc dữ liệu:**

| Quy tắc | Cách đảm bảo |
|---------|--------------|
| `amount` luôn dương, dấu được suy ra từ `type` | `CHECK (amount > 0)`, ô nhập tiền chặn dấu `-` |
| Giao dịch Thu/Chi chỉ gắn vào **danh mục con** | Kiểm tra ở `TradeRepo` và `CHECK` cho `category_id` |
| Danh mục con có cùng `type` với danh mục cha | Kiểm tra ở `CategoryRepo` (cây Thu và cây Chi tách riêng) |
| Chỉnh "số dư hiện tại" của tài khoản | Tạo giao dịch `ADJ_IN`/`ADJ_OUT` với phần chênh lệch, **không** ghi đè `balance` |
| Danh sách Chi và Thu riêng biệt | Lọc theo `type`, dùng index `(type, occurred_at, id)` |
| Mỗi danh mục có tối đa 1 budget LIMIT | `UNIQUE(category_id)` |

### 5.3 Trigger là nguồn sự thật cho số liệu tổng hợp

Ba giá trị `account.balance`, `category_month_stat` và `category.use_count/last_used_at` **chỉ được thay đổi bởi trigger** trên bảng `trade`. Nhờ vậy, dù ghi dữ liệu từ đâu (màn Trade, sửa lịch sử, restore, migration), số liệu **không bao giờ bị lệch**.

```mermaid
flowchart LR
    W["INSERT / UPDATE / DELETE<br/>trên trade"] --> T{"Trigger"}
    T --> B["account.balance<br/>+/- amount theo type"]
    T --> S["category_month_stat<br/>total, trade_count"]
    T --> U["category<br/>use_count, last_used_at"]
    B --> H1["Home: tổng tài khoản<br/>Balance page"]
    S --> H2["Home: chart 5 tháng<br/>Budget đã chi"]
    U --> H3["Trade: gần đây / dùng nhiều"]
```

Với `UPDATE`, trigger **hoàn tác bản ghi OLD rồi áp dụng bản ghi NEW**, nên đổi tài khoản, danh mục, tháng hay số tiền đều cho kết quả đúng.

<details>
<summary><b>DDL + trigger đầy đủ</b> (đã chạy thử trên SQLite: 20k insert, 3k update, 3k delete ngẫu nhiên, sau đó so với kết quả tính lại từ đầu và khớp hoàn toàn)</summary>

```sql
PRAGMA foreign_keys = ON;

CREATE TABLE icon (
  id          INTEGER PRIMARY KEY,
  kind        INTEGER NOT NULL,            -- 0 = BUILTIN, 1 = USER
  asset_key   TEXT,
  png         BLOB,
  sha256      TEXT UNIQUE,
  created_at  INTEGER NOT NULL,
  CHECK ((kind = 0 AND asset_key IS NOT NULL) OR (kind = 1 AND png IS NOT NULL))
);

CREATE TABLE account (
  id          INTEGER PRIMARY KEY,
  parent_id   INTEGER REFERENCES account(id) ON DELETE RESTRICT,  -- NULL = tài khoản cha (schema 14)
  name        TEXT    NOT NULL,
  icon_id     INTEGER REFERENCES icon(id) ON DELETE SET NULL,
  balance     INTEGER NOT NULL DEFAULT 0,
  sort_order  INTEGER NOT NULL DEFAULT 0,
  archived    INTEGER NOT NULL DEFAULT 0,
  created_at  INTEGER NOT NULL,
  updated_at  INTEGER NOT NULL
);

CREATE TABLE category (
  id            INTEGER PRIMARY KEY,
  parent_id     INTEGER REFERENCES category(id) ON DELETE RESTRICT,
  type          INTEGER NOT NULL,          -- 0 = EXPENSE, 1 = INCOME
  name          TEXT    NOT NULL,
  icon_id       INTEGER REFERENCES icon(id) ON DELETE SET NULL,
  color         INTEGER NOT NULL,
  sort_order    INTEGER NOT NULL DEFAULT 0,
  use_count     INTEGER NOT NULL DEFAULT 0,
  last_used_at  INTEGER,
  archived      INTEGER NOT NULL DEFAULT 0,
  created_at    INTEGER NOT NULL
);
CREATE INDEX idx_category_recent ON category(type, parent_id, archived, last_used_at DESC);
CREATE INDEX idx_category_top    ON category(type, parent_id, archived, use_count DESC);
CREATE INDEX idx_category_parent ON category(parent_id);

CREATE TABLE trade (
  id           INTEGER PRIMARY KEY,
  type         INTEGER NOT NULL,           -- 0 EXPENSE(-) 1 INCOME(+) 2 ADJUST_IN(+) 3 ADJUST_OUT(-)
  amount       INTEGER NOT NULL CHECK (amount > 0),
  account_id   INTEGER NOT NULL REFERENCES account(id) ON DELETE RESTRICT,
  category_id  INTEGER REFERENCES category(id) ON DELETE RESTRICT,
  occurred_at  INTEGER NOT NULL,
  month_key    INTEGER NOT NULL,
  note         TEXT,
  created_at   INTEGER NOT NULL,
  updated_at   INTEGER NOT NULL,
  CHECK ((type IN (0,1) AND category_id IS NOT NULL) OR (type IN (2,3) AND category_id IS NULL))
);
CREATE INDEX idx_trade_list     ON trade(type, occurred_at DESC, id DESC);
CREATE INDEX idx_trade_account  ON trade(account_id, occurred_at DESC);
CREATE INDEX idx_trade_category ON trade(category_id, created_at DESC);

CREATE TABLE category_month_stat (
  category_id  INTEGER NOT NULL REFERENCES category(id) ON DELETE CASCADE,
  month_key    INTEGER NOT NULL,
  total        INTEGER NOT NULL DEFAULT 0,
  trade_count  INTEGER NOT NULL DEFAULT 0,
  PRIMARY KEY (category_id, month_key)
) WITHOUT ROWID;
CREATE INDEX idx_stat_month ON category_month_stat(month_key);

CREATE TABLE budget (
  id             INTEGER PRIMARY KEY,
  kind           INTEGER NOT NULL,         -- 0 = LIMIT, 1 = SAVING
  name           TEXT,
  icon_id        INTEGER REFERENCES icon(id) ON DELETE SET NULL,
  category_id    INTEGER UNIQUE REFERENCES category(id) ON DELETE CASCADE,
  limit_amount   INTEGER,
  account_id     INTEGER REFERENCES account(id) ON DELETE CASCADE,
  target_amount  INTEGER,
  deadline       INTEGER,
  sort_order     INTEGER NOT NULL DEFAULT 0,
  created_at     INTEGER NOT NULL,
  over_target    INTEGER,                  -- chi vượt: NULL = không bù, 0 = budget này, khác = category_id của budget đích
  under_target   INTEGER,                  -- chi dư: cùng cách mã hoá
  carry_from     INTEGER,                  -- "Áp dụng từ" (yyyyMM, người dùng chọn): các tháng trước coi như chưa có budget
  under_from_account INTEGER,              -- chi dư chuyển tiền thật: từ tài khoản này
  under_to_account   INTEGER,              -- ... sang tài khoản này
  settled_month  INTEGER,                  -- tháng cuối cùng đã tạo giao dịch chuyển
  enabled        INTEGER NOT NULL DEFAULT 1, -- 0 = tạm tắt, giữ nguyên cài đặt
  CHECK ((kind = 0 AND category_id IS NOT NULL AND limit_amount > 0)
      OR (kind = 1 AND account_id IS NOT NULL AND target_amount > 0 AND name IS NOT NULL))
);
-- Từ schema 10: limit_amount, over/under_*, carry_from, enabled của budget và
-- savings_target/savings_from của account là cột cũ, chỉ dùng để migrate sang 2 bảng dưới.

-- Cài đặt ngân sách theo tháng: tháng M dùng dòng mới nhất có month_key <= M.
-- Tháng chưa có dòng riêng lặp lại tháng trước nó; trước dòng đầu tiên = chưa có budget.
CREATE TABLE budget_month (
  budget_id          INTEGER NOT NULL REFERENCES budget(id) ON DELETE CASCADE,
  month_key          INTEGER NOT NULL,     -- yyyyMM
  enabled            INTEGER NOT NULL,     -- 0 = tắt trong tháng đó, giữ nguyên cài đặt
  limit_amount       INTEGER NOT NULL,
  over_target        INTEGER,
  under_target       INTEGER,
  under_from_account INTEGER,
  under_to_account   INTEGER,
  PRIMARY KEY (budget_id, month_key)
);

-- Mục tiêu tiết kiệm theo tháng, cùng cách tra như budget_month.
CREATE TABLE savings_month (
  account_id INTEGER NOT NULL REFERENCES account(id) ON DELETE CASCADE,
  month_key  INTEGER NOT NULL,
  enabled    INTEGER NOT NULL,
  target     INTEGER NOT NULL,
  PRIMARY KEY (account_id, month_key)
);

CREATE TABLE setting (key TEXT PRIMARY KEY, value TEXT NOT NULL) WITHOUT ROWID;

CREATE TRIGGER trg_trade_ai AFTER INSERT ON trade
BEGIN
  UPDATE account
     SET balance = balance + CASE WHEN NEW.type IN (1,2) THEN NEW.amount ELSE -NEW.amount END,
         updated_at = NEW.updated_at
   WHERE id = NEW.account_id;

  INSERT OR IGNORE INTO category_month_stat(category_id, month_key)
    SELECT NEW.category_id, NEW.month_key WHERE NEW.category_id IS NOT NULL;
  UPDATE category_month_stat
     SET total = total + NEW.amount, trade_count = trade_count + 1
   WHERE category_id = NEW.category_id AND month_key = NEW.month_key;

  UPDATE category
     SET use_count = use_count + 1,
         last_used_at = MAX(COALESCE(last_used_at, 0), NEW.created_at)
   WHERE id = NEW.category_id;
END;

CREATE TRIGGER trg_trade_ad AFTER DELETE ON trade
BEGIN
  UPDATE account
     SET balance = balance - CASE WHEN OLD.type IN (1,2) THEN OLD.amount ELSE -OLD.amount END
   WHERE id = OLD.account_id;

  UPDATE category_month_stat
     SET total = total - OLD.amount, trade_count = trade_count - 1
   WHERE category_id = OLD.category_id AND month_key = OLD.month_key;
  DELETE FROM category_month_stat
   WHERE category_id = OLD.category_id AND month_key = OLD.month_key AND trade_count = 0;

  UPDATE category
     SET use_count = use_count - 1,
         last_used_at = (SELECT MAX(created_at) FROM trade WHERE category_id = OLD.category_id)
   WHERE id = OLD.category_id;
END;

CREATE TRIGGER trg_trade_au AFTER UPDATE ON trade
BEGIN
  UPDATE account
     SET balance = balance - CASE WHEN OLD.type IN (1,2) THEN OLD.amount ELSE -OLD.amount END
   WHERE id = OLD.account_id;
  UPDATE account
     SET balance = balance + CASE WHEN NEW.type IN (1,2) THEN NEW.amount ELSE -NEW.amount END,
         updated_at = NEW.updated_at
   WHERE id = NEW.account_id;

  UPDATE category_month_stat
     SET total = total - OLD.amount, trade_count = trade_count - 1
   WHERE category_id = OLD.category_id AND month_key = OLD.month_key;
  DELETE FROM category_month_stat
   WHERE category_id = OLD.category_id AND month_key = OLD.month_key AND trade_count = 0;
  INSERT OR IGNORE INTO category_month_stat(category_id, month_key)
    SELECT NEW.category_id, NEW.month_key WHERE NEW.category_id IS NOT NULL;
  UPDATE category_month_stat
     SET total = total + NEW.amount, trade_count = trade_count + 1
   WHERE category_id = NEW.category_id AND month_key = NEW.month_key;

  UPDATE category SET use_count = use_count - 1 WHERE id = OLD.category_id;
  UPDATE category SET use_count = use_count + 1 WHERE id = NEW.category_id;
  UPDATE category
     SET last_used_at = (SELECT MAX(created_at) FROM trade WHERE category_id = category.id)
   WHERE id IN (OLD.category_id, NEW.category_id);
END;
```

> Trigger không dùng `UPSERT` hay `RETURNING` nên tương thích với SQLite 3.28 (Android 11).
> Room: khai báo trigger trong `RoomDatabase.Callback.onCreate` và trong mọi `Migration` có đụng tới các bảng liên quan.

</details>

### 5.4 Các truy vấn chính

```sql
-- Home: chart 5 tháng, gộp theo danh mục CHA
SELECT s.month_key, p.id AS root_id, p.type, SUM(s.total) AS total
FROM category_month_stat s
JOIN category c ON c.id = s.category_id
JOIN category p ON p.id = COALESCE(c.parent_id, c.id)
WHERE s.month_key BETWEEN :fromMonth AND :toMonth
GROUP BY s.month_key, p.id;

-- Budget LIMIT: số đã chi tháng này (budget gắn cho cha thì cộng tất cả con)
SELECT b.*, COALESCE((
    SELECT SUM(s.total) FROM category_month_stat s JOIN category c ON c.id = s.category_id
    WHERE s.month_key = :month AND (c.id = b.category_id OR c.parent_id = b.category_id)
  ), 0) AS spent,
  a.balance AS saved                                   -- dùng cho SAVING
FROM budget b LEFT JOIN account a ON a.id = b.account_id
ORDER BY b.kind, b.sort_order;

-- Trade: mức dùng của từng danh mục (2 hàng gợi ý, xem §7.1). Kotlin cộng thêm các giao dịch
-- nháp chưa đẩy lên, rồi xếp hạng.
SELECT category_id AS id, MAX(occurred_at) AS lastAt,
       SUM(occurred_at >= :since) AS recentCount, COUNT(*) AS totalCount
FROM trade WHERE category_id IS NOT NULL
GROUP BY category_id;
```

Các truy vấn chart/budget chỉ đọc bảng tổng hợp và bảng danh mục (vài trăm dòng), nên **không phụ thuộc vào số lượng giao dịch**. Khi chạy thử với 20k giao dịch, truy vấn chart mất khoảng 0.2ms. Truy vấn mức dùng danh mục quét bảng `trade` một lần (chạy trên IO, sau khi frame đầu đã vẽ).

---

## 6. Navigation

### 6.1 Bottom navigation

| Thứ tự | Route | Phosphor icon (thường / đang chọn) | Nhãn |
|:-:|------|------------------|------|
| 1 | `home` | `house` / `house-fill` | Tổng quan |
| 2 | `trade` ⭐ start | `plus-circle` / `plus-circle-fill` | Thêm |
| 3 | `balance` | `wallet` / `wallet-fill` | Tài khoản |
| 4 | `category` | `squares-four` / `squares-four-fill` | Danh mục |
| 5 | `analysis` | `chart-pie-slice` / `chart-pie-slice-fill` | Phân tích |
| 6 | `setting` | `gear-six` / `gear-six-fill` | Cài đặt |

- Có 6 mục nên **chỉ hiện nhãn cho tab đang chọn**, các tab khác chỉ có icon, để vừa chiều ngang màn hình hẹp.
- Icon tải từ phosphoricons.com (giấy phép MIT), chuyển SVG sang `res/drawable/ph_*.xml` bằng Android Studio (Vector Asset). Ghi nguồn trong Setting → Giấy phép.
- Khi chuyển tab, dùng `launchSingleTop`, `restoreState` và `popUpTo(trade) { saveState = true }`. Nhấn Back ở tab bất kỳ sẽ về Trade, nhấn Back ở Trade thì thoát app.

### 6.2 Đồ thị route

```mermaid
flowchart TB
    Launch(["Mở app"]) --> Trade
    subgraph Tabs["Bottom navigation"]
        Home["home"]
        Trade["trade ⭐"]
        Balance["balance"]
        Category["category"]
        Analysis["analysis<br/>trống"]
        Setting["setting"]
    end
    Home --> History["history?type=EXPENSE|INCOME"]
    Home --> SavingSheet["sheet: mục tiêu tiết kiệm"]
    History --> TradeEdit["trade/edit/{id}"]
    Balance --> AccountSheet["sheet: tài khoản"]
    Category --> CategorySheet["sheet: danh mục"]
    Trade --> PickAll["sheet: tất cả danh mục con"]
    AccountSheet & CategorySheet & SavingSheet --> IconPicker["sheet: chọn / import icon"]
    Setting --> Backup["backup / restore"]
    Setting --> IconLib["quản lý icon"]
    Setting --> Guide["guide: danh sách câu hỏi"]
    Guide --> GuidePopup["popup hướng dẫn"]
    Launch -. "chỉ lần đầu sau khi cài" .-> GuidePopup
```

Tất cả popup được hiện bằng `ModalBottomSheet`, không phải route riêng. Nhờ vậy màn phía sau không phải dựng lại và việc đóng/mở tốn ít chi phí.

---

## 7. Các màn hình

### 7.1 Trade (màn khởi động)

#### Wireframe

```text
┌──────────────────────────────────────┐
│   ( ● Chi )          (   Thu   )     │  ← radio ngang, mặc định Chi
│                                      │
│              125.000 ₫               │  ← đậm, to, căn giữa; đỏ khi Chi / xanh khi Thu
│                                      │
│  Gần đây                    Tất cả › │  ← hai hàng chung một card bo góc (CardColor)
│  [🍜]   [☕]   [⛽]   [🛒]   [🎬]    │  ← hàng 1: 5 danh mục con dùng gần đây
│  Phở    Cafe   Xăng   Chợ    Phim    │
│  Dùng nhiều                          │
│  [🚌]   [💡]   [📱]   [🍺]   [💊]    │  ← hàng 2: 5 danh mục con dùng nhiều nhất
│  Bus    Điện   4G     Bia    Thuốc   │
│                                      │
│  Tài khoản   [💵 Tiền mặt        ▾]  │
│                                      │
│  ┌───────────────┐ ┌───────────────┐ │
│  │  15/09/2026   │ │     21:30     │ │  ← 2 cột: ngày / giờ
│  └───────────────┘ └───────────────┘ │
│  Ghi chú  [______________________]   │  ← 1 dòng
│                                      │
│  ┌──────────────────────────────────┐│
│  │              LƯU                 ││
│  └──────────────────────────────────┘│
├──────────────────────────────────────┤
│  🏠   ⊕   👛   ▦   ◔   ⚙             │
└──────────────────────────────────────┘
```

#### Trạng thái màn hình

```mermaid
stateDiagram-v2
    [*] --> Loading: mở màn hình
    Loading --> Editing: PickerData đã sẵn sàng
    note right of Loading
        UI tĩnh đã hiện,
        lưới dùng ô giữ chỗ
    end note

    state Editing {
        [*] --> Invalid
        Invalid --> Valid: amount > 0 và đã chọn danh mục và tài khoản
        Valid --> Invalid: xoá tiền / bỏ chọn
    }

    Editing --> Editing: đổi Thu/Chi → nạp lại lưới, bỏ chọn danh mục
    Editing --> Saving: bấm LƯU (khi Valid)
    Saving --> Saved: insert OK
    Saving --> Editing: lỗi → snackbar
    Saved --> Editing: reset form + snackbar "Đã lưu · Hoàn tác"
    Saved --> Editing: bấm Hoàn tác → xoá giao dịch vừa lưu
```

#### Luồng lưu giao dịch

```mermaid
sequenceDiagram
    autonumber
    actor U as Người dùng
    participant S as TradeScreen
    participant VM as TradeVM
    participant R as TradeRepo
    participant DB as SQLite

    U->>S: nhập tiền, chọn danh mục, tài khoản, thời gian, ghi chú
    S->>VM: onEvent(...)
    U->>S: bấm LƯU
    S->>VM: Save
    VM->>VM: validate + monthKey(occurredAt, ZoneId local)
    VM->>R: insert(TradeDraft)
    R->>DB: INSERT INTO trade (1 transaction)
    DB->>DB: trigger: balance, stat, use_count
    DB-->>R: rowId
    R-->>VM: rowId
    VM-->>S: reset form, lưu lastSavedId
    S-->>U: snackbar "Đã lưu · Hoàn tác" + rung nhẹ
    Note over S: Vẫn ở màn Trade.<br/>Flow của Home, Balance, Category tự phát lại vì bảng đã đổi.
```

#### Chi tiết từng thành phần

| Thành phần | Hành vi |
|------------|---------|
| **Thu / Chi** | `SingleChoiceSegmentedButtonRow` hoặc 2 `RadioButton` xếp ngang. Mặc định **Chi**. Khi đổi loại, lưới danh mục được nạp lại theo loại mới và danh mục đang chọn bị bỏ; số tiền, ghi chú, ngày giờ và tài khoản giữ nguyên. Sửa giao dịch (hoặc nháp) cũng đổi được giữa Chi / Thu / Chuyển khoản, trừ chuyển khoản tự động của budget. |
| **Số tiền** | `BasicTextField` với `KeyboardType.Number`. Bộ lọc chỉ nhận chữ số nên **không thể nhập số âm**. Tối đa 13 chữ số. `VisualTransformation` hiển thị phân cách hàng nghìn. Font `headlineLarge`, `FontWeight.Bold`, căn giữa. Màu `expenseRed` hoặc `incomeGreen`. Tự focus khi mở màn. |
| **Lưới danh mục** | `2 × 5`, mỗi ô gồm icon 40dp và tên (tối đa 1 dòng, cắt bằng dấu …). Ô đang chọn có viền màu nhấn. |
| **"Tất cả ›"** | Mở sheet chứa toàn bộ cây danh mục của loại đang chọn, dùng khi danh mục cần tìm không nằm trong 10 ô. |
| **Tài khoản** | Dropdown. Chỉ có 1 tài khoản con thì nó được chọn sẵn. Không thì lấy theo dự đoán; dự đoán không có thì hiện mờ (ghost, lưu như hiển thị) tài khoản của giao dịch cùng loại gần nhất. Giao dịch làm số dư âm vẫn lưu được, chỉ có cảnh báo vàng dưới ô. |
| **Ngày / Giờ** | Hai ô ngang nhau. Bấm vào mở `DatePickerDialog` (định dạng `dd/MM/yyyy`) hoặc `TimePickerDialog` (định dạng `HH:mm`, 24h). Mặc định là thời điểm hiện tại. |
| **Ghi chú** | `singleLine = true`, tối đa 100 ký tự. |
| **Lưu** | Nằm cuối trang, luôn bấm được: form chưa hợp lệ thì đánh dấu lỗi (và lỗi được xoá khi rời tab). Back khi đã nhập số tiền/ghi chú thì hỏi trước khi bỏ. Sau khi lưu, **vẫn ở màn Trade** và reset form: tiền = trống, danh mục = chưa chọn, ghi chú = trống, ngày giờ = hiện tại, Thu/Chi = Chi, tài khoản = mặc định. |

#### Thuật toán gợi ý danh mục (2 hàng)

```mermaid
flowchart TD
    A["type đang chọn"] --> A2["Mức dùng = giao dịch đã lưu + giao dịch nháp"]
    A2 --> B["recent = 5 danh mục con có giao dịch<br/>với ngày giao dịch (occurred_at) mới nhất"]
    B --> E["top = 5 danh mục con dùng nhiều nhất trong 90 ngày qua,<br/>hoà thì xét tổng số lần dùng, rồi lần dùng cuối;<br/>loại những mục đã có ở recent"]
    E --> F{"recent / top đủ 5?"}
    F -- "Chưa" --> G["Bù bằng danh mục con chưa dùng,<br/>theo thứ tự sắp xếp (không trùng cả 2 hàng)"]
    F -- "Đủ" --> H
    G --> H["Hàng 1 = recent, Hàng 2 = top"]
    H --> I{"Tổng số danh mục con < 10?"}
    I -- "Có" --> J["Các ô còn lại để trống"]
    I -- "Không" --> K["Hiển thị"]
```

- **Giao dịch nháp** (danh sách nháp, chưa đẩy lên DB) được tính như giao dịch đã lưu, cả ở 2 hàng này lẫn phần dự đoán (tự điền danh mục, tài khoản, số tiền, ghi chú).
- Hàng 1 xếp theo **ngày của giao dịch**, không phải lúc lưu: nhập bù một giao dịch của tuần trước không đẩy danh mục đó lên đầu.
- Hàng 2 ưu tiên **thói quen gần đây** (90 ngày, `CategoryRepository.HABIT_DAYS`): danh mục đã thôi dùng sẽ tụt dần.
- Phần bù dùng **thứ tự sắp xếp của danh mục**, không ngẫu nhiên, để các ô không đổi chỗ, người dùng dễ nhớ vị trí hơn.
- Hàng 2 **loại những mục đã có ở hàng 1** để 10 ô luôn là 10 lựa chọn khác nhau. Trên thực tế, danh mục dùng gần đây và dùng nhiều thường trùng nhau. Có thể tắt hành vi này bằng một cờ trong code nếu muốn hiện đúng top 5.

### 7.2 Home

#### Wireframe

```text
┌──────────────────────────────────────┐
│  Tổng tài sản                        │
│  12.450.000 ₫                        │  ← tổng balance các tài khoản chưa lưu trữ
│                                      │
│  Ngân sách                           │
│  🍜 Ăn uống     1.200.000 còn  ▓▓▓▓░ │
│  ⛽ Đi lại        -50.000 còn  ▓▓▓▓▓ │  ← màu theo quy tắc ở §7.4
│  🎯 Du lịch   còn 40.000.000   ▓▓░░░ │  ← SAVING
│  ⊕ Thêm mục tiêu tiết kiệm           │
│                                      │
│  5 tháng gần nhất                    │
│   Thu ▲  ██  ██  ██  ██  ██          │
│          ██  ██  ██  ██  ██          │
│  ────────────────────────── 0        │
│   Chi ▼  ▓▓  ▓▓  ▓▓  ▓▓  ▓▓          │
│          ▒▒  ▒▒  ▒▒  ▒▒  ▒▒          │
│          ░░      ░░  ░░              │
│          T5  T6  T7  T8  T9          │
│                                      │
│  [ Lịch sử Chi ]   [ Lịch sử Thu ]   │
└──────────────────────────────────────┘
```

#### Luồng dữ liệu

```mermaid
flowchart LR
    subgraph DB["SQLite (Flow, tự phát lại)"]
        Q1["SUM(account.balance)<br/>WHERE archived = 0"]
        Q2["budget + spent/saved"]
        Q3["stat 5 tháng<br/>theo danh mục cha"]
    end
    Q1 & Q2 & Q3 --> CMB["combine() trong HomeVM"]
    CMB --> MAP["map sang HomeUiState<br/>(tính trên Dispatchers.Default)"]
    MAP --> UI["HomeScreen"]
    UI --> C1["TotalHeader"]
    UI --> C2["LazyColumn BudgetRow"]
    UI --> C3["StackedDivergingBarChart (Canvas)"]
```

#### Chart cột chồng hai chiều

- **Trục X:** 5 cột, gồm tháng hiện tại và 4 tháng trước (`month_key` từ `M-4` đến `M`). Tháng không có dữ liệu vẫn hiện cột trống.
- **Trên baseline:** các danh mục **cha thuộc loại Thu** xếp chồng lên nhau. **Dưới baseline:** các danh mục **cha thuộc loại Chi** xếp chồng xuống.
- **Thang đo đối xứng:** `maxAbs = max(tổng Thu lớn nhất, tổng Chi lớn nhất)` trong 5 tháng. Baseline nằm ở vị trí tỷ lệ `maxIncome / (maxIncome + maxExpense)` để không lãng phí chiều cao.
- **Thứ tự xếp chồng:** danh mục có tổng 5 tháng lớn hơn nằm gần baseline hơn, và thứ tự này giống nhau ở mọi cột để dễ so sánh.
- **Màu:** lấy từ `category.color`, được gán tự động từ một bảng màu khi tạo danh mục cha.
- **Tương tác:** chạm vào cột hiện tooltip liệt kê từng danh mục và số tiền của tháng đó.
- **Hiệu năng:** chỉ vẽ trong `DrawScope` (tối đa 5 × N hình chữ nhật). Bộ `rect` được tính sẵn trong `remember(data, size)` nên không cấp phát bộ nhớ lúc vẽ.

```mermaid
flowchart TD
    R["rows: month_key, root_id, type, total"] --> G["groupBy month_key<br/>đủ 5 tháng, tháng thiếu = rỗng"]
    G --> O["Sắp thứ tự danh mục theo tổng 5 tháng"]
    O --> S["Tính maxIncome, maxExpense<br/>và vị trí baseline"]
    S --> P["Mỗi tháng: cộng dồn chiều cao<br/>Thu đi lên, Chi đi xuống"]
    P --> D["drawRect() theo màu danh mục"]
```

### 7.3 Balance

#### Wireframe

```text
┌──────────────────────────────────────┐
│  💵  Tiền mặt              1.250.000 │  ← trái: icon + tên | phải: số dư (đậm)
│──────────────────────────────────────│
│  🏦  Vietcombank          10.000.000 │
│──────────────────────────────────────│
│  💳  Momo                   1.200.000│
│──────────────────────────────────────│
│                  +                   │  ← row "new"
└──────────────────────────────────────┘
```

**Popup sửa / tạo tài khoản** (`ModalBottomSheet`): tên, số dư hiện tại, icon, nút xoá (chỉ hiện khi đang sửa).

```mermaid
flowchart TD
    A["Bấm row"] --> B{"Row new?"}
    B -- "Có" --> C["Sheet trống<br/>(balance = 0)"]
    B -- "Không" --> D["Sheet với dữ liệu hiện tại"]
    C & D --> E["Người dùng chỉnh tên, số dư, icon"]
    E --> F{"Hành động"}
    F -- "Lưu" --> G{"Tạo mới?"}
    G -- "Có" --> H["INSERT account (balance = 0)<br/>nếu số dư ≠ 0 thì INSERT trade ADJ_IN hoặc ADJ_OUT"]
    G -- "Không" --> I["UPDATE tên, icon<br/>delta = số dư mới − balance hiện tại"]
    I --> J{"delta ≠ 0?"}
    J -- "Có" --> K["INSERT trade ADJ_IN (delta > 0)<br/>hoặc ADJ_OUT (delta < 0)"]
    J -- "Không" --> Z
    H & K --> Z["Đóng sheet. Flow tự cập nhật danh sách"]
    F -- "Xoá" --> L["Hộp thoại xác nhận"]
    L --> M{"Tài khoản có giao dịch?"}
    M -- "Không" --> N["DELETE account"]
    M -- "Có" --> O["archived = 1<br/>ẩn khỏi Balance và tổng tài sản,<br/>lịch sử giữ nguyên"]
    N & O --> Z
```

> **Tài khoản con (schema 14).** Tài khoản có 2 cấp như danh mục: giao dịch (và bù trừ budget, filter Lịch sử, Analysis) chỉ trỏ tới tài khoản **con**; tài khoản cha chỉ để nhóm, `balance` của cha luôn = 0 và số dư hiển thị = tổng các con chưa lưu trữ (`AccountWithProgress.totalBalance`), nên trigger và mọi phép `SUM(balance)` giữ nguyên. Cả cha lẫn con đều có loại Thường/Tiết kiệm và mục tiêu tiết kiệm theo tháng riêng (`savings_month`); số đã để dành của cha = thu nhập + chuyển khoản vào các con từ ngoài nhóm. Cha Thường thì con Thường hoặc Tiết kiệm tuỳ ý; cha Tiết kiệm thì mọi con bắt buộc Tiết kiệm (`AccountRepository` ép khi tạo con, đổi loại cha, kéo con sang cha; UI hỏi trước khi chuyển con Thường, và khoá ô loại ở con). Tạo tài khoản cha thì tạo luôn 1 con cùng icon/màu, tên riêng ("Chính"/"Main"; tài khoản mẫu: "Ví"/"Wallet") để phân biệt với cha, nhận số dư đầu kỳ. Màn Balance dùng chung `TreeList` với màn Danh mục (mở/đóng, kéo thả, con đổi được cha). Migration 13→14: mỗi tài khoản cũ giữ nguyên id thành con của 1 cha mới chép từ nó; mục tiêu tiết kiệm chuyển lên cha.

> Giao dịch điều chỉnh (`ADJ_*`) **không tính vào chart chi tiêu/thu nhập hay budget**. Lịch sử hiện chúng trong bộ lọc "Tất cả" (và có loại lọc riêng "Điều chỉnh") với nhãn "Điều chỉnh số dư", nên danh sách luôn cộng lại khớp số dư. Khi tài khoản chưa có giao dịch nào, ô số dư là **"Số dư đầu kỳ"** kèm ngày bắt đầu ("Từ ngày …", không quá hôm nay): điều chỉnh được ghi vào ngày đó và Lịch sử gọi nó là "Số dư đầu kỳ" (`TradeDao.openingAdjustmentIds`: điều chỉnh là giao dịch đầu tiên của tài khoản). Biểu đồ số dư theo ngày bắt đầu đường của một tài khoản chưa có lịch sử từ ngày giao dịch đầu tiên (`BalanceLine.start`), không vẽ từ 0 rồi nhảy lên.

> Lưu giao dịch làm số dư âm **không bị chặn**: form chỉ cảnh báo (màu vàng, dưới ô tài khoản), vì tài khoản mới bắt đầu từ 0.

### 7.4 Category

#### Wireframe

```text
┌──────────────────────────────────────┐
│        ( ● Chi )    (  Thu  )        │  ← chuyển cây danh mục
│──────────────────────────────────────│
│  🍽  Ăn uống                       ⌄ │  ← cha: icon | tên | mũi tên
│  1.200.000              800.000 / 2.000.000 │  ← chỉ hiện khi có budget
│  ▓▓▓▓▓▓▓▓▓▓▓▓░░░░░░░░                │
│     🍜  Phở                          │  ← con (thụt lề)
│     ☕  Cafe                         │
│     -50.000        550.000 / 500.000 │  ← con cũng có thể có budget (đỏ)
│     ▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓            │
│                 +                    │  ← thêm danh mục con
│──────────────────────────────────────│
│  🚗  Đi lại                        › │  ← đang thu gọn
│──────────────────────────────────────│
│                  +                   │  ← thêm danh mục cha
└──────────────────────────────────────┘
```

#### Quy tắc màu của budget

```mermaid
flowchart LR
    A["spent, limit"] --> B{"spent > limit?"}
    B -- "Có" --> R["🔴 Đỏ"]
    B -- "Không" --> C{"spent > 90% limit?"}
    C -- "Có" --> Y["🟡 Vàng"]
    C -- "Không" --> G["🟢 Xanh lá"]
```

```kotlin
fun budgetColor(spent: Long, limit: Long): BudgetLevel = when {
    spent > limit            -> BudgetLevel.Over     // đỏ
    spent * 10 > limit * 9   -> BudgetLevel.Warning  // vàng  (> 90%, không dùng số thực)
    else                     -> BudgetLevel.Ok       // xanh lá
}
```

- **Hàng trên:** bên trái là `limit − spent` (có thể âm), tô theo màu trên. Bên phải là `spent / limit`.
- **Hàng dưới:** `LinearProgressIndicator(progress = min(spent / limit, 1f))`, cùng màu.
- Budget của **danh mục cha** tính tổng chi của **tất cả danh mục con** trong tháng hiện tại.
- Chỉ **danh mục Chi** mới có mục "Đặt budget" trong popup.
- **Bù trừ sang tháng sau:** popup có 2 lựa chọn "Khi vượt hạn mức" / "Khi chưa chi hết": Không bù trừ, Ngân sách này, hoặc một budget khác. Phần vượt (âm) hoặc phần dư (dương) của tháng trước được cộng vào hạn mức tháng này của budget đích. Tính lần lượt từng tháng từ snapshot đầu tiên có bù trừ (`budgetCarry` trong `BudgetRepository`), mỗi tháng dùng hạn mức và lựa chọn bù trừ của chính tháng đó (`budget_month`), nên phần đã bù ở tháng sau không bị tính lại.
  - Màn sửa danh mục chia 2 phần: "Chung" (icon, tên, màu) và "Ngân sách tháng" (tiêu đề có ô chọn tháng MM/yyyy không viền và công tắc; bên dưới là hạn mức và các lựa chọn bù trừ). Phần ngân sách hiển thị và lưu cho tháng đang chọn (mặc định tháng này, chọn được mọi tháng quá khứ/tương lai). Cả tạo mới lẫn sửa đều có Huỷ/Lưu: không gì được ghi cho tới khi bấm Lưu, và có thay đổi thì Huỷ/Back hỏi trước. Thay đổi ở nhiều tháng được giữ khi chuyển tháng và cùng được lưu khi bấm Lưu.
  - Sửa tháng M ghi snapshot `budget_month` cho M; các tháng sau chưa có snapshot riêng sẽ theo M (chỉ khi đọc, không ghi DB). Ngoại lệ: M ở quá khứ thì tháng M+1 (nếu chưa có snapshot riêng) được ghi snapshot giữ nguyên cài đặt cũ trước, nên sửa quá khứ chỉ đổi đúng tháng đó. Tắt công tắc = không có budget trong tháng đó (không thanh tiến độ, không bù trừ, không nhận bù trừ), cài đặt được giữ lại. Bù trừ Tài khoản chỉ chuyển tiền cho các tháng chưa xử lý (`settled_month`), nên sửa tháng đã qua không tạo giao dịch chuyển bù.
  - Màn sửa tài khoản dùng cùng cách cho phần "Tiết kiệm" (`savings_month`): ô chọn tháng cạnh công tắc, mục tiêu theo tháng, lưu khi bấm Lưu như phần ngân sách. Loại tài khoản (Thường/Tiết kiệm) thuộc phần Chung, không theo tháng.
  - "Vượt hạn mức: trừ vào": Không / Ngân sách (chọn 1 budget, gồm cả budget này).
  - "Chưa chi hết: lấy từ": Không / Ngân sách (cộng vào hạn mức của 1 budget) / Tài khoản (chọn "Từ tài khoản" và "Cộng vào" là 2 tài khoản khác nhau). Chế độ Tài khoản chuyển tiền thật: lần mở app đầu tiên của tháng mới, `settleAccountOffsets` tạo 1 giao dịch chuyển (ngày 1) cho mỗi tháng chưa xử lý (`settled_month`). Tài khoản nguồn không đủ tiền thì tạo giao dịch chuyển 0 với `trade.pending_amount` = số cần chuyển; Home hiện huy hiệu vàng trên tab Chuyển khoản và nút "Thử lại" trên dòng đó (`TradeRepository.settle`: chuyển đủ số tiền khi nguồn đã đủ, nếu không thì giữ nguyên). Chọn chế độ Tài khoản trong tháng này thì lần chuyển đầu tiên là cho tháng này, vào đầu tháng sau.
  - Giao dịch chuyển tự động được gắn với budget và tháng của nó (`trade.offset_category_id` (category của budget nguồn, không dùng `category_id` để không bị tính là chi tiêu), `trade.offset_month`, schema 11; Lịch sử và màn sửa hiện budget nguồn từ cột này; migration gắn các giao dịch cũ theo ghi chú "<tên budget> · MM/yyyy", giao dịch không khớp tên giữ nguyên như giao dịch thường). Sửa ngân sách của một tháng đã chuyển (`month_key <= settled_month`) thì `resyncAccountOffsets` tính lại mọi tháng từ tháng đó: số tiền chuyển đổi theo, tháng không còn dư (hoặc không còn chế độ Tài khoản) thì xoá giao dịch, tháng nay mới có dư thì tạo giao dịch; giao dịch trùng của cùng một tháng bị xoá. Màn sửa giao dịch khoá các giao dịch tự động (chỉ xem, không Lưu/Xoá).

#### Popup sửa / tạo danh mục và quy tắc xoá

Popup gồm: tên, icon, budget theo tháng (để trống là không đặt budget), nút xoá.

```mermaid
flowchart TD
    A["Bấm row"] --> B{"Loại row"}
    B -- "+ cha" --> C["Sheet tạo danh mục cha<br/>type = tab đang chọn, gán màu tự động"]
    B -- "+ con" --> D["Sheet tạo danh mục con<br/>parent_id và type lấy từ cha"]
    B -- "row có sẵn" --> E["Sheet sửa"]
    C & D & E --> F{"Hành động"}
    F -- "Lưu" --> G["UPSERT category"]
    G --> H{"Ô budget"}
    H -- "Có giá trị > 0" --> I["UPSERT budget LIMIT"]
    H -- "Trống" --> J["DELETE budget của danh mục (nếu có)"]
    F -- "Xoá" --> K{"Là danh mục cha?"}
    K -- "Có" --> L["Xác nhận: sẽ xoá cả N danh mục con"]
    K -- "Không" --> M["Xác nhận"]
    L & M --> N["Trong 1 transaction, với từng danh mục:<br/>có giao dịch thì archived = 1,<br/>không có thì DELETE"]
    N --> O["Budget bị xoá theo (CASCADE hoặc xoá tay khi archive)"]
```

Mở hoặc thu gọn danh mục cha: trạng thái chỉ lưu trong `rememberSaveable` (tập id đang mở), không ghi xuống DB.

### 7.5 Mục tiêu tiết kiệm (budget SAVING)

Yêu cầu có budget tiết kiệm nhưng không nói rõ nó hiện ở màn nào. Đề xuất:

- **Tạo:** row "⊕ Thêm mục tiêu tiết kiệm" ở cuối danh sách budget trên Home. Popup gồm: tên, icon, **tài khoản tiết kiệm**, số tiền mục tiêu, hạn chót (không bắt buộc).
- **Cách tính tiến độ:** `saved = balance` của tài khoản được gắn. Người dùng tiết kiệm bằng cách **thêm giao dịch Thu** vào tài khoản đó, nên không cần thêm loại giao dịch mới.
- **Hiển thị:** `còn thiếu = target − saved`. Thanh tiến độ luôn dùng màu nhấn (không có đỏ/vàng). Nếu có hạn chót thì hiện thêm "cần ~X/tháng".

```mermaid
flowchart LR
    T["Trade: Thu 2.000.000<br/>vào TK Tiết kiệm"] --> TR["trigger cập nhật balance"]
    TR --> S["budget SAVING<br/>saved = account.balance"]
    S --> H["Home row:<br/>còn thiếu, % tiến độ,<br/>cần X mỗi tháng"]
```

### 7.6 Analysis

Mỗi tháng một trang, mỗi năm một trang. Đầu màn là một bộ chọn kỳ duy nhất: mũi tên đi theo tháng (hoặc theo năm ở chế độ Năm), nút chuyển Tháng/Năm, và "Hiện tại" về tháng này. Trang năm có danh sách biểu đồ riêng (`LayoutSlot.YEAR`, lưu ở `analysis_layout_year_v2`) với đúng các nhóm của trang tháng (Accounts, Categories, Trades, Savings, Budgets, Other). Mỗi biểu đồ năm (`ChartType.YEAR_*`) trỏ tới biểu đồ tháng cùng dạng qua `base` và dùng lại card đó, chỉ đổi dữ liệu: Accounts/Categories từ `AnalysisYear.kt`, Trades/Savings/Budgets từ các hàm dựng của trang tháng chạy trên các tháng của năm.

Mọi tuỳ chọn của một biểu đồ (Chi / Thu / Tất cả, số tiền hay số giao dịch, tài khoản/danh mục cha, ẩn mục nào) nằm sau **bánh răng** góc phải trên của card (`ChartOptionsSheet`, riêng Cash flow là `CashFlowOptionsSheet`); không biểu đồ nào đặt tuỳ chọn trực tiếp trên dòng tiêu đề.

Biểu đồ **trung bình mỗi tháng** của năm (`YEAR_*_AVG_SHARE`, theo tiền và theo số giao dịch): `buildYearCategories` dựng `YearAverageUi` (tổng năm trước, năm nay trừ tháng đang chạy, tháng đang chạy, kèm bitmask các tháng có dữ liệu của từng danh mục); card gọi `averageLines` để chia cho số tháng có ít nhất một giao dịch **của loại đó** (gộp mọi danh mục của loại, nên các lát cộng lại đúng bằng trung bình tổng). Tháng đang chạy bị bỏ ra trừ khi chỉ có nó có dữ liệu; năm trước chia cho các tháng có dữ liệu của cả năm. Số giao dịch trung bình tính theo phần mười (2.5). Thẻ Tổng kết năm cũng chia trung bình mỗi tháng theo đúng quy tắc này.

### 7.7 Setting

| Nhóm | Mục |
|------|-----|
| Dữ liệu | Xuất backup, Khôi phục từ backup, Tự động backup (tuỳ chọn) |
| Hiển thị | Màu chủ đạo (màu của máy hoặc 1 trong 75 màu), Chế độ tối (công tắc bật/tắt), cỡ chữ (theo máy, hoặc bật "Cỡ chữ tùy chỉnh" và kéo thanh trượt x0.7 đến x1.3, bước 0.05), tên và ghi chú dài (cắt bớt / xuống dòng, tối đa 2, 3 dòng hoặc không giới hạn) |
| Định dạng | Ký hiệu tiền (`₫`), định dạng số, số chữ số thập phân, ngày (dd/mm/yyyy hoặc mm/dd/yyyy), giờ (24h hoặc AM/PM) |
| Tự động điền | Dự đoán giao dịch, độ tin cậy tối thiểu, xoá biểu mẫu sau khi thêm |
| Icon | Quản lý icon đã import (xem, xoá icon không còn dùng) |
| Thông tin | Hướng dẫn sử dụng, phiên bản, giấy phép (toàn văn MIT của Phosphor Icons và Tabler Icons, Apache 2.0 của các thư viện, `res/raw/license_*.txt`) |

Mọi setting lưu trong bảng `setting` (nên đi kèm trong file backup). Riêng `theme_color` (ARGB, rỗng = màu của máy) và `theme_mode` (`light` / `dark`, rỗng = theo máy) được **ghi thêm** vào SharedPreferences (`ThemePrefs`) để frame đầu vẽ đúng màu và đúng chế độ; `font_percent` (0 = theo máy) và `name_lines` (1 = cắt, 0 = không giới hạn) cũng vậy.

- **Màu chủ đạo:** `OutgoTheme` dựng bảng màu quanh màu đã chọn (làm tối dần cho tới khi chữ trắng đọc được trên nó). Không chọn thì dùng dynamic color, hoặc bảng màu xanh cố định trên API 30.
- **Cỡ chữ:** áp vào context của `MainActivity` (`ThemePrefs.wrapFont`), không qua `LocalDensity`, vì sheet và dialog là cửa sổ riêng và đọc lại mật độ từ context. Đổi cỡ chữ thì activity tự `recreate()`.
- **Tên và ghi chú dài:** `ThemePrefs.nameLines` là `maxLines` của mọi tên và ghi chú. Nút, công tắc chọn, bảng và nhãn biểu đồ luôn một dòng.
- **Chế độ tối:** cài mới thì theo máy; lần gạt công tắc đầu tiên cố định app ở sáng hoặc tối. Khi tối, `ExpenseRed` / `IncomeGreen` / `TransferBlue` trả về sắc sáng hơn, `CardColor` pha 8% `onBackground` vào nền (sáng: 3,5%). Icon thanh hệ thống theo chế độ của app; có theme khởi động `values-night`, và từ API 31 lựa chọn được báo cho `UiModeManager` để cửa sổ khởi động khớp.

#### Chế độ đơn giản / chuyên sâu

- **Chế độ** là setting `app_mode` (`simple` / `expert`), đọc qua `AppMode.simple` (snapshot state, có bản sao ở SharedPreferences để frame đầu vẽ đúng). Không có dòng này nghĩa là chuyên sâu, nên bản cập nhật và backup cũ giữ nguyên như trước.
- **Cài mới:** `OutgoCallback.seed` ghi `mode_pending = "1"`, app hỏi chọn chế độ (`ModeDialog`) trước khi mở tour. Hộp chọn có nút mở hướng dẫn so sánh hai chế độ (`Guide.MODES`). Đổi lại lúc nào cũng được ở đầu màn Setting.
- **Chế độ đơn giản chỉ ẩn, không xoá:** ẩn tab Tài khoản, khoản thu, chuyển khoản, tiết kiệm và mọi số dư. Schema giống nhau ở cả hai chế độ, một file backup dùng được cho cả hai. Chuyển khoản tự động của ngân sách vẫn chạy.
- **Tài khoản hệ thống:** khoản chi mới ở chế độ đơn giản vào tài khoản `Tiền mặt` do app tạo; id tài khoản con của nó nằm trong `system_account_id`. Sửa tài khoản này ở chế độ chuyên sâu sẽ xoá dấu, lần chuyển sang đơn giản sau đó tạo tài khoản mới. Cài mới chọn đơn giản thì dùng luôn tài khoản khởi tạo còn trống. Khoản chi cũ giữ tài khoản của nó.
- **Home** ở chế độ đơn giản có hai dòng "Đã chi tháng này" và "Ngân sách còn lại" (chỉ hiện khi có ngân sách), dùng chung `BalanceRow` với chế độ chuyên sâu: nút ẩn, (i), giữ và kéo để đổi chỗ. Thứ tự của cả hai chế độ nằm chung trong `home_balance_order`; đổi thứ tự ở chế độ này không ảnh hưởng chế độ kia.
- **Analysis** lưu bố cục riêng (`<key>_simple`), nên sắp xếp ở chế độ này không ảnh hưởng chế độ kia.

#### Hướng dẫn sử dụng

- **Nội dung** nằm trong enum `Guide` (`ui/guide/Guide.kt`): tour lần đầu (`TOUR`) và 21 câu hỏi của màn `guide`, chia theo nhóm. Mỗi trang gồm một ảnh và một đoạn chữ. Câu hỏi cần đi nhiều bước thường bắt đầu từ Tổng quan và chia thành nhiều trang. Số đỏ ở chỗ chạm trong ảnh khớp với số bước trong phần chữ, và đếm tiếp sang trang sau nếu cùng một quy trình.
- **Popup** (`GuideDialog`) nằm giữa màn hình và do `OutgoRoot` hiện, nên làm mờ được cả thanh tab (`Modifier.blur`, Android 12 trở lên; máy cũ hơn chỉ tối nền). Đóng bằng nút x, nút ở trang cuối, Back hoặc chạm ra ngoài.
- **Tour chỉ tự mở một lần** sau khi cài mới. `OutgoCallback.seed` ghi `tour_pending = "1"` khi tạo DB; `takeTourPending()` đọc rồi đặt lại thành "0" sau frame đầu, nên không ảnh hưởng cold start. DB và backup cũ không có dòng này nên không hiện tour. Muốn xem lại thì chọn **Hướng dẫn chào mừng**, dòng đầu tiên của màn `guide`.
- **Ảnh** có hai bộ cùng tên: `drawable-nodpi` (tiếng Anh) và `drawable-vi-nodpi` (tiếng Việt). Ảnh tĩnh, WebP động và GIF đều được giải mã bằng `ImageDecoder` trên luồng IO, không cần thư viện ảnh.

---

## 8. Icon: import PNG khi đang chạy

```mermaid
flowchart TD
    A["Bấm 'Import' trong IconPicker"] --> B["PickVisualMedia (Photo Picker)<br/>hoặc OpenDocument image/png<br/>(không cần xin quyền)"]
    B --> C["Đọc kích thước (inJustDecodeBounds)"]
    C --> D{"Hợp lệ?<br/>≤ 10MB, là ảnh"}
    D -- "Không" --> X["Snackbar báo lỗi"]
    D -- "Có" --> E["Decode với inSampleSize<br/>cạnh dài ≤ 128px, giữ alpha"]
    E --> F["Crop vuông ở giữa (hoặc chèn thêm lề)"]
    F --> G["Nén lại PNG"]
    G --> H["SHA-256 của bytes"]
    H --> I{"sha256 đã có?"}
    I -- "Có" --> J["Dùng lại icon.id cũ"]
    I -- "Không" --> K["INSERT icon(kind = USER, png = BLOB)"]
    J & K --> L["Đưa vào IconCache, trả id cho sheet"]
```

**Hiển thị icon:**

```mermaid
flowchart LR
    V["IconView(iconId)"] --> C{"LruCache có?"}
    C -- "Có" --> D["Vẽ ngay"]
    C -- "Không" --> E["Ô giữ chỗ + tải trên IO"]
    E --> F{"kind"}
    F -- "BUILTIN" --> G["assets/icons/key.png"]
    F -- "USER" --> H["SELECT png FROM icon"]
    G & H --> I["BitmapFactory → ImageBitmap"]
    I --> J["put cache (~128×128×4 ≈ 64KB/icon)"]
    J --> D
```

- Cache tối đa khoảng 8MB (khoảng 120 icon), thừa cho nhu cầu thực tế.
- Khi mở màn Trade, cache được nạp sẵn **10 icon của lưới** trong cùng lượt đọc dữ liệu picker.
- **Icon có sẵn** nằm trong `assets` (thuộc về app, không phải dữ liệu người dùng). Bảng `icon` chỉ lưu `asset_key` nên DB vẫn nhỏ. Sau khi restore sang máy khác, icon có sẵn vẫn hiển thị vì app nào cũng có bộ `assets` này.
- 100 icon người dùng import chiếm khoảng 0.5MB trong DB (mỗi file PNG 128px khoảng 3–8KB).

---

## 9. Backup & Restore

### 9.1 Xuất backup

```mermaid
sequenceDiagram
    autonumber
    actor U as Người dùng
    participant S as SettingScreen
    participant B as BackupManager
    participant DB as outgo.sqlite
    participant SAF as Storage Access Framework

    U->>S: "Xuất backup"
    S->>SAF: CreateDocument("outgo-2026-09-15.sqlite")
    SAF-->>S: Uri
    S->>B: export(uri)
    B->>DB: PRAGMA wal_checkpoint(TRUNCATE)
    B->>DB: VACUUM INTO 'cache/backup.tmp'
    Note over DB: Snapshot nhất quán, 1 file,<br/>đã gộp WAL và nén chỗ trống
    B->>B: PRAGMA integrity_check trên file tmp
    B->>SAF: copy tmp → Uri (stream)
    B->>B: xoá tmp
    B-->>S: OK (kích thước file)
    S-->>U: "Đã xuất 1.6MB"
```

### 9.2 Khôi phục

```mermaid
flowchart TD
    A["Chọn file (OpenDocument)"] --> B["Copy vào cache/restore.tmp"]
    B --> C["Mở read-only (SQLiteDatabase.openDatabase)"]
    C --> D{"application_id = OUTO?"}
    D -- "Không" --> X["Báo lỗi: không phải backup của Outgo"]
    D -- "Có" --> E{"user_version ≤ phiên bản app?"}
    E -- "Không" --> Y["Báo lỗi: backup từ bản app mới hơn, hãy cập nhật app"]
    E -- "Có" --> F{"integrity_check = ok?"}
    F -- "Không" --> Z["Báo lỗi: file hỏng"]
    F -- "Có" --> G["Hộp thoại xác nhận: dữ liệu hiện tại sẽ bị thay thế"]
    G --> H["Tự xuất bản sao an toàn của DB hiện tại<br/>vào files/pre-restore.sqlite"]
    H --> I["db.close()"]
    I --> J["Xoá outgo.sqlite, -wal, -shm<br/>rename restore.tmp → outgo.sqlite"]
    J --> K["Khởi động lại process<br/>(ProcessPhoenix-style Intent)"]
    K --> L["Room mở DB, chạy Migration nếu user_version cũ hơn"]
    L --> M["Vào màn Trade"]
```

**Tự động backup (tuỳ chọn, tắt mặc định):** khi bật, người dùng chọn một thư mục (`OpenDocumentTree` + quyền truy cập lâu dài). App dùng WorkManager chạy hằng ngày, khi đang sạc, giữ lại 7 bản gần nhất. WorkManager chỉ **được khởi tạo khi bật tính năng này** (bỏ `InitializationProvider` trong manifest) để không làm chậm khởi động.

---

## 10. Lịch sử giao dịch lớn

- Có hai danh sách riêng **Chi** và **Thu** (route `history?type=`), mở từ Home. Cần thêm một danh sách theo tài khoản (lọc `account_id`), mở từ sheet tài khoản.
- **Phân trang theo keyset** thay cho `OFFSET`, nên tốc độ không giảm khi cuộn sâu:

```sql
SELECT t.*, c.name, c.icon_id, a.name AS account_name
FROM trade t
JOIN category c ON c.id = t.category_id
JOIN account  a ON a.id = t.account_id
WHERE t.type = :type
  AND (t.occurred_at, t.id) < (:lastOccurredAt, :lastId)   -- row-value, SQLite ≥ 3.15
ORDER BY t.occurred_at DESC, t.id DESC
LIMIT 50;
```

Kế hoạch truy vấn đã kiểm tra: `SEARCH trade USING COVERING INDEX idx_trade_list (type=? AND occurred_at<?)`.

```mermaid
sequenceDiagram
    participant L as LazyColumn
    participant P as KeysetPagingSource
    participant D as TradeDao
    L->>P: load(key = null)
    P->>D: page đầu (LIMIT 50)
    D-->>P: 50 rows
    P-->>L: data, nextKey = (occurred_at, id) của dòng cuối
    L->>P: load(nextKey) khi còn cách cuối 20 item
    P->>D: WHERE (occurred_at, id) < nextKey
    D-->>P: 50 rows
    P-->>L: append
    Note over L,D: Khi bảng trade thay đổi, Room InvalidationTracker<br/>làm PagingSource cũ vô hiệu và nạp lại từ vị trí đang xem
```

- Danh sách có **header theo ngày** kèm tổng tiền của ngày (tính trong page nhận về). Dùng `key = trade.id` và `contentType` để Compose tái sử dụng item.
- Bấm vào một giao dịch mở `trade/edit/{id}`, dùng lại `TradeScreen` ở chế độ sửa (có nút xoá). Trigger tự điều chỉnh mọi số liệu.

**Ước lượng dung lượng:** mỗi giao dịch khoảng 80–120 byte cả index, nên **100.000 giao dịch ≈ 10–12MB**. Nếu mỗi ngày nhập khoảng 10 giao dịch trong 10 năm (khoảng 36.500 giao dịch), DB chỉ khoảng 4MB.

---

## 11. Hiệu năng: chỉ tiêu & kỹ thuật

| Chỉ tiêu | Mục tiêu | Cách đo |
|----------|----------|---------|
| Cold start, TTFF | < 400ms (máy tầm trung) | Macrobenchmark `StartupTimingMetric` |
| Cold start, TTFD (lưới đã có dữ liệu) | < 600ms | `reportFullyDrawn()` |
| Warm start | < 150ms | Macrobenchmark |
| Lưu một giao dịch | < 20ms (gồm cả trigger) | Microbenchmark DAO |
| Cuộn lịch sử (100k giao dịch) | Không bị giật (P90 frame < 16ms) | `FrameTimingMetric` |
| Kích thước APK (arm64, release) | < 5MB | `bundletool get-size` |
| RAM khi mở màn Trade | < 60MB PSS | `dumpsys meminfo` |

**Danh sách kiểm tra:**

- [ ] Baseline Profile sinh ra từ các hành trình: mở app → nhập tiền → chọn danh mục → lưu, chuyển qua các tab, cuộn lịch sử.
- [ ] Không có I/O trên main thread (`StrictMode` bật trong bản debug).
- [ ] `UiState` dùng lớp `@Immutable` và `ImmutableList` (kotlinx.collections.immutable) để Compose bỏ qua recomposition không cần thiết.
- [ ] Mọi `Flow` từ Room đều qua `distinctUntilChanged()` và `stateIn(WhileSubscribed(5_000))`.
- [ ] Không dùng `material-icons-extended`, Coil, Hilt hay thư viện chart.
- [ ] R8 full mode, `shrinkResources`, `resourceConfigurations = ["vi", "en"]`.
- [ ] Mỗi lần nhấn LƯU chỉ tạo một transaction.

---

## 12. Kiểm thử

```mermaid
flowchart LR
    U["Unit (JVM)<br/>MoneyFormat, MonthKey,<br/>budgetColor, chart layout,<br/>thuật toán gợi ý"] --> I
    I["Instrumented DB (Room in-memory)<br/>trigger: đối chiếu balance, stat, use_count<br/>với truy vấn tính lại từ đầu sau N thao tác ngẫu nhiên<br/>Migration test mọi phiên bản"] --> C
    C["Compose UI test<br/>Trade: lưu xong reset form, vẫn ở Trade<br/>Amount: không nhận '-'"] --> M
    M["Macrobenchmark<br/>startup, cuộn history<br/>chạy trên máy thật trong CI"]
```

Trong các test trên, **kiểm tra bất biến của trigger** quan trọng nhất: sau một loạt insert, update, delete ngẫu nhiên, `account.balance`, `category_month_stat` và `use_count/last_used_at` phải trùng với kết quả `GROUP BY` tính lại trực tiếp từ bảng `trade`.

---

## 13. Lộ trình

```mermaid
gantt
    title Lộ trình v1
    dateFormat YYYY-MM-DD
    axisFormat %d/%m
    section Nền tảng
    Khung dự án, theme, nav, DI           :m1, 2026-09-21, 4d
    Schema + trigger + DAO + test          :m2, after m1, 5d
    section Tính năng
    Trade (màn khởi động)                  :m3, after m2, 6d
    Balance + sheet tài khoản              :m4, after m3, 3d
    Category + budget LIMIT                :m5, after m4, 5d
    Icon import + IconPicker               :m6, after m4, 4d
    Home + chart + SAVING                  :m7, after m5, 6d
    History + sửa/xoá giao dịch            :m8, after m7, 4d
    Setting + Backup/Restore               :m9, after m8, 4d
    section Hoàn thiện
    Baseline Profile + đo hiệu năng        :m10, after m9, 3d
    Sửa lỗi, chuẩn bị phát hành            :m11, after m10, 4d
```

---

## 14. Giả định & câu hỏi mở

| # | Giả định hiện tại | Cần xác nhận |
|---|-------------------|--------------|
| A1 | Một loại tiền (VND), không có phần thập phân | Có cần nhiều loại tiền không? Nếu có, thêm `account.currency` và `exponent` |
| A2 | Budget tính theo **tháng dương lịch** | Có cần "tháng bắt đầu từ ngày nhận lương"? `month_key` sẽ phải tính theo ngày bắt đầu |
| A3 | Không có chuyển tiền giữa tài khoản | Nếu cần, thêm `type = TRANSFER` và cột `to_account_id`, trigger cập nhật cả hai tài khoản và không tính vào chart |
| A4 | Giao dịch Thu/Chi chỉ gắn với danh mục **con** | Danh mục cha không có con thì có được chọn không? |
| A5 | Hàng 2 của lưới bỏ các mục đã có ở hàng 1 | Hay hiển thị đúng top 5 kể cả trùng? |
| A6 | Lưu xong thì reset **tất cả** về mặc định (kể cả Thu/Chi và tài khoản) | Khi nhập nhiều giao dịch liên tục, có muốn giữ lại Thu/Chi và tài khoản không? |
| A7 | Mục tiêu tiết kiệm = số dư của một tài khoản được gắn | Hay đóng góp qua một danh mục "Tiết kiệm" riêng? |
| A8 | Bottom bar có 6 tab, chỉ hiện nhãn tab đang chọn | Hay chuyển Setting vào icon ⚙ trên Home để còn 5 tab? |
| A9 | `month_key` cố định theo múi giờ lúc nhập | Người hay đi nước ngoài có thể thấy lệch ngày ở ranh giới tháng, chấp nhận được với v1 |
