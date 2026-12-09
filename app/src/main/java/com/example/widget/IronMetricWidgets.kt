package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.example.R
import java.util.Locale

/**
 * Widget 1: Compliance & Consistency card mirroring the Dashboard's 7-day adherence ring,
 * KPI pills (Diet, Weigh-ins, Workouts, Avg Fatigue), and 4-pillar compliance matrix.
 */
class ComplianceWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { widgetId ->
            updateWidget(context, appWidgetManager, widgetId)
        }
    }

    companion object {
        fun updateWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val s = WidgetSnapshotStore.read(context)
            val views = RemoteViews(context.packageName, R.layout.widget_compliance)

            views.setTextViewText(R.id.tv_compliance_streak, "${s.activeStreakDays}d streak")
            views.setTextViewText(R.id.tv_compliance_diet, "${s.dietConsistencyPct}%")
            views.setTextViewText(R.id.tv_compliance_weighin, "${s.weighInConsistencyPct}%")
            views.setTextViewText(R.id.tv_compliance_workouts, "${s.workoutsThisWeek}/wk")
            views.setTextViewText(
                R.id.tv_compliance_fatigue,
                s.averageFatigue?.let { String.format(Locale.US, "%.1f/5", it) } ?: "—"
            )

            val ringBitmap = WidgetChartRenderer.renderProgressArcRing(
                context = context,
                progress = s.overallCompliancePct / 100f,
                centerValue = "${s.overallCompliancePct}%",
                centerSubtitle = "Compliance",
                ringColorRes = R.color.widget_compliance_good,
                sizeDp = 82,
                strokeDp = 8f
            )
            views.setImageViewBitmap(R.id.iv_compliance_ring, ringBitmap)

            val matrixBitmap = WidgetChartRenderer.renderComplianceMatrix(
                context = context,
                days = s.recentDays,
                widthDp = 300,
                heightDp = 76
            )
            views.setImageViewBitmap(R.id.iv_compliance_matrix, matrixBitmap)

            views.setOnClickPendingIntent(
                R.id.widget_compliance_root,
                WidgetIntents.pendingActivityIntent(
                    context = context,
                    action = WidgetIntents.ACTION_OPEN_DASHBOARD,
                    requestCode = 1001
                )
            )

            manager.updateAppWidget(widgetId, views)
        }
    }
}

/**
 * Widget 2: Calories & Macros card mirroring the Dashboard's daily calorie progress arc
 * and Protein / Carbs / Fat progress bars.
 */
class MacrosWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { widgetId ->
            updateWidget(context, appWidgetManager, widgetId)
        }
    }

    companion object {
        fun updateWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val s = WidgetSnapshotStore.read(context)
            val views = RemoteViews(context.packageName, R.layout.widget_macros)

            val remaining = s.targetKcal - s.consumedKcal
            val remainingText = if (remaining >= 0) "$remaining kcal left" else "+${-remaining} kcal over"
            views.setTextViewText(R.id.tv_macros_remaining, remainingText)

            val kcalProgress = if (s.targetKcal > 0) {
                s.consumedKcal.toFloat() / s.targetKcal.toFloat()
            } else 0f

            val ringBitmap = WidgetChartRenderer.renderProgressArcRing(
                context = context,
                progress = kcalProgress,
                centerValue = "${s.consumedKcal}",
                centerSubtitle = "of ${s.targetKcal}",
                ringColorRes = R.color.widget_primary,
                sizeDp = 96,
                strokeDp = 9f
            )
            views.setImageViewBitmap(R.id.iv_macros_kcal_ring, ringBitmap)

            views.setTextViewText(R.id.tv_macros_protein, "${s.proteinG}/${s.proteinTargetG}g")
            views.setProgressBar(
                R.id.pb_macros_protein,
                s.proteinTargetG.coerceAtLeast(1),
                s.proteinG.coerceIn(0, s.proteinTargetG.coerceAtLeast(1)),
                false
            )

            views.setTextViewText(R.id.tv_macros_carbs, "${s.carbsG}/${s.carbsTargetG}g")
            views.setProgressBar(
                R.id.pb_macros_carbs,
                s.carbsTargetG.coerceAtLeast(1),
                s.carbsG.coerceIn(0, s.carbsTargetG.coerceAtLeast(1)),
                false
            )

            views.setTextViewText(R.id.tv_macros_fat, "${s.fatG}/${s.fatTargetG}g")
            views.setProgressBar(
                R.id.pb_macros_fat,
                s.fatTargetG.coerceAtLeast(1),
                s.fatG.coerceIn(0, s.fatTargetG.coerceAtLeast(1)),
                false
            )

            views.setOnClickPendingIntent(
                R.id.widget_macros_root,
                WidgetIntents.pendingActivityIntent(
                    context = context,
                    action = WidgetIntents.ACTION_LOG_MEAL,
                    requestCode = 1002
                )
            )

            manager.updateAppWidget(widgetId, views)
        }
    }
}

