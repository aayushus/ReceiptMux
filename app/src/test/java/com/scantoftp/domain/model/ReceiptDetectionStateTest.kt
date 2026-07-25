package com.scantoftp.domain.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReceiptDetectionStateTest {

    @Test
    fun `readyToCapture is true when all conditions are met`() {
        val state = ReceiptDetectionState(
            detected = true,
            focusLocked = true,
            exposureStable = true,
            deviceStill = true
        )
        assertTrue(state.readyToCapture)
    }

    @Test
    fun `readyToCapture is false when detected is false`() {
        val state = ReceiptDetectionState(
            detected = false,
            focusLocked = true,
            exposureStable = true,
            deviceStill = true
        )
        assertFalse(state.readyToCapture)
    }

    @Test
    fun `readyToCapture is false when focusLocked is false`() {
        val state = ReceiptDetectionState(
            detected = true,
            focusLocked = false,
            exposureStable = true,
            deviceStill = true
        )
        assertFalse(state.readyToCapture)
    }

    @Test
    fun `readyToCapture is false when exposureStable is false`() {
        val state = ReceiptDetectionState(
            detected = true,
            focusLocked = true,
            exposureStable = false,
            deviceStill = true
        )
        assertFalse(state.readyToCapture)
    }

    @Test
    fun `readyToCapture is false when deviceStill is false`() {
        val state = ReceiptDetectionState(
            detected = true,
            focusLocked = true,
            exposureStable = true,
            deviceStill = false
        )
        assertFalse(state.readyToCapture)
    }

    @Test
    fun `geometryWarning is true when detected and skew is greater than 15`() {
        val state = ReceiptDetectionState(
            detected = true,
            geometrySkew = 15.1f
        )
        assertTrue(state.geometryWarning)
    }

    @Test
    fun `geometryWarning is false when detected and skew is exactly 15`() {
        val state = ReceiptDetectionState(
            detected = true,
            geometrySkew = 15.0f
        )
        assertFalse(state.geometryWarning)
    }

    @Test
    fun `geometryWarning is false when detected and skew is less than 15`() {
        val state = ReceiptDetectionState(
            detected = true,
            geometrySkew = 14.9f
        )
        assertFalse(state.geometryWarning)
    }

    @Test
    fun `geometryWarning is false when not detected even if skew is greater than 15`() {
        val state = ReceiptDetectionState(
            detected = false,
            geometrySkew = 15.1f
        )
        assertFalse(state.geometryWarning)
    }
}
