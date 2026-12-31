package io.github.ngth1010v.outgo.ui.guide

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import io.github.ngth1010v.outgo.R
import io.github.ngth1010v.outgo.util.AppMode

/**
 * One page of a guide: a screenshot, still or animated, and what to do. Every image exists twice:
 * `drawable-nodpi` (English UI) and `drawable-vi-nodpi` (Vietnamese UI). All share one aspect
 * ratio, [GUIDE_IMAGE_RATIO]. The red step numbers in an image are the numbers in its text. They
 * count on from page to page while the steps belong together.
 */
class GuidePage(@DrawableRes val image: Int, @StringRes val text: Int)

/**
 * Everything [GuideDialog] can show. [TOUR] opens by itself on a fresh install and is the first
 * row on [GuideScreen]; the others are the questions below it, in this order, under their [section].
 */
enum class Guide(@StringRes val section: Int?, @StringRes val title: Int, vararg val pages: GuidePage) {
    TOUR(
        null, R.string.guide_tour_title,
        GuidePage(R.drawable.guide_tour_add, R.string.guide_tour_add),
        GuidePage(R.drawable.guide_accounts, R.string.guide_tour_accounts),
        GuidePage(R.drawable.guide_home, R.string.guide_tour_budgets),
        GuidePage(R.drawable.guide_analysis, R.string.guide_tour_analysis),
        GuidePage(R.drawable.guide_settings, R.string.guide_tour_more),
    ),

    MODES(
        R.string.setting_mode, R.string.guide_modes_title,
        GuidePage(R.drawable.guide_modes_simple, R.string.guide_modes_simple_text),
        GuidePage(R.drawable.guide_modes_expert, R.string.guide_modes_expert_text),
    ),
    MODE_SWITCH(
        R.string.setting_mode, R.string.guide_mode_switch_title,
        GuidePage(R.drawable.guide_mode_to_simple, R.string.guide_mode_to_simple_text),
        GuidePage(R.drawable.guide_mode_to_expert, R.string.guide_mode_to_expert_text),
    ),
    MODE_DATA(
        R.string.setting_mode, R.string.guide_mode_data_title,
        GuidePage(R.drawable.guide_mode_data, R.string.guide_mode_data_text),
    ),
    MODE_CASH(
        R.string.setting_mode, R.string.guide_mode_cash_title,
        GuidePage(R.drawable.guide_mode_cash, R.string.guide_mode_cash_text),
    ),

    ADD(
        R.string.guide_section_transactions, R.string.guide_add_title,
        GuidePage(R.drawable.guide_add_1, R.string.guide_add_1_text),
        GuidePage(R.drawable.guide_add_2, R.string.guide_add_2_text),
    ),
    TRANSFER(
        R.string.guide_section_transactions, R.string.guide_transfer_title,
        GuidePage(R.drawable.guide_transfer_1, R.string.guide_transfer_1_text),
        GuidePage(R.drawable.guide_transfer_2, R.string.guide_transfer_2_text),
    ),
    DRAFT(
        R.string.guide_section_transactions, R.string.guide_draft_title,
        GuidePage(R.drawable.guide_draft_1, R.string.guide_draft_1_text),
        GuidePage(R.drawable.guide_draft_2, R.string.guide_draft_2_text),
    ),
    PREDICT(
        R.string.guide_section_transactions, R.string.guide_predict_title,
        GuidePage(R.drawable.guide_predict, R.string.guide_predict_text),
        GuidePage(R.drawable.guide_predict_setting, R.string.guide_predict_setting_text),
    ),
    EXEMPT(
        R.string.guide_section_transactions, R.string.guide_exempt_title,
        GuidePage(R.drawable.guide_exempt, R.string.guide_exempt_text),
    ),

    ACCOUNTS(
        R.string.guide_section_accounts, R.string.guide_accounts_title,
        GuidePage(R.drawable.guide_account_add, R.string.guide_account_add_text),
        GuidePage(R.drawable.guide_account_sub, R.string.guide_account_sub_text),
    ),
    PRIVACY(
        R.string.guide_section_accounts, R.string.guide_privacy_title,
        GuidePage(R.drawable.guide_privacy_1, R.string.guide_privacy_1_text),
        GuidePage(R.drawable.guide_privacy_2, R.string.guide_privacy_2_text),
    ),
    CATEGORIES(
        R.string.guide_section_accounts, R.string.guide_categories_title,
        GuidePage(R.drawable.guide_category_add, R.string.guide_category_add_text),
        GuidePage(R.drawable.guide_category_sub, R.string.guide_category_sub_text),
    ),
    REORDER(
        R.string.guide_section_accounts, R.string.guide_reorder_title,
        GuidePage(R.drawable.guide_reorder, R.string.guide_reorder_text),
    ),
    ICON(
        R.string.guide_section_accounts, R.string.guide_icon_title,
        GuidePage(R.drawable.guide_icon_1, R.string.guide_icon_1_text),
        GuidePage(R.drawable.guide_icon_2, R.string.guide_icon_2_text),
    ),

