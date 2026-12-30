package io.github.ngth1010v.outgo.data.db

import android.content.ContentValues
import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import io.github.ngth1010v.outgo.data.db.dao.AccountDao
import io.github.ngth1010v.outgo.data.db.dao.BudgetDao
import io.github.ngth1010v.outgo.data.db.dao.CategoryDao
import io.github.ngth1010v.outgo.data.db.dao.IconDao
import io.github.ngth1010v.outgo.data.db.dao.SettingDao
import io.github.ngth1010v.outgo.data.db.dao.StatDao
import io.github.ngth1010v.outgo.data.db.dao.TradeDao
import io.github.ngth1010v.outgo.data.db.entity.AccountEntity
import io.github.ngth1010v.outgo.data.db.entity.BudgetEntity
import io.github.ngth1010v.outgo.data.db.entity.BudgetMonthEntity
import io.github.ngth1010v.outgo.data.db.entity.CategoryEntity
import io.github.ngth1010v.outgo.data.db.entity.CategoryMonthStatEntity
import io.github.ngth1010v.outgo.data.db.entity.IconEntity
import io.github.ngth1010v.outgo.data.db.entity.SavingsMonthEntity
import io.github.ngth1010v.outgo.data.db.entity.SettingEntity
import io.github.ngth1010v.outgo.data.db.entity.TradeEntity
import io.github.ngth1010v.outgo.domain.CategoryKind
import io.github.ngth1010v.outgo.domain.IconKind
import io.github.ngth1010v.outgo.data.db.entity.SettingKeys
import io.github.ngth1010v.outgo.util.Money
import java.util.Locale

/**
 * The single .sqlite file that holds every piece of user data — this is the
 * whole point of Outgo's storage model: one file, one thing to back up.
 *
 * Room generates the tables from the @Entity classes below; the pieces Room
 * has no annotation for (the balance/stat-maintaining triggers) are created
 * as plain SQL in [OutgoCallback.onCreate]. Triggers are invisible to Room's
 * schema validation, so this is safe and doesn't need a "manual DDL" escape
 * hatch for the rest of the schema.
 */
@Database(
    entities = [
        IconEntity::class,
        AccountEntity::class,
        CategoryEntity::class,
        TradeEntity::class,
        CategoryMonthStatEntity::class,
        BudgetEntity::class,
        SettingEntity::class,
        BudgetMonthEntity::class,
        SavingsMonthEntity::class,
    ],
    version = OutgoDatabase.SCHEMA_VERSION,
    exportSchema = true,
)
abstract class OutgoDatabase : RoomDatabase() {
    abstract fun iconDao(): IconDao
    abstract fun accountDao(): AccountDao
    abstract fun categoryDao(): CategoryDao
    abstract fun tradeDao(): TradeDao
    abstract fun budgetDao(): BudgetDao
    abstract fun statDao(): StatDao
    abstract fun settingDao(): SettingDao

