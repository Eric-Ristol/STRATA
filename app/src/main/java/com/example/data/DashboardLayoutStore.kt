package com.example.data

import android.content.Context

enum class DashboardCardType(val itemKey: String) {
    DAILY_ENERGY("dashboard_hero_energy"),
    QUICK_ACTIONS("dashboard_quick_actions"),
    EXECUTIVE_PULSE("dashboard_bento_pulse"),
    DAILY_STEPS("dashboard_daily_steps"),
    COMPLIANCE_MATRIX("dashboard_compliance"),
    STRENGTH_MILESTONES("dashboard_milestones"),
    TODAY_SPLIT("dashboard_today_split"),
    RECENT_WORKOUTS("dashboard_recent_workouts"),
    WEEKLY_CHECKIN_PULSE("dashboard_weekly_checkin");

    companion object {
        val DEFAULT_VISIBLE_CARDS: List<DashboardCardType> = listOf(
            DAILY_ENERGY,
            QUICK_ACTIONS,
            EXECUTIVE_PULSE,
            DAILY_STEPS,
            COMPLIANCE_MATRIX,
            STRENGTH_MILESTONES
        )

        fun fromNameOrNull(raw: String): DashboardCardType? =
            entries.firstOrNull { it.name == raw }
    }
}

data class DashboardLayoutConfig(
    val visibleCards: List<DashboardCardType> = DashboardCardType.DEFAULT_VISIBLE_CARDS
) {
    val hiddenCards: List<DashboardCardType>
        get() = DashboardCardType.entries.filter { it !in visibleCards }

    fun moveCardUp(card: DashboardCardType): DashboardLayoutConfig {
        val idx = visibleCards.indexOf(card)
        if (idx <= 0) return this
        return moveCard(idx, idx - 1)
    }

    fun moveCardDown(card: DashboardCardType): DashboardLayoutConfig {
        val idx = visibleCards.indexOf(card)
        if (idx < 0 || idx >= visibleCards.lastIndex) return this
        return moveCard(idx, idx + 1)
    }

    fun moveCard(fromIndex: Int, toIndex: Int): DashboardLayoutConfig {
        if (fromIndex !in visibleCards.indices || toIndex !in visibleCards.indices || fromIndex == toIndex) {
            return this
        }
        val mutable = visibleCards.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        return copy(visibleCards = mutable)
    }

    fun hideCard(card: DashboardCardType): DashboardLayoutConfig {
        if (card !in visibleCards) return this
        return copy(visibleCards = visibleCards.filterNot { it == card })
    }

    fun addCard(card: DashboardCardType): DashboardLayoutConfig {
        if (card in visibleCards) return this
        return copy(visibleCards = visibleCards + card)
    }

    fun reset(): DashboardLayoutConfig =
        DashboardLayoutConfig(visibleCards = DashboardCardType.DEFAULT_VISIBLE_CARDS)

    fun serialize(): String = visibleCards.joinToString(separator = ",") { it.name }

    companion object {
        fun deserialize(raw: String?, isCustomized: Boolean = true): DashboardLayoutConfig {
            if (!isCustomized || raw == null) {
                return DashboardLayoutConfig()
            }
            if (raw.isBlank()) {
                return DashboardLayoutConfig(visibleCards = emptyList())
            }
            val parsed = raw
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .mapNotNull { DashboardCardType.fromNameOrNull(it) }
                .distinct()
            return DashboardLayoutConfig(visibleCards = parsed)
        }
    }
}

object DashboardLayoutStore {
    private const val PREFS_NAME = "ironmetric_dashboard_layout"
    private const val KEY_ORDER_PREFIX = "card_order_"
    private const val KEY_CUSTOMIZED_PREFIX = "card_customized_"

    fun load(context: Context, userId: String): DashboardLayoutConfig {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val customized = prefs.getBoolean(KEY_CUSTOMIZED_PREFIX + userId, false)
        if (!customized) return DashboardLayoutConfig()
        val raw = prefs.getString(KEY_ORDER_PREFIX + userId, null)
        return DashboardLayoutConfig.deserialize(raw, isCustomized = true)
    }

    fun save(context: Context, userId: String, config: DashboardLayoutConfig) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ORDER_PREFIX + userId, config.serialize())
            .putBoolean(KEY_CUSTOMIZED_PREFIX + userId, true)
            .apply()
    }

    fun clearForUser(context: Context, userId: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_ORDER_PREFIX + userId)
            .remove(KEY_CUSTOMIZED_PREFIX + userId)
            .apply()
    }
}