    BUDGET(
        R.string.guide_section_tracking, R.string.guide_budget_title,
        GuidePage(R.drawable.guide_budget_1, R.string.guide_budget_1_text),
        GuidePage(R.drawable.guide_budget_2, R.string.guide_budget_2_text),
        GuidePage(R.drawable.guide_budget_3, R.string.guide_budget_3_text),
    ),
    SAVINGS(
        R.string.guide_section_tracking, R.string.guide_savings_title,
        GuidePage(R.drawable.guide_savings_1, R.string.guide_savings_1_text),
        GuidePage(R.drawable.guide_savings_2, R.string.guide_savings_2_text),
        GuidePage(R.drawable.guide_savings_3, R.string.guide_savings_3_text),
    ),
    REVIEW(
        R.string.guide_section_tracking, R.string.guide_review_title,
        GuidePage(R.drawable.guide_history, R.string.guide_history_text),
        GuidePage(R.drawable.guide_review_analysis, R.string.guide_analysis_text),
    ),
    FILTER(
        R.string.guide_section_tracking, R.string.guide_filter_title,
        GuidePage(R.drawable.guide_filter_1, R.string.guide_filter_1_text),
        GuidePage(R.drawable.guide_filter_2, R.string.guide_filter_2_text),
    ),
    CHARTS(
        R.string.guide_section_tracking, R.string.guide_charts_title,
        GuidePage(R.drawable.guide_chart_add, R.string.guide_chart_add_text),
        GuidePage(R.drawable.guide_chart_options, R.string.guide_chart_options_text),
        GuidePage(R.drawable.guide_chart_move, R.string.guide_chart_move_text),
        GuidePage(R.drawable.guide_chart_remove, R.string.guide_chart_remove_text),
    ),

    DISPLAY(
        R.string.setting_section_display, R.string.guide_display_title,
        GuidePage(R.drawable.guide_display_1, R.string.guide_display_1_text),
        GuidePage(R.drawable.guide_display_2, R.string.guide_display_2_text),
    ),

    BACKUP(
        R.string.setting_section_data, R.string.guide_backup_title,
        GuidePage(R.drawable.guide_backup_1, R.string.guide_backup_1_text),
        GuidePage(R.drawable.guide_backup_2, R.string.guide_backup_2_text),
    ),
}

private val SimpleTour = listOf(
    GuidePage(R.drawable.guide_simple_add, R.string.guide_simple_tour_add),
    GuidePage(R.drawable.guide_simple_home, R.string.guide_simple_tour_budgets),
    GuidePage(R.drawable.guide_simple_analysis, R.string.guide_tour_analysis),
    GuidePage(R.drawable.guide_simple_settings, R.string.guide_simple_tour_more),
)
private val SimpleAdd = listOf(GuidePage(R.drawable.guide_simple_add, R.string.guide_simple_add_text))

/**
 * The guide's pages in the app's mode; empty for one about something simple mode hides.
 * ponytail: the other guides' pictures show expert mode (its type and account fields) in both modes;
 * retake them for simple mode if users get lost.
 */
val Guide.shownPages: List<GuidePage>
    get() = when {
        !AppMode.simple -> pages.asList()
        this == Guide.TOUR -> SimpleTour
        this == Guide.ADD -> SimpleAdd
        this == Guide.TRANSFER || this == Guide.ACCOUNTS || this == Guide.PRIVACY || this == Guide.SAVINGS -> emptyList()
        else -> pages.map { GuidePage(it.image, simpleTexts[it.text] ?: it.text) }
    }

/** Texts, titles and sections that name accounts or incomes, and what simple mode says instead. */
private val simpleTexts = mapOf(
    R.string.guide_add_title to R.string.guide_simple_add_title,
    R.string.guide_section_accounts to R.string.nav_category,
    R.string.guide_draft_2_text to R.string.guide_simple_draft_2_text,
    R.string.guide_category_add_text to R.string.guide_simple_category_add_text,
    R.string.guide_reorder_title to R.string.guide_simple_reorder_title,
    R.string.guide_reorder_text to R.string.guide_simple_reorder_text,
    R.string.guide_icon_1_text to R.string.guide_simple_icon_1_text,
    R.string.guide_filter_2_text to R.string.guide_simple_filter_2_text,
)

/** [text] (a guide's title or section) as the app's mode words it. */
@StringRes
fun guideText(@StringRes text: Int): Int = if (AppMode.simple) simpleTexts[text] ?: text else text

/** Width over height of every guide image. */
const val GUIDE_IMAGE_RATIO = 540f / 1164f