/**
 * Widget 3: Large Full-Dashboard Brief widget combining Calories, Macros, Body Weight,
 * 7-Day Daily Goal Consistency Bar Graph, and quick-log action shortcuts.
 */
class DashboardOverviewWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { widgetId ->
            updateWidget(context, appWidgetManager, widgetId)
        }
    }

    companion object {
        fun updateWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val s = WidgetSnapshotStore.read(context)
            val views = RemoteViews(context.packageName, R.layout.widget_dashboard_overview)

            views.setTextViewText(R.id.tv_dash_subtitle, "${s.goalLabel} • Target ${s.targetKcal} kcal/day")
            views.setTextViewText(R.id.tv_dash_streak, "${s.activeStreakDays}d streak")

            val remaining = s.targetKcal - s.consumedKcal
            views.setTextViewText(
                R.id.tv_dash_remaining,
                if (remaining >= 0) "$remaining kcal" else "+${-remaining} kcal"
            )
            views.setTextViewText(
                R.id.tv_dash_weight,
                s.latestWeightKg?.let { String.format(Locale.US, "%.2f kg", it) } ?: "—"
            )

            val kcalProgress = if (s.targetKcal > 0) {
                s.consumedKcal.toFloat() / s.targetKcal.toFloat()
            } else 0f
            val kcalRing = WidgetChartRenderer.renderProgressArcRing(
                context = context,
                progress = kcalProgress,
                centerValue = "${s.consumedKcal}",
                centerSubtitle = "of ${s.targetKcal}",
                ringColorRes = R.color.widget_primary,
                sizeDp = 84,
                strokeDp = 8f
            )
            views.setImageViewBitmap(R.id.iv_dash_kcal_ring, kcalRing)

            views.setTextViewText(R.id.tv_dash_protein, "P ${s.proteinG}/${s.proteinTargetG}g")
            views.setProgressBar(
                R.id.pb_dash_protein,
                s.proteinTargetG.coerceAtLeast(1),
                s.proteinG.coerceIn(0, s.proteinTargetG.coerceAtLeast(1)),
                false
            )
            views.setTextViewText(R.id.tv_dash_carbs, "C ${s.carbsG}/${s.carbsTargetG}g")
            views.setProgressBar(
                R.id.pb_dash_carbs,
                s.carbsTargetG.coerceAtLeast(1),
                s.carbsG.coerceIn(0, s.carbsTargetG.coerceAtLeast(1)),
                false
            )
            views.setTextViewText(R.id.tv_dash_fat, "F ${s.fatG}/${s.fatTargetG}g")
            views.setProgressBar(
                R.id.pb_dash_fat,
                s.fatTargetG.coerceAtLeast(1),
                s.fatG.coerceIn(0, s.fatTargetG.coerceAtLeast(1)),
                false
            )

            views.setTextViewText(R.id.tv_dash_compliance_pct, "${s.overallCompliancePct}% overall")
            val graphBitmap = WidgetChartRenderer.renderConsistencyBarGraph(
                context = context,
                days = s.recentDays,
                widthDp = 300,
                heightDp = 112
            )
            views.setImageViewBitmap(R.id.iv_dash_consistency_graph, graphBitmap)

            // Click bindings
            views.setOnClickPendingIntent(
                R.id.widget_dashboard_root,
                WidgetIntents.pendingActivityIntent(context, WidgetIntents.ACTION_OPEN_DASHBOARD, 2001)
            )
            views.setOnClickPendingIntent(
                R.id.ll_dash_graph_card,
                WidgetIntents.pendingActivityIntent(context, WidgetIntents.ACTION_OPEN_PROGRESS, 2002)
            )
            views.setOnClickPendingIntent(
                R.id.btn_dash_log_weight,
                WidgetIntents.pendingActivityIntent(context, WidgetIntents.ACTION_LOG_WEIGHT, 2003)
            )
            views.setOnClickPendingIntent(
                R.id.btn_dash_log_meal,
                WidgetIntents.pendingActivityIntent(context, WidgetIntents.ACTION_LOG_MEAL, 2004)
            )
            views.setOnClickPendingIntent(
                R.id.btn_dash_log_workout,
                WidgetIntents.pendingActivityIntent(context, WidgetIntents.ACTION_LOG_WORKOUT, 2005)
            )

            manager.updateAppWidget(widgetId, views)
        }
    }
}

