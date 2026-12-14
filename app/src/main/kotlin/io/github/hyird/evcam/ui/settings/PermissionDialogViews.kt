package io.github.hyird.evcam.ui.settings

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.content.ContextCompat
import io.github.hyird.evcam.R

internal data class PermissionLogViews(val container: ScrollView, val text: TextView) {
    fun show() {
        container.visibility = View.VISIBLE
    }

    fun append(message: String) {
        text.append(message + "\n")
        container.post { container.fullScroll(View.FOCUS_DOWN) }
    }
}

internal class PermissionDialogViews(private val context: Context) {
    fun rootScroll(): ScrollView = ScrollView(context).apply {
        isVerticalScrollBarEnabled = false
        overScrollMode = View.OVER_SCROLL_NEVER
        clipToPadding = false
        setPadding(0, 0, 0, dp(32))
        layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
    }

    fun contentColumn(): LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(0, dp(4), 0, dp(8))
    }

    fun permissionRow(
        title: String,
        grantedProvider: () -> Boolean,
        subtitleProvider: () -> String,
        refreshers: MutableList<() -> Unit>,
        buttonText: String = "去授权",
        onClick: () -> Unit,
    ): View {
        val granted = grantedProvider()
        val row = cardRow(title, subtitleProvider(), granted, buttonText, onClick)
        val statusView = (((row as? LinearLayout)?.getChildAt(0) as? LinearLayout)?.getChildAt(1) as? TextView)
        refreshers.add {
            val isGranted = grantedProvider()
            statusView?.text = subtitleProvider()
            statusView?.setTextColor(statusColor(isGranted))
        }
        return row
    }

    fun cardRow(
        title: String,
        subtitle: String,
        granted: Boolean? = null,
        buttonText: String? = null,
        onClick: (() -> Unit)? = null,
    ): View {
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(28), dp(22), dp(28), dp(22))
            background = ContextCompat.getDrawable(context, R.drawable.settings_card_bg)
            minimumHeight = dp(96)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(12)
            }
        }
        val texts = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(20)
            }
        }
        texts.addView(cardTitle(title))
        texts.addView(cardSubtitle(subtitle).apply {
            if (granted != null) setTextColor(statusColor(granted))
        })
        row.addView(texts)
        if (buttonText != null && onClick != null) {
            row.addView(button(buttonText, primary = false).apply {
                minWidth = dp(128)
                setOnClickListener { onClick() }
            })
        }
        return row
    }

    fun verticalCard(): LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(28), dp(22), dp(28), dp(22))
        background = ContextCompat.getDrawable(context, R.drawable.settings_card_bg)
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(14)
        }
    }

    fun button(textValue: String, primary: Boolean = false): Button = Button(context).apply {
        text = textValue
        isAllCaps = false
        textSize = SettingsCardFactory.TEXT_SIZE_BODY
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        includeFontPadding = false
        minHeight = dp(56)
        minimumHeight = dp(56)
        stateListAnimator = null
        setTextColor(
            color(if (primary) R.color.settings_primary_button_text else R.color.settings_button_text)
        )
        background = ContextCompat.getDrawable(
            context,
            if (primary) R.drawable.settings_primary_action_bg else R.drawable.settings_action_bg,
        )
        setPadding(dp(22), dp(12), dp(22), dp(12))
    }

    fun title(textValue: String): TextView = TextView(context).apply {
        text = textValue
        setTextColor(color(R.color.settings_title_primary))
        textSize = SettingsCardFactory.TEXT_SIZE_TITLE
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        includeFontPadding = false
        setPadding(0, 0, 0, dp(12))
    }

    fun description(textValue: String): TextView = TextView(context).apply {
        text = textValue
        setTextColor(color(R.color.settings_title_secondary))
        textSize = SettingsCardFactory.TEXT_SIZE_META
        includeFontPadding = false
        setPadding(dp(4), dp(4), dp(4), dp(16))
    }

    fun sectionTitle(textValue: String): TextView = TextView(context).apply {
        text = textValue
        setTextColor(color(R.color.settings_title_secondary))
        textSize = SettingsCardFactory.TEXT_SIZE_META
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        includeFontPadding = false
        setPadding(dp(4), dp(20), dp(4), dp(12))
    }

    fun cardTitle(textValue: String): TextView = TextView(context).apply {
        text = textValue
        setTextColor(color(R.color.settings_title_primary))
        textSize = SettingsCardFactory.TEXT_SIZE_TITLE
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        includeFontPadding = false
    }

    fun cardSubtitle(textValue: String): TextView = TextView(context).apply {
        text = textValue
        setTextColor(color(R.color.settings_title_secondary))
        textSize = SettingsCardFactory.TEXT_SIZE_META
        includeFontPadding = false
        setLineSpacing(dp(4).toFloat(), 1.0f)
        setPadding(0, dp(6), 0, 0)
    }

    fun logView(): PermissionLogViews {
        val text = TextView(context).apply {
            setTextColor(color(R.color.settings_title_primary))
            textSize = SettingsCardFactory.TEXT_SIZE_META
            typeface = Typeface.MONOSPACE
            setLineSpacing(dp(3).toFloat(), 1.0f)
        }
        val scroll = ScrollView(context).apply {
            visibility = View.GONE
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = ContextCompat.getDrawable(context, R.drawable.settings_field_bg)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(220)).apply {
                topMargin = dp(14)
            }
            addView(text)
        }
        return PermissionLogViews(scroll, text)
    }

    fun cardBackground(): GradientDrawable = GradientDrawable().apply {
        setColor(color(R.color.settings_card_background))
        cornerRadius = dp(16).toFloat()
        setStroke(dp(1), color(R.color.settings_card_stroke))
    }

    private fun statusColor(granted: Boolean): Int =
        color(if (granted) R.color.status_success else R.color.status_warning)

    fun color(resId: Int): Int = ContextCompat.getColor(context, resId)

    fun dp(value: Int): Int = (value * context.resources.displayMetrics.density + 0.5f).toInt()
}
