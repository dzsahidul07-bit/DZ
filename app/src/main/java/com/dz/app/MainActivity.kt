package com.dz.app

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.widget.*

class MainActivity : Activity() {
    private val bg = Color.rgb(9, 8, 15)
    private val panel = Color.rgb(22, 19, 32)
    private val purple = Color.rgb(190, 65, 255)
    private lateinit var root: LinearLayout
    private lateinit var content: LinearLayout
    private var currentTab = "HOME"
    private var compactMode = false
    private var selectedProfile = "Balanced"
    private var accentMode = 0
    private val quickModes = linkedMapOf("Focus mode" to false, "Session reminder" to false, "Touch lock reminder" to false)
    private val accent get() = listOf(Color.rgb(190,65,255), Color.rgb(0,190,255), Color.rgb(255,80,150), Color.rgb(120,220,130))[accentMode]

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(bg) }
        setContentView(root)
        render()
    }

    private fun render() {
        root.removeAllViews()
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(20, 18, 20, 14)
        }
        val logo = TextView(this).apply {
            text = "DZ"; textSize = 27f; setTextColor(Color.WHITE); typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
            gravity = Gravity.CENTER; background = rounded(accent, 15f); setPadding(14, 7, 14, 7)
        }
        header.addView(logo)
        val brand = TextView(this).apply { text = "DZ"; textSize = 23f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD; setPadding(13, 0, 0, 0) }
        header.addView(brand)
        val status = TextView(this).apply { text = "V1.0.0"; textSize = 11f; setTextColor(accent); gravity = Gravity.CENTER; setPadding(10, 5, 10, 5); background = rounded(panel, 20f) }
        header.addView(status, LinearLayout.LayoutParams(-2, -2).apply { gravity = Gravity.CENTER_VERTICAL; weight = 1f })
        root.addView(header)
        val scroll = ScrollView(this)
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(18, 8, 18, 22) }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        when (currentTab) {
            "HOME" -> home()
            "GAMES" -> games()
            "TOOLS" -> tools()
            else -> settings()
        }
        val nav = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(8, 8, 8, 10); setBackgroundColor(Color.rgb(15, 13, 22)) }
        listOf("HOME", "GAMES", "TOOLS", "SETTINGS").forEach { tab ->
            val b = TextView(this).apply {
                text = tab; textSize = 10f; gravity = Gravity.CENTER; setPadding(4, 13, 4, 13)
                setTextColor(if (currentTab == tab) purple else Color.LTGRAY)
                typeface = Typeface.DEFAULT_BOLD
                setOnClickListener { currentTab = tab; render() }
            }
            nav.addView(b, LinearLayout.LayoutParams(0, -2, 1f))
        }
        root.addView(nav)
    }

    private fun home() {
        title("YOUR SPACE. YOUR CONTROL.")
        card("Welcome to DZ", "A clean gaming companion with a personal app library and quick tools.")
        section("YOUR GAMING SETUP")
        card("ACTIVE PROFILE", "$"+"selectedProfile · Personal gaming setup")
        actionCard("Game Library", "Browse and launch apps installed on this device", "OPEN LIBRARY") { currentTab = "GAMES"; render() }
        actionCard("Gaming Toolbox", "Quick in-app controls and device shortcuts", "OPEN TOOLS") { currentTab = "TOOLS"; render() }
        actionCard("Game Profiles", "Choose your preferred play profile", "OPEN PROFILES") { currentTab = "SETTINGS"; render() }
        section("ABOUT DZ")
        card("Original DZ gaming hub", "Game library, profiles, personal themes and quick tools in one place. DZ does not modify other games or bypass their protections.")
    }

    private fun games() {
        title("APP LIBRARY")
        card("Installed apps", "Launch apps already installed on your phone. DZ does not modify game files.")
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(list)
        val pm = packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = try { pm.queryIntentActivities(intent, PackageManager.MATCH_ALL).sortedBy { it.loadLabel(pm).toString().lowercase() } } catch (_: Exception) { emptyList() }
        if (apps.isEmpty()) card("No apps found", "Try refreshing the library.")
        apps.forEach { info ->
            val pkg = info.activityInfo.packageName
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(14, 12, 14, 12); background = rounded(panel, 16f) }
            val icon = ImageView(this).apply { setImageDrawable(info.loadIcon(pm)) }
            row.addView(icon, LinearLayout.LayoutParams(42, 42))
            val name = TextView(this).apply { text = info.loadLabel(pm); textSize = 15f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD; setPadding(12, 0, 8, 0) }
            row.addView(name, LinearLayout.LayoutParams(0, -2, 1f))
            val open = TextView(this).apply { text = "OPEN"; textSize = 11f; setTextColor(purple); typeface = Typeface.DEFAULT_BOLD; setPadding(12, 9, 12, 9); setOnClickListener { try { startActivity(pm.getLaunchIntentForPackage(pkg)) } catch (_: Exception) { toast("Unable to open this app") } } }
            row.addView(open)
            list.addView(row, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 9 })
        }
        button("REFRESH LIBRARY") { render() }
    }

    private fun tools() {
        title("QUICK TOOLS")
        actionCard("Share DZ", "Share the DZ app name", "SHARE") {
            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "DZ — Android app")
            startActivity(Intent.createChooser(send, "Share DZ"))
        }
        actionCard("App details", "View the installed version", "VIEW") { toast("DZ version 1.0.0") }
        actionCard("Help & feedback", "Open your email app to send feedback", "CONTACT") {
            val mail = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).putExtra(Intent.EXTRA_SUBJECT, "DZ feedback")
            try { startActivity(mail) } catch (_: Exception) { toast("No email app available") }
        }
        section("QUICK SESSION SWITCHES")
        quickModes.keys.toList().forEach { key ->
            val enabled = quickModes[key] == true
            actionCard(key, if (enabled) "Enabled for this DZ session" else "Tap to enable this in-app reminder or mode", if (enabled) "ON" else "OFF") {
                quickModes[key] = !enabled
                render()
            }
        }
        actionCard("Display settings", "Open Android display settings", "OPEN") {
            try { startActivity(Intent(android.provider.Settings.ACTION_DISPLAY_SETTINGS)) } catch (_: Exception) { toast("Settings unavailable") }
        }
        actionCard("Sound settings", "Adjust device media and notification volume", "OPEN") {
            try { startActivity(Intent(android.provider.Settings.ACTION_SOUND_SETTINGS)) } catch (_: Exception) { toast("Settings unavailable") }
        }
        card("Plugin manager", "Safe plugin catalogue is not connected yet. DZ does not execute unknown plugin code or alter other apps.")
    }

    private fun settings() {
        title("SETTINGS")
        section("GAME PROFILES")
        listOf("Balanced", "Performance", "Battery saver").forEach { profile ->
            actionCard(profile, if (selectedProfile == profile) "Currently selected" else "Select this personal profile", if (selectedProfile == profile) "SELECTED" else "SELECT") {
                selectedProfile = profile
                render()
            }
        }
        section("APPEARANCE")
        actionCard("Accent color", "Change DZ interface accent", "CHANGE") { accentMode = (accentMode + 1) % 4; render() }
        actionCard("Compact layout", if (compactMode) "Currently enabled" else "Currently disabled", if (compactMode) "TURN OFF" else "TURN ON") { compactMode = !compactMode; render() }
        actionCard("Refresh app library", "Update the installed-app list", "REFRESH") { currentTab = "GAMES"; render() }
        actionCard("About DZ", "Version 1.0.0 · Package com.dz.app", "ABOUT") { toast("DZ · Version 1.0.0") }
        card("Privacy", "DZ does not request account sign-in or collect game credentials. Installed-app visibility is used only to show launchable apps in your library.")
    }

    private fun title(value: String) {
        val t = TextView(this).apply { text = value; textSize = 12f; letterSpacing = 0.16f; setTextColor(purple); typeface = Typeface.DEFAULT_BOLD; setPadding(2, 10, 2, 14) }
        content.addView(t)
    }
    private fun section(value: String) { val t = TextView(this).apply { text = value; textSize = 11f; setTextColor(Color.LTGRAY); typeface = Typeface.DEFAULT_BOLD; setPadding(3, 18, 3, 10) }; content.addView(t) }
    private fun card(head: String, body: String) {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(17, 16, 17, 16); background = rounded(panel, 18f) }
        val h = TextView(this).apply { text = head; textSize = 17f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD }
        val p = TextView(this).apply { text = body; textSize = 13f; setTextColor(Color.LTGRAY); setPadding(0, 7, 0, 0); setLineSpacing(3f, 1f) }
        box.addView(h); box.addView(p)
        content.addView(box, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 11 })
    }
    private fun actionCard(head: String, body: String, action: String, onClick: () -> Unit) {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(16, 15, 16, 14); background = rounded(panel, 17f) }
        val h = TextView(this).apply { text = head; textSize = 16f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD }
        val p = TextView(this).apply { text = body; textSize = 12f; setTextColor(Color.LTGRAY); setPadding(0, 5, 0, 10) }
        val b = TextView(this).apply { text = action; textSize = 11f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setPadding(13, 10, 13, 10); background = rounded(purple, 10f); setOnClickListener { onClick() } }
        box.addView(h); box.addView(p); box.addView(b, LinearLayout.LayoutParams(-2, -2))
        content.addView(box, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 10 })
    }
    private fun button(label: String, onClick: () -> Unit) { val b = TextView(this).apply { text = label; gravity = Gravity.CENTER; textSize = 12f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD; setPadding(14, 13, 14, 13); background = rounded(purple, 12f); setOnClickListener { onClick() } }; content.addView(b, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 8 }) }
    private fun rounded(color: Int, radius: Float): GradientDrawable = GradientDrawable().apply { setColor(color); cornerRadius = radius * resources.displayMetrics.density }
    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}
