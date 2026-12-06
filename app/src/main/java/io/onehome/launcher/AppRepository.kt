package io.onehome.launcher

import android.content.Context
import android.content.Intent
import android.widget.Toast

internal data class LauncherApp(
    val title: String,
    val packageName: String,
    val className: String,
    val icon: android.graphics.drawable.Drawable
)

/** Queries launcher activities and starts the selected launcher component. */
internal class AppRepository(private val context: Context) {
    fun loadApps(): List<LauncherApp> {
        val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return context.packageManager.queryIntentActivities(query, 0)
            .filter { it.activityInfo.packageName != context.packageName }
            .map {
                LauncherApp(
                    title = it.loadLabel(context.packageManager).toString(),
                    packageName = it.activityInfo.packageName,
                    className = it.activityInfo.name,
                    icon = it.loadIcon(context.packageManager)
                )
            }
            .sortedBy { it.title.lowercase() }
    }

    fun launch(app: LauncherApp) {
        try {
            context.startActivity(
                Intent(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_LAUNCHER)
                    .setClassName(app.packageName, app.className)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (_: Exception) {
            Toast.makeText(context, "Unable to open ${app.title}", Toast.LENGTH_SHORT).show()
        }
    }
}
