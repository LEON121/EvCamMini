package io.github.hyird.evcam.ui.settings

import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import io.github.hyird.evcam.R
import io.github.hyird.evcam.platform.log.AppLog
import io.github.hyird.evcam.platform.settings.VehicleModelSettings
import io.github.hyird.evcam.service.CameraServiceCommands
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import kotlinx.coroutines.withContext

class SettingsActivity : AppCompatActivity() {
    private lateinit var root: FrameLayout
    internal val cards by lazy { SettingsCardFactory(this) }
    private val recordingSection by lazy { RecordingSettingsSection(this, cards) }
    private val storageSection by lazy { StorageSettingsSection(this, cards) }
    private val avoidanceSection by lazy { AvoidanceSettingsSection(this, cards) }
    private val fisheyeSection by lazy { FisheyeSettingsSection(this, cards) }
    private val signalSection by lazy { SignalSettingsSection(this, cards) }
    private val generalSection by lazy { GeneralSettingsSection(this, cards) }
    private var showingPermissionPage = false
    internal lateinit var homeScope: CoroutineScope
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppLog.init(this)
        AppLog.i("SettingsActivity", "onCreate")
        root = FrameLayout(this).apply {
            setBackgroundColor(ContextCompat.getColor(this@SettingsActivity, R.color.settings_page_background))
        }
        setContentView(root)
        showHomePage()

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                AppLog.i("SettingsActivity", "back pressed permissionPage=$showingPermissionPage")
                if (showingPermissionPage) showHomePage() else closeSettings()
            }
        })
    }

    override fun onDestroy() {
        AppLog.i("SettingsActivity", "onDestroy: hide fisheye preview overlay")
        CameraServiceCommands.hideFisheyePreview(this)
        CameraServiceCommands.hideBlindSpotPreview(this)
        super.onDestroy()
    }

    private fun closeSettings() {
        homeScope.cancel()
        finish()
    }

    private fun showHomePage() {
        showingPermissionPage = false
        AppLog.i("SettingsActivity", "show home page")
        homeScope = lifecycleScope + SupervisorJob(lifecycleScope.coroutineContext.job)
        root.removeAllViews()
        root.addView(createPage("设置", ::closeSettings, createHomeContent()), cards.fullScreenParams())
    }

    private fun showPermissionPage() {
        homeScope.cancel()
        showingPermissionPage = true
        AppLog.i("SettingsActivity", "show permission page")
        root.removeAllViews()
        root.addView(
            createPage("权限设置", { showHomePage() }, PermissionSettingsDialog.createPageView(this, showTitle = false)),
            cards.fullScreenParams()
        )
    }

    private fun createPage(title: String, onBackClick: () -> Unit, contentView: View): View {
        val page = FrameLayout(this).apply {
            background = ContextCompat.getDrawable(this@SettingsActivity, R.drawable.settings_page_bg)
        }

        val columnWidth = contentColumnWidthPx()
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            clipToPadding = false
            setPadding(0, dp(16), 0, dp(24))
        }
        page.addView(
            column,
            FrameLayout.LayoutParams(columnWidth, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER_HORIZONTAL).apply {
                if (columnWidth == ViewGroup.LayoutParams.MATCH_PARENT) {
                    leftMargin = dp(48)
                    rightMargin = dp(48)
                }
            },
        )

        column.addView(cards.header(title, onBackClick))
        column.addView(contentView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply {
            topMargin = dp(4)
        })
        return page
    }

    private fun createHomeContent(): View {
        val scroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            clipToPadding = false
            setPadding(0, 0, 0, dp(32))
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        scroll.addView(content)
        homeScope.launch {
            // The first read of the shared settings store may wait for disk.
            val modelId = withContext(Dispatchers.IO) { VehicleModelSettings.getModelId(applicationContext) }
            bindHomeContent(content, modelId)
        }
        return scroll
    }

    private fun bindHomeContent(content: LinearLayout, modelId: String) {
        content.addView(cards.sectionHeader("录制与车辆", first = true))
        val recordingCard = cards.cardContainer()
        content.addView(generalSection.vehicleModelCard(modelId) { recordingSection.bind(recordingCard) })
        content.addView(generalSection.startupSwitchCard())
        content.addView(generalSection.recordingSwitchCard())
        recordingSection.bind(recordingCard)
        content.addView(recordingCard)

        content.addView(cards.sectionHeader("存储管理"))
        content.addView(storageCleanupCard())

        content.addView(cards.sectionHeader("驾驶辅助与画面"))
        content.addView(signalSection.customKeyCard())
        content.addView(avoidanceBehaviorCard())
        content.addView(fisheyeSwitchCard())
        content.addView(signalSection.blindSpotCard())

        content.addView(cards.sectionHeader("系统与诊断"))
        content.addView(cards.entryCard(
            title = "权限设置",
            subtitle = "ADB 一键获取、系统白名单、电池优化、悬浮窗与无障碍服务",
            buttonText = "进入",
            onClick = { showPermissionPage() }
        ))
        content.addView(generalSection.keepAliveStatusCard())
        content.addView(generalSection.logExportCard())
        content.addView(generalSection.versionCard())
    }

    private fun storageCleanupCard(): View = storageSection.create()

    private fun avoidanceBehaviorCard(): View = avoidanceSection.create()

    private fun fisheyeSwitchCard(): View = fisheyeSection.create()

    private fun contentColumnWidthPx(): Int {
        val screenWidth = resources.displayMetrics.widthPixels
        val maxContentWidth = dp(960)
        val minHorizontalMargin = dp(48)
        return if (screenWidth - minHorizontalMargin * 2 > maxContentWidth) {
            maxContentWidth
        } else {
            ViewGroup.LayoutParams.MATCH_PARENT
        }
    }

    private fun dp(value: Int): Int = cards.dp(value)
}
