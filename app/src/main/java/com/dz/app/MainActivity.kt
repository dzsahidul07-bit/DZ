package com.dz.app

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.inputmethod.InputMethodManager
import android.content.Context
import android.widget.*
import java.util.Locale

class MainActivity : Activity() {
    private val bg = Color.rgb(9, 8, 15)
    private val panel = Color.rgb(22, 19, 32)
    private lateinit var root: LinearLayout
    private lateinit var content: LinearLayout
    private val prefs by lazy { getSharedPreferences("dz_preferences", MODE_PRIVATE) }
    private var currentTab = "HOME"
    private var searchText = ""
    private var favoritesOnly = false
    private var selectedProfile = "Balanced"
    private var accentMode = 0
    private var compactMode = false
    private val quickModes = linkedMapOf("Focus session" to false, "Break reminder" to false, "Touch-lock reminder" to false)
    private val favorites = linkedSetOf<String>()
    private val accent get() = listOf(Color.rgb(190,65,255), Color.rgb(0,190,255), Color.rgb(255,80,150), Color.rgb(120,220,130))[accentMode]

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        selectedProfile = prefs.getString("profile", "Balanced") ?: "Balanced"
        accentMode = prefs.getInt("accent", 0).coerceIn(0, 3)
        compactMode = prefs.getBoolean("compact", false)
        favorites.addAll(prefs.getStringSet("favorites", emptySet()) ?: emptySet())
        quickModes.keys.forEach { quickModes[it] = prefs.getBoolean("quick_$it", false) }
        window.statusBarColor = bg
        window.navigationBarColor = bg
        root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(bg) }
        setContentView(root)
        render()
    }

    private fun save() {
        prefs.edit().putString("profile", selectedProfile).putInt("accent", accentMode)
            .putBoolean("compact", compactMode).putStringSet("favorites", favorites.toSet()).apply {
                quickModes.forEach { (k, v) -> putBoolean("quick_$k", v) }
            }.apply()
    }

    private fun render() {
        root.removeAllViews()
        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(18, 15, 18, 12) }
        val logo = TextView(this).apply {
            text = "DZ"; textSize = 25f; setTextColor(Color.WHITE); typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
            gravity = Gravity.CENTER; background = rounded(accent, 14f); setPadding(13, 6, 13, 6)
        }
        header.addView(logo)
        header.addView(TextView(this).apply { text = "DZ"; textSize = 22f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD; setPadding(12, 0, 0, 0) })
        header.addView(TextView(this).apply { text = "1.0.0"; textSize = 11f; setTextColor(accent); gravity = Gravity.CENTER; setPadding(10, 6, 10, 6); background = rounded(panel, 18f) },
            LinearLayout.LayoutParams(-2, -2).apply { gravity = Gravity.CENTER_VERTICAL; weight = 1f })
        root.addView(header)
        val scroll = ScrollView(this)
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(16, 6, 16, 20) }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        when (currentTab) {
            "HOME" -> home()
            "GAMES" -> games()
            "TOOLS" -> tools()
            "SETTINGS" -> settings()
        }
        val nav = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(6, 7, 6, 8); setBackgroundColor(Color.rgb(15,13,22)) }
        listOf("HOME", "GAMES", "TOOLS", "SETTINGS").forEach { tab ->
            val b = TextView(this).apply {
                text = tab; textSize = 10f; gravity = Gravity.CENTER; setPadding(3, 13, 3, 13)
                setTextColor(if (currentTab == tab) accent else Color.LTGRAY); typeface = Typeface.DEFAULT_BOLD
                setOnClickListener { currentTab = tab; render() }
            }
            nav.addView(b, LinearLayout.LayoutParams(0, -2, 1f))
        }
        root.addView(nav)
    }

    private fun home() {
        title("YOUR GAMES. ONE PLACE.")
        card("Welcome to DZ", "Your personal gaming hub. Organize installed games, save favourites and open useful device settings.")
        section("YOUR SETUP")
        actionCard("Gaming profile", selectedProfile, "CHANGE") { currentTab = "SETTINGS"; render() }
        actionCard("Favourite games", "${favorites.size} saved apps", "VIEW") { currentTab = "GAMES"; favoritesOnly = true; render() }
        actionCard("Game library", "Find and launch apps installed on this device", "OPEN") { currentTab = "GAMES"; favoritesOnly = false; render() }
        actionCard("Gaming toolbox", "Session switches and Android shortcuts", "OPEN") { currentTab = "TOOLS"; render() }
        section("ABOUT DZ")
        card("A safe gaming companion", "DZ organizes and launches apps. It does not inject code, change game files, bypass anti-cheat or override another app's protections.")
    }

    private fun games() {
        title("GAME LIBRARY")
        val search = EditText(this).apply {
            setSingleLine(true); textSize = 14f; setTextColor(Color.WHITE); setHintTextColor(Color.GRAY)
            hint = "Search installed apps"; setPadding(14, 12, 14, 12); background = rounded(panel, 13f)
            setText(searchText)
            addTextChangedListener(SimpleWatcher { searchText = it })
        }
        content.addView(search, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 10 })
        val controls = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val filter = TextView(this).apply {
            text = if (favoritesOnly) "★ FAVOURITES" else "ALL APPS"; textSize = 11f; setTextColor(accent); typeface = Typeface.DEFAULT_BOLD
            setPadding(12, 10, 12, 10); background = rounded(panel, 10f)
            setOnClickListener { favoritesOnly = !favoritesOnly; render() }
        }
        controls.addView(filter)
        controls.addView(TextView(this).apply {
            text = "  Long-press an app for details"; textSize = 10f; setTextColor(Color.LTGRAY)
        })
        content.addView(controls, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 10 })
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(list)
        val pm = packageManager
        val launcher = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = try {
            pm.queryIntentActivities(launcher, PackageManager.MATCH_ALL)
                .filter { it.activityInfo.packageName != packageName }
                .distinctBy { it.activityInfo.packageName }
                .sortedBy { it.loadLabel(pm).toString().lowercase(Locale.ROOT) }
        } catch (_: Exception) { emptyList() }
        val filtered = apps.filter { info ->
            val pkg = info.activityInfo.packageName
            val name = info.loadLabel(pm).toString()
            (name.contains(searchText, true) || pkg.contains(searchText, true)) &&
                (!favoritesOnly || favorites.contains(pkg))
        }
        if (filtered.isEmpty()) {
            card("Nothing found", if (favoritesOnly && searchText.isEmpty()) "No favourites yet. Tap the star beside an app to save it." else "No matching launchable apps were found.")
        }
        filtered.forEach { info ->
            val pkg = info.activityInfo.packageName
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(if (compactMode) 10 else 13, if (compactMode) 8 else 11, 10, if (compactMode) 8 else 11)
                background = rounded(panel, 15f)
            }
            row.addView(ImageView(this).apply { setImageDrawable(info.loadIcon(pm)) }, LinearLayout.LayoutParams(40, 40))
            row.addView(TextView(this).apply {
                text = info.loadLabel(pm); textSize = 14f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD; setPadding(10, 0, 4, 0)
            }, LinearLayout.LayoutParams(0, -2, 1f))
            val star = TextView(this).apply {
                text = if (favorites.contains(pkg)) "★" else "☆"; textSize = 22f; setTextColor(accent); gravity = Gravity.CENTER
                setPadding(8, 5, 8, 5)
                setOnClickListener {
                    if (!favorites.add(pkg)) favorites.remove(pkg)
                    save(); render()
                }
            }
            row.addView(star)
            val open = TextView(this).apply {
                text = "OPEN"; textSize = 10f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
                setPadding(11, 9, 11, 9); background = rounded(accent, 9f)
                setOnClickListener {
                    try { pm.getLaunchIntentForPackage(pkg)?.let { startActivity(it) } ?: toast("App cannot be launched") }
                    catch (_: Exception) { toast("Unable to open this app") }
                }
            }
            row.addView(open)
            row.setOnLongClickListener {
                try { startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg"))) }
                catch (_: Exception) { toast("App details unavailable") }
                true
            }
            list.addView(row, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 8 })
        }
        button("REFRESH LIBRARY") { render() }
    }

    private fun tools() {
        title("GAMING TOOLBOX")
        card("Quick access", "These shortcuts open Android settings. They do not secretly change another game's settings.")
        actionCard("Display settings", "Screen brightness, display and refresh options", "OPEN") { openSetting(Settings.ACTION_DISPLAY_SETTINGS) }
        actionCard("Sound settings", "Media and notification sound settings", "OPEN") { openSetting(Settings.ACTION_SOUND_SETTINGS) }
        actionCard("Battery settings", "Battery usage and power options", "OPEN") { openSetting(Settings.ACTION_BATTERY_SAVER_SETTINGS) }
        actionCard("App permissions", "Review permissions for installed apps", "OPEN") { openSetting(Settings.ACTION_APPLICATION_SETTINGS) }
        section("SESSION SWITCHES")
        quickModes.keys.toList().forEach { key ->
            val enabled = quickModes[key] == true
            actionCard(key, if (enabled) "On · saved on this device" else "Off · saved on this device", if (enabled) "ON" else "OFF") {
                quickModes[key] = !enabled; save(); render()
            }
        }
        section("MORE")
        actionCard("Share DZ", "Share the app name", "SHARE") {
            startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "DZ — Gaming hub"), "Share DZ"))
        }
        actionCard("Help & feedback", "Send feedback using your email app", "CONTACT") {
            try { startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).putExtra(Intent.EXTRA_SUBJECT, "DZ feedback")) }
            catch (_: Exception) { toast("No email app available") }
        }
    }

    private fun settings() {
        title("SETTINGS")
        section("GAMING PROFILE")
        listOf("Balanced", "Performance", "Battery saver").forEach { profile ->
            actionCard(profile, profileDescription(profile), if (selectedProfile == profile) "SELECTED" else "SELECT") {
                selectedProfile = profile; save(); render()
            }
        }
        section("PERSONALIZATION")
        actionCard("Accent colour", "Cycle through four DZ interface colours", "CHANGE") { accentMode = (accentMode + 1) % 4; save(); render() }
        actionCard("Compact layout", if (compactMode) "Enabled · denser app list" else "Disabled · spacious app list", if (compactMode) "TURN OFF" else "TURN ON") {
            compactMode = !compactMode; save(); render()
        }
        actionCard("Clear favourites", "${favorites.size} saved apps", "CLEAR") {
            favorites.clear(); save(); toast("Favourites cleared"); render()
        }
        section("APP INFORMATION")
        card("DZ · Version 1.0.0", "Package: com.dz.app\nYour profile, theme and favourites are stored locally on this device.")
        actionCard("Android app settings", "Notifications, permissions and storage for DZ", "OPEN") {
            try { startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))) }
            catch (_: Exception) { toast("Settings unavailable") }
        }
        card("Safety", "DZ does not hack games, bypass anti-cheat, inject code, unlock paid content or modify protected game data.")
    }

    private fun profileDescription(profile: String) = when (profile) {
        "Performance" -> "A label for your preferred performance-focused setup. Does not alter system performance."
        "Battery saver" -> "A label for a battery-conscious setup. Does not change Android power settings."
        else -> "A general-purpose personal gaming profile."
    }

    private fun openSetting(action: String) {
        try { startActivity(Intent(action)) } catch (_: Exception) { toast("This setting is not available on this device") }
    }
    private fun title(value: String) {
        content.addView(TextView(this).apply {
            text = value; textSize = 12f; letterSpacing = 0.15f; setTextColor(accent)
            typeface = Typeface.DEFAULT_BOLD; setPadding(2, 10, 2, 13)
        })
    }
    private fun section(value: String) {
        content.addView(TextView(this).apply {
            text = value; textSize = 11f; setTextColor(Color.LTGRAY); typeface = Typeface.DEFAULT_BOLD
            setPadding(3, 16, 3, 9)
        })
    }
    private fun card(head: String, body: String) {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(16, 15, 16, 15); background = rounded(panel, 17f) }
        box.addView(TextView(this).apply { text = head; textSize = 16f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD })
        box.addView(TextView(this).apply { text = body; textSize = 12f; setTextColor(Color.LTGRAY); setPadding(0, 7, 0, 0); setLineSpacing(3f, 1f) })
        content.addView(box, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 10 })
    }
    private fun actionCard(head: String, body: String, action: String, onClick: () -> Unit) {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(15, 14, 15, 13); background = rounded(panel, 16f) }
        box.addView(TextView(this).apply { text = head; textSize = 15f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD })
        box.addView(TextView(this).apply { text = body; textSize = 12f; setTextColor(Color.LTGRAY); setPadding(0, 5, 0, 9) })
        box.addView(TextView(this).apply {
            text = action; textSize = 10f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER; setPadding(12, 9, 12, 9); background = rounded(accent, 9f); setOnClickListener { onClick() }
        }, LinearLayout.LayoutParams(-2, -2))
        content.addView(box, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 9 })
    }
    private fun button(label: String, onClick: () -> Unit) {
        content.addView(TextView(this).apply {
            text = label; gravity = Gravity.CENTER; textSize = 11f; setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD; setPadding(13, 12, 13, 12); background = rounded(accent, 11f); setOnClickListener { onClick() }
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 7 })
    }
    private fun rounded(color: Int, radius: Float): GradientDrawable =
        GradientDrawable().apply { setColor(color); cornerRadius = radius * resources.displayMetrics.density }
    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

    private class SimpleWatcher(val changed: (String) -> Unit) : android.text.TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { changed(s?.toString() ?: "") }
        override fun afterTextChanged(s: android.text.Editable?) {}
    }
}
