package com.janioofi.minhamoto.domain

import com.janioofi.minhamoto.data.RecordEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VehicleCalculationsTest {
    @Test
    fun parsesBrazilianAndInternationalMoneyFormatsToCents() {
        assertEquals(3590L, VehicleCalculations.parseMoneyCents("35,90"))
        assertEquals(123456L, VehicleCalculations.parseMoneyCents("1.234,56"))
        assertEquals(123456L, VehicleCalculations.parseMoneyCents("1,234.56"))
    }

    @Test
    fun requiresTwoConsecutiveFullTankRecordsForConsumption() {
        val first = fuel(10_000, 8.0)
        assertNull(VehicleCalculations.averageFuelConsumption(listOf(first)))
        assertEquals(50.0, VehicleCalculations.averageFuelConsumption(listOf(first, fuel(10_400, 8.0)))!!, 0.001)
    }

    @Test
    fun includesPartialFillLitersBetweenFullTanks() {
        val entries = listOf(
            fuel(10_000, 8.0),
            fuel(10_200, 3.0, fullTank = false),
            fuel(10_400, 8.0)
        )
        assertEquals(400.0 / 11.0, VehicleCalculations.averageFuelConsumption(entries)!!, 0.001)
    }

    @Test
    fun rejectsConsumptionWhenOdometerGoesBackwards() {
        assertNull(VehicleCalculations.averageFuelConsumption(listOf(fuel(10_000, 8.0), fuel(9_000, 8.0))))
    }

    @Test
    fun costPerKmRequiresAChronologicallyValidOdometerRange() {
        val records = listOf(
            expense("2026-12-10", 10_000),
            expense("2026-12-11", 9_000)
        )
        assertNull(VehicleCalculations.costPerKm(records))
        assertEquals(1.0, VehicleCalculations.costPerKm(listOf(expense("2026-12-10", 10_000), expense("2026-12-11", 10_100)))!!, 0.001)
    }

    private fun fuel(km: Int, liters: Double, fullTank: Boolean = true) = RecordEntity(
        vehicleId = "vehicle",
        type = "FUEL",
        category = "Combustível",
        occurredAt = "2026-12-12",
        odometerKm = km,
        amountCents = 5000,
        description = "Abastecimento",
        liters = liters,
        fullTank = fullTank
    )

    private fun expense(date: String, km: Int) = RecordEntity(
        vehicleId = "vehicle",
        type = "EXPENSE",
        category = "Outros",
        occurredAt = date,
        odometerKm = km,
        amountCents = 5000,
        description = "Despesa"
    )
}
