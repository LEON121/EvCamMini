package io.github.hyird.evcam.ui.settings

import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.CheckedTextView
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import androidx.core.content.ContextCompat
import io.github.hyird.evcam.R

class SettingsCardFactory(private val activity: SettingsActivity) {
    companion object {
        const val TEXT_SIZE_PAGE_TITLE = 28f
        const val TEXT_SIZE_TITLE = 22f
        const val TEXT_SIZE_BODY = 18f
        const val TEXT_SIZE_META = 15f
    }

    fun sectionHeader(title: String, first: Boolean = false): TextView = TextView(activity).apply {
        text = title
        textSize = TEXT_SIZE_META
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        includeFontPadding = false
        setTextColor(ContextCompat.getColor(activity, R.color.settings_title_secondary))
        setPadding(dp(4), dp(if (first) 8 else 24), dp(4), dp(12))
    }

    fun divider(topMarginDp: Int = 14, bottomMarginDp: Int = 14): View = View(activity).apply {
        setBackgroundColor(ContextCompat.getColor(activity, R.color.surface_divider))
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)).apply {
            topMargin = dp(topMarginDp)
            bottomMargin = dp(bottomMarginDp)
        }
    }

    fun cardContainer(bottomMarginDp: Int = 14): LinearLayout = LinearLayout(activity).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(28), dp(22), dp(28), dp(22))
        background = ContextCompat.getDrawable(activity, R.drawable.settings_card_bg)
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(bottomMarginDp.coerceAtLeast(10))
        }
    }

    fun inlineRow(onClick: (() -> Unit)? = null): LinearLayout = LinearLayout(activity).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        if (onClick != null) {
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
        }
    }

    fun cardTexts(
        title: String,
        subtitle: String,
        subtitleEndPaddingDp: Int = 20,
        useWeight: Boolean = true,
    ): LinearLayout = LinearLayout(activity).apply {
        orientation = LinearLayout.VERTICAL
        layoutParams = if (useWeight) {
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        } else {
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        addView(TextView(activity).apply {
            text = title
            textSize = TEXT_SIZE_TITLE
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            includeFontPadding = false
            setTextColor(ContextCompat.getColor(activity, R.color.settings_title_primary))
        })
        if (subtitle.isNotEmpty()) {
            addView(TextView(activity).apply {
                text = subtitle
                textSize = TEXT_SIZE_META
                includeFontPadding = false
                setLineSpacing(dp(4).toFloat(), 1.0f)
                setPadding(0, dp(6), dp(subtitleEndPaddingDp), 0)
                setTextColor(ContextCompat.getColor(activity, R.color.settings_title_secondary))
            })
        }
    }

    fun bodyLabel(text: String, bold: Boolean = false): TextView = TextView(activity).apply {
        this.text = text
        textSize = TEXT_SIZE_BODY
        typeface = Typeface.create(if (bold) "sans-serif-medium" else "sans-serif", Typeface.NORMAL)
        includeFontPadding = false
        setTextColor(ContextCompat.getColor(activity, R.color.settings_title_primary))
    }

    fun metaLabel(text: String): TextView = TextView(activity).apply {
        this.text = text
        textSize = TEXT_SIZE_META
        includeFontPadding = false
        setLineSpacing(dp(4).toFloat(), 1.0f)
        setTextColor(ContextCompat.getColor(activity, R.color.settings_title_secondary))
    }

    fun cardRow(bottomMarginDp: Int = 14, onClick: (() -> Unit)? = null): LinearLayout = LinearLayout(activity).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(28), dp(22), dp(28), dp(22))
        background = ContextCompat.getDrawable(activity, R.drawable.settings_card_bg)
        minimumHeight = dp(96)
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(bottomMarginDp)
        }
        if (onClick != null) {
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
        }
    }

    fun switchRow(enabled: Boolean = true, onClick: (() -> Unit)? = null): LinearLayout = LinearLayout(activity).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(0, dp(10), 0, dp(10))
        isClickable = enabled && onClick != null
        isFocusable = enabled && onClick != null
        if (onClick != null) setOnClickListener { if (enabled) onClick() }
    }

    fun entryCard(title: String, subtitle: String, buttonText: String?, onClick: (() -> Unit)?): View {
        val row = cardRow(onClick = onClick)
        row.addView(cardTexts(title, subtitle, 20))
        if (buttonText != null && onClick != null) {
            row.addView(actionButton(buttonText, onClick, minWidthDp = 128, minHeightDp = 56))
        }
        return row
    }

    fun actionButton(
        text: String,
        onClick: () -> Unit,
        minWidthDp: Int = 128,
        minHeightDp: Int = 56,
        primary: Boolean = false,
    ): TextView = TextView(activity).apply {
        this.text = text
        textSize = TEXT_SIZE_BODY
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        gravity = Gravity.CENTER
        includeFontPadding = false
        minWidth = dp(minWidthDp)
        minHeight = dp(minHeightDp)
        setPadding(dp(22), dp(12), dp(22), dp(12))
        setTextColor(
            ContextCompat.getColor(
                activity,
                if (primary) R.color.settings_primary_button_text else R.color.settings_button_text,
            )
        )
        background = ContextCompat.getDrawable(
            activity,
            if (primary) R.drawable.settings_primary_action_bg else R.drawable.settings_action_bg,
        )
        isClickable = true
        isFocusable = true
        setOnClickListener { onClick() }
    }

    fun backButton(onClick: () -> Unit): ImageView = ImageView(activity).apply {
        contentDescription = "返回"
        setImageResource(R.drawable.settings_icon_back)
        scaleType = ImageView.ScaleType.CENTER
        background = ContextCompat.getDrawable(activity, R.drawable.settings_back_button_bg)
        isClickable = true
        isFocusable = true
        layoutParams = LinearLayout.LayoutParams(dp(56), dp(56))
        setOnClickListener { onClick() }
    }

    fun switchCard(
        title: String,
        subtitle: String,
        checked: Boolean,
        enabled: Boolean = true,
        onCheckedChange: (Boolean) -> Unit,
    ): View {
        val row = cardRow().apply {
            alpha = if (enabled) 1f else 0.5f
        }
        val texts = cardTexts(title, subtitle)
        val switch = settingSwitch(checked, enabled, onCheckedChange)
        row.addView(texts)
        row.addView(switch)
        if (enabled) {
            row.isClickable = true
            row.isFocusable = true
            row.setOnClickListener { switch.performClick() }
        }
        return row
    }

    fun settingSwitch(
        checked: Boolean,
        enabled: Boolean = true,
        onCheckedChange: (Boolean) -> Unit,
    ): CheckedTextView = CheckedTextView(activity).apply {
        isChecked = checked
        isEnabled = enabled
        minWidth = dp(76)
        minHeight = dp(42)
        background = ContextCompat.getDrawable(activity, R.drawable.settings_switch_selector)
        isClickable = true
        isFocusable = true
        alpha = if (enabled) 1f else 0.45f
        setOnClickListener {
            if (!isEnabled) return@setOnClickListener
            isChecked = !isChecked
            onCheckedChange(isChecked)
        }
    }

    fun styleCheckBox(checkBox: CheckBox): CheckBox = checkBox.apply {
        textSize = TEXT_SIZE_BODY
        typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        includeFontPadding = false
        minHeight = dp(48)
        minWidth = dp(48)
        buttonDrawable = ContextCompat.getDrawable(activity, R.drawable.settings_checkbox_selector)
        setCompoundDrawablePadding(dp(10))
        setTextColor(ContextCompat.getColor(activity, R.color.settings_title_primary))
        setPadding(dp(2), dp(8), dp(16), dp(8))
    }

    fun styleSlider(seekBar: SeekBar): SeekBar = seekBar.apply {
        minHeight = dp(40)
        maxHeight = dp(40)
        progressDrawable = ContextCompat.getDrawable(activity, R.drawable.settings_slider_progress)
        thumb = ContextCompat.getDrawable(activity, R.drawable.settings_slider_thumb)
        splitTrack = false
        thumbOffset = dp(13)
        setPadding(dp(14), 0, dp(14), 0)
    }

    fun dialogInputContainer(editText: EditText): View = FrameLayout(activity).apply {
        setPadding(dp(24), dp(12), dp(24), dp(4))
        editText.apply {
            textSize = TEXT_SIZE_BODY
            fontFeatureSettings = "tnum"
            setTextColor(ContextCompat.getColor(activity, R.color.settings_title_primary))
            setHintTextColor(ContextCompat.getColor(activity, R.color.text_hint))
            background = ContextCompat.getDrawable(activity, R.drawable.settings_field_bg)
            setPadding(dp(16), dp(14), dp(16), dp(14))
        }
        addView(editText, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
    }

    fun header(title: String, onBackClick: () -> Unit): View = LinearLayout(activity).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(0, dp(16), 0, dp(16))
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(88))

        addView(backButton(onBackClick))
        addView(TextView(activity).apply {
            text = title
            textSize = TEXT_SIZE_PAGE_TITLE
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            includeFontPadding = false
            setPadding(dp(20), 0, 0, 0)
            setTextColor(ContextCompat.getColor(activity, R.color.settings_title_primary))
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
    }

    fun styleFieldText(view: TextView, dropdown: Boolean) = view.apply {
        textSize = TEXT_SIZE_BODY
        gravity = Gravity.CENTER_VERTICAL or Gravity.START
        includeFontPadding = false
        setTextColor(ContextCompat.getColor(activity, R.color.settings_title_primary))
        setBackgroundResource(R.drawable.settings_field_bg)
        setPadding(dp(16), dp(12), dp(16), dp(12))
        if (dropdown) elevation = 0f
    }

    fun styleSpinnerText(view: TextView, dropdown: Boolean) = view.apply {
        textSize = TEXT_SIZE_BODY
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        includeFontPadding = false
        gravity = Gravity.CENTER_VERTICAL or Gravity.START
        setTextColor(ContextCompat.getColor(activity, R.color.settings_title_primary))
        if (dropdown) {
            setBackgroundResource(R.drawable.settings_spinner_dropdown_item_bg)
            setPadding(dp(18), dp(14), dp(18), dp(14))
        } else {
            setBackgroundResource(R.drawable.settings_spinner_bg)
            setPadding(dp(18), dp(16), dp(54), dp(16))
        }
    }

    fun dropdownField(
        labels: List<String>,
        selectedIndex: Int,
        onSelected: (Int) -> Unit,
        canSelect: ((Int) -> Boolean)? = null,
        widthDp: Int? = null,
    ): View = DropdownFieldView(labels, selectedIndex, onSelected, canSelect).apply {
        layoutParams = if (widthDp == null) {
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        } else {
            LinearLayout.LayoutParams(dp(widthDp), ViewGroup.LayoutParams.WRAP_CONTENT)
        }
    }

    private inner class DropdownFieldView(
        private val labels: List<String>,
        selectedIndex: Int,
        private val onSelected: (Int) -> Unit,
        private val canSelect: ((Int) -> Boolean)?,
    ) : LinearLayout(activity) {
        private val labelView = TextView(activity)
        private val chevronView = ImageView(activity)
        private var currentIndex = selectedIndex.coerceIn(0, labels.lastIndex.coerceAtLeast(0))

        init {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dp(56)
            background = ContextCompat.getDrawable(activity, R.drawable.settings_field_bg)
            isClickable = true
            isFocusable = true
            setPadding(dp(18), dp(12), dp(14), dp(12))

            labelView.apply {
                textSize = TEXT_SIZE_BODY
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                fontFeatureSettings = "tnum"
                includeFontPadding = false
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
                setTextColor(ContextCompat.getColor(activity, R.color.settings_title_primary))
            }
            addView(labelView, LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

            chevronView.apply {
                setImageResource(R.drawable.ic_expand_more)
                imageTintList = ContextCompat.getColorStateList(activity, R.color.settings_spinner_chevron)
                scaleType = ImageView.ScaleType.CENTER
            }
            addView(chevronView, LayoutParams(dp(20), dp(20)).apply { marginStart = dp(10) })

            updateSelection(currentIndex, notify = false)
            setOnClickListener { showPopup() }
        }

        private fun updateSelection(index: Int, notify: Boolean = true) {
            if (labels.isEmpty()) return
            currentIndex = index.coerceIn(0, labels.lastIndex)
            labelView.text = labels[currentIndex]
            if (notify) onSelected(currentIndex)
        }

        private fun showPopup() {
            if (labels.isEmpty()) return
            val popup = PopupWindow(width, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                isFocusable = true
                isOutsideTouchable = true
                setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
                elevation = dp(8).toFloat()
            }
            val content = buildPopupContent(popup::dismiss)
            popup.contentView = content
            content.measure(
                View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(popup.getMaxAvailableHeight(this), View.MeasureSpec.AT_MOST)
            )
            popup.height = content.measuredHeight
            popup.showAsDropDown(this)
        }

        private fun buildPopupContent(dismissPopup: () -> Unit): View {
            val root = FrameLayout(activity).apply {
                setPadding(0, dp(6), 0, dp(6))
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
            }
            val card = LinearLayout(activity).apply {
                orientation = VERTICAL
                setPadding(dp(8), dp(8), dp(8), dp(8))
                background = ContextCompat.getDrawable(activity, R.drawable.settings_dropdown_popup_bg)
            }
            val scroll = ScrollView(activity).apply {
                isFillViewport = true
                overScrollMode = OVER_SCROLL_NEVER
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
            }
            val container = LinearLayout(activity).apply { orientation = VERTICAL }

            labels.forEachIndexed { index, text ->
                val selected = index == currentIndex
                val row = LinearLayout(activity).apply {
                    orientation = HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    minimumHeight = dp(56)
                    isClickable = true
                    isFocusable = true
                    setPadding(dp(16), dp(12), dp(16), dp(12))
                    background = ContextCompat.getDrawable(
                        activity,
                        if (selected) R.drawable.settings_dropdown_row_selected_bg else R.drawable.settings_dropdown_row_bg
                    )
                }

                val textView = TextView(activity).apply {
                    this.text = text
                    textSize = TEXT_SIZE_BODY
                    typeface = Typeface.create(if (selected) "sans-serif-medium" else "sans-serif", Typeface.NORMAL)
                    fontFeatureSettings = "tnum"
                    includeFontPadding = false
                    maxLines = 2
                    ellipsize = android.text.TextUtils.TruncateAt.END
                    setTextColor(
                        ContextCompat.getColor(
                            activity,
                            if (selected) R.color.settings_accent else R.color.settings_title_primary,
                        )
                    )
                }
                row.addView(textView, LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

                val selectedDot = View(activity).apply {
                    background = ContextCompat.getDrawable(activity, R.drawable.settings_dropdown_selected_dot_bg)
                    alpha = if (selected) 1f else 0f
                }
                row.addView(selectedDot, LayoutParams(dp(8), dp(8)).apply { marginStart = dp(12) })

                row.setOnClickListener {
                    if (index == currentIndex) {
                        dismissPopup()
                        return@setOnClickListener
                    }
                    val accepted = canSelect?.invoke(index) ?: true
                    if (!accepted) return@setOnClickListener
                    updateSelection(index)
                    dismissPopup()
                }

                container.addView(row, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
                if (index != labels.lastIndex) {
                    container.addView(View(activity).apply {
                        setBackgroundColor(ContextCompat.getColor(activity, R.color.surface_divider))
                        alpha = 0.5f
                    }, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)).apply {
                        marginStart = dp(12)
                        marginEnd = dp(12)
                    })
                }
            }

            scroll.addView(container, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            card.addView(scroll, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            root.addView(card, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            return root
        }
    }

    fun fullScreenParams() = FrameLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.MATCH_PARENT
    )

    fun dp(value: Int): Int = (value * activity.resources.displayMetrics.density + 0.5f).toInt()
}
