package com.gymhelper.app.util

import com.gymhelper.app.settings.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WeightUnitsTest {

    @Test
    fun `kilograms pass through unchanged`() {
        assertEquals(62.5, WeightUnits.parseToKg("62.5", WeightUnit.KG)!!, 1e-9)
        assertEquals("62.5", WeightUnits.format(62.5, WeightUnit.KG))
        assertEquals("kg", WeightUnits.label(WeightUnit.KG))
    }

    @Test
    fun `pounds are stored as kilograms`() {
        assertEquals(61.2349, WeightUnits.parseToKg("135", WeightUnit.LB)!!, 1e-4)
        assertEquals(WeightUnits.KG_PER_LB, WeightUnits.toKg(1.0, WeightUnit.LB), 1e-12)
    }

    @Test
    fun `typed pounds come back as the same pounds`() {
        listOf("135", "45", "2.5", "225", "97.5").forEach { typed ->
            val kg = WeightUnits.parseToKg(typed, WeightUnit.LB)!!
            assertEquals(typed, WeightUnits.format(kg, WeightUnit.LB))
        }
    }

    @Test
    fun `kilograms shown in pounds are rounded to one decimal`() {
        assertEquals("132.3", WeightUnits.format(60.0, WeightUnit.LB))
        assertEquals("220.5", WeightUnits.format(100.0, WeightUnit.LB))
    }

    @Test
    fun `comma is accepted and bad input rejected`() {
        assertEquals(62.5, WeightUnits.parseToKg(" 62,5 ", WeightUnit.KG)!!, 1e-9)
        assertNull(WeightUnits.parseToKg("", WeightUnit.KG))
        assertNull(WeightUnits.parseToKg("abc", WeightUnit.KG))
        assertNull(WeightUnits.parseToKg("-5", WeightUnit.LB))
        assertNull(WeightUnits.parseToKg("NaN", WeightUnit.KG))
    }

    @Test
    fun `steps are 2,5 kg or 5 lb`() {
        assertEquals(2.5, WeightUnits.step(WeightUnit.KG), 0.0)
        assertEquals(5.0, WeightUnits.step(WeightUnit.LB), 0.0)
    }

    @Test
    fun `input text is empty without a weight`() {
        assertEquals("", WeightUnits.inputText(null, WeightUnit.LB))
        assertEquals("90", WeightUnits.inputText(90.0, WeightUnit.KG))
    }

    @Test
    fun `deltas are converted and signed`() {
        assertEquals("+2.5", WeightUnits.formatDelta(2.5, WeightUnit.KG))
        assertEquals("+5", WeightUnits.formatDelta(WeightUnits.toKg(5.0, WeightUnit.LB), WeightUnit.LB))
        assertEquals("−11", WeightUnits.formatDelta(-5.0, WeightUnit.LB))
        assertEquals("±0", WeightUnits.formatDelta(0.0001, WeightUnit.LB))
    }
}
