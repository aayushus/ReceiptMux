package com.scantoftp.ui.camera

import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Test

class ReceiptFrameAnalyzerTest {

    @Test
    fun `calculateIntersectionOverUnion returns 1 for identical rects`() {
        val rect = Rect(0f, 0f, 100f, 100f)
        val iou = ReceiptFrameAnalyzer.calculateIntersectionOverUnion(rect, rect)
        assertEquals(1.0f, iou, 0.001f)
    }

    @Test
    fun `calculateIntersectionOverUnion returns 0 for disjoint rects`() {
        val rect1 = Rect(0f, 0f, 100f, 100f)
        val rect2 = Rect(100f, 100f, 200f, 200f)
        val iou = ReceiptFrameAnalyzer.calculateIntersectionOverUnion(rect1, rect2)
        assertEquals(0.0f, iou, 0.001f)
    }

    @Test
    fun `calculateIntersectionOverUnion returns correct value for partially overlapping rects`() {
        // Area 1 = 10x10 = 100
        val rect1 = Rect(0f, 0f, 10f, 10f)
        // Area 2 = 10x10 = 100
        val rect2 = Rect(5f, 5f, 15f, 15f)
        // Intersection = 5x5 = 25
        // Union = 100 + 100 - 25 = 175
        // IoU = 25 / 175 = 1/7 ~= 0.142857
        val iou = ReceiptFrameAnalyzer.calculateIntersectionOverUnion(rect1, rect2)
        assertEquals(1f / 7f, iou, 0.001f)
    }

    @Test
    fun `calculateIntersectionOverUnion returns 0 for zero-area rects`() {
        val rect1 = Rect(0f, 0f, 0f, 0f)
        val rect2 = Rect(0f, 0f, 0f, 0f)
        val iou = ReceiptFrameAnalyzer.calculateIntersectionOverUnion(rect1, rect2)
        assertEquals(0.0f, iou, 0.001f)
    }

    @Test
    fun `centerShift returns 0 for identical rects`() {
        val rect = Rect(0f, 0f, 100f, 100f)
        val shift = ReceiptFrameAnalyzer.centerShift(rect, rect)
        assertEquals(0.0f, shift, 0.001f)
    }

    @Test
    fun `centerShift calculates shift strictly along X axis`() {
        val rect1 = Rect(0f, 0f, 10f, 10f) // center: 5, 5
        val rect2 = Rect(10f, 0f, 20f, 10f) // center: 15, 5
        val shift = ReceiptFrameAnalyzer.centerShift(rect1, rect2)
        // |5 - 15| + |5 - 5| = 10
        assertEquals(10.0f, shift, 0.001f)
    }

    @Test
    fun `centerShift calculates shift strictly along Y axis`() {
        val rect1 = Rect(0f, 0f, 10f, 10f) // center: 5, 5
        val rect2 = Rect(0f, 10f, 10f, 20f) // center: 5, 15
        val shift = ReceiptFrameAnalyzer.centerShift(rect1, rect2)
        // |5 - 5| + |5 - 15| = 10
        assertEquals(10.0f, shift, 0.001f)
    }

    @Test
    fun `centerShift calculates diagonal shift`() {
        val rect1 = Rect(0f, 0f, 10f, 10f) // center: 5, 5
        val rect2 = Rect(10f, 10f, 20f, 20f) // center: 15, 15
        val shift = ReceiptFrameAnalyzer.centerShift(rect1, rect2)
        // |5 - 15| + |5 - 15| = 10 + 10 = 20
        assertEquals(20.0f, shift, 0.001f)
    }
}
