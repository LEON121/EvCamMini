package io.github.hyird.evcam.ui.settings

import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import io.github.hyird.evcam.domain.settings.AvoidanceBehaviors
import io.github.hyird.evcam.domain.settings.SettingsCategory
import io.github.hyird.evcam.platform.log.AppLog
import io.github.hyird.evcam.platform.settings.AvoidanceSettings
import io.github.hyird.evcam.service.CameraServiceCommands

class AvoidanceSettingsSection(
    private val activity: SettingsActivity,
    private val cards: SettingsCardFactory,
) {
    fun create(): View {
        val row = cards.cardContainer()
        row.addView(cards.cardTexts(
            "泊车/全景避让",
            "设置立即生效。仅勾选“停止录制”时暂停，避让结束后按当前录制意愿恢复。",
            0,
            useWeight = false
        ))
        row.addView(cards.divider(topMarginDp = 16, bottomMarginDp = 10))
        row.addView(targetsRow())
        row.addView(cards.divider(topMarginDp = 10, bottomMarginDp = 10))
        row.addView(behaviorsRow())
        return row
    }

    private fun targetsRow(): View = labeledHorizontalOptionsRow("App/窗口") {
        AvoidanceSettings.defaultTargets.forEach { target ->
            addView(cards.styleCheckBox(CheckBox(activity).apply {
                text = targetLabel(target)
                isChecked = AvoidanceSettings.isTargetEnabled(activity, target)
                setOnCheckedChangeListener { _, enabled ->
                    AvoidanceSettings.setTargetEnabled(activity, target, enabled)
                    CameraServiceCommands.notifySettingsChanged(activity, SettingsCategory.AVOIDANCE)
                    AppLog.i("SettingsActivity", "avoidance target changed ${target.value}=$enabled")
                }
            }), LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                rightMargin = cards.dp(20)
            })
        }
    }

    private fun behaviorsRow(): View = labeledHorizontalOptionsRow("避让行为") {
        addView(compactSwitch("退出前台", AvoidanceBehaviors.EXIT_FOREGROUND))
        addView(compactSwitch("停止录制", AvoidanceBehaviors.STOP_RECORDING))
        addView(compactSwitch("补盲避让", AvoidanceBehaviors.HIDE_BLIND_SPOT))
    }

    private fun labeledHorizontalOptionsRow(label: String, buildOptions: LinearLayout.() -> Unit): View {
        val line = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, cards.dp(4), 0, cards.dp(4))
        }
        line.addView(cards.bodyLabel(label, bold = true).apply {
            maxLines = 1
        }, LinearLayout.LayoutParams(cards.dp(116), ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            rightMargin = cards.dp(16)
        })
        val options = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            buildOptions()
        }
        line.addView(HorizontalScrollView(activity).apply {
            isHorizontalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            addView(options)
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        return line
    }

    private fun compactSwitch(label: String, behavior: Int): View {
        val option = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, cards.dp(24), 0)
        }
        option.addView(cards.bodyLabel(label), LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            rightMargin = cards.dp(12)
        })
        val switch = cards.settingSwitch(AvoidanceSettings.isBehaviorEnabled(activity, behavior)) { enabled ->
            AvoidanceSettings.setBehaviorEnabled(activity, behavior, enabled)
            CameraServiceCommands.notifySettingsChanged(activity, SettingsCategory.AVOIDANCE)
            AppLog.i("SettingsActivity", "avoidance behavior changed $label=$enabled mask=${AvoidanceSettings.behaviorMask(activity)}")
        }
        option.addView(switch)
        return option
    }

    private fun targetLabel(target: AvoidanceSettings.AvoidanceTarget): String = when (target.label) {
        "全景全屏" -> "全景全屏"
        "全景小窗" -> "全景小窗"
        "泊车窗口" -> "泊车窗口"
        "记忆泊车" -> "记忆泊车"
        else -> target.label
    }
}
