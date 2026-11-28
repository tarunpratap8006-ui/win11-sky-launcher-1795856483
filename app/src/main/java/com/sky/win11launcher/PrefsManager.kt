package com.sky.win11launcher

import android.content.Context

class PrefsManager(context: Context) {
    private val prefs = context.getSharedPreferences("win11_sky_prefs", Context.MODE_PRIVATE)

    fun getDesktopPinned(): MutableSet<String> =
        prefs.getStringSet("desktop_pinned", emptySet())?.toMutableSet() ?: mutableSetOf()

    fun toggleDesktopPin(pkg: String): Boolean {
        val set = getDesktopPinned()
        val added = if (set.contains(pkg)) {
            set.remove(pkg)
            false
        } else {
            set.add(pkg)
            true
        }
        prefs.edit().putStringSet("desktop_pinned", set).apply()
        return added
    }

    fun getTaskbarPinned(): MutableSet<String> =
        prefs.getStringSet("taskbar_pinned", emptySet())?.toMutableSet() ?: mutableSetOf()

    fun toggleTaskbarPin(pkg: String): Boolean {
        val set = getTaskbarPinned()
        val added = if (set.contains(pkg)) {
            set.remove(pkg)
            false
        } else {
            set.add(pkg)
            true
        }
        prefs.edit().putStringSet("taskbar_pinned", set).apply()
        return added
    }
}
