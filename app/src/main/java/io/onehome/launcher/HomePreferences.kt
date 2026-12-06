package io.onehome.launcher

import android.content.Context

/** Owns the existing preference file and keys so current user choices remain readable. */
internal class HomePreferences(context: Context) {
    private val values = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    var galleryBackgroundEnabled: Boolean
        get() = values.getBoolean(KEY_GALLERY_ENABLED, true)
        set(value) = values.edit().putBoolean(KEY_GALLERY_ENABLED, value).apply()

    var galleryPermissionPrompted: Boolean
        get() = values.getBoolean(KEY_GALLERY_PROMPTED, false)
        set(value) = values.edit().putBoolean(KEY_GALLERY_PROMPTED, value).apply()

    var clockFace: Int
        get() = values.getInt(KEY_CLOCK_FACE, 0).coerceIn(0, clockFaceNames.lastIndex)
        set(value) = values.edit().putInt(KEY_CLOCK_FACE, value.coerceIn(0, clockFaceNames.lastIndex)).apply()

    fun pinnedPackages(apps: List<LauncherApp>): Set<String> =
        values.getString(KEY_PINNED_PACKAGES, null)
            ?.split('|')
            ?.filter(String::isNotBlank)
            ?.toSet()
            ?: apps.take(DEFAULT_FAVORITE_COUNT).map { it.packageName }.toSet()

    fun setPinnedPackages(packages: Set<String>) {
        values.edit().putString(KEY_PINNED_PACKAGES, packages.joinToString("|")).apply()
    }

    companion object {
        private const val PREFERENCES_NAME = "homeview"
        private const val KEY_GALLERY_ENABLED = "gallery_background_enabled"
        private const val KEY_GALLERY_PROMPTED = "gallery_permission_prompted"
        private const val KEY_CLOCK_FACE = "clock_face"
        private const val KEY_PINNED_PACKAGES = "pinned_packages"
        const val DEFAULT_FAVORITE_COUNT = 8
    }
}
