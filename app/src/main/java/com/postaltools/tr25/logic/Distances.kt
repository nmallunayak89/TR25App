package com.postaltools.tr25.logic

import com.postaltools.tr25.data.JourneyRow

/**
 * One-way road distances in whole km between the offices of Gauribidanur Sub Division
 * (and Gudibanda SO and its BOs). Works offline.
 *
 * Source: OpenStreetMap roads (OSRM), Dec 2026; places from Google Maps. BO points are mostly the
 * village centre, so the user can always type a different figure.
 */
object Distances {

    /** Names as shown, then other spellings, separated by "|". */
    private const val PLACES = """
Gauribidanur SO|gauribidanur ho
Gauribidanur Bzr SO|gauribidanur bazaar|gauribidanur bazar
Thondebhavi SO
Hossur SO
DN Palya SO|d palya
Manchenahalli SO
Gudibanda SO
Vidurashwatha BO
Bychapura BO
Chandandur BO|chandanadur
Chikkakurugodu BO
Doddakurugodu BO
Gangasandra BO
H. Nagasandra BO
Halaganahalli BO
Hirebidanur BO
Kalludi BO
Melya BO
Yidagur BO|idagur
Alakapura BO
Alipura BO
Bevinahalli BO
Gadare Bommasandra BO|g bommasandra|gedare bommasandra|gadre bommasandra
Gadre BO|gedare
Kallinayakanahalli BO|kallinaikanahalli
Kamaganahalli BO
Pothenahalli BO
Taridalu BO
Haleupparahalli BO|hale upparahalli
Hampasandra BO (Hossur)
Kadalaveni BO
Kenkere BO
Kurudi BO
Ramapura BO
Sonaganahalli BO
Huduguru BO|hudugur
Kadabur BO|kadaburu
Namagondlu BO
Gowdagere BO
Balakuntanahalli BO|balakuntahalli
Bislahalli BO|bisalahalli
Halehalli BO
Jarabandahalli BO
Posettihalli BO|poshettihalli
Pura BO
Varavani BO
Beechaganahalli BO
Cholasettyhalli BO
Chowtakuntapalli BO
Dapparthi BO
Hampasandra BO (Gudibanda)
Ramapatna BO
Ullodu BO"""

