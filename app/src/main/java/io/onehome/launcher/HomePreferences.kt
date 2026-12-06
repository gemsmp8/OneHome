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

    var activeProfile: Int
        get() = values.getInt(KEY_ACTIVE_PROFILE, 0).coerceIn(0, profileNames.lastIndex)
        set(value) = values.edit().putInt(KEY_ACTIVE_PROFILE, value.coerceIn(0, profileNames.lastIndex)).apply()

    fun profileName(index: Int): String = values.getString("profile_name_$index", profileNames[index]) ?: profileNames[index]
    fun setProfileName(index: Int, name: String) { values.edit().putString("profile_name_$index", name.take(18)).apply() }
    fun profileFace(index: Int): Int = values.getInt("profile_face_$index", if (index == 0) clockFace else 0).coerceIn(0, clockFaceNames.lastIndex)
    fun setProfileFace(index: Int, face: Int) { values.edit().putInt("profile_face_$index", face.coerceIn(0, clockFaceNames.lastIndex)).apply() }
    fun profileFavorites(index: Int, apps: List<LauncherApp>): Set<String> =
        values.getString("profile_favorites_$index", null)?.split('|')?.filter(String::isNotBlank)?.toSet()
            ?: if (index == 0) pinnedPackages(apps) else emptySet()
    fun setProfileFavorites(index: Int, packages: Set<String>) {
        values.edit().putString("profile_favorites_$index", packages.joinToString("|")).apply()
    }
    fun profileWallpaper(index: Int): String? = values.getString("profile_wallpaper_$index", null)
    fun setProfileWallpaper(index: Int, uri: String?) {
        values.edit().apply { if (uri == null) remove("profile_wallpaper_$index") else putString("profile_wallpaper_$index", uri) }.apply()
    }
    fun profileWidgetIds(ids: List<Int>, profile: Int): List<Int> {
        val owners = values.getString(KEY_WIDGET_OWNERS, "").orEmpty().split(',').mapNotNull { item ->
            val parts = item.split(':'); if (parts.size == 2) parts[0].toIntOrNull()?.let { it to parts[1].toIntOrNull() } else null
        }.toMap()
        return ids.filter { (owners[it] ?: 0) == profile }
    }
    fun assignWidget(id: Int, profile: Int?) {
        val owners = values.getString(KEY_WIDGET_OWNERS, "").orEmpty().split(',').mapNotNull { item ->
            val parts = item.split(':'); if (parts.size == 2) parts[0].toIntOrNull()?.let { it to parts[1].toIntOrNull() } else null
        }.toMap().toMutableMap()
        if (profile == null) owners.remove(id) else owners[id] = profile
        values.edit().putString(KEY_WIDGET_OWNERS, owners.entries.joinToString(",") { "${it.key}:${it.value}" }).apply()
    }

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
        private const val KEY_ACTIVE_PROFILE = "active_profile"
        private const val KEY_WIDGET_OWNERS = "profile_widget_owners"
        val profileNames = listOf("You", "Family", "Guest", "Profile 4", "Profile 5", "Profile 6")
        const val DEFAULT_FAVORITE_COUNT = 8
    }
}

