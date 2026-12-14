package io.github.hyird.evcam.ui.settings

import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import io.github.hyird.evcam.R
import io.github.hyird.evcam.domain.settings.SettingsCategory
import io.github.hyird.evcam.platform.log.AppLog
import io.github.hyird.evcam.platform.settings.BlindSpotSettings
import io.github.hyird.evcam.platform.settings.CustomKeySettings
import io.github.hyird.evcam.service.CameraServiceCommands

class SignalSettingsSection(
    private val activity: SettingsActivity,
    private val cards: SettingsCardFactory,
) {
    private val blindSpotFisheye = FisheyeSettingsSection(activity, cards)
    private val blindSpotCorrection = BlindSpotCorrectionSettingsSection(activity, cards)
    private val secondaryDisplay = BlindSpotSecondaryDisplaySettingsSection(activity, cards)

    fun blindSpotCard(): View {
        val card = propIdSwitchCard(
            title = "转向补盲",
            subtitle = "监听 VHAL 转向灯属性；左=${BlindSpotSettings.LEFT_VALUE} 右=${BlindSpotSettings.RIGHT_VALUE} 关=${BlindSpotSettings.OFF_VALUE}；归零后按设定延迟关闭补盲窗口",
            propId = BlindSpotSettings.turnSignalPropId(activity),
            defaultPropId = BlindSpotSettings.DEFAULT_TURN_SIGNAL_PROP_ID,
            checked = BlindSpotSettings.isEnabled(activity),
            invalidToast = "转向灯属性ID无效",
            successToast = "补盲设置已生效",
            logPrefix = "blindSpot",
            settingsCategory = SettingsCategory.BLIND_SPOT,
            propIdReader = { BlindSpotSettings.turnSignalPropId(activity) },
            propIdWriter = { BlindSpotSettings.setTurnSignalPropId(activity, it) },
            enabledWriter = { BlindSpotSettings.setEnabled(activity, it) }
        ) {
            LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                addView(hideDelayRow())
                addView(blindSpotFisheye.createBlindSpot())
                addView(blindSpotCorrection.create())
                addView(secondaryDisplay.create())
            }
        }
        return card
    }

    fun customKeyCard(): View = propIdSwitchCard(
        title = "定制键调出/隐藏",
        subtitle = "监听 VHAL 按钮属性值变为 4 时切换主界面显示状态",
        propId = CustomKeySettings.buttonPropId(activity),
        defaultPropId = CustomKeySettings.DEFAULT_BUTTON_PROP_ID,
        checked = CustomKeySettings.isEnabled(activity),
        invalidToast = "属性ID无效",
        successToast = "定制键设置已生效",
        logPrefix = "customKey",
        settingsCategory = SettingsCategory.CUSTOM_KEY,
        propIdReader = { CustomKeySettings.buttonPropId(activity) },
        propIdWriter = { CustomKeySettings.setButtonPropId(activity, it) },
        enabledWriter = { CustomKeySettings.setEnabled(activity, it) }
    )

    private fun propIdSwitchCard(
        title: String,
        subtitle: String,
        propId: Int,
        defaultPropId: Int,
        checked: Boolean,
        invalidToast: String,
        successToast: String,
        logPrefix: String,
        settingsCategory: SettingsCategory,
        propIdReader: () -> Int,
        propIdWriter: (Int) -> Unit,
        enabledWriter: (Boolean) -> Unit,
        extraContent: (() -> View)? = null,
    ): View {
        val row = cards.cardContainer()
        val headerRow = cards.inlineRow()
        headerRow.addView(cards.cardTexts(title, subtitle))

        val propEdit = EditText(activity).apply {
            setText(propId.toString())
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_SIGNED
            setSingleLine(true)
            textSize = SettingsCardFactory.TEXT_SIZE_BODY
            fontFeatureSettings = "tnum"
            gravity = Gravity.CENTER
            minHeight = dp(52)
            setTextColor(ContextCompat.getColor(activity, R.color.settings_title_primary))
            setHintTextColor(ContextCompat.getColor(activity, R.color.text_hint))
            hint = defaultPropId.toString()
            setBackgroundResource(R.drawable.settings_field_bg)
            setPadding(dp(14), dp(10), dp(14), dp(10))
        }
        val switch = cards.settingSwitch(checked) { }
        headerRow.addView(propEdit, LinearLayout.LayoutParams(dp(168), ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            marginEnd = dp(16)
        })
        headerRow.addView(switch)

        fun saveAndRefresh(showToast: Boolean): Boolean {
            val inputPropId = propEdit.text?.toString()?.trim()?.toIntOrNull()
            if (inputPropId == null || inputPropId <= 0) {
                AppLog.w(TAG, "invalid $logPrefix propId input=${propEdit.text}")
                Toast.makeText(activity, invalidToast, Toast.LENGTH_SHORT).show()
                propEdit.setText(propIdReader().toString())
                return false
            }
            propIdWriter(inputPropId)
            enabledWriter(switch.isChecked)
            AppLog.i(TAG, "$logPrefix enabled=${switch.isChecked} propId=$inputPropId")
            CameraServiceCommands.notifySettingsChanged(activity, settingsCategory)
            if (showToast) Toast.makeText(activity, successToast, Toast.LENGTH_SHORT).show()
            return true
        }

        row.addView(headerRow)
        val extraView by lazy { extraContent?.invoke()?.also { row.addView(it) } }
        if (checked) extraView?.visibility = View.VISIBLE
        switch.setOnClickListener {
            switch.isChecked = !switch.isChecked
            if (!saveAndRefresh(true)) {
                switch.isChecked = !switch.isChecked
                return@setOnClickListener
            }
            extraView?.visibility = if (switch.isChecked) View.VISIBLE else View.GONE
        }
        propEdit.setOnEditorActionListener { _, _, _ -> saveAndRefresh(true); true }
        propEdit.setOnFocusChangeListener { _, hasFocus -> if (!hasFocus) saveAndRefresh(false) }
        return row
    }

    private fun hideDelayRow(): View {
        val container = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
        }
        container.addView(cards.divider(topMarginDp = 18, bottomMarginDp = 14))
        val current = BlindSpotSettings.hideDelaySeconds(activity)
        val label = cards.bodyLabel("关闭延迟：${current} 秒").apply {
            fontFeatureSettings = "tnum"
        }
        container.addView(label)
        val minDelay = BlindSpotSettings.MIN_HIDE_DELAY_SECONDS
        val maxDelay = BlindSpotSettings.MAX_HIDE_DELAY_SECONDS
        val slider = SeekBar(activity).apply {
            max = maxDelay - minDelay
            progress = current - minDelay
        }
        cards.styleSlider(slider)
        slider.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                val seconds = progress + minDelay
                label.text = "关闭延迟：${seconds} 秒"
                if (fromUser) {
                    BlindSpotSettings.setHideDelaySeconds(activity, seconds)
                    CameraServiceCommands.notifySettingsChanged(activity, SettingsCategory.BLIND_SPOT)
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar) = Unit
        })
        label.setOnClickListener {
            val input = EditText(activity).apply {
                inputType = InputType.TYPE_CLASS_NUMBER
                setSingleLine(true)
                setText((slider.progress + minDelay).toString())
                selectAll()
            }
            MaterialAlertDialogBuilder(activity, R.style.Theme_Cam_MaterialAlertDialog)
                .setTitle("关闭延迟（秒）")
                .setView(cards.dialogInputContainer(input))
                .setPositiveButton("确定") { _, _ ->
                    val v = input.text.toString().toIntOrNull() ?: return@setPositiveButton
                    val clamped = v.coerceIn(minDelay, maxDelay)
                    slider.progress = clamped - minDelay
                    label.text = "关闭延迟：${clamped} 秒"
                    BlindSpotSettings.setHideDelaySeconds(activity, clamped)
                    CameraServiceCommands.notifySettingsChanged(activity, SettingsCategory.BLIND_SPOT)
                }
                .setNegativeButton("取消", null)
                .show()
        }
        container.addView(slider, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(40),
        ).apply { topMargin = dp(8) })
        return container
    }

    private fun dp(value: Int): Int = cards.dp(value)

    private companion object {
        const val TAG = "SettingsActivity"
    }
}
