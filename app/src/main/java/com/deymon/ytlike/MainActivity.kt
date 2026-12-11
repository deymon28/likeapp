package com.deymon.ytlike

import android.app.Activity
import android.app.AlertDialog
import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Intent
import android.content.res.Configuration
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Toast

enum class Tab(val label: String, val icon: Int) {
    HOME("Главная", R.drawable.ic_nav_home),
    HISTORY("История", R.drawable.ic_nav_history),
    STATS("Статистика", R.drawable.ic_nav_stats),
    SETTINGS("Настройки", R.drawable.ic_nav_settings),
}

/** Single-screen host: bottom navigation with four tabs and one sub-screen (advanced) on top of Settings. */
class MainActivity : Activity() {
    lateinit var ui: Ui
        private set
    private lateinit var scroll: ScrollView
    private lateinit var nav: LinearLayout

    var tab = Tab.HOME
        private set
    var advanced = false
        private set

    // View state that survives re-renders.
    var historyFilter = 0
    var statsDays = 7
    var setupExpanded = false

    private val handler = Handler(Looper.getMainLooper())
    private var shownKey = ""
    private var homeSignature = ""
    private var resumed = false

    private val poll = object : Runnable {
        override fun run() {
            if (!resumed) return
            // The player changes on its own (next track, pause): redraw Home when it does.
            if (tab == Tab.HOME && !advanced && ui.homeSignature(this@MainActivity) != homeSignature) render()
            handler.postDelayed(this, 2000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val dark = isDark()
        setTheme(if (dark) R.style.Theme_YtLike_Dark else R.style.Theme_YtLike_Light)
        super.onCreate(savedInstanceState)
        ui = Ui(this, Palette(dark))
        LikeNotification.ensureChannel(this)

        tab = Tab.entries.getOrElse(savedInstanceState?.getInt("tab") ?: 0) { Tab.HOME }
        advanced = savedInstanceState?.getBoolean("advanced") == true
        setupExpanded = savedInstanceState?.getBoolean("setupExpanded") == true

        window.setBackgroundDrawable(ColorDrawable(ui.p.bg))
        scroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
        }
        nav = buildNav()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(scroll, LinearLayout.LayoutParams(Ui.MATCH, 0, 1f))
            addView(nav, LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP))
        }
        root.setOnApplyWindowInsetsListener { view, insets ->
            @Suppress("DEPRECATION")
            view.setPadding(insets.systemWindowInsetLeft, insets.systemWindowInsetTop, insets.systemWindowInsetRight, 0)
            @Suppress("DEPRECATION")
            nav.setPadding(0, 0, 0, insets.systemWindowInsetBottom)
            insets
        }
        setContentView(root)
    }

    private fun isDark(): Boolean = when (AppSettings.theme(this)) {
        AppSettings.THEME_DARK -> true
        AppSettings.THEME_LIGHT -> false
        else -> resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("tab", tab.ordinal)
        outState.putBoolean("advanced", advanced)
        outState.putBoolean("setupExpanded", setupExpanded)
    }

    override fun onResume() {
        super.onResume()
        resumed = true
        if (Like.hasAccess(this)) {
            NotificationListenerService.requestRebind(Like.listenerComponent(this))
        }
        render()
        handler.postDelayed(poll, 2000)
    }

    override fun onPause() {
        resumed = false
        handler.removeCallbacks(poll)
        super.onPause()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        when {
            advanced -> closeAdvanced()
            tab != Tab.HOME -> openTab(Tab.HOME)
            else -> @Suppress("DEPRECATION") super.onBackPressed()
        }
    }

    // ---------- navigation ----------

    fun openTab(target: Tab) {
        tab = target
        advanced = false
        render()
    }

    fun openAdvanced() {
        advanced = true
        render()
    }

    fun closeAdvanced() {
        advanced = false
        render()
    }

    /** Redraw the current screen, keeping the scroll position unless the screen itself changed. */
    fun render() {
        val key = if (advanced) "advanced" else tab.name
        val sameScreen = key == shownKey
        val offset = if (sameScreen) scroll.scrollY else 0
        val view = with(ui) {
            when {
                advanced -> advancedScreen(this@MainActivity)
                tab == Tab.HOME -> homeScreen(this@MainActivity)
                tab == Tab.HISTORY -> historyScreen(this@MainActivity)
                tab == Tab.STATS -> statsScreen(this@MainActivity)
                else -> settingsScreen(this@MainActivity)
            }
        }
        homeSignature = ui.homeSignature(this)
        scroll.removeAllViews()
        scroll.addView(view, FrameLayout.LayoutParams(Ui.MATCH, Ui.WRAP))
        scroll.post { scroll.scrollTo(0, offset) }
        if (!sameScreen) {
            shownKey = key
            scroll.alpha = 0f
            scroll.animate().alpha(1f).setDuration(140).start()
        }
        updateNav()
    }

    private fun buildNav(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        background = ui.rounded(ui.p.card, 0f)
        elevation = ui.dpf(6f)
        for (target in Tab.entries) {
            addView(navItem(target), LinearLayout.LayoutParams(0, Ui.WRAP, 1f))
        }
    }

    private fun navItem(target: Tab): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        tag = target
        setPadding(0, ui.dp(8), 0, ui.dp(8))
        background = ui.pressable(null, 12f)
        isClickable = true
        contentDescription = target.label
        setOnClickListener { openTab(target) }
    }

    private fun updateNav() {
        for (index in 0 until nav.childCount) {
            val item = nav.getChildAt(index) as LinearLayout
            val target = item.tag as Tab
            val selected = target == tab
            item.removeAllViews()
            with(ui) {
                val pill = FrameLayout(this@MainActivity).apply {
                    background = if (selected) rounded(p.accentSoft, 100f) else null
                    addView(
                        icon(target.icon, if (selected) p.accentText else p.muted, 24),
                        FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER),
                    )
                }
                item.put(pill, w = dp(60), h = dp(32))
                item.put(
                    text(target.label, 12f, if (selected) p.text else p.muted,
                        if (selected) Ui.Weight.MEDIUM else Ui.Weight.REGULAR, maxLines = 1)
                        .apply { gravity = Gravity.CENTER },
                    w = Ui.WRAP, top = 4,
                )
            }
        }
    }

    // ---------- actions used by the screens ----------

    fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

    fun confirm(title: String, message: String, action: String, onConfirm: () -> Unit) {
        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setNegativeButton("Отмена", null)
            .setPositiveButton(action) { _, _ -> onConfirm() }
            .show()
    }

    fun share(title: String, text: String) {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
        startActivity(Intent.createChooser(send, title))
    }

    fun openListenerSettings() = startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))

    fun openAccessibilitySettings() = startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))

    fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1)
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        render()
    }

    /** Ask the system to put one of our tiles into quick settings (Android 13+). */
    fun requestTile(service: Class<*>, label: String, iconRes: Int) {
        if (Build.VERSION.SDK_INT < 33) {
            toast("Добавь плитку вручную: шторка → карандаш → «$label»")
            return
        }
        getSystemService(StatusBarManager::class.java)!!.requestAddTileService(
            ComponentName(this, service),
            label,
            Icon.createWithResource(this, iconRes),
            mainExecutor,
        ) { }
    }

    // Apps can't set a channel's lock screen visibility themselves, only the user can.
    fun openChannelSettings() {
        val intent = Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            .putExtra(Settings.EXTRA_CHANNEL_ID, LikeNotification.CHANNEL_ID)
        try {
            startActivity(intent)
        } catch (e: RuntimeException) {
            openAppDetails()
        }
    }

    fun openAutostart() {
        val intent = Intent().setComponent(
            ComponentName(
                "com.miui.securitycenter",
                "com.miui.permcenter.autostart.AutoStartManagementActivity",
            )
        )
        try {
            startActivity(intent)
        } catch (e: RuntimeException) {
            openAppDetails()
        }
    }

    fun openAppDetails() {
        startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
        )
    }

    fun openYouTubeMusic() {
        val intent = packageManager.getLaunchIntentForPackage(Like.YT_MUSIC)
        if (intent != null) startActivity(intent) else toast("YouTube Music не установлен")
    }

    fun versionName(): String = try {
        packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()
    } catch (e: Exception) {
        ""
    }
}
