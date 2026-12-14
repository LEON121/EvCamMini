package io.github.hyird.evcam.ui.settings

import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import io.github.hyird.evcam.domain.settings.FisheyeParams
import java.util.Locale

class FisheyeSettingsSection(
    private val activity: SettingsActivity,
    private val cards: SettingsCardFactory,
) {
    private val controller = FisheyeSettingsController(activity)

    fun create(): View {
        val row = cards.cardContainer()
        val header = cards.cardTexts(
            "鱼眼矫正",
            controller.previewSubtitle(),
            0,
            useWeight = false
        )
        val summaryText = header.getChildAt(1) as TextView
        row.addView(header)
        row.addView(cards.divider(topMarginDp = 16, bottomMarginDp = 6))

        val previewContainer = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            visibility = if (controller.isPreviewEnabled()) View.VISIBLE else View.GONE
        }

        fun updateSummary() {
            summaryText.text = controller.previewSubtitle()
        }

        fun rebuildPreviewParams() {
            previewContainer.removeAllViews()
            previewContainer.addView(
                actionPairRow(
                    primaryLabel = "导入 AVM 960 内参",
                    onPrimary = {
                        controller.importPreviewAvm960Params()
                        Toast.makeText(activity, "预览/录制 AVM 960 内参已导入", Toast.LENGTH_SHORT).show()
                        rebuildPreviewParams()
                    },
                    secondaryLabel = "恢复默认参数",
                    onSecondary = {
                        controller.resetPreviewParams()
                        Toast.makeText(activity, "预览/录制鱼眼参数已恢复默认", Toast.LENGTH_SHORT).show()
                        rebuildPreviewParams()
                    },
                )
            )
            controller.previewIndices.forEach { index ->
                previewContainer.addView(cards.divider(topMarginDp = 12, bottomMarginDp = 12))
                previewContainer.addView(previewParamRow(index) { updateSummary() })
            }
            updateSummary()
        }

        row.addView(enableRow(
            label = "启用预览/录制鱼眼矫正",
            checked = controller.isPreviewEnabled(),
            paramsContainer = previewContainer,
            onEnabled = { enabled -> controller.setPreviewEnabled(enabled) },
            toastText = { enabled -> if (enabled) "预览/录制鱼眼已开启" else "预览/录制鱼眼已关闭" },
        ))
        row.addView(previewContainer)
        rebuildPreviewParams()
        return row
    }

    fun createBlindSpot(): View {
        val section = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
        }
        section.addView(cards.divider(topMarginDp = 18, bottomMarginDp = 16))
        val header = cards.cardTexts(
            "补盲鱼眼矫正",
            controller.blindSpotSubtitle(),
            0,
            useWeight = false
        )
        val summaryText = header.getChildAt(1) as TextView
        val blindSpotContainer = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            visibility = if (controller.isBlindSpotEnabled()) View.VISIBLE else View.GONE
        }

        fun updateSummary() {
            summaryText.text = controller.blindSpotSubtitle()
        }

        fun rebuildBlindSpotParams() {
            blindSpotContainer.removeAllViews()
            blindSpotContainer.addView(
                actionPairRow(
                    primaryLabel = "导入补盲 AVM 960 内参",
                    onPrimary = {
                        controller.importBlindSpotAvm960Params()
                        Toast.makeText(activity, "补盲 AVM 960 内参已导入", Toast.LENGTH_SHORT).show()
                        rebuildBlindSpotParams()
                    },
                    secondaryLabel = "恢复默认参数",
                    onSecondary = {
                        controller.resetBlindSpotParams()
                        Toast.makeText(activity, "补盲鱼眼参数已恢复默认", Toast.LENGTH_SHORT).show()
                        rebuildBlindSpotParams()
                    },
                )
            )
            controller.blindSpotIndices.forEach { index ->
                blindSpotContainer.addView(cards.divider(topMarginDp = 12, bottomMarginDp = 12))
                blindSpotContainer.addView(blindSpotParamRow(index) { updateSummary() })
            }
            updateSummary()
        }

        section.addView(header)
        section.addView(enableRow(
            label = "启用补盲鱼眼矫正",
            checked = controller.isBlindSpotEnabled(),
            paramsContainer = blindSpotContainer,
            onEnabled = { enabled ->
                controller.setBlindSpotEnabled(enabled)
                updateSummary()
            },
            toastText = { enabled -> if (enabled) "补盲鱼眼已开启" else "补盲鱼眼已关闭" },
        ))
        section.addView(blindSpotContainer)
        rebuildBlindSpotParams()
        return section
    }

    private fun enableRow(
        label: String,
        checked: Boolean,
        paramsContainer: View,
        onEnabled: (Boolean) -> Unit,
        toastText: (Boolean) -> String,
    ): View {
        val enableRow = cards.switchRow()
        enableRow.addView(
            cards.bodyLabel(label),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f),
        )
        val enableSwitch = cards.settingSwitch(checked) { enabled ->
            onEnabled(enabled)
            paramsContainer.visibility = if (enabled) View.VISIBLE else View.GONE
            Toast.makeText(activity, toastText(enabled), Toast.LENGTH_SHORT).show()
        }
        enableRow.addView(enableSwitch)
        return enableRow
    }

    private fun actionPairRow(
        primaryLabel: String,
        onPrimary: () -> Unit,
        secondaryLabel: String,
        onSecondary: () -> Unit,
    ): View = LinearLayout(activity).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(10)
            bottomMargin = dp(6)
        }
        addView(
            cards.actionButton(primaryLabel, onPrimary, minWidthDp = 0, minHeightDp = 52),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(12)
            },
        )
        addView(
            cards.actionButton(secondaryLabel, onSecondary, minWidthDp = 0, minHeightDp = 52),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f),
        )
    }

    private fun previewParamRow(index: Int, onChanged: () -> Unit): View {
        val params = controller.previewParams(index)
        return paramRow(
            params = params,
            onPreview = { controller.showPreview(index) },
            onSave = { updated -> controller.savePreviewParams(index, updated) },
            onChanged = onChanged,
        )
    }

    private fun blindSpotParamRow(index: Int, onChanged: () -> Unit): View {
        val params = controller.blindSpotParams(index)
        return paramRow(
            params = params,
            onPreview = { controller.showBlindSpotPreview(index) },
            onSave = { updated -> controller.saveBlindSpotParams(index, updated) },
            onChanged = onChanged,
        )
    }

    private fun paramRow(
        params: FisheyeParams,
        onPreview: () -> Unit,
        onSave: (FisheyeParams) -> Unit,
        onChanged: () -> Unit,
    ): View {
        val line = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(4), 0, dp(4))
        }
        val title = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(8))
        }
        title.addView(
            cards.bodyLabel("${params.label} 摄像头", bold = true),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f),
        )
        title.addView(cards.actionButton("预览", onPreview, minWidthDp = 104, minHeightDp = 48))
        line.addView(title)

        var current = params
        fun save(next: FisheyeParams) {
            if (next == current) return
            current = next
            onSave(next)
        }

        line.addView(sliderRow("k1", -1.20f, 1.50f, params.k1, onChanged) { save(current.copy(k1 = it)) })
        line.addView(sliderRow("k2", -0.80f, 0.80f, params.k2, onChanged) { save(current.copy(k2 = it)) })
        line.addView(sliderRow("k3", -0.80f, 0.80f, params.k3, onChanged) { save(current.copy(k3 = it)) })
        line.addView(sliderRow("k4", -0.80f, 0.80f, params.k4, onChanged) { save(current.copy(k4 = it)) })
        line.addView(sliderRow("zoom", 0.80f, 2.00f, params.zoom, onChanged) { save(current.copy(zoom = it)) })
        line.addView(sliderRow("centerX", 0.35f, 0.65f, params.centerX, onChanged) { save(current.copy(centerX = it)) })
        line.addView(sliderRow("centerY", 0.35f, 0.65f, params.centerY, onChanged) { save(current.copy(centerY = it)) })
        return line
    }

    private fun sliderRow(
        label: String,
        min: Float,
        rangeMax: Float,
        value: Float,
        updateSummary: () -> Unit,
        onChanged: (Float) -> Unit,
    ): View {
        val row = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(4), 0, dp(4))
        }
        var displayValue = formatParam(value)
        val valueText = cards.bodyLabel("$label  $displayValue").apply {
            fontFeatureSettings = "tnum"
        }
        val seekBar = cards.styleSlider(SeekBar(activity).apply {
            max = 1000
            progress = (((value - min) / (rangeMax - min)) * max).toInt().coerceIn(0, max)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                private var dragging = false

                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (!fromUser) return
                    val next = formatParam(min + (rangeMax - min) * progress / 1000f)
                    if (next == displayValue) return
                    displayValue = next
                    valueText.text = "$label  $next"
                    onChanged(next.toFloat())
                    if (!dragging) updateSummary()
                }

                override fun onStartTrackingTouch(seekBar: SeekBar?) {
                    dragging = true
                }

                override fun onStopTrackingTouch(seekBar: SeekBar?) {
                    dragging = false
                    updateSummary()
                }
            })
        })
        row.addView(valueText, LinearLayout.LayoutParams(dp(156), ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            rightMargin = dp(12)
        })
        row.addView(seekBar, LinearLayout.LayoutParams(0, dp(40), 1f))
        return row
    }

    private fun formatParam(value: Float): String = String.format(Locale.US, "%.2f", value)

    private fun dp(value: Int): Int = cards.dp(value)
}
