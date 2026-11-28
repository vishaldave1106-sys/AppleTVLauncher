package com.vishal.appletvlauncher

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AppTile(val name: String, val packageName: String, val icon: Drawable)

class MainActivity : Activity() {

    companion object {
        const val ACTION_TOGGLE_SIDE_MENU = "com.vishal.appletvlauncher.TOGGLE_SIDE_MENU"
    }

    private lateinit var sideDrawerScrim: View
    private lateinit var sideDrawerContainer: LinearLayout
    private var isDrawerOpen = false
    private var lastFocusedGridView: View? = null

    private val menuReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == ACTION_TOGGLE_SIDE_MENU) toggleSideMenu()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(buildAppleTvRoot())
        val filter = IntentFilter(ACTION_TOGGLE_SIDE_MENU)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(menuReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(menuReceiver, filter)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        unregisterReceiver(menuReceiver)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_MENU) { toggleSideMenu(); return true }
        if (keyCode == KeyEvent.KEYCODE_BACK && isDrawerOpen) { closeSideMenu(); return true }
        return super.onKeyDown(keyCode, event)
    }

    private fun buildAppleTvRoot(): View {
        val rootFrame = FrameLayout(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.parseColor("#0A0D14"), Color.parseColor("#111726"), Color.parseColor("#080A0F"))
            )
        }

        val mainColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(56, 36, 56, 24)
        }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(8, 0, 8, 28)
        }

        val brandPill = TextView(this).apply {
            text = " tv  •  Home"
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            setPadding(28, 12, 28, 12)
            background = GradientDrawable().apply {
                cornerRadius = 50f
                setColor(Color.parseColor("#26FFFFFF"))
                setStroke(2, Color.parseColor("#4DFFFFFF"))
            }
        }

        val hintText = TextView(this).apply {
            text = "Press  ≡  for Inputs, Appstore & Settings"
            textSize = 14f
            setTextColor(Color.parseColor("#9AA5B4"))
            setPadding(28, 0, 0, 0)
        }

        val spacer = View(this).apply { layoutParams = LinearLayout.LayoutParams(0, 1, 1f) }

        val clockText = TextView(this).apply {
            text = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#E2E8F0"))
        }

        topBar.addView(brandPill)
        topBar.addView(hintText)
        topBar.addView(spacer)
        topBar.addView(clockText)
        mainColumn.addView(topBar)

        val heroBanner = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.BOTTOM
            setPadding(44, 36, 44, 36)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 195).apply { bottomMargin = 26 }
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.parseColor("#1D2B4A"), Color.parseColor("#162038"), Color.parseColor("#0F1524"))
            ).apply {
                cornerRadius = 28f
                setStroke(2, Color.parseColor("#33FFFFFF"))
            }
        }

        heroBanner.addView(TextView(this).apply {
            text = "Welcome Back, Vishal"
            textSize = 26f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
        })

        heroBanner.addView(TextView(this).apply {
            text = "Clean, ad-free Apple TV experience • Full Fire OS Inputs & Appstore preserved"
            textSize = 15f
            setTextColor(Color.parseColor("#B8C4D4"))
            setPadding(0, 8, 0, 0)
        })
        mainColumn.addView(heroBanner)

        mainColumn.addView(TextView(this).apply {
            text = "Your Apps"
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#E2E8F0"))
            setPadding(8, 0, 0, 16)
        })

        val recycler = RecyclerView(this).apply {
            layoutManager = GridLayoutManager(this@MainActivity, 5)
            adapter = AppleTvAppAdapter(getInstalledApps())
            clipToPadding = false
            setPadding(0, 8, 0, 32)
        }
        mainColumn.addView(recycler, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        rootFrame.addView(mainColumn)

        sideDrawerScrim = View(this).apply {
            setBackgroundColor(Color.parseColor("#99000000"))
            visibility = View.GONE
            alpha = 0f
            setOnClickListener { closeSideMenu() }
        }
        rootFrame.addView(sideDrawerScrim, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        sideDrawerContainer = buildFireOsSideDrawer()
        rootFrame.addView(sideDrawerContainer, FrameLayout.LayoutParams(420, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.START).apply {
            setMargins(28, 28, 0, 28)
        })
        return rootFrame
    }
    private fun buildFireOsSideDrawer(): LinearLayout {
        val drawer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 36, 28, 36)
            visibility = View.GONE
            translationX = -480f
            background = GradientDrawable().apply {
                cornerRadius = 32f
                setColor(Color.parseColor("#E6252A34"))
                setStroke(2, Color.parseColor("#33FFFFFF"))
            }
        }

        val profileRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(16, 12, 16, 28)
        }
        profileRow.addView(TextView(this).apply {
            text = "👤"
            textSize = 22f
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(54, 54)
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Color.parseColor("#2B7DE9")) }
        })
        profileRow.addView(TextView(this).apply {
            text = "Vishal / Khushi"
            textSize = 19f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            setPadding(18, 0, 0, 0)
        })
        drawer.addView(profileRow)

        drawer.addView(createDrawerItem("📥", "Inputs (HDMI / AV)") { openFireTvInputs() })
        drawer.addView(createDrawerItem("🎬", "Movies and TV") { launchPackage("com.amazon.avod") })
        drawer.addView(createDrawerItem("🛍️", "Appstore") { launchPackage("com.amazon.venezia") })
        drawer.addView(createDrawerItem("🔖", "My Stuff / All Apps") { closeSideMenu() })

        drawer.addView(View(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 2).apply { setMargins(12, 18, 12, 18) }
            setBackgroundColor(Color.parseColor("#26FFFFFF"))
        })

        drawer.addView(createDrawerItem("🏠", "Stock Fire OS Home") { openStockFireOsTemporarily() })
        drawer.addView(createDrawerItem("⚙️", "Settings") { openSystemSettings() })
        return drawer
    }

    private fun createDrawerItem(iconEmoji: String, title: String, onClick: () -> Unit): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            isFocusable = true
            isFocusableInTouchMode = true
            setPadding(22, 18, 22, 18)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = 8 }
            background = makeDrawerItemBg(false)
        }
        val iconView = TextView(this).apply { text = iconEmoji; textSize = 18f }
        val labelView = TextView(this).apply {
            text = title; textSize = 17f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE); setPadding(20, 0, 0, 0)
        }
        row.addView(iconView)
        row.addView(labelView)
        row.setOnFocusChangeListener { v, hasFocus ->
            v.background = makeDrawerItemBg(hasFocus)
            labelView.setTextColor(if (hasFocus) Color.parseColor("#111726") else Color.WHITE)
            v.animate().scaleX(if (hasFocus) 1.03f else 1.0f).scaleY(if (hasFocus) 1.03f else 1.0f).setDuration(140).start()
        }
        row.setOnClickListener { closeSideMenu(); onClick() }
        return row
    }

    private fun makeDrawerItemBg(focused: Boolean) = GradientDrawable().apply {
        cornerRadius = 50f
        setColor(if (focused) Color.parseColor("#F1F5F9") else Color.TRANSPARENT)
    }

    private fun toggleSideMenu() { if (isDrawerOpen) closeSideMenu() else openSideMenu() }

    private fun openSideMenu() {
        if (isDrawerOpen) return
        isDrawerOpen = true
        lastFocusedGridView = currentFocus
        sideDrawerScrim.visibility = View.VISIBLE
        sideDrawerScrim.animate().alpha(1f).setDuration(220).start()
        sideDrawerContainer.visibility = View.VISIBLE
        sideDrawerContainer.animate().translationX(0f).setDuration(260).setInterpolator(DecelerateInterpolator(1.8f))
            .withEndAction { sideDrawerContainer.getChildAt(1)?.requestFocus() }.start()
    }

    private fun closeSideMenu() {
        if (!isDrawerOpen) return
        isDrawerOpen = false
        sideDrawerScrim.animate().alpha(0f).setDuration(180).withEndAction { sideDrawerScrim.visibility = View.GONE }.start()
        sideDrawerContainer.animate().translationX(-480f).setDuration(200).withEndAction {
            sideDrawerContainer.visibility = View.GONE
            lastFocusedGridView?.requestFocus()
        }.start()
    }

    private fun openFireTvInputs() {
        HomeBridgeService.temporarilyAllowFireOs(15000L)
        val candidates = listOf(
            Intent().setComponent(ComponentName("com.amazon.tv.inputsettings", "com.amazon.tv.inputsettings.InputSettingsActivity")),
            packageManager.getLaunchIntentForPackage("com.xiaomi.tv.input"),
            packageManager.getLaunchIntentForPackage("com.amazon.tv.inputsettings")
        )
        for (intent in candidates) {
            if (intent != null) {
                try { intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(intent); return } catch (_: Exception) {}
            }
        }
        openStockFireOsTemporarily()
    }

    private fun openSystemSettings() {
        HomeBridgeService.temporarilyAllowFireOs(15000L)
        try { startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        catch (_: Exception) { Toast.makeText(this, "Unable to open Settings", Toast.LENGTH_SHORT).show() }
    }

    private fun openStockFireOsTemporarily() {
        HomeBridgeService.temporarilyAllowFireOs(15000L)
        packageManager.getLaunchIntentForPackage("com.amazon.tv.launcher")?.let { startActivity(it) }
    }

    private fun launchPackage(pkg: String) {
        HomeBridgeService.temporarilyAllowFireOs(6000L)
        val intent = packageManager.getLeanbackLaunchIntentForPackage(pkg) ?: packageManager.getLaunchIntentForPackage(pkg)
        if (intent != null) startActivity(intent) else Toast.makeText(this, "App not installed on TV", Toast.LENGTH_SHORT).show()
    }

    private fun getInstalledApps(): List<AppTile> {
        val pm = packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
        val tvIntent = Intent(Intent.ACTION_MAIN, null).apply { addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER) }
        return (pm.queryIntentActivities(mainIntent, 0) + pm.queryIntentActivities(tvIntent, 0))
            .distinctBy { it.activityInfo.packageName }
            .filter { it.activityInfo.packageName != packageName && it.activityInfo.packageName != "com.amazon.tv.launcher" }
            .map { AppTile(it.loadLabel(pm).toString(), it.activityInfo.packageName, it.loadIcon(pm)) }
            .sortedBy { it.name.lowercase() }
    }

    inner class AppleTvAppAdapter(private val items: List<AppTile>) : RecyclerView.Adapter<AppleTvAppAdapter.TileHolder>() {
        inner class TileHolder(val card: LinearLayout, val icon: ImageView, val title: TextView) : RecyclerView.ViewHolder(card)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TileHolder {
            val card = LinearLayout(parent.context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                isFocusable = true
                isFocusableInTouchMode = true
                setPadding(20, 26, 20, 22)
                layoutParams = ViewGroup.MarginLayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 220).apply { setMargins(16, 16, 16, 16) }
                background = makeAppleTileBg(false)
            }
            val iconView = ImageView(parent.context).apply { layoutParams = LinearLayout.LayoutParams(96, 96); scaleType = ImageView.ScaleType.FIT_CENTER }
            val titleView = TextView(parent.context).apply {
                textSize = 14f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.parseColor("#CBD5E1"))
                gravity = Gravity.CENTER; maxLines = 1; ellipsize = TextUtils.TruncateAt.END; setPadding(0, 16, 0, 0)
            }
            card.addView(iconView)
            card.addView(titleView)
            card.setOnFocusChangeListener { v, hasFocus ->
                v.background = makeAppleTileBg(hasFocus)
                titleView.setTextColor(if (hasFocus) Color.WHITE else Color.parseColor("#CBD5E1"))
                v.animate().scaleX(if (hasFocus) 1.09f else 1.0f).scaleY(if (hasFocus) 1.09f else 1.0f)
                    .translationZ(if (hasFocus) 16f else 0f).setDuration(170).setInterpolator(OvershootInterpolator(1.6f)).start()
            }
            return TileHolder(card, iconView, titleView)
        }

        override fun onBindViewHolder(holder: TileHolder, position: Int) {
            val app = items[position]
            holder.icon.setImageDrawable(app.icon)
            holder.title.text = app.name
            holder.card.setOnClickListener { launchPackage(app.packageName) }
        }

        override fun getItemCount() = items.size

        private fun makeAppleTileBg(focused: Boolean) = GradientDrawable().apply {
            cornerRadius = 26f
            setColor(if (focused) Color.parseColor("#2A354D") else Color.parseColor("#181F2E"))
            setStroke(if (focused) 4 else 2, if (focused) Color.WHITE else Color.parseColor("#26FFFFFF"))
        }
    }
}
