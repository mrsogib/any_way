package com.example.anyway

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView

class MainActivity : Activity() {

    // Package names and labels of the launcher apps shown in the list
    private val packages = mutableListOf<String>()
    private val labels = mutableListOf<String>()

    private lateinit var listView: ListView
    private lateinit var statusText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Build the screen in code (no layout XML needed)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
        }

        statusText = TextView(this).apply {
            setPadding(0, 0, 0, 16)
        }

        // Button 1: open the "Modify system settings" page for this app
        val permissionButton = Button(this).apply {
            text = "1. Allow changing screen rotation"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                    Uri.parse("package:$packageName")))
            }
        }

        // Button 2: open Accessibility settings so the service can be turned on
        val serviceButton = Button(this).apply {
            text = "2. Turn on AnyWay in Accessibility"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }

        val hint = TextView(this).apply {
            text = "3. Tick the apps that should always open in landscape:"
            setPadding(0, 24, 0, 12)
        }

        loadApps()

        listView = ListView(this).apply {
            choiceMode = ListView.CHOICE_MODE_MULTIPLE
            adapter = ArrayAdapter(this@MainActivity,
                android.R.layout.simple_list_item_multiple_choice, labels)
        }

        // Show the checkboxes that were saved last time
        val saved = getSharedPreferences(RotationService.PREFS, MODE_PRIVATE)
            .getStringSet(RotationService.PREF_KEY, emptySet()) ?: emptySet()
        for (i in packages.indices) {
            if (packages[i] in saved) listView.setItemChecked(i, true)
        }

        // Save every time a checkbox changes
        listView.setOnItemClickListener { _, _, _, _ -> saveChoices() }

        root.addView(statusText)
        root.addView(permissionButton)
        root.addView(serviceButton)
        root.addView(hint)
        root.addView(listView, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        // Show whether the rotation permission has been granted yet
        statusText.text = if (Settings.System.canWrite(this)) {
            "Rotation permission: granted"
        } else {
            "Rotation permission: NOT granted yet (tap button 1)"
        }
    }

    // Read all launcher apps, skip this app, sort by name
    private fun loadApps() {
        val pm = packageManager
        val main = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)

        pm.queryIntentActivities(main, 0)
            .sortedBy { it.loadLabel(pm).toString().lowercase() }
            .forEach { ri ->
                val pkg = ri.activityInfo.packageName
                if (pkg != packageName && pkg !in packages) {
                    packages.add(pkg)
                    labels.add(ri.loadLabel(pm).toString())
                }
            }
    }

    // Store the package names of all ticked apps
    private fun saveChoices() {
        val checked = listView.checkedItemPositions
        val chosen = HashSet<String>()
        for (i in 0 until checked.size()) {
            if (checked.valueAt(i)) chosen.add(packages[checked.keyAt(i)])
        }
        getSharedPreferences(RotationService.PREFS, MODE_PRIVATE)
            .edit()
            .putStringSet(RotationService.PREF_KEY, chosen)
            .apply()
    }
}
