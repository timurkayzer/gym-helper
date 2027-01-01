package com.gymhelper.app.util

import com.gymhelper.app.settings.WeightUnit
import com.gymhelper.app.weight.formatWeight
import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * Weights are always stored in kilograms. These helpers convert for display and
 * input when the user picks pounds in Settings.
 */
object WeightUnits {
    const val KG_PER_LB = 0.45359237

    fun toDisplay(kg: Double, unit: WeightUnit): Double = when (unit) {
        WeightUnit.KG -> kg
        WeightUnit.LB -> kg / KG_PER_LB
    }

    fun toKg(value: Double, unit: WeightUnit): Double = when (unit) {
        WeightUnit.KG -> value
        WeightUnit.LB -> value * KG_PER_LB
    }

    /** Parses typed text (a comma is accepted as the decimal mark) into kilograms, or null if invalid. */
    fun parseToKg(text: String, unit: WeightUnit): Double? {
        val value = text.trim().replace(',', '.').toDoubleOrNull() ?: return null
        if (value < 0 || value.isNaN() || value.isInfinite()) return null
        return toKg(value, unit)
    }

    /** The −/+ step on the weight stepper, in the display unit. */
    fun step(unit: WeightUnit): Double = when (unit) {
        WeightUnit.KG -> 2.5
        WeightUnit.LB -> 5.0
    }

    /** A weight in the display unit, without the unit: "62.5", "135". */
    fun format(kg: Double, unit: WeightUnit): String = formatWeight(rounded(toDisplay(kg, unit), unit))

    /** Text to pre-fill the weight field with; empty when there is no weight. */
    fun inputText(kg: Double?, unit: WeightUnit): String = kg?.let { format(it, unit) }.orEmpty()

    /** A signed difference in the display unit: "+2.5", "−5". */
    fun formatDelta(kgDelta: Double, unit: WeightUnit): String {
        val value = rounded(toDisplay(kgDelta, unit), unit)
        return formatWeightDelta(if (abs(value) < 1e-9) 0.0 else value)
    }

    fun label(unit: WeightUnit): String = when (unit) {
        WeightUnit.KG -> "kg"
        WeightUnit.LB -> "lb"
    }

    /** Kilograms keep two decimals; pounds are shown to one decimal. */
    private fun rounded(value: Double, unit: WeightUnit): Double {
        val factor = if (unit == WeightUnit.KG) 100.0 else 10.0
        return (value * factor).roundToLong() / factor
    }
}
