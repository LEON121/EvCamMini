package io.github.hyird.evcam.ui.settings

import android.os.Build
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import io.github.hyird.evcam.R
import io.github.hyird.evcam.domain.settings.SettingsSnapshot.CameraMapping
import io.github.hyird.evcam.log.LogUploadClient
import io.github.hyird.evcam.platform.log.AppLog
import io.github.hyird.evcam.platform.settings.StartupSettings
import io.github.hyird.evcam.platform.settings.VehicleModelSettings
import io.github.hyird.evcam.service.keepalive.KeepAliveStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.Locale

class GeneralSettingsSection(
    private val activity: SettingsActivity,
    private val cards: SettingsCardFactory,
) {
    private val appUpdates = AppUpdateSettingsCoordinator(activity, cards)
    private var exportJob: Job? = null
    private var uploadJob: Job? = null

    fun versionCard(): View = cards.entryCard(
        title = "版本信息",
        subtitle = "EVCam v${appUpdates.versionName()} · ${activity.packageName}",
        buttonText = "检查更新",
        onClick = { appUpdates.checkUpdate() }
    )

    fun keepAliveStatusCard(): View {
        val row = cards.cardRow()
        val texts = cards.cardTexts("保活状态", "正在读取保活状态…")
        val summaryText = texts.getChildAt(1) as TextView
        var refreshJob: Job? = null
        fun refresh() {
            refreshJob?.cancel()
            refreshJob = activity.homeScope.launch {
                summaryText.text = withContext(Dispatchers.IO) { KeepAliveStatus.summary(activity.applicationContext) }
            }
        }
        row.addView(texts)
        row.addView(cards.actionButton("刷新", ::refresh, minWidthDp = 128, minHeightDp = 56))
        refresh()
        return row
    }

    fun logExportCard(): View = cards.cardRow().apply {
        addView(cards.cardTexts(
            title = "诊断日志",
            subtitle = "保存或上传本次运行日志，便于排查预览、录制和车机事件问题",
        ))
        addView(cards.actionButton("保存", ::saveLogs).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply { marginEnd = cards.dp(12) }
        })
        lateinit var upload: TextView
        upload = cards.actionButton("上传", { uploadLogs(upload) })
        addView(upload)
    }

    fun vehicleModelCard(modelId: String, onChanged: () -> Unit): View {
        val models = VehicleModelSettings.models
        val currentIndex = models.indexOfFirst { it.id == modelId }.coerceAtLeast(0)

        val container = cards.cardContainer()

        val row = cards.inlineRow()
        val texts = cards.cardTexts(
            "车型配置",
            vehicleModelSubtitle()
        )
        val summaryText = texts.getChildAt(1) as TextView

        fun applyVehicle() {
            summaryText.text = vehicleModelSubtitle()
            onChanged()
        }

        val customMappingPanel = buildCustomMappingPanel(::applyVehicle)
        customMappingPanel.visibility = if (models[currentIndex].id == VehicleModelSettings.MODEL_CUSTOM) View.VISIBLE else View.GONE

        val dropdown = cards.dropdownField(
            labels = models.map { it.label },
            selectedIndex = currentIndex,
            onSelected = { position ->
                val selectedModel = models[position]
                VehicleModelSettings.setModelId(activity, selectedModel.id)
                customMappingPanel.visibility = if (selectedModel.id == VehicleModelSettings.MODEL_CUSTOM) View.VISIBLE else View.GONE
                applyVehicle()
            },
            widthDp = 280,
        )
        row.addView(texts)
        row.addView(dropdown)
        row.setOnClickListener { dropdown.performClick() }

        container.addView(row)
        container.addView(customMappingPanel)
        return container
    }

    private fun buildCustomMappingPanel(onChanged: () -> Unit): LinearLayout {
        val mapping = VehicleModelSettings.getCustomMapping(activity)
        val dp = cards::dp

        val panel = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
        }
        panel.addView(cards.divider(topMarginDp = 18, bottomMarginDp = 16))

        val labels = listOf("前" to mapping.front, "后" to mapping.back, "左" to mapping.left, "右" to mapping.right)
        val inputs = mutableListOf<EditText>()

        val grid = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        for ((label, value) in labels) {
            val item = LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginEnd = dp(12)
                }
            }

            val tv = cards.bodyLabel(label, bold = true).apply {
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    marginEnd = dp(8)
                }
            }

            val input = EditText(activity).apply {
                setText(value)
                textSize = SettingsCardFactory.TEXT_SIZE_BODY
                fontFeatureSettings = "tnum"
                inputType = InputType.TYPE_CLASS_NUMBER
                gravity = Gravity.CENTER
                minWidth = dp(64)
                minHeight = dp(52)
                setPadding(dp(10), dp(10), dp(10), dp(10))
                background = ContextCompat.getDrawable(activity, R.drawable.settings_field_bg)
                setTextColor(ContextCompat.getColor(activity, R.color.settings_title_primary))
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            inputs.add(input)

            item.addView(tv)
            item.addView(input)
            grid.addView(item)
        }

        grid.addView(cards.actionButton("应用映射", {
            val missing = inputs.firstOrNull { it.text.isBlank() }
            if (missing != null) {
                missing.requestFocus()
                missing.error = "请输入摄像头 ID"
            } else {
                val next = CameraMapping(
                    front = inputs[0].text.toString(),
                    back = inputs[1].text.toString(),
                    left = inputs[2].text.toString(),
                    right = inputs[3].text.toString(),
                )
                if (next != VehicleModelSettings.getCustomMapping(activity)) {
                    VehicleModelSettings.setCustomMapping(activity, next)
                    onChanged()
                }
            }
        }, minWidthDp = 128, minHeightDp = 52, primary = true))

        panel.addView(grid)
        return panel
    }

    fun startupSwitchCard(): View = cards.switchCard(
        title = "开机自启动",
        subtitle = "车机开机后自动启动 EVCam",
        checked = StartupSettings.isAutoStartOnBoot(activity),
        onCheckedChange = { enabled ->
            StartupSettings.setAutoStartOnBoot(activity, enabled)
            AppLog.i(TAG, "autoStartOnBoot=$enabled")
        }
    )

    fun recordingSwitchCard(): View = cards.switchCard(
        title = "自动录制",
        subtitle = "立即生效，应用启动时也会自动录制。手动停止后，本次行程不再自动恢复。",
        checked = StartupSettings.isAutoStartRecording(activity),
        onCheckedChange = { enabled ->
            StartupSettings.setAutoStartRecording(activity, enabled)
            AppLog.i(TAG, "autoStartRecording=$enabled")
        }
    )

    private fun saveLogs() {
        if (exportJob?.isActive == true) return
        exportJob = activity.homeScope.launch {
            AppLog.i(TAG, "manual log export requested")
            val file = AppLog.exportCurrentLogs(activity.applicationContext)
            if (file != null) {
                Toast.makeText(activity, "日志已保存：${file.absolutePath}", Toast.LENGTH_LONG).show()
                AppLog.i(TAG, "manual log exported: ${file.absolutePath}")
            } else {
                Toast.makeText(activity, "暂无日志可保存", Toast.LENGTH_SHORT).show()
                AppLog.w(TAG, "manual log export skipped: empty buffer or write failed")
            }
        }
    }

    private fun uploadLogs(button: TextView) {
        if (uploadJob?.isActive == true) return
        uploadJob = activity.homeScope.launch {
            button.isEnabled = false
            button.text = "上传中…"
            val app = activity.applicationContext
            try {
                AppLog.i(TAG, "manual log upload requested")
                val lines = AppLog.collectCurrentLogs(app)
                if (lines.isEmpty()) {
                    Toast.makeText(activity, "暂无日志可上传", Toast.LENGTH_SHORT).show()
                    return@launch
                }
                val result = coroutineScope {
                    val client = LogUploadClient(coroutineContext.job)
                    val worker = async(Dispatchers.IO) {
                        val packageInfo = app.packageManager.getPackageInfo(app.packageName, 0)
                        val metadata = LogUploadClient.Metadata(
                            versionName = packageInfo.versionName ?: "未知",
                            versionCode = packageInfo.longVersionCode,
                            vehicleModel = VehicleModelSettings.getModelId(app),
                            device = "${Build.MANUFACTURER} ${Build.MODEL} (SDK ${Build.VERSION.SDK_INT})",
                        )
                        client.upload(lines, metadata)
                    }
                    try {
                        worker.await()
                    } finally {
                        if (!worker.isCompleted) {
                            withContext(NonCancellable + Dispatchers.IO) { client.disconnect() }
                        }
                    }
                }
                val size = String.format(Locale.US, "%.1f KB", result.compressedBytes / 1024.0)
                AppLog.i(TAG, "manual log uploaded: id=${result.id} bytes=${result.compressedBytes} lines=${result.lineCount}")
                val summary = "上传成功（$size，${result.lineCount} 行）"
                MaterialAlertDialogBuilder(activity, R.style.Theme_Cam_MaterialAlertDialog)
                    .setTitle("日志已上传")
                    .setMessage(if (result.id.isBlank()) summary else "$summary\n\n日志编号：${result.id}")
                    .setPositiveButton("确定", null)
                    .show()
            } catch (error: IOException) {
                AppLog.w(TAG, "manual log upload failed", error)
                Toast.makeText(activity, "日志上传失败：${error.message ?: "网络异常"}", Toast.LENGTH_LONG).show()
            } finally {
                button.isEnabled = true
                button.text = "上传"
            }
        }
    }

    private fun vehicleModelSubtitle(): String =
        VehicleModelSettings.mappingSummary(activity) + "\n更改映射后自动重新连接受影响的摄像头，预览布局不变。"

    private companion object {
        const val TAG = "SettingsActivity"
    }
}