    /** Row n: km from place n+1 to places 0..n. */
    private const val KM = """
1
13 13
10 10 18
11 10 23 20
16 16 10 25 16
29 29 39 39 22 30
7 7 20 17 17 23 30
11 10 23 21 15 26 23 11
12 12 25 14 22 28 37 7 18
6 5 18 15 15 21 28 2 9 9
8 8 21 18 18 24 31 2 12 9 3
4 3 16 13 10 14 30 10 13 15 8 11
7 7 20 15 17 23 30 3 11 7 2 5 10
11 10 23 17 21 26 33 3 14 4 5 5 13 5
2 2 14 12 11 14 30 9 12 14 7 10 4 9 12
6 5 18 15 12 21 25 6 6 13 4 7 8 6 9 7
15 15 28 25 20 31 22 8 5 16 10 9 18 12 12 17 11
9 8 21 10 19 24 35 7 16 5 7 8 12 5 8 10 11 15
9 8 6 13 18 11 37 15 19 20 13 16 11 15 18 9 13 23 17
19 19 7 13 28 17 46 25 29 27 24 26 21 25 29 19 24 33 23 13
18 18 5 16 27 14 44 25 28 29 23 26 20 25 28 18 23 32 26 11 3
9 9 8 10 18 15 38 15 19 20 14 16 11 15 19 9 14 23 17 4 10 13
13 13 13 7 22 19 42 20 23 21 18 21 15 20 23 13 18 28 17 8 6 9 4
19 19 6 24 29 16 45 26 29 31 24 27 22 26 29 20 24 34 27 12 11 9 14 17
16 16 10 10 26 20 45 23 26 25 21 24 18 23 26 16 21 31 20 11 3 5 7 4 14
11 11 3 15 20 12 39 17 21 22 16 18 13 17 21 11 16 25 19 3 10 7 6 10 9 12
22 21 10 16 31 20 49 28 32 30 26 29 24 28 32 22 26 36 25 16 3 5 13 9 14 6 13
12 12 16 2 23 22 41 19 23 16 17 20 16 17 19 14 17 27 12 11 11 14 8 5 22 8 13 14
15 14 27 11 24 30 41 13 22 5 13 14 17 11 9 16 17 21 6 22 24 26 20 18 33 21 24 26 13
5 5 15 6 15 19 34 12 15 16 10 13 8 12 15 7 10 20 13 10 16 18 10 10 21 13 12 19 8 14
9 10 14 5 19 20 38 16 20 19 15 17 12 16 20 9 15 24 15 9 10 12 5 4 20 7 11 13 4 15 6
15 15 25 7 26 30 44 17 26 13 17 18 19 15 17 17 20 25 10 20 21 23 17 15 31 18 23 23 9 10 11 12
11 12 21 3 22 26 41 13 22 11 13 15 15 11 14 14 17 22 6 16 17 19 13 11 27 14 19 19 6 7 7 8 6
14 14 18 4 24 28 43 20 24 18 19 22 17 19 21 16 19 29 14 16 11 14 13 10 23 9 19 12 5 14 9 8 11 7
10 9 22 19 8 23 20 10 8 17 8 11 12 10 13 11 4 13 15 17 28 27 18 22 28 25 20 30 21 21 14 18 24 21 23
8 8 20 18 9 13 31 14 18 20 12 15 4 14 17 8 12 22 16 14 26 25 16 20 26 23 18 28 20 22 12 17 23 19 22 16
11 11 20 21 6 11 29 17 21 23 15 18 7 17 20 11 15 25 19 17 27 25 19 23 26 26 21 30 23 25 15 20 26 22 25 14 3
18 18 10 26 16 2 30 25 28 29 23 26 15 25 28 16 23 33 26 13 17 15 17 21 16 20 13 20 24 32 21 22 32 28 29 24 14 11
24 24 18 33 22 8 36 31 34 36 29 32 22 31 34 22 29 39 32 19 25 22 23 27 24 27 20 27 31 38 27 28 38 34 36 30 20 17 8
10 10 13 18 16 6 32 17 20 21 15 18 7 17 20 8 15 25 18 8 21 18 11 15 19 18 11 23 19 24 13 15 24 20 22 17 7 10 8 14
23 23 10 28 22 7 36 29 33 34 28 30 20 30 33 21 28 37 31 16 17 15 19 23 16 20 13 20 26 37 25 24 36 32 29 29 19 16 5 10 13
17 17 16 27 11 7 23 23 26 28 21 24 13 23 26 17 21 31 25 15 24 21 18 22 22 25 18 26 26 31 21 23 32 28 30 19 9 6 8 13 10 13
22 21 15 30 19 5 33 28 32 33 26 29 19 28 31 19 26 36 30 17 22 19 20 24 21 25 17 25 28 35 25 26 35 31 33 27 17 14 5 3 12 9 11
12 12 13 21 16 4 30 19 22 24 17 20 10 19 22 10 17 27 20 7 20 18 11 15 19 18 11 23 19 26 15 16 26 22 24 20 9 11 6 12 2 11 7 9
19 19 10 27 18 3 32 26 29 30 24 27 17 26 29 17 24 34 27 14 17 15 18 22 16 20 13 20 25 33 22 23 33 29 29 26 16 13 3 11 9 7 10 8 7
37 37 47 47 30 37 8 38 31 45 36 39 38 38 41 38 32 30 43 45 54 51 45 50 53 53 47 57 49 48 42 46 52 48 51 28 39 36 38 44 40 43 31 41 38 40
29 28 41 38 22 37 8 29 22 36 27 30 31 29 32 30 23 21 34 36 47 46 37 41 47 44 39 50 40 40 33 37 43 40 42 19 31 28 38 44 37 43 31 41 38 40 16
30 29 42 39 23 38 12 30 23 37 28 31 32 30 33 31 24 22 35 37 48 47 38 42 48 45 39 50 41 41 34 38 44 40 43 20 32 29 39 45 37 44 33 42 38 41 20 4
35 35 45 45 28 35 6 36 29 42 34 37 36 36 39 36 30 28 41 43 52 49 43 47 51 50 45 55 47 46 40 44 50 46 49 26 37 34 36 42 38 41 29 39 36 38 4 14 18
39 38 49 49 32 39 10 39 32 46 37 40 40 39 42 40 34 31 44 47 56 53 47 51 55 54 49 59 51 50 43 47 54 50 52 29 41 38 40 46 42 45 33 43 40 42 10 10 11 8
31 30 30 40 25 20 10 36 31 42 35 37 27 37 40 30 33 30 39 28 37 34 31 36 36 39 31 40 39 44 35 37 45 41 44 28 22 19 21 27 23 26 14 24 20 23 17 17 21 15 19
33 33 34 43 26 25 5 33 27 40 32 34 31 33 37 35 28 25 38 33 41 39 36 40 40 43 36 44 44 44 37 41 48 44 47 24 27 24 26 31 27 31 18 28 25 27 13 13 17 10 15 5"""

