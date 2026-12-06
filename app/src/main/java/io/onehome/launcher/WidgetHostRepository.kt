package io.onehome.launcher

import android.content.Context
import android.content.ComponentName
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo

/** Preserves the existing host ID while centralizing Android's widget host lifecycle and API. */
internal class WidgetHostRepository(context: Context) {
    val host = AppWidgetHost(context, HOST_ID)
    private val manager = AppWidgetManager.getInstance(context)

    fun ids(): List<Int> = host.appWidgetIds.toList()
    fun startListening() = host.startListening()
    fun stopListening() = host.stopListening()
    fun allocateId(): Int = host.allocateAppWidgetId()
    fun deleteId(id: Int) = host.deleteAppWidgetId(id)
    fun info(id: Int): AppWidgetProviderInfo? = manager.getAppWidgetInfo(id)
    fun bindIfAllowed(id: Int, provider: ComponentName): Boolean = manager.bindAppWidgetIdIfAllowed(id, provider)

    companion object {
        // Existing ID is deliberately retained; changing it would orphan widgets already placed by users.
        private const val HOST_ID = 0x4F4E45
    }
}
