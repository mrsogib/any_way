package com.example.anyway

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.provider.Settings
import android.view.Surface
import android.view.accessibility.AccessibilityEvent

class RotationService : AccessibilityService() {

    companion object {
        // Preference names shared with MainActivity
        const val PREFS = "orientation_prefs"
        const val PREF_KEY = "landscape_apps"

        // Saved state, kept in preferences so it survives the service restarting
        private const val KEY_FORCED = "forced_landscape"
        private const val KEY_AUTO = "saved_auto_rotate"
        private const val KEY_USER = "saved_user_rotation"
    }

    private var homePackage: String? = null

    private val prefs: SharedPreferences by lazy {
        getSharedPreferences(PREFS, MODE_PRIVATE)
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        homePackage = findHomePackage()
        // If the service was stopped while landscape was forced, put the rotation back
        restoreRotation()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        val type = event.eventType
        if (type != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            type != AccessibilityEvent.TYPE_WINDOWS_CHANGED) return

        val pkg = foregroundPackage(event) ?: return
        // Notification shade and Recents: leave the current state alone
        if (pkg == "com.android.systemui") return

        // The home screen always uses the normal rotation setting
        val wantLandscape = pkg != homePackage && pkg in landscapeApps()

        if (wantLandscape) {
            if (!isForced()) forceLandscape()
        } else {
            restoreRotation()
        }
    }

    override fun onInterrupt() {
        restoreRotation()
    }

    override fun onDestroy() {
        restoreRotation()
        super.onDestroy()
    }

    // Find the package of the default home launcher
    private fun findHomePackage(): String? {
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        return packageManager
            .resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY)
            ?.activityInfo?.packageName
    }

    // Ask the system which app is really in front, falling back to the event's package
    private fun foregroundPackage(event: AccessibilityEvent): String? {
        val root = rootInActiveWindow
        val pkg = root?.packageName?.toString()
        root?.recycle()
        return pkg ?: event.packageName?.toString()
    }

    private fun isForced(): Boolean = prefs.getBoolean(KEY_FORCED, false)

    // Save the original rotation values once, then lock to landscape
    private fun forceLandscape() {
        if (!Settings.System.canWrite(this)) return

        val cr = contentResolver
        val autoRotate = Settings.System.getInt(cr, Settings.System.ACCELEROMETER_ROTATION, 0)
        val userRotation = Settings.System.getInt(cr, Settings.System.USER_ROTATION, 0)

        prefs.edit()
            .putInt(KEY_AUTO, autoRotate)
            .putInt(KEY_USER, userRotation)
            .putBoolean(KEY_FORCED, true)
            .apply()

        Settings.System.putInt(cr, Settings.System.ACCELEROMETER_ROTATION, 0)
        Settings.System.putInt(cr, Settings.System.USER_ROTATION, Surface.ROTATION_90)
    }

    // Put back the saved rotation values
    private fun restoreRotation() {
        if (!isForced() || !Settings.System.canWrite(this)) return

        val cr = contentResolver
        Settings.System.putInt(cr, Settings.System.ACCELEROMETER_ROTATION, prefs.getInt(KEY_AUTO, 1))
        Settings.System.putInt(cr, Settings.System.USER_ROTATION, prefs.getInt(KEY_USER, Surface.ROTATION_0))

        prefs.edit().putBoolean(KEY_FORCED, false).apply()
    }

    private fun landscapeApps(): Set<String> =
        prefs.getStringSet(PREF_KEY, emptySet())?.toSet() ?: emptySet()
}
