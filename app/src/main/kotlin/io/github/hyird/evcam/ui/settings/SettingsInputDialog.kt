package io.github.hyird.evcam.ui.settings

import android.text.InputType
import android.widget.EditText
import androidx.appcompat.app.AlertDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import io.github.hyird.evcam.R

/** [onSubmit] 返回错误时保留弹窗，方便修改。 */
internal fun SettingsActivity.showInputDialog(
    title: String,
    value: String,
    inputType: Int = InputType.TYPE_CLASS_NUMBER,
    message: String? = null,
    hint: String? = null,
    confirmText: String = "确定",
    onSubmit: (String) -> String?,
): AlertDialog {
    val builder = MaterialAlertDialogBuilder(this, R.style.Theme_Cam_MaterialAlertDialog)
    val input = EditText(builder.context).apply {
        this.inputType = inputType
        this.hint = hint
        setSingleLine(true)
        setText(value)
        if (inputType and InputType.TYPE_MASK_CLASS == InputType.TYPE_CLASS_NUMBER) selectAll()
    }
    val dialog = builder
        .setTitle(title)
        .setMessage(message)
        .setView(cards.dialogInputContainer(input))
        .setPositiveButton(confirmText, null)
        .setNegativeButton("取消", null)
        .show()
    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
        val error = onSubmit(input.text.toString().trim())
        if (error == null) {
            dialog.dismiss()
        } else {
            input.error = error
            input.requestFocus()
        }
    }
    return dialog
}
