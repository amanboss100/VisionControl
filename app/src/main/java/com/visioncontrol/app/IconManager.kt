package com.visioncontrol.app

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/**
 * Safely switches between built-in launcher icons using Android activity-alias.
 */
object IconManager {

    enum class AppIcon(val aliasName: String, val label: String) {
        CORE("com.visioncontrol.app.IconCoreAlias", "Core Eye"),
        NEON("com.visioncontrol.app.IconNeonAlias", "Neon Pulse"),
        MINIMAL("com.visioncontrol.app.IconMinimalAlias", "Tools (Minimal)")
    }

    fun setIcon(context: Context, selected: AppIcon) {
        val pm = context.packageManager
        for (icon in AppIcon.values()) {
            val state = if (icon == selected) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            pm.setComponentEnabledSetting(
                ComponentName(context, icon.aliasName),
                state,
                PackageManager.DONT_KILL_APP
            )
        }
    }
}
