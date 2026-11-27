package com.stringsAttached.flashlight

import com.stringsAttached.flashlight.controller.FlashlightController
import com.stringsAttached.flashlight.controller.TorchMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FlashlightControllerTest {

    @Test
    fun testInitialState() {
        val state = FlashlightController.state.value
        assertFalse("Torch should initially be OFF", state.isTorchOn)
        assertEquals("Default mode should be TORCH", TorchMode.TORCH, state.mode)
        assertEquals("Default strobe frequency should be 5 Hz", 5, state.strobeFrequencyHz)
        assertEquals("Default timer should be 0", 0, state.timerMinutes)
        assertTrue("Haptic should be enabled by default", state.isHapticEnabled)
    }

    @Test
    fun testScreenColorAndBrightnessUpdate() {
        val testColor = 0xFF80DEEA
        FlashlightController.setScreenColor(testColor)
        assertEquals(testColor, FlashlightController.state.value.screenColorHex)

        FlashlightController.setScreenBrightness(0.75f)
        assertEquals(0.75f, FlashlightController.state.value.screenBrightness, 0.01f)
    }

    @Test
    fun testScreenBrightnessClamping() {
        FlashlightController.setScreenBrightness(1.5f)
        assertEquals(1.0f, FlashlightController.state.value.screenBrightness, 0.01f)

        FlashlightController.setScreenBrightness(-0.5f)
        assertEquals(0.1f, FlashlightController.state.value.screenBrightness, 0.01f)
    }

    @Test
    fun testHapticToggle() {
        val initial = FlashlightController.state.value.isHapticEnabled
        FlashlightController.toggleHaptic()
        assertEquals(!initial, FlashlightController.state.value.isHapticEnabled)

        // Reset back
        FlashlightController.toggleHaptic()
        assertEquals(initial, FlashlightController.state.value.isHapticEnabled)
    }
}