    companion object {
        const val FILE_NAME = "outgo.sqlite"
        /** Room's version; a backup newer than this is refused on restore. */
        const val SCHEMA_VERSION = 21

        // "OUTO" packed into 4 bytes, stamped once via PRAGMA application_id so a
        // restore can reject a file that isn't an Outgo backup before touching real data.
        const val APPLICATION_ID = 0x4F55544F

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Existing accounts get the neutral default (0) — only newly created
                // ones are assigned a palette color; falling back to destructive
                // recreation here would also silently drop the onCreate-only triggers.
                db.execSQL("ALTER TABLE account ADD COLUMN color INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE account ADD COLUMN account_type INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE account ADD COLUMN savings_target INTEGER")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE trade ADD COLUMN to_account_id INTEGER")
                // Trigger bodies changed (transfer support) — the trigger SQL itself
                // lives outside Room's migration/schema tracking, so it has to be
                // dropped and recreated by hand whenever it changes.
                db.execSQL("DROP TRIGGER IF EXISTS trg_trade_ai")
                db.execSQL("DROP TRIGGER IF EXISTS trg_trade_ad")
                db.execSQL("DROP TRIGGER IF EXISTS trg_trade_au")
                // The exempt columns only arrive in 16 -> 17; later migrations write trades meanwhile.
                createTradeTriggers(db, exemptColumns = false)
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Name and columns must match what Room derives from TradeEntity's @Index.
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_trade_month_key_type` ON `trade` (`month_key`, `type`)")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // All null: existing budgets (and restored old backups) keep "no offset".
                db.execSQL("ALTER TABLE budget ADD COLUMN over_target INTEGER")
                db.execSQL("ALTER TABLE budget ADD COLUMN under_target INTEGER")
                db.execSQL("ALTER TABLE budget ADD COLUMN carry_from INTEGER")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // All null: no budget moves money until the user picks an account offset. The
                // trade triggers don't read pending_amount, so they stay as they are.
                db.execSQL("ALTER TABLE budget ADD COLUMN under_from_account INTEGER")
                db.execSQL("ALTER TABLE budget ADD COLUMN under_to_account INTEGER")
                db.execSQL("ALTER TABLE budget ADD COLUMN settled_month INTEGER")
                db.execSQL("ALTER TABLE trade ADD COLUMN pending_amount INTEGER")
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Every existing budget stays on. Must match the entity's defaultValue for Room's check.
                db.execSQL("ALTER TABLE budget ADD COLUMN enabled INTEGER NOT NULL DEFAULT 1")
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Null: an existing target keeps applying to every month.
                db.execSQL("ALTER TABLE account ADD COLUMN savings_from INTEGER")
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `budget_month` (`budget_id` INTEGER NOT NULL, `month_key` INTEGER NOT NULL, " +
                        "`enabled` INTEGER NOT NULL, `limit_amount` INTEGER NOT NULL, `over_target` INTEGER, `under_target` INTEGER, " +
                        "`under_from_account` INTEGER, `under_to_account` INTEGER, PRIMARY KEY(`budget_id`, `month_key`), " +
                        "FOREIGN KEY(`budget_id`) REFERENCES `budget`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `savings_month` (`account_id` INTEGER NOT NULL, `month_key` INTEGER NOT NULL, " +
                        "`enabled` INTEGER NOT NULL, `target` INTEGER NOT NULL, PRIMARY KEY(`account_id`, `month_key`), " +
                        "FOREIGN KEY(`account_id`) REFERENCES `account`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
                )
                // Each budget/target becomes one snapshot at its old apply-from / saving-from month;
                // one without a start month starts at the month it was created.
                val createdMonth = "CAST(strftime('%Y%m', created_at / 1000, 'unixepoch', 'localtime') AS INTEGER)"
                db.execSQL(
                    "INSERT INTO budget_month SELECT id, COALESCE(carry_from, $createdMonth), enabled, COALESCE(limit_amount, 0), " +
                        "over_target, under_target, under_from_account, under_to_account FROM budget WHERE kind = 0",
                )
                db.execSQL(
                    "INSERT INTO savings_month SELECT id, COALESCE(savings_from, $createdMonth), 1, savings_target " +
                        "FROM account WHERE account_type = 1 AND savings_target > 0",
                )
            }
        }

        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // The trade triggers list their columns, so they don't need recreating.
                db.execSQL("ALTER TABLE trade ADD COLUMN offset_category_id INTEGER")
                db.execSQL("ALTER TABLE trade ADD COLUMN offset_month INTEGER")
                // Link the automatic transfers made so far, by their "<budget name> · MM/yyyy" note.
                // One whose budget was renamed since stays unlinked (an ordinary, editable transfer).
                db.execSQL(
                    "UPDATE trade SET offset_category_id = (SELECT b.category_id FROM budget b JOIN category c ON c.id = b.category_id " +
                        "WHERE trade.note = COALESCE(b.name, c.name) || ' · ' || substr(trade.note, -7)) " +
                        "WHERE type = 4 AND category_id IS NULL AND note LIKE '% · __/____'",
                )
                db.execSQL(
                    "UPDATE trade SET offset_month = CAST(substr(note, -4) AS INTEGER) * 100 + CAST(substr(note, -7, 2) AS INTEGER) " +
                        "WHERE offset_category_id IS NOT NULL",
                )
            }
        }

        private val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Name and columns must match what Room derives from TradeEntity's @Index.
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_trade_pending_amount` ON `trade` (`pending_amount`)")
            }
        }

        private val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE account ADD COLUMN description TEXT")
                db.execSQL("ALTER TABLE category ADD COLUMN description TEXT")
            }
        }

        private val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Must match what Room derives from AccountEntity's foreign key and @Index.
                db.execSQL("ALTER TABLE account ADD COLUMN parent_id INTEGER REFERENCES account(id) ON UPDATE NO ACTION ON DELETE RESTRICT")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_account_parent_id` ON `account` (`parent_id`)")
                // Each account becomes the only subaccount of a new parent copied from it. It keeps its
                // id, so trades, budget offsets and settings that point at it need no rewrite. Its
                // savings targets move up to the parent, which shows them on Home as before.
                val ids = db.query("SELECT id FROM account").use { c -> List(c.count) { c.moveToNext(); c.getLong(0) } }
                for (id in ids) {
                    db.execSQL(
                        "INSERT INTO account (name, description, icon_id, balance, color, account_type, sort_order, archived, created_at, updated_at) " +
                            "SELECT name, description, icon_id, 0, color, account_type, sort_order, archived, created_at, updated_at FROM account WHERE id = ?",
                        arrayOf(id),
                    )
                    val parentId = db.query("SELECT last_insert_rowid()").use { c -> c.moveToFirst(); c.getLong(0) }
                    db.execSQL("UPDATE account SET parent_id = ?, sort_order = 0 WHERE id = ?", arrayOf(parentId, id))
                    db.execSQL("UPDATE savings_month SET account_id = ? WHERE account_id = ?", arrayOf(parentId, id))
                }
            }
        }

        private val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE budget_month ADD COLUMN sum_children INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE savings_month ADD COLUMN sum_children INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_15_16 = object : Migration(15, 16) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE category ADD COLUMN parent_budget_exempt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE account ADD COLUMN parent_saving_exempt INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_16_17 = object : Migration(16, 17) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE trade ADD COLUMN budget_exempt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE trade ADD COLUMN saving_exempt INTEGER NOT NULL DEFAULT 0")
                // No trade is exempt yet, so 0 is every row's right value.
                db.execSQL("ALTER TABLE category_month_stat ADD COLUMN exempt_total INTEGER NOT NULL DEFAULT 0")
                db.execSQL("DROP TRIGGER IF EXISTS trg_trade_ai")
                db.execSQL("DROP TRIGGER IF EXISTS trg_trade_ad")
                db.execSQL("DROP TRIGGER IF EXISTS trg_trade_au")
                createTradeTriggers(db)
            }
        }

        private val MIGRATION_17_18 = object : Migration(17, 18) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Must match what Room derives from TradeEntity's foreign key and @Index.
                db.execSQL("ALTER TABLE trade ADD COLUMN to_category_id INTEGER REFERENCES category(id) ON UPDATE NO ACTION ON DELETE SET NULL")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_trade_to_category_id_month_key` ON `trade` (`to_category_id`, `month_key`)")
            }
        }

        private val MIGRATION_18_19 = object : Migration(18, 19) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Transfers no longer take a budget exception. trg_trade_au moves each one's amount
                // back out of category_month_stat.exempt_total, so it counts in its "From budget" again.
                db.execSQL("UPDATE trade SET budget_exempt = 0 WHERE type = 4 AND budget_exempt = 1")
            }
        }

        private val MIGRATION_19_20 = object : Migration(19, 20) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE account ADD COLUMN hide_balance INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE account ADD COLUMN hide_saving_progress INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE account ADD COLUMN saving_progress_in_analysis INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_20_21 = object : Migration(20, 21) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Money moves from whole currency units to hundredths, so amounts can have decimals.
                // The triggers go first: scaling trade.amount through trg_trade_au would add every
                // trade to its account and stats a second time.
                db.execSQL("DROP TRIGGER IF EXISTS trg_trade_ai")
                db.execSQL("DROP TRIGGER IF EXISTS trg_trade_ad")
                db.execSQL("DROP TRIGGER IF EXISTS trg_trade_au")
                val s = io.github.ngth1010v.outgo.util.Money.SCALE
                db.execSQL("UPDATE account SET balance = balance * $s, savings_target = savings_target * $s")
                db.execSQL("UPDATE trade SET amount = amount * $s, pending_amount = pending_amount * $s")
                db.execSQL("UPDATE category_month_stat SET total = total * $s, exempt_total = exempt_total * $s")
                db.execSQL("UPDATE budget SET limit_amount = limit_amount * $s, target_amount = target_amount * $s")
                db.execSQL("UPDATE budget_month SET limit_amount = limit_amount * $s")
                db.execSQL("UPDATE savings_month SET target = target * $s")
                createTradeTriggers(db)
            }
        }

        fun build(context: Context): OutgoDatabase =
            Room.databaseBuilder(context.applicationContext, OutgoDatabase::class.java, FILE_NAME)
                .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                .addCallback(OutgoCallback)
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14, MIGRATION_14_15, MIGRATION_15_16, MIGRATION_16_17, MIGRATION_17_18, MIGRATION_18_19, MIGRATION_19_20, MIGRATION_20_21)
                .build()
    }
}

