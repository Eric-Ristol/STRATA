package com.example.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.MainActivity

/**
 * Deep-link actions dispatched by IronMetric home screen widgets into [MainActivity].
 */
object WidgetIntents {
    const val EXTRA_WIDGET_ACTION = "com.example.widget.EXTRA_WIDGET_ACTION"

    const val ACTION_OPEN_DASHBOARD = "open_dashboard"
    const val ACTION_OPEN_PROGRESS = "open_progress"
    const val ACTION_LOG_WEIGHT = "log_weight"
    const val ACTION_LOG_MEAL = "log_meal"
    const val ACTION_LOG_WORKOUT = "log_workout"
    const val ACTION_OPEN_AI_BUDDY = "open_ai_buddy"
    const val ACTION_AI_INSIGHTS = "ai_insights"
    const val ACTION_AI_DIET_PLAN = "ai_diet_plan"
    const val ACTION_AI_WORKOUT_PLAN = "ai_workout_plan"

    fun pendingActivityIntent(
        context: Context,
        action: String,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_WIDGET_ACTION, action)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
