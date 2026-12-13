package com.example.anyway;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.util.SparseBooleanArray;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class MainActivity extends Activity {

    // Package names and labels of the launcher apps shown in the list
    private final List<String> packages = new ArrayList<>();
    private final List<String> labels = new ArrayList<>();

    private ListView listView;
    private TextView statusText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Build the screen in code (no layout XML needed)
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = 24;
        root.setPadding(pad, pad, pad, pad);

        statusText = new TextView(this);
        statusText.setPadding(0, 0, 0, 16);

        // Button 1: open the "Modify system settings" page for this app
        Button permissionButton = new Button(this);
        permissionButton.setText("1. Allow changing screen rotation");
        permissionButton.setOnClickListener(v -> {
            Intent i = new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                    Uri.parse("package:" + getPackageName()));
            startActivity(i);
        });

        // Button 2: open Accessibility settings so the service can be turned on
        Button serviceButton = new Button(this);
        serviceButton.setText("2. Turn on AnyWay in Accessibility");
        serviceButton.setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));

        TextView hint = new TextView(this);
        hint.setText("3. Tick the apps that should always open in landscape:");
        hint.setPadding(0, 24, 0, 12);

        // Load the app list and make it checkable
        loadApps();

        listView = new ListView(this);
        listView.setChoiceMode(ListView.CHOICE_MODE_MULTIPLE);
        listView.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_multiple_choice, labels));

        // Show the checkboxes that were saved last time
        SharedPreferences prefs = getSharedPreferences(RotationService.PREFS, MODE_PRIVATE);
        Set<String> saved = prefs.getStringSet(RotationService.PREF_KEY, new HashSet<>());
        for (int i = 0; i < packages.size(); i++) {
            if (saved.contains(packages.get(i))) {
                listView.setItemChecked(i, true);
            }
        }

        // Save every time a checkbox changes
        listView.setOnItemClickListener((parent, view, position, id) -> saveChoices());

        root.addView(statusText);
        root.addView(permissionButton);
        root.addView(serviceButton);
        root.addView(hint);
        root.addView(listView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Show whether the rotation permission has been granted yet
        if (Settings.System.canWrite(this)) {
            statusText.setText("Rotation permission: granted");
        } else {
            statusText.setText("Rotation permission: NOT granted yet (tap button 1)");
        }
    }

    // Read all launcher apps, skip this app, sort by name
    private void loadApps() {
        PackageManager pm = getPackageManager();
        Intent main = new Intent(Intent.ACTION_MAIN);
        main.addCategory(Intent.CATEGORY_LAUNCHER);

        List<ResolveInfo> apps = pm.queryIntentActivities(main, 0);
        Collections.sort(apps, (a, b) -> a.loadLabel(pm).toString()
                .compareToIgnoreCase(b.loadLabel(pm).toString()));

        for (ResolveInfo ri : apps) {
            String pkg = ri.activityInfo.packageName;
            if (pkg.equals(getPackageName()) || packages.contains(pkg)) continue;
            packages.add(pkg);
            labels.add(ri.loadLabel(pm).toString());
        }
    }

    // Store the package names of all ticked apps
    private void saveChoices() {
        SparseBooleanArray checked = listView.getCheckedItemPositions();
        Set<String> chosen = new HashSet<>();
        for (int i = 0; i < checked.size(); i++) {
            if (checked.valueAt(i)) {
                chosen.add(packages.get(checked.keyAt(i)));
            }
        }
        getSharedPreferences(RotationService.PREFS, MODE_PRIVATE)
                .edit()
                .putStringSet(RotationService.PREF_KEY, chosen)
                .apply();
    }
}
