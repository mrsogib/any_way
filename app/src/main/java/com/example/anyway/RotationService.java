package com.example.anyway;

import android.accessibilityservice.AccessibilityService;
import android.content.ContentResolver;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.provider.Settings;
import android.view.Surface;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import java.util.HashSet;
import java.util.Set;

public class RotationService extends AccessibilityService {

    // Preference names shared with MainActivity
    public static final String PREFS = "orientation_prefs";
    public static final String PREF_KEY = "landscape_apps";

    // Saved state, kept in preferences so it survives the service restarting
    private static final String KEY_FORCED = "forced_landscape";
    private static final String KEY_AUTO = "saved_auto_rotate";
    private static final String KEY_USER = "saved_user_rotation";

    private String homePackage = null;

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        homePackage = findHomePackage();
        // If the service was stopped while landscape was forced, put the rotation back
        restoreRotation();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        int type = event.getEventType();
        if (type != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
                && type != AccessibilityEvent.TYPE_WINDOWS_CHANGED) return;

        String pkg = foregroundPackage(event);
        // Notification shade and Recents: leave the current state alone
        if (pkg == null || pkg.equals("com.android.systemui")) return;

        // The home screen always uses the normal rotation setting
        boolean wantLandscape = !pkg.equals(homePackage) && getLandscapeApps().contains(pkg);

        if (wantLandscape) {
            if (!isForced()) forceLandscape();
        } else {
            restoreRotation();
        }
    }

    // Find the package of the default home launcher
    private String findHomePackage() {
        Intent home = new Intent(Intent.ACTION_MAIN);
        home.addCategory(Intent.CATEGORY_HOME);
        ResolveInfo ri = getPackageManager().resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY);
        if (ri == null || ri.activityInfo == null) return null;
        return ri.activityInfo.packageName;
    }

    // Ask the system which app is really in front, falling back to the event's package
    private String foregroundPackage(AccessibilityEvent event) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root != null) {
            CharSequence pkg = root.getPackageName();
            root.recycle();
            if (pkg != null) return pkg.toString();
        }
        return event.getPackageName() == null ? null : event.getPackageName().toString();
    }

    @Override
    public void onInterrupt() {
        restoreRotation();
    }

    @Override
    public void onDestroy() {
        restoreRotation();
        super.onDestroy();
    }

    private SharedPreferences state() {
        return getSharedPreferences(PREFS, MODE_PRIVATE);
    }

    private boolean isForced() {
        return state().getBoolean(KEY_FORCED, false);
    }

    // Save the original rotation values once, then lock to landscape
    private void forceLandscape() {
        if (!Settings.System.canWrite(this)) return;

        ContentResolver cr = getContentResolver();
        int autoRotate = Settings.System.getInt(cr, Settings.System.ACCELEROMETER_ROTATION, 0);
        int userRotation = Settings.System.getInt(cr, Settings.System.USER_ROTATION, 0);

        state().edit()
                .putInt(KEY_AUTO, autoRotate)
                .putInt(KEY_USER, userRotation)
                .putBoolean(KEY_FORCED, true)
                .apply();

        Settings.System.putInt(cr, Settings.System.ACCELEROMETER_ROTATION, 0);
        Settings.System.putInt(cr, Settings.System.USER_ROTATION, Surface.ROTATION_90);
    }

    // Put back the saved rotation values
    private void restoreRotation() {
        if (!isForced() || !Settings.System.canWrite(this)) return;

        SharedPreferences prefs = state();
        ContentResolver cr = getContentResolver();
        Settings.System.putInt(cr, Settings.System.ACCELEROMETER_ROTATION,
                prefs.getInt(KEY_AUTO, 1));
        Settings.System.putInt(cr, Settings.System.USER_ROTATION,
                prefs.getInt(KEY_USER, Surface.ROTATION_0));

        prefs.edit().putBoolean(KEY_FORCED, false).apply();
    }

    private Set<String> getLandscapeApps() {
        Set<String> stored = state().getStringSet(PREF_KEY, new HashSet<>());
        return new HashSet<>(stored);
    }
}