private object OutgoCallback : RoomDatabase.Callback() {

    override fun onOpen(db: SupportSQLiteDatabase) {
        super.onOpen(db)
        // Room does not turn these on by itself; both are needed for the
        // ON DELETE behaviour declared on our @ForeignKey annotations and
        // for the durability/throughput trade-off documented in
        // architecture.md (WAL + synchronous=NORMAL).
        db.execSQL("PRAGMA foreign_keys = ON")
        db.execSQL("PRAGMA synchronous = NORMAL")
    }

    override fun onCreate(db: SupportSQLiteDatabase) {
        super.onCreate(db)
        db.execSQL("PRAGMA application_id = ${OutgoDatabase.APPLICATION_ID}")
        createTradeTriggers(db)
        seed(db)
    }

    /** A handful of starter accounts/categories so the Trade screen isn't empty on first launch. */
    private fun seed(db: SupportSQLiteDatabase) {
        val now = System.currentTimeMillis()

        // Several seed categories reuse the same builtin icon (e.g. "food" for
        // both the parent and its "Dining out" child), so this must resolve
        // to the existing row instead of failing on the unique asset_key index.
        val iconIds = HashMap<String, Long>()
        fun icon(assetKey: String): Long = iconIds.getOrPut(assetKey) {
            val cv = ContentValues().apply {
                put("kind", IconKind.BUILTIN)
                put("asset_key", assetKey)
                put("created_at", now)
            }
            db.insert("icon", android.database.sqlite.SQLiteDatabase.CONFLICT_ABORT, cv)
        }

        var colorIndex = 0
        fun nextColor(): Int = SeedPalette[colorIndex++ % SeedPalette.size]

        fun account(name: String, iconId: Long, color: Int, parentId: Long? = null): Long {
            val cv = ContentValues().apply {
                put("parent_id", parentId)
                put("name", name)
                put("icon_id", iconId)
                put("balance", 0)
                put("color", color)
                put("sort_order", 0)
                put("archived", 0)
                put("created_at", now)
                put("updated_at", now)
            }
            return db.insert("account", android.database.sqlite.SQLiteDatabase.CONFLICT_ABORT, cv)
        }

        // Children share their parent's color — it's the same category for
        // charting/coloring purposes, just a more specific pick within it.
        val parentColors = HashMap<Long, Int>()

        fun parent(type: Int, name: String, iconAsset: String, order: Int): Long {
            val color = nextColor()
            val cv = ContentValues().apply {
                put("parent_id", null as Long?)
                put("type", type)
                put("name", name)
                put("icon_id", icon(iconAsset))
                put("color", color)
                put("sort_order", order)
                put("use_count", 0)
                put("archived", 0)
                put("created_at", now)
            }
            val id = db.insert("category", android.database.sqlite.SQLiteDatabase.CONFLICT_ABORT, cv)
            parentColors[id] = color
            return id
        }

        fun child(type: Int, parentId: Long, name: String, iconAsset: String, order: Int) {
            val cv = ContentValues().apply {
                put("parent_id", parentId)
                put("type", type)
                put("name", name)
                put("icon_id", icon(iconAsset))
                put("color", parentColors[parentId] ?: 0)
                put("sort_order", order)
                put("use_count", 0)
                put("archived", 0)
                put("created_at", now)
            }
            db.insert("category", android.database.sqlite.SQLiteDatabase.CONFLICT_ABORT, cv)
        }

        // The starter data speaks the device's language (as the app does on its first launch):
        // Vietnamese for a Vietnamese device, English otherwise. Only names differ.
        val vi = Locale.getDefault().language == "vi"
        fun t(viName: String, enName: String) = if (vi) viName else enName

        fun setting(key: String, value: String) {
            db.insert(
                "setting",
                android.database.sqlite.SQLiteDatabase.CONFLICT_REPLACE,
                ContentValues().apply {
                    put("key", key)
                    put("value", value)
                },
            )
        }

        // The fresh install's currency: its region's, see Money.regionalSymbol.
        setting(SettingKeys.CURRENCY, Money.regionalSymbol())
        setting(SettingKeys.TOUR_PENDING, "1")
        setting(SettingKeys.MODE_PENDING, "1")

        // Trades go to a subaccount, so the parent gets its default one (same color, its own name
        // so the two can be told apart).
        val cashColor = nextColor()
        val cashId = account(t("Tiền mặt", "Cash"), icon("wallet"), cashColor)
        account(t("Ví", "Wallet"), icon("wallet"), cashColor, cashId)

        // Categories typical of a household budget (Money Lover/MISA-style taxonomy).
        val exp = CategoryKind.EXPENSE
        parent(exp, t("Ăn uống", "Food & drink"), "food", 0).also { p ->
            child(exp, p, t("Ăn ngoài", "Eating out"), "food", 0)
            child(exp, p, t("Cà phê", "Coffee"), "coffee", 1)
            child(exp, p, t("Đi chợ", "Groceries"), "groceries", 2)
        }
        parent(exp, t("Di chuyển", "Transport"), "transport", 1).also { p ->
            child(exp, p, t("Xăng xe", "Fuel"), "fuel", 0)
            child(exp, p, t("Xe buýt / Taxi", "Bus / Taxi"), "bus", 1)
            child(exp, p, t("Sửa xe", "Repairs"), "repair", 2)
        }
        parent(exp, t("Nhà ở", "Housing"), "rent", 2).also { p ->
            child(exp, p, t("Tiền nhà", "Rent"), "rent", 0)
            child(exp, p, t("Điện", "Electricity"), "electricity", 1)
            child(exp, p, t("Nước", "Water"), "water", 2)
            child(exp, p, "Internet", "internet", 3)
            child(exp, p, t("Điện thoại", "Phone"), "phone", 4)
        }
        parent(exp, t("Mua sắm", "Shopping"), "shopping", 3).also { p ->
            child(exp, p, t("Quần áo", "Clothes"), "clothing", 0)
            child(exp, p, t("Đồ gia dụng", "Household"), "shopping", 1)
        }
        parent(exp, t("Giải trí", "Entertainment"), "movie", 4).also { p ->
            child(exp, p, t("Phim ảnh", "Movies"), "movie", 0)
            child(exp, p, t("Nhậu", "Drinks"), "beer", 1)
        }
        parent(exp, t("Sức khỏe", "Health"), "health", 5).also { p ->
            child(exp, p, t("Thuốc", "Medicine"), "medicine", 0)
            child(exp, p, t("Khám bệnh", "Doctor"), "health", 1)
        }
        parent(exp, t("Giáo dục", "Education"), "education", 6).also { p ->
            child(exp, p, t("Học phí", "Tuition"), "education", 0)
            child(exp, p, t("Sách vở", "Books"), "book", 1)
        }
        parent(exp, t("Làm đẹp", "Beauty"), "beauty", 7).also { p ->
            child(exp, p, t("Mỹ phẩm", "Cosmetics"), "beauty", 0)
            child(exp, p, t("Tóc & Spa", "Hair & spa"), "beauty", 1)
        }
        parent(exp, t("Gia đình", "Family"), "family", 8).also { p ->
            child(exp, p, t("Con cái", "Children"), "family", 0)
            child(exp, p, t("Cha mẹ", "Parents"), "family", 1)
        }
        parent(exp, t("Khác", "Other"), "other", 9).also { p ->
            child(exp, p, t("Quà tặng", "Gifts"), "gift", 0)
            child(exp, p, t("Du lịch", "Travel"), "travel", 1)
            child(exp, p, t("Thú cưng", "Pets"), "pet", 2)
            child(exp, p, t("Thể thao", "Sports"), "sport", 3)
            child(exp, p, t("Giặt ủi", "Laundry"), "laundry", 4)
            child(exp, p, t("Phí & lệ phí", "Fees"), "fee", 5)
        }

        val inc = CategoryKind.INCOME
        parent(inc, t("Lương", "Salary"), "salary", 0).also { p ->
            child(inc, p, t("Lương", "Salary"), "salary", 0)
        }
        parent(inc, t("Thưởng", "Bonus"), "bonus", 1).also { p ->
            child(inc, p, t("Thưởng", "Bonus"), "bonus", 0)
        }
        parent(inc, t("Đầu tư", "Investments"), "investment", 2).also { p ->
            child(inc, p, t("Đầu tư", "Investments"), "investment", 0)
            child(inc, p, t("Lãi suất", "Interest"), "interest", 1)
        }
        parent(inc, t("Thu nhập khác", "Other income"), "other_income", 3).also { p ->
            child(inc, p, t("Làm thêm", "Side work"), "freelance", 0)
            child(inc, p, t("Khác", "Other"), "other_income", 1)
        }
    }
}

