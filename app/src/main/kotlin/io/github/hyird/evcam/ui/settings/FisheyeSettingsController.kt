package io.github.hyird.evcam.ui.settings

import io.github.hyird.evcam.domain.camera.CAMERA_SLOT_COUNT
import io.github.hyird.evcam.domain.settings.FisheyeParams
import io.github.hyird.evcam.platform.settings.FisheyeSettings
import io.github.hyird.evcam.service.CameraServiceCommands

internal class FisheyeSettingsController(
    private val activity: SettingsActivity,
) {
    val previewIndices: IntRange = 0 until CAMERA_SLOT_COUNT
    val blindSpotIndices: IntArray = intArrayOf(LEFT_INDEX, RIGHT_INDEX)

    fun isPreviewEnabled(): Boolean = FisheyeSettings.isEnabled(activity)

    fun isBlindSpotEnabled(): Boolean = FisheyeSettings.isBlindSpotEnabled(activity)

    fun setPreviewEnabled(enabled: Boolean) {
        FisheyeSettings.setEnabled(activity, enabled)
    }

    fun setBlindSpotEnabled(enabled: Boolean) {
        FisheyeSettings.setBlindSpotEnabled(activity, enabled)
    }

    fun previewParams(index: Int): FisheyeParams = FisheyeSettings.paramsForIndex(activity, index)

    fun blindSpotParams(index: Int): FisheyeParams = FisheyeSettings.blindSpotParamsForIndex(activity, index)

    fun savePreviewParams(index: Int, params: FisheyeParams) {
        FisheyeSettings.setParams(activity, index, params)
    }

    fun saveBlindSpotParams(index: Int, params: FisheyeParams) {
        FisheyeSettings.setBlindSpotParams(activity, index, params)
    }

    fun resetPreviewParams() {
        FisheyeSettings.resetAllParams(activity)
    }

    fun importPreviewAvm960Params() {
        FisheyeSettings.applyAvm960Params(activity)
    }

    fun resetBlindSpotParams() {
        FisheyeSettings.resetBlindSpotParams(activity)
    }

    fun importBlindSpotAvm960Params() {
        FisheyeSettings.applyBlindSpotAvm960Params(activity)
    }

    fun showPreview(index: Int) {
        CameraServiceCommands.showFisheyePreview(activity, index)
    }

    fun showBlindSpotPreview(index: Int) {
        CameraServiceCommands.showBlindSpotPreview(activity, blindSpotSideForIndex(index))
    }

    fun previewSubtitle(): String {
        return "调整后，主预览和录像从下一帧起应用鱼眼矫正。\n" +
            summary(previewIndices.map(::previewParams))
    }

    fun blindSpotSubtitle(): String {
        val enabled = if (isBlindSpotEnabled()) "开" else "关"
        return "补盲画面先做鱼眼矫正，再做画面矫正。调整后从下一帧起同步到副屏。\n" +
            "$enabled；${summary(previewIndices.map(::blindSpotParams))}"
    }

    private fun summary(params: List<FisheyeParams>): String = params.joinToString("；") { param ->
        "${param.label}:k1=${param.k1},k2=${param.k2},k3=${param.k3},k4=${param.k4}," +
            "zoom=${param.zoom},center=${param.centerX}/${param.centerY},fx=${param.fx},fy=${param.fy}," +
            "size=${param.sourceWidth}x${param.sourceHeight}"
    }

    private fun blindSpotSideForIndex(index: Int): String = if (index == RIGHT_INDEX) "right" else "left"

    private companion object {
        private const val LEFT_INDEX = 2
        private const val RIGHT_INDEX = 3
    }
}
