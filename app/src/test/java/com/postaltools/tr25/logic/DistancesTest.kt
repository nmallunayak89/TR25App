package com.postaltools.tr25.logic

import com.postaltools.tr25.data.JourneyRow
import com.postaltools.tr25.data.TaBill
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DistancesTest {

    @Test fun connectedJourney() {
        assertEquals(11, Distances.km("Gauribidanur", "Ramapura BO"))
        assertEquals(6, Distances.km("Ramapura", "Kurudi B.O."))
        assertEquals(15, Distances.km("Kurudi", "Gauribidanur SO"))
    }

    @Test fun everyPairIsFilledBothWays() {
        val o = Distances.OFFICES
        assertEquals(53, o.size); assertEquals(53, o.map { Distances.norm(it) }.toSet().size)
        for (a in o) for (b in o) if (a != b) {
            val k = Distances.km(a, b)
            assertTrue("$a – $b: $k", k != null && k in 1..80); assertEquals(k, Distances.km(b, a))
        }
    }

    @Test fun spellings() {
        assertEquals(10, Distances.km("gowribidanur s.o", "Hosur"))
        assertEquals(Distances.km("Gauribidanur", "Yidagur"), Distances.km("Gauribidanur Sub Division", "Idagur"))
        assertNull(Distances.km("Gauribidanur", "Bengaluru")); assertNull(Distances.km("Hossur", "Hossur SO"))
        assertNull("two offices have this name", Distances.km("Gauribidanur", "Hampasandra"))
        assertEquals(2, Distances.suggest("Hampas").size); assertTrue(Distances.suggest("Bengaluru").isEmpty())
    }

    @Test fun fillsKeepsAndClears() {
        fun go(o: JourneyRow, f: (JourneyRow) -> JourneyRow) = Distances.onPlaceChange(o, f(o))
        val a = go(JourneyRow(fromPlace = "Gauribidanur")) { it.copy(toPlace = "Hossur") }
        assertEquals("10", a.distanceKm)
        assertEquals("typed km stays", "12", go(a.copy(distanceKm = "12")) { it.copy(toPlace = "Hossur SO") }.distanceKm)
        assertEquals("new office, new km", "11", go(a.copy(distanceKm = "12")) { it.copy(toPlace = "Ramapura") }.distanceKm)
        assertEquals("unknown place clears the map km", "", go(a) { it.copy(toPlace = "Tumakuru") }.distanceKm)
        assertEquals("40", Distances.fillBlank(a.copy(distanceKm = "40")).distanceKm)
        assertEquals("10", Distances.fillBlank(a.copy(distanceKm = "")).distanceKm)
    }

    @Test fun onlyOwnVehicleKmIsClaimed() {
        fun km(mode: String) = Calculator.compute(TaBill(mileageRate = "15",
            journeys = listOf(JourneyRow(fromPlace = "A", toPlace = "B", modeClass = mode, distanceKm = "10")))).km.toInt()
        assertEquals(10, km("Own motor cycle (RMA)")); assertEquals(0, km("Bus - Ordinary")); assertEquals(0, km("Departmental vehicle"))
    }
}
