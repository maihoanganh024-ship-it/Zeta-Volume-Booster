package com.volumebooster.app.ui.main

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.volumebooster.app.audio.BoosterState
import com.volumebooster.app.audio.SystemVolumeState
import com.volumebooster.app.ui.theme.VolumeBoosterTheme
import org.junit.Rule
import org.junit.Test

class MainScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun boosterHeaderAndControls_areDisplayed() {
        composeTestRule.setContent {
            VolumeBoosterTheme {
                VolumeBoosterContent(
                    boosterState = BoosterState(isEnabled = true, boostPercent = 50, isServiceRunning = true),
                    volumeState = SystemVolumeState(currentStep = 10, maxStep = 15, percent = 67),
                    onToggleBoost = {},
                    onPresetSelected = {},
                    onBoostSliderChanged = {},
                    onSystemVolumeChanged = {},
                    onToggleMute = {},
                    onOpenLimitSettings = {},
                )
            }
        }

        composeTestRule.onNodeWithText("Zeta Volume Booster").assertExists()
        composeTestRule.onNodeWithText("150%").assertExists()
        composeTestRule.onNodeWithText("Đang chạy nền toàn hệ thống").assertExists()
    }
}
