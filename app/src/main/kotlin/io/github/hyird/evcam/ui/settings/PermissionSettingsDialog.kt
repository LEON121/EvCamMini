package io.github.hyird.evcam.ui.settings

import android.Manifest
import android.content.Context
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.lifecycle.findViewTreeLifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import io.github.hyird.evcam.R
import io.github.hyird.evcam.permissions.AdbPermissionHelper
import io.github.hyird.evcam.permissions.PermissionStatusChecker
import io.github.hyird.evcam.permissions.SystemWhitelistHelper
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

object PermissionSettingsDialog {
    // Preserve click order from preparation through cleanup, even across page replacement.
    private val actions = Mutex()

    fun createPageView(
        context: Context,
        showCloseButton: Boolean = false,
        showTitle: Boolean = true,
        onClose: (() -> Unit)? = null,
    ): View {
        val views = PermissionDialogViews(context)
        val refreshers = mutableListOf<() -> Unit>()
        val refreshAll = { refreshers.forEach { it() } }
        val root = views.rootScroll(refreshAll)
        val content = views.contentColumn()
        root.addView(content)

        if (showTitle) {
            content.addView(views.title("权限设置"))
        }
        content.addView(views.description("请确保以下权限已授予，以保证录像、回放和车机避让功能稳定运行"))
        content.addView(adbCard(context, views, refreshAll))
        content.addView(g2dOptimizationCard(context, views))
        content.addView(views.sectionTitle("基础权限"))
        content.addView(views.permissionRow(
            title = "相机权限",
            grantedProvider = { PermissionStatusChecker.hasCameraPermission(context) },
            description = "用于录制视频和预览",
            refreshers = refreshers,
        ) {
            PermissionSettingsNavigator.requestRuntimePermissions(context, arrayOf(Manifest.permission.CAMERA))
        })
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            content.addView(views.permissionRow(
                title = "通知权限",
                grantedProvider = { PermissionStatusChecker.hasNotificationPermission(context) },
                description = "用于显示前台录制服务通知",
                refreshers = refreshers,
            ) {
                PermissionSettingsNavigator.requestRuntimePermissions(context, arrayOf(Manifest.permission.POST_NOTIFICATIONS))
            })
        }
        content.addView(views.permissionRow(
            title = "媒体文件权限",
            grantedProvider = { PermissionStatusChecker.hasMediaPermissions(context) },
            description = "用于读取录像和图片回放列表",
            refreshers = refreshers,
        ) {
            PermissionSettingsNavigator.requestRuntimePermissions(context, PermissionStatusChecker.mediaPermissions())
        })

        content.addView(views.sectionTitle("高级权限"))
        content.addView(views.permissionRow(
            title = "所有文件访问权限",
            grantedProvider = { PermissionStatusChecker.hasAllFilesAccess() },
            description = "用于访问 U 盘和公共目录",
            refreshers = refreshers,
        ) {
            PermissionSettingsNavigator.openManageAllFiles(context)
        })
        content.addView(views.permissionRow(
            title = "悬浮窗权限",
            grantedProvider = { PermissionStatusChecker.canDrawOverlays(context) },
            description = "用于悬浮窗和后台唤醒",
            refreshers = refreshers,
        ) {
            PermissionSettingsNavigator.openOverlaySettings(context)
        })
        content.addView(views.permissionRow(
            title = "无障碍服务",
            grantedProvider = { PermissionStatusChecker.isAccessibilityEnabled(context) },
            description = "识别前台窗口，用于全景和泊车避让",
            refreshers = refreshers,
            buttonText = "去启用",
        ) {
            PermissionSettingsNavigator.openAccessibilitySettings(context)
        })
        content.addView(views.permissionRow(
            title = "使用情况访问权限",
            grantedProvider = { PermissionStatusChecker.hasUsageStatsPermission(context) },
            description = "全景/泊车避让需要检测前台应用",
            refreshers = refreshers,
        ) {
            PermissionSettingsNavigator.openUsageStatsSettings(context)
        })
        content.addView(views.permissionRow(
            title = "电池优化",
            grantedProvider = { PermissionStatusChecker.isIgnoringBatteryOptimizations(context) },
            description = "关闭可防止应用被系统休眠",
            refreshers = refreshers,
            buttonText = "去设置",
        ) {
            PermissionSettingsNavigator.requestIgnoreBatteryOptimizations(context)
        })

