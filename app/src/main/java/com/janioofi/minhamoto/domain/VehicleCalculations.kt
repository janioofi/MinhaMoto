package com.janioofi.minhamoto.domain

import com.janioofi.minhamoto.data.RecordEntity
import java.math.BigDecimal
import java.math.RoundingMode

object VehicleCalculations {
    fun parseMoneyCents(value: String): Long? = runCatching {
        val raw = value.trim().replace("R$", "").replace(" ", "")
        val normalized = when {
            raw.contains(',') && raw.contains('.') ->
                if (raw.lastIndexOf(',') > raw.lastIndexOf('.')) raw.replace(".", "").replace(',', '.')
                else raw.replace(",", "")
            raw.contains(',') -> raw.replace(',', '.')
            else -> raw
        }
        BigDecimal(normalized).setScale(2, RoundingMode.HALF_UP).movePointRight(2).longValueExact()
    }.getOrNull()

    fun averageFuelConsumption(records: List<RecordEntity>): Double? {
        val fuelEntries = records.filter { it.type == "FUEL" && it.liters != null }
            .sortedWith(compareBy<RecordEntity> { it.occurredAt }.thenBy { it.createdAt })
        val fullTankIndices = fuelEntries.indices.filter { fuelEntries[it].fullTank == true }
        if (fullTankIndices.size < 2) return null
        val measures = fullTankIndices.zipWithNext().mapNotNull { (previousIndex, currentIndex) ->
            val previous = fuelEntries[previousIndex]
            val current = fuelEntries[currentIndex]
            val distanceKm = current.odometerKm - previous.odometerKm
            val litersConsumed = fuelEntries.subList(previousIndex + 1, currentIndex + 1).sumOf { it.liters!! }
            if (distanceKm > 0 && litersConsumed > 0) distanceKm / litersConsumed else null
        }
        return measures.takeIf { it.isNotEmpty() }?.average()
    }

    fun costPerKm(records: List<RecordEntity>): Double? {
        val ordered = records.filter { it.deletedAt == null }.sortedBy { it.occurredAt }
        if (ordered.size < 2 || ordered.zipWithNext().any { (previous, current) -> current.odometerKm < previous.odometerKm }) return null
        val distanceKm = ordered.last().odometerKm - ordered.first().odometerKm
        return if (distanceKm > 0) records.filter { it.deletedAt == null }.sumOf { it.amountCents } / 100.0 / distanceKm else null
    }

    fun money(cents: Long): String {
        val amount = BigDecimal(cents).divide(BigDecimal(100)).setScale(2, RoundingMode.HALF_UP)
        return "R$ " + amount.toString().replace('.', ',')
    }
}
