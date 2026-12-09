package io.github.ngth1010v.outgo.data.repo

import androidx.room.withTransaction
import io.github.ngth1010v.outgo.data.db.OutgoDatabase
import io.github.ngth1010v.outgo.data.db.dao.CategoryDao
import io.github.ngth1010v.outgo.data.db.dao.CategoryUse
import io.github.ngth1010v.outgo.data.db.entity.CategoryEntity
import io.github.ngth1010v.outgo.data.db.entity.SettingEntity
import io.github.ngth1010v.outgo.data.db.entity.SettingKeys
import io.github.ngth1010v.outgo.domain.CategoryPicker
import io.github.ngth1010v.outgo.domain.TradeDraft
import io.github.ngth1010v.outgo.domain.sameName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class CategoryRepository(
    private val db: OutgoDatabase,
    private val categoryDao: CategoryDao,
    private val budgetRepository: BudgetRepository,
) {
    fun observeParents(type: Int): Flow<List<CategoryEntity>> = categoryDao.observeParents(type)
    fun observeChildren(parentId: Long): Flow<List<CategoryEntity>> = categoryDao.observeChildren(parentId)
    fun observeAllOfType(type: Int): Flow<List<CategoryEntity>> = categoryDao.observeAllOfType(type)

    suspend fun findById(id: Long): CategoryEntity? = withContext(Dispatchers.IO) { categoryDao.findById(id) }

    suspend fun allActive(): List<CategoryEntity> = withContext(Dispatchers.IO) { categoryDao.allActive() }

    /**
     * Builds the Trade screen's two quick-pick rows of child categories, counting the saved trades
     * and the [drafts] not pushed yet alike:
     * - Recent: up to 5, by their latest trade's own date (a back-dated trade doesn't jump ahead).
     * - Most used: up to 5 more, by trades in the last [HABIT_DAYS] days, then by trades in all, so
     *   a category no longer used falls behind. One in the Recent row is left out of it, so the two
     *   rows offer ten different picks.
     * Short rows are padded with never-used categories in their normal sort order, never randomly.
     */
    suspend fun getPicker(type: Int, drafts: List<TradeDraft> = emptyList()): CategoryPicker = withContext(Dispatchers.IO) {
        val since = System.currentTimeMillis() - HABIT_DAYS * 24L * 60 * 60 * 1000
        val use = categoryDao.useStats(since).associateByTo(HashMap()) { it.id }
        for (d in drafts) {
            val id = d.categoryId ?: continue
            val u = use[id]
            use[id] = CategoryUse(
                id = id,
                lastAt = maxOf(u?.lastAt ?: Long.MIN_VALUE, d.occurredAt),
                recentCount = (u?.recentCount ?: 0) + if (d.occurredAt >= since) 1 else 0,
                totalCount = (u?.totalCount ?: 0) + 1,
            )
        }

        // Of this type, not archived, in sort order: the sorts below are stable, so ties keep it.
        val allChildren = categoryDao.allChildrenOnce(type)
        val used = allChildren.filter { it.id in use }
        val recent = used.sortedByDescending { use.getValue(it.id).lastAt }.take(5)
        val recentIds = recent.map { it.id }.toSet()
        val top = used.filter { it.id !in recentIds }
            .sortedWith(
                compareByDescending<CategoryEntity> { use.getValue(it.id).recentCount }
                    .thenByDescending { use.getValue(it.id).totalCount }
                    .thenByDescending { use.getValue(it.id).lastAt },
            )
            .take(5)
        if (recent.size >= 5 && top.size >= 5) return@withContext CategoryPicker(recent, top)

        val recentFilled = recent + allChildren.filter { it.id !in recentIds }.take(5 - recent.size)
        val shownIds = recentFilled.map { it.id }.toSet() + top.map { it.id }
        val topFilled = top + allChildren.filter { it.id !in shownIds }.take(5 - top.size)
        CategoryPicker(recentFilled, topFilled)
    }

    /**
     * A parent with no children is invisible to the Trade screen (which only ever
     * picks a child), so a budget set on it could never accrue spend. Every new
     * parent gets one default child (same name, icon and color) up front so it's reachable right away.
     */
    suspend fun createParent(type: Int, name: String, iconId: Long?, color: Int, budget: BudgetSetting?, monthKey: Int, description: String?): Long =
        withContext(Dispatchers.IO) {
            db.withTransaction {
                val order = categoryDao.maxSortOrder(null) + 1
                val id = categoryDao.insert(
                    CategoryEntity(
                        parentId = null,
                        type = type,
                        name = name,
                        description = description,
                        iconId = iconId,
                        color = color,
                        sortOrder = order,
                        createdAt = System.currentTimeMillis(),
                    ),
                )
                budget?.takeIf { it.enabled }?.let { budgetRepository.setMonth(id, monthKey, it) }
                categoryDao.insert(
                    CategoryEntity(
                        parentId = id,
                        type = type,
                        name = name,
                        iconId = iconId,
                        color = color,
                        sortOrder = 0,
                        createdAt = System.currentTimeMillis(),
                    ),
                )
                id
            }
        }

    suspend fun createChild(
        parentId: Long, name: String, iconId: Long?, color: Int, budget: BudgetSetting?, monthKey: Int, description: String?,
        parentBudgetExempt: Boolean,
    ): Long = withContext(Dispatchers.IO) {
        db.withTransaction {
            val parent = categoryDao.findById(parentId) ?: error("parent category not found")
            val order = categoryDao.maxSortOrder(parentId) + 1
            val id = categoryDao.insert(
                CategoryEntity(
                    parentId = parentId,
                    type = parent.type,
                    name = name,
                    description = description,
                    iconId = iconId,
                    color = color,
                    sortOrder = order,
                    createdAt = System.currentTimeMillis(),
                    parentBudgetExempt = parentBudgetExempt,
                ),
            )
            budget?.takeIf { it.enabled }?.let { budgetRepository.setMonth(id, monthKey, it) }
            id
        }
    }

    suspend fun update(category: CategoryEntity, name: String, iconId: Long?, color: Int, description: String?) = withContext(Dispatchers.IO) {
        categoryDao.update(category.copy(name = name, iconId = iconId, color = color, description = description))
    }

    /**
     * The color picker's "My custom colors", newest first. Kept as a setting once one is added or
     * deleted; until then (older installs and backups), the opaque non-[CategoryColorPalette] colors
     * categories and accounts already use.
     */
    suspend fun customColors(): List<Int> = withContext(Dispatchers.IO) {
        val saved = db.settingDao().get(SettingKeys.CUSTOM_COLORS)
        saved?.split(',')?.mapNotNull { it.toIntOrNull() }
            ?: categoryDao.usedColors().filter { it ushr 24 == 0xFF && it !in CategoryColorPalette }.take(CUSTOM_COLORS_MAX)
    }

    /** Puts [color] (unless it is a swatch) first in [customColors]. */
    suspend fun addCustomColor(color: Int) {
        if (color in CategoryColorPalette) return
        saveCustomColors(listOf(color) + customColors().filter { it != color })
    }

    /** Takes [color] out of [customColors]; categories and accounts using it keep it. */
    suspend fun removeCustomColor(color: Int) = saveCustomColors(customColors() - color)

    private suspend fun saveCustomColors(colors: List<Int>) = withContext(Dispatchers.IO) {
        db.settingDao().set(SettingEntity(SettingKeys.CUSTOM_COLORS, colors.take(CUSTOM_COLORS_MAX).joinToString(",")))
    }

    /**
     * Leaves a sub-category's spending out of its parent's budget (or counts it again), in every
     * month, so the parent's past months change too and their account offsets are redone.
     */
    suspend fun setParentBudgetExempt(categoryId: Long, exempt: Boolean) = withContext(Dispatchers.IO) {
        db.withTransaction {
            categoryDao.setParentBudgetExempt(categoryId, exempt)
            budgetRepository.resyncAllAccountOffsets()
        }
    }

    /**
     * Saves each list's order as its rows' sort_order, under that list's parent (null: the top
     * level). A child listed under a new parent moves there, its history with it: stats and
     * budgets resolve parents at query time.
     */
    suspend fun reorder(lists: Map<Long?, List<Long>>) = withContext(Dispatchers.IO) {
        db.withTransaction {
            lists.forEach { (parentId, ids) ->
                ids.forEachIndexed { index, id -> categoryDao.setPosition(id, parentId, index) }
            }
        }
    }

    /**
     * Whether an active category beside it, other than [exceptId], is already called [name] (see
     * [sameName]): a parent among the parents of [type], a subcategory among [parentId]'s.
     */
    suspend fun nameTaken(type: Int, parentId: Long?, name: String, exceptId: Long? = null): Boolean = withContext(Dispatchers.IO) {
        categoryDao.siblings(type, parentId).any { it.id != exceptId && sameName(it.name, name) }
    }

    suspend fun childCount(parentId: Long): Int = withContext(Dispatchers.IO) { categoryDao.countChildren(parentId) }
    suspend fun hasTrades(categoryId: Long): Boolean = withContext(Dispatchers.IO) { categoryDao.countTrades(categoryId) > 0 }

    /**
     * Deletes (or archives, if it has history) a category; for a parent, applies the same rule
     * to every child first. `parent_id` is a RESTRICT foreign key, so children must be resolved
     * before the parent, and the parent can only be deleted (not archived) once none of its
     * children still exist — an archived child left behind would otherwise reference a deleted parent.
     */
    suspend fun deleteOrArchive(category: CategoryEntity) = withContext(Dispatchers.IO) {
        db.withTransaction {
            val childIds = if (category.isParent) categoryDao.childIds(category.id) else emptyList()
            for (id in childIds) {
                val row = categoryDao.findById(id) ?: continue
                budgetRepository.findByCategory(id)?.let { budgetRepository.delete(it) }
                if (categoryDao.countTrades(id) > 0) {
                    categoryDao.update(row.copy(archived = true))
                } else {
                    categoryDao.delete(row)
                }
            }

            val parent = categoryDao.findById(category.id) ?: return@withTransaction
            budgetRepository.findByCategory(category.id)?.let { budgetRepository.delete(it) }
            val hasRemainingChildren = category.isParent && categoryDao.childIds(category.id).isNotEmpty()
            if (hasRemainingChildren || categoryDao.countTrades(category.id) > 0) {
                categoryDao.update(parent.copy(archived = true))
            } else {
                categoryDao.delete(parent)
            }
        }
    }

    companion object {
        /** The "Most used" row ranks by the trades of this many last days first. */
        const val HABIT_DAYS = 90

        /** One row of the color picker. */
        const val CUSTOM_COLORS_MAX = 15
    }
}