    private val places = PLACES.trim().lines().map { it.split("|") }
    private val km = KM.trim().lines().map { r -> r.split(" ").map { it.toInt() } }

    /** Office names for the From / To suggestions. */
    val OFFICES: List<String> = places.map { it[0] }

    private val words = Regex("\\b(sub ?division|post ?office|branch ?office|sub ?office|head ?office|ho|so|bo|po|hq)\\b")

    /** Drops office words and evens out common spelling differences (Hosur / Hossur, Gowri / Gauri). */
    internal fun norm(s: String): String = s.lowercase().replace(".", "").replace(words, "").replace(Regex("[^a-z0-9]"), "")
        .replace(Regex("au|ou|ow"), "o").replace("th", "t").replace("dh", "d").replace("bh", "b")
        .replace("ee", "i").replace("oo", "u").replace(Regex("(.)\\1+"), "$1")

    private val index: Map<String, Int> = buildMap {
        places.forEachIndexed { i, names -> names.forEach { put(norm(it), i) } }
    }

    /** Offices to offer while typing. A blank box offers all of them. */
    fun suggest(text: String): List<String> {
        val k = norm(text)
        if (k.isEmpty()) return OFFICES
        val hits = places.filter { p -> p.any { norm(it).contains(k) } }
        return hits.sortedBy { p -> if (p.any { norm(it).startsWith(k) }) 0 else 1 }.map { it[0] }
    }

    private fun find(place: String): Int? = index[norm(place)]

    /** Whole km between two offices, or null if either is not in the list. */
    fun km(from: String, to: String): Int? {
        val a = find(from) ?: return null
        val b = find(to) ?: return null
        return if (a == b) null else km[maxOf(a, b) - 1][minOf(a, b)]
    }

    /** Fills the distance when From or To now names a different pair of offices. A km typed for the same pair is kept. */
    fun onPlaceChange(old: JourneyRow, new: JourneyRow): JourneyRow {
        val now = km(new.fromPlace, new.toPlace)
        val before = km(old.fromPlace, old.toPlace)
        val samePair = find(old.fromPlace) == find(new.fromPlace) && find(old.toPlace) == find(new.toPlace)
        return when {
            now != null && (!samePair || new.distanceKm.isBlank()) -> new.copy(distanceKm = now.toString())
            now == null && before != null && old.distanceKm.trim() == before.toString() -> new.copy(distanceKm = "")
            else -> new
        }
    }

    /** Fills only a blank distance (Excel import, older bills). */
    fun fillBlank(j: JourneyRow): JourneyRow =
        if (j.distanceKm.isNotBlank()) j else km(j.fromPlace, j.toPlace)?.let { j.copy(distanceKm = it.toString()) } ?: j
}
