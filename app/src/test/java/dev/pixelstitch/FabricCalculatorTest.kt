package dev.pixelstitch

import org.junit.Assert.assertEquals
import org.junit.Test

class FabricCalculatorTest {
    @Test
    fun calculatesInchesAndCentimetersWithSeamAllowance() {
        val inches = calculateFabricSize(140, 100, 14.0, 2.0, FabricUnit.INCHES)
        assertEquals(14.0, inches.width, 0.001)
        assertEquals(11.142857, inches.height, 0.001)

        val centimeters = calculateFabricSize(140, 100, 14.0, 2.0, FabricUnit.CENTIMETERS)
        assertEquals(35.56, centimeters.width, 0.001)
        assertEquals(28.302857, centimeters.height, 0.001)
    }

    @Test
    fun rejectsInvalidFabricSettings() {
        try {
            calculateFabricSize(10, 10, 0.0, 1.0, FabricUnit.INCHES)
            throw AssertionError("Expected invalid fabric count to be rejected")
        } catch (_: IllegalArgumentException) {
            // Expected.
        }
    }
}