/**
 * The 75 swatches offered in the category/account color picker, laid out as 5 rows of 15 hues
 * (red, orange, yellow, lime, green, teal, cyan, light blue, blue, indigo, deep purple, purple,
 * pink, brown, gray), lightest to darkest (see [io.github.ngth1010v.outgo.ui.component.ColorPickerGrid]).
 * Rows 2, 3 and 5 keep the earlier 3-row palette's colors, so saved colors still show as picked.
 */
val CategoryColorPalette = intArrayOf(
    // Lightest: row 2 mixed halfway with white.
    0xFFFCD0D2.toInt(), 0xFFFFE6C0.toInt(), 0xFFFFFACE.toInt(), 0xFFF2F6CE.toInt(), 0xFFD2EAD3.toInt(),
    0xFFB8E6DE.toInt(), 0xFFC0EEF4.toInt(), 0xFFC0EAFC.toInt(), 0xFFC8DFFC.toInt(), 0xFFCFD4EC.toInt(),
    0xFFD9CEED.toInt(), 0xFFE6C9EC.toInt(), 0xFFFAC7D8.toInt(), 0xFFDED4D2.toInt(), 0xFFE6E6E6.toInt(),
    0xFFFAA1A4.toInt(), 0xFFFFCC80.toInt(), 0xFFFFF59D.toInt(), 0xFFE6EE9C.toInt(), 0xFFA5D6A7.toInt(),
    0xFF70CCBD.toInt(), 0xFF80DEEA.toInt(), 0xFF81D4FA.toInt(), 0xFF90BFF9.toInt(), 0xFF9FA8DA.toInt(),
    0xFFB39DDB.toInt(), 0xFFCE93D8.toInt(), 0xFFF48FB1.toInt(), 0xFFBCAAA4.toInt(), 0xFFCCCCCC.toInt(),
    0xFFF7525F.toInt(), 0xFFFFA726.toInt(), 0xFFFFEE58.toInt(), 0xFFD4E157.toInt(), 0xFF66BB6A.toInt(),
    0xFF22AB94.toInt(), 0xFF26C6DA.toInt(), 0xFF29B6F6.toInt(), 0xFF3179F5.toInt(), 0xFF5C6BC0.toInt(),
    0xFF7E57C2.toInt(), 0xFFAB47BC.toInt(), 0xFFEC407A.toInt(), 0xFF8D6E63.toInt(), 0xFF666666.toInt(),
    // Row 3 mixed halfway with row 5.
    0xFFBC3640.toInt(), 0xFFF27C13.toInt(), 0xFFFAB638.toInt(), 0xFFABAC37.toInt(), 0xFF408C45.toInt(),
    0xFF116F5F.toInt(), 0xFF13939F.toInt(), 0xFF1586C8.toInt(), 0xFF1E56C7.toInt(), 0xFF3B479F.toInt(),
    0xFF5839AA.toInt(), 0xFF7A2EA4.toInt(), 0xFFBA2764.toInt(), 0xFF664A43.toInt(), 0xFF333333.toInt(),
    0xFF801922.toInt(), 0xFFE65100.toInt(), 0xFFF57F17.toInt(), 0xFF827717.toInt(), 0xFF1B5E20.toInt(),
    0xFF00332A.toInt(), 0xFF006064.toInt(), 0xFF01579B.toInt(), 0xFF0C3299.toInt(), 0xFF1A237E.toInt(),
    0xFF311B92.toInt(), 0xFF4A148C.toInt(), 0xFF880E4F.toInt(), 0xFF3E2723.toInt(), 0xFF000000.toInt(),
)

/** The color a new category or account starts with: row 2's red, the earlier palette's first swatch. */
val DefaultCategoryColor = CategoryColorPalette[15]
