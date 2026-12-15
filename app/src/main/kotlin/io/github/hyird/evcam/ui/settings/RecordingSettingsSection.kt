package io.github.hyird.evcam.ui.settings

import android.util.Size
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import io.github.hyird.evcam.domain.camera.RecordingBitrate
import io.github.hyird.evcam.domain.settings.RecordingCodec
import io.github.hyird.evcam.media.camera.CameraDeviceCapabilities
import io.github.hyird.evcam.platform.settings.RecordingConfig
import io.github.hyird.evcam.platform.settings.RecordingSettings
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.Locale

class RecordingSettingsSection(
    private val activity: SettingsActivity,
    private val cards: SettingsCardFactory,
) {
    private var loadJob: Job? = null

    fun bind(row: LinearLayout) {
        loadJob?.cancel()
        row.removeAllViews()
        val header = cards.cardTexts("录制设置", "正在读取摄像头分辨率…", 0, useWeight = false)
        row.addView(header)
        loadJob = activity.homeScope.launch {
            val available = CameraDeviceCapabilities.loadSupportedSizes(activity.applicationContext)
            val config = CameraDeviceCapabilities.resolveRecordingConfig(activity, available = available)
            val sizes = if (config.size in available) available else listOf(config.size) + available
            val summary = header.getChildAt(1) as TextView
            summary.text = summaryFor(config.size)
            bindControls(row, summary, sizes, config)
        }
    }

    private fun summaryFor(size: Size): String {
        val budget = RecordingBitrate(size.width, size.height)
        fun mbps(bps: Int): String = String.format(Locale.US, "%.2f", bps / 1_000_000.0).trimEnd('0').trimEnd('.')
        return "单路预算 ${mbps(budget.singleCamera)} Mbps，四路合成上限 ${mbps(budget.maximum)} Mbps。" +
            "目标码率随负载自动调整，最低 ${mbps(RecordingBitrate.MINIMUM)} Mbps，最高受编码器限制。"
    }

    private fun bindControls(row: LinearLayout, summary: TextView, sizes: List<Size>, config: RecordingConfig) {
        row.addView(cards.divider(topMarginDp = 16, bottomMarginDp = 16))
        val controls = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        controls.addView(dropdownCell(
            label = "摄像头与录像分辨率",
            labels = sizes.map { "${it.width}×${it.height}" },
            selectedIndex = sizes.indexOf(config.size),
            endMarginDp = 16,
            onSelected = { index ->
                val size = sizes[index]
                RecordingSettings.setResolution(activity, size)
                summary.text = summaryFor(size)
            },
        ))
        controls.addView(dropdownCell(
            label = "分段时长",
            labels = RecordingSettings.segmentMinuteOptions.map { "${it}分钟" },
            selectedIndex = RecordingSettings.segmentMinuteOptions.indexOf(config.segmentMinutes),
            endMarginDp = 0,
            onSelected = { index ->
                RecordingSettings.setSegmentMinutes(activity, RecordingSettings.segmentMinuteOptions[index])
            },
        ))
        row.addView(controls)
        row.addView(cards.divider(topMarginDp = 14, bottomMarginDp = 8))
        val codecRow = cards.inlineRow()
        codecRow.addView(
            cards.bodyLabel("视频编码", bold = true),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f),
        )
        val codecDropdown = cards.dropdownField(
            labels = RecordingCodec.entries.map {
                when (it) {
                    RecordingCodec.AUTO -> "自动"
                    RecordingCodec.AVC -> "H.264"
                    RecordingCodec.HEVC -> "H.265"
                }
            },
            selectedIndex = RecordingCodec.entries.indexOf(config.codec),
            onSelected = { index -> RecordingSettings.setCodec(activity, RecordingCodec.entries[index]) },
            widthDp = 260,
        )
        codecRow.addView(codecDropdown, LinearLayout.LayoutParams(cards.dp(260), ViewGroup.LayoutParams.WRAP_CONTENT))
        row.addView(codecRow)
        row.addView(cards.metaLabel("编码跟不上时只丢录制帧，不降低分辨率。更改编码或分辨率会先保存当前片段。更改分辨率还会重连摄像头。分段时长从下一段生效。").apply {
            setPadding(0, cards.dp(14), 0, 0)
        })
    }

    private fun dropdownCell(
        label: String,
        labels: List<String>,
        selectedIndex: Int,
        endMarginDp: Int,
        onSelected: (Int) -> Unit,
    ): View {
        val cell = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            isClickable = true
            isFocusable = true
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = cards.dp(endMarginDp)
            }
        }
        cell.addView(
            cards.bodyLabel(label, bold = true),
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT),
        )
        val dropdown = cards.dropdownField(
            labels = labels,
            selectedIndex = selectedIndex,
            onSelected = onSelected,
        )
        cell.addView(dropdown, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = cards.dp(8)
        })
        cell.setOnClickListener { dropdown.performClick() }
        return cell
    }
}
