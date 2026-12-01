package com.postaltools.tr25.logic

import com.postaltools.tr25.data.TaBill
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class ExcelImportTest {
    @Test fun filledTemplate() {
        val r = javaClass.classLoader!!.getResourceAsStream("filled_July.xlsx").use { ExcelImport.parse(it!!) }
        assertEquals(12, r.journeys.size)                       // example row 4 skipped
        val first = r.journeys[0]
        assertEquals("02-07-2026 06:45", first.depDateTime)
        assertEquals("02-07-2026 09:40", first.arrDateTime)
        assertEquals("Gauribidanur", first.fromPlace)
        assertEquals("Bus - Ordinary", first.modeClass)
        assertEquals("117", first.fare); assertEquals("102", first.distanceKm)
        assertEquals("1.75", r.journeys[1].distanceKm)
        assertEquals("Surprise visit", r.journeys[4].workType)
        assertEquals("Rule 10 – Huthur", r.journeys[6].caseRef)
        assertEquals(3, r.notes.size)
        assertTrue(r.notes["2026-07-09"]!!.startsWith("Applied for 2 days CL"))

        val t = Calculator.compute(TaBill(name = "M", designation = "IP", pay = "47600", headquarters = "Gauribidanur",
            journeys = r.journeys, autoDa = true, daRate = "500", mileageRate = "15", mileageCapKm = "200"))
        assertEquals(5, t.tours.size)
        assertEquals(BigDecimal("2350.00"), t.daTotal)
        assertEquals(BigDecimal("614.00"), t.fare)
        assertEquals(BigDecimal("2490.00"), t.mileage)
    }

    @Test fun timesAndDates() {
        assertEquals("06:45", ExcelImport.time("0.28125"))
        assertEquals("18:30", ExcelImport.time("6:30 PM"))
        assertEquals("09:05", ExcelImport.time("9.05"))
        assertEquals("2026-07-02", ExcelImport.date("46205").toString())
        assertEquals("2026-07-02", ExcelImport.date("02.07.2026").toString())
    }
}
