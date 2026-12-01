package com.example.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

object CalorieFitWidgetConstants {
    const val EXTRA_INITIAL_ROUTE = "com.example.widget.EXTRA_INITIAL_ROUTE"
}

object CalorieFitWidgetUpdater {
    private val widgetScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun scheduleAsyncUpdate(context: Context) {
        val appContext = context.applicationContext
        widgetScope.launch {
            updateAll(appContext)
        }
    }

    suspend fun updateAll(context: Context) {
        runCatching {
            val widget = CalorieFitGlanceWidget()
            val manager = GlanceAppWidgetManager(context)
            val glanceIds = manager.getGlanceIds(CalorieFitGlanceWidget::class.java)
            for (glanceId in glanceIds) {
                updateAppWidgetState(context, glanceId) { prefs ->
                    prefs[CalorieFitGlanceWidget.KEY_REVISION] =
                        (prefs[CalorieFitGlanceWidget.KEY_REVISION] ?: 0) + 1
                }
                widget.update(context, glanceId)
            }
            if (glanceIds.isEmpty()) {
                widget.updateAll(context)
            }
        }
    }
}

class RefreshCalorieFitWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        CalorieFitWidgetUpdater.updateAll(context)
    }
}