/**
 * Widget 4: Compact Quick Actions widget with one-tap launchers to log Weight, Meal, or Workout.
 */
class QuickActionsWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { widgetId ->
            updateWidget(context, appWidgetManager, widgetId)
        }
    }

    companion object {
        fun updateWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_quick_actions)

            views.setOnClickPendingIntent(
                R.id.btn_quick_weight,
                WidgetIntents.pendingActivityIntent(context, WidgetIntents.ACTION_LOG_WEIGHT, 3001)
            )
            views.setOnClickPendingIntent(
                R.id.btn_quick_meal,
                WidgetIntents.pendingActivityIntent(context, WidgetIntents.ACTION_LOG_MEAL, 3002)
            )
            views.setOnClickPendingIntent(
                R.id.btn_quick_workout,
                WidgetIntents.pendingActivityIntent(context, WidgetIntents.ACTION_LOG_WORKOUT, 3003)
            )

            manager.updateAppWidget(widgetId, views)
        }
    }
}

/**
 * Widget 5: Small 2×1 AI Buddy shortcut widget launching straight into IronMetric AI Buddy Coach.
 */
class AiBuddySmallWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { widgetId ->
            updateWidget(context, appWidgetManager, widgetId)
        }
    }

    companion object {
        fun updateWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val s = WidgetSnapshotStore.read(context)
            val views = RemoteViews(context.packageName, R.layout.widget_ai_buddy_small)

            val subtitle = when {
                s.activeStreakDays > 0 -> "${s.activeStreakDays}d streak · Ask"
                s.overallCompliancePct > 0 -> "${s.overallCompliancePct}% · Coach"
                else -> "Ask Coach"
            }
            views.setTextViewText(R.id.tv_ai_small_subtitle, subtitle)

            views.setOnClickPendingIntent(
                R.id.widget_ai_small_root,
                WidgetIntents.pendingActivityIntent(
                    context = context,
                    action = WidgetIntents.ACTION_OPEN_AI_BUDDY,
                    requestCode = 4001
                )
            )

            manager.updateAppWidget(widgetId, views)
        }
    }
}

/**
 * Widget 6: Medium 5×1 AI Buddy command bar with one-tap launchers for Coach Chat,
 * Workout/Diet History Insights, Simple Diet Plan Builder, and Simple Workout Plan Builder.
 */
class AiBuddyMediumWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { widgetId ->
            updateWidget(context, appWidgetManager, widgetId)
        }
    }

    companion object {
        fun updateWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val s = WidgetSnapshotStore.read(context)
            val views = RemoteViews(context.packageName, R.layout.widget_ai_buddy_medium)

            val status = if (s.consumedKcal > 0) {
                "${s.consumedKcal}/${s.targetKcal} kcal"
            } else if (s.workoutsThisWeek > 0) {
                "${s.workoutsThisWeek} workouts/wk"
            } else {
                "Coach ready"
            }
            views.setTextViewText(R.id.tv_ai_medium_status, status)

            views.setOnClickPendingIntent(
                R.id.btn_ai_medium_chat,
                WidgetIntents.pendingActivityIntent(context, WidgetIntents.ACTION_OPEN_AI_BUDDY, 5001)
            )
            views.setOnClickPendingIntent(
                R.id.btn_ai_medium_insights,
                WidgetIntents.pendingActivityIntent(context, WidgetIntents.ACTION_AI_INSIGHTS, 5002)
            )
            views.setOnClickPendingIntent(
                R.id.btn_ai_medium_diet,
                WidgetIntents.pendingActivityIntent(context, WidgetIntents.ACTION_AI_DIET_PLAN, 5003)
            )
            views.setOnClickPendingIntent(
                R.id.btn_ai_medium_workout,
                WidgetIntents.pendingActivityIntent(context, WidgetIntents.ACTION_AI_WORKOUT_PLAN, 5004)
            )

            manager.updateAppWidget(widgetId, views)
        }
    }
}