/**
 * Creates the balance/stat-maintaining triggers described in [OutgoDatabase]'s doc comment.
 * Called from [OutgoCallback.onCreate] for fresh installs and from `MIGRATION_3_4` (after a
 * `DROP TRIGGER`) for upgrades, since trigger bodies aren't tracked by Room's own migrations.
 *
 * Trade types: 0=EXPENSE, 1=INCOME, 2=ADJUST_IN, 3=ADJUST_OUT, 4=TRANSFER (see
 * [io.github.ngth1010v.outgo.domain.TradeType]). EXPENSE/ADJUST_OUT/TRANSFER debit `account_id`; INCOME/ADJUST_IN
 * credit it. TRANSFER additionally credits `to_account_id` — the WHERE clause on those extra
 * statements makes them no-ops for every other type.
 *
 * A trade marked budget_exempt also goes into `category_month_stat.exempt_total`, which budgets
 * subtract. [exemptColumns] is false only for migrations run before those columns exist.
 */
private fun createTradeTriggers(db: SupportSQLiteDatabase, exemptColumns: Boolean = true) {
    // Budget-exempt part of a row's amount, and the stat column it goes into.
    fun exempt(row: String) = if (exemptColumns) ", CASE WHEN $row.budget_exempt = 1 THEN $row.amount ELSE 0 END" else ""
    val exemptCol = if (exemptColumns) ", exempt_total" else ""
    val exemptAdd = if (exemptColumns) ", exempt_total = exempt_total + excluded.exempt_total" else ""
    fun exemptSub(row: String) = if (exemptColumns) ", exempt_total = exempt_total - CASE WHEN $row.budget_exempt = 1 THEN $row.amount ELSE 0 END" else ""
    db.execSQL(
        """
        CREATE TRIGGER trg_trade_ai AFTER INSERT ON trade
        BEGIN
          UPDATE account
             SET balance = balance + CASE WHEN NEW.type IN (1,2) THEN NEW.amount ELSE -NEW.amount END,
                 updated_at = NEW.updated_at
           WHERE id = NEW.account_id;
          UPDATE account
             SET balance = balance + NEW.amount, updated_at = NEW.updated_at
           WHERE NEW.type = 4 AND id = NEW.to_account_id;

          INSERT INTO category_month_stat(category_id, month_key, total, trade_count$exemptCol)
            SELECT NEW.category_id, NEW.month_key, NEW.amount, 1${exempt("NEW")} WHERE NEW.category_id IS NOT NULL
          ON CONFLICT(category_id, month_key) DO UPDATE
             SET total = total + excluded.total, trade_count = trade_count + excluded.trade_count$exemptAdd;

          UPDATE category
             SET use_count = use_count + 1,
                 last_used_at = MAX(COALESCE(last_used_at, 0), NEW.created_at)
           WHERE id = NEW.category_id;
        END;
        """.trimIndent(),
    )

    db.execSQL(
        """
        CREATE TRIGGER trg_trade_ad AFTER DELETE ON trade
        BEGIN
          UPDATE account
             SET balance = balance - CASE WHEN OLD.type IN (1,2) THEN OLD.amount ELSE -OLD.amount END
           WHERE id = OLD.account_id;
          UPDATE account
             SET balance = balance - OLD.amount
           WHERE OLD.type = 4 AND id = OLD.to_account_id;

          UPDATE category_month_stat
             SET total = total - OLD.amount, trade_count = trade_count - 1${exemptSub("OLD")}
           WHERE category_id = OLD.category_id AND month_key = OLD.month_key;
          DELETE FROM category_month_stat
           WHERE category_id = OLD.category_id AND month_key = OLD.month_key AND trade_count = 0;

          UPDATE category
             SET use_count = use_count - 1,
                 last_used_at = (SELECT MAX(created_at) FROM trade WHERE category_id = OLD.category_id)
           WHERE id = OLD.category_id;
        END;
        """.trimIndent(),
    )

    // UPDATE = undo the OLD row's effect, then apply the NEW row's effect.
    db.execSQL(
        """
        CREATE TRIGGER trg_trade_au AFTER UPDATE ON trade
        BEGIN
          UPDATE account
             SET balance = balance - CASE WHEN OLD.type IN (1,2) THEN OLD.amount ELSE -OLD.amount END
           WHERE id = OLD.account_id;
          UPDATE account
             SET balance = balance - OLD.amount
           WHERE OLD.type = 4 AND id = OLD.to_account_id;
          UPDATE account
             SET balance = balance + CASE WHEN NEW.type IN (1,2) THEN NEW.amount ELSE -NEW.amount END,
                 updated_at = NEW.updated_at
           WHERE id = NEW.account_id;
          UPDATE account
             SET balance = balance + NEW.amount, updated_at = NEW.updated_at
           WHERE NEW.type = 4 AND id = NEW.to_account_id;

          UPDATE category_month_stat
             SET total = total - OLD.amount, trade_count = trade_count - 1${exemptSub("OLD")}
           WHERE category_id = OLD.category_id AND month_key = OLD.month_key;
          DELETE FROM category_month_stat
           WHERE category_id = OLD.category_id AND month_key = OLD.month_key AND trade_count = 0;
          INSERT INTO category_month_stat(category_id, month_key, total, trade_count$exemptCol)
            SELECT NEW.category_id, NEW.month_key, NEW.amount, 1${exempt("NEW")} WHERE NEW.category_id IS NOT NULL
          ON CONFLICT(category_id, month_key) DO UPDATE
             SET total = total + excluded.total, trade_count = trade_count + excluded.trade_count$exemptAdd;

          UPDATE category SET use_count = use_count - 1 WHERE id = OLD.category_id;
          UPDATE category SET use_count = use_count + 1 WHERE id = NEW.category_id;
          UPDATE category
             SET last_used_at = (SELECT MAX(created_at) FROM trade WHERE category_id = category.id)
           WHERE id IN (OLD.category_id, NEW.category_id);
        END;
        """.trimIndent(),
    )
}

/** Cycled across seed parent categories so the Home chart starts out legible. */
/**
 * The starter accounts' and categories' colours: swatches of the editor's palette (row 4, see
 * CategoryColorPalette), so an editor opened on one shows its colour as picked.
 */
internal val SeedPalette = intArrayOf(
    0xFF408C45.toInt(), 0xFFBC3640.toInt(), 0xFF1586C8.toInt(), 0xFFFAB638.toInt(),
    0xFF7A2EA4.toInt(), 0xFF13939F.toInt(), 0xFFBA2764.toInt(), 0xFF664A43.toInt(),
    0xFFABAC37.toInt(), 0xFFF27C13.toInt(), 0xFF3B479F.toInt(),
)