        content.addView(views.sectionTitle("系统级保活"))
        content.addView(systemWhitelistCard(context, views))
        if (showCloseButton) {
            val closeButton = views.button("关闭", primary = false).apply {
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = views.dp(8)
                }
            }
            closeButton.setOnClickListener { onClose?.invoke() }
            content.addView(closeButton)
        }
        return root
    }

    private fun adbCard(context: Context, views: PermissionDialogViews, refreshAll: () -> Unit): View =
        actionCard(
            context,
            views,
            title = "ADB 一键获取权限",
            description = "通过本机 ADB (localhost:5555) 自动授予应用所需权限",
            buttonText = "一键获取权限",
            progressText = "正在执行…",
        ) { log ->
            val success = AdbPermissionHelper(context).grantAllPermissions(log)
            refreshAll()
            Toast.makeText(context, if (success) "权限获取完成" else "部分权限获取失败", Toast.LENGTH_SHORT).show()
        }

    private fun g2dOptimizationCard(context: Context, views: PermissionDialogViews): View =
        actionCard(
            context,
            views,
            title = "录像调度优化",
            description = "临时调整录像相关系统调度，减轻高负载掉帧。重启车机后恢复默认。",
            buttonText = "一键优化",
            progressText = "正在优化…",
        ) { log ->
            val success = AdbPermissionHelper(context).optimizeG2dAffinity(log)
            Toast.makeText(
                context,
                if (success) "优化已完成（重启后恢复默认）" else "优化未完成，请查看日志",
                Toast.LENGTH_SHORT,
            ).show()
        }

    private fun actionCard(
        context: Context,
        views: PermissionDialogViews,
        title: String,
        description: String,
        buttonText: String,
        progressText: String,
        action: suspend ((String) -> Unit) -> Unit,
    ): View {
        val log = views.logView()
        val button = views.button(buttonText, primary = true)
        val card = views.verticalCard()
        val topRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val texts = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = views.dp(20)
            }
        }
        texts.addView(views.cardTitle(title))
        texts.addView(views.cardSubtitle(description))
        topRow.addView(texts)
        topRow.addView(button)
        card.addView(topRow)
        card.addView(log.container)
        button.setOnClickListener {
            runAction(button, log, progressText) { action(log::append) }
        }
        return card
    }

    private fun systemWhitelistCard(context: Context, views: PermissionDialogViews): View {
        val whitelistLog = views.logView()
        val restoreLog = views.logView()
        val setupButton = views.button("一键配置", primary = true)
        val restoreButton = views.button("恢复系统白名单", primary = false)
        val card = views.verticalCard()
        card.addView(views.cardTitle("银河 E5（E245）系统白名单"))
        card.addView(views.cardSubtitle("将 EVCam 添加到车机系统启动列表和后台白名单。配置和恢复时会检查 ADB shell 权限，必要时尝试切换到 root。"))

        val actionRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = views.dp(16)
            }
            addView(setupButton, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = views.dp(12)
            })
            addView(restoreButton, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }
        card.addView(actionRow)
        card.addView(whitelistLog.container)
        card.addView(restoreLog.container)

        setupButton.setOnClickListener {
            showWhitelistRiskDialog(context, views) {
                runWhitelist(context, setupButton, whitelistLog, restore = false)
            }
        }
        restoreButton.setOnClickListener {
            MaterialAlertDialogBuilder(context, R.style.Theme_Cam_MaterialAlertDialog)
                .setTitle("恢复确认")
                .setMessage("将从备份恢复车机系统白名单。$ROOT_NOTICE\n\n恢复后请重启车机。")
                .setPositiveButton("确认恢复") { _, _ -> runWhitelist(context, restoreButton, restoreLog, restore = true) }
                .setNegativeButton("取消", null)
                .show()
        }
        return card
    }

    private fun runWhitelist(context: Context, button: Button, log: PermissionLogViews, restore: Boolean) {
        runAction(button, log, if (restore) "正在恢复…" else "正在执行…") {
            val helper = SystemWhitelistHelper(context)
            val success = if (restore) helper.executeWhitelistRestore(log::append) else helper.executeWhitelistSetup(log::append)
            Toast.makeText(context, if (success) "执行完成，请重启车机" else "执行失败，请查看日志", Toast.LENGTH_SHORT).show()
        }
    }

    private fun runAction(button: Button, log: PermissionLogViews, label: String, action: suspend () -> Unit) {
        if (!button.isEnabled) return
        val owner = button.findViewTreeLifecycleOwner() ?: return
        owner.lifecycleScope.launch {
            // Settings replaces this page without destroying its activity.
            val listener = object : View.OnAttachStateChangeListener {
                override fun onViewAttachedToWindow(view: View) = Unit
                override fun onViewDetachedFromWindow(view: View) = cancel()
            }
            button.addOnAttachStateChangeListener(listener)
            val previousLabel = button.text
            button.isEnabled = false
            button.text = label
            log.show()
            log.text.text = ""
            try {
                actions.withLock { action() }
            } finally {
                button.removeOnAttachStateChangeListener(listener)
                if (button.isAttachedToWindow) {
                    button.isEnabled = true
                    button.text = previousLabel
                }
            }
        }
    }

    private fun showWhitelistRiskDialog(context: Context, views: PermissionDialogViews, onConfirmed: () -> Unit) {
        val box = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(views.dp(28), views.dp(24), views.dp(28), views.dp(24))
            background = views.cardBackground()
        }
        box.addView(views.title("风险提醒"))
        box.addView(TextView(context).apply {
            text = "此操作将修改车机系统分区配置文件，请仔细确认：\n\n" +
                "1. 仅适用于银河 E5（E245）车机\n" +
                "2. 需要设备已打开 USB 调试。$ROOT_NOTICE\n" +
                "3. 将修改 system/vendor 分区配置文件\n" +
                "4. 修改前会自动备份原文件\n" +
                "5. 修改完成后需要重启车机才能生效\n" +
                "6. 如果设备不是 E245，脚本会自动检测并中止"
            setTextColor(views.color(R.color.settings_title_secondary))
            textSize = SettingsCardFactory.TEXT_SIZE_BODY
            setLineSpacing(views.dp(4).toFloat(), 1.0f)
        })
        val check = CheckBox(context).apply {
            text = "我已知晓风险，确认继续"
            textSize = SettingsCardFactory.TEXT_SIZE_BODY
            includeFontPadding = false
            minHeight = views.dp(52)
            buttonDrawable = ContextCompat.getDrawable(context, R.drawable.settings_checkbox_selector)
            setCompoundDrawablePadding(views.dp(10))
            setPadding(views.dp(2), views.dp(16), views.dp(16), views.dp(12))
            setTextColor(views.color(R.color.settings_title_primary))
        }
        box.addView(check)
        val buttons = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
            setPadding(0, views.dp(12), 0, 0)
        }
        val cancel = views.button("取消", primary = false).apply {
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = views.dp(12)
            }
        }
        val confirm = views.button("确认执行", primary = true).apply {
            isEnabled = false
            alpha = 0.45f
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        buttons.addView(cancel)
        buttons.addView(confirm)
        box.addView(buttons)

        val dialog = MaterialAlertDialogBuilder(context, R.style.Theme_Cam_MaterialAlertDialog)
            .setView(box)
            .show()
        dialog.window?.setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
        cancel.setOnClickListener { dialog.dismiss() }
        check.setOnCheckedChangeListener { _, checked ->
            confirm.isEnabled = checked
            confirm.alpha = if (checked) 1f else 0.45f
        }
        confirm.setOnClickListener {
            if (!check.isChecked) return@setOnClickListener
            dialog.dismiss()
            onConfirmed()
        }
    }

    private const val ROOT_NOTICE = "若 ADB shell 不是 root，应用会尝试切换并重启 adbd，调试连接可能中断。" +
        "调试服务可能保持 root 权限，应用仅在确认 UID 为 0 后继续。"
}
