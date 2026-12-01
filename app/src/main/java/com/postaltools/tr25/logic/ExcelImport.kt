package com.postaltools.tr25.logic

import com.postaltools.tr25.data.JourneyRow
import java.io.InputStream
import java.time.LocalDate
import java.util.zip.ZipInputStream

/** Reads the monthly Excel template (.xlsx): Journeys sheet and Daily Diary sheet. No add-ons needed. */
object ExcelImport {

    data class Result(val journeys: List<JourneyRow>, val notes: Map<String, String>)

    private fun unxml(s: String) = s
        .replace(Regex("&#x([0-9a-fA-F]+);")) { String(Character.toChars(it.groupValues[1].toInt(16))) }
        .replace(Regex("&#(\\d+);")) { String(Character.toChars(it.groupValues[1].toInt())) }
        .replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&apos;", "'").replace("&amp;", "&")

    /** Sheet name → rows (row index → column index → value as String; numbers as plain decimals). */
    fun readSheets(input: InputStream): Map<String, Map<Int, Map<Int, String>>> {
        val files = mutableMapOf<String, String>()
        ZipInputStream(input).use { z ->
            var e = z.nextEntry
            while (e != null) {
                if (e.name.endsWith(".xml") || e.name.endsWith(".rels")) files[e.name] = z.readBytes().toString(Charsets.UTF_8)
                e = z.nextEntry
            }
        }
        val shared = Regex("<si>(.*?)</si>", RegexOption.DOT_MATCHES_ALL).findAll(files["xl/sharedStrings.xml"] ?: "").map { si ->
            Regex("<t[^>]*>(.*?)</t>", RegexOption.DOT_MATCHES_ALL).findAll(si.groupValues[1]).joinToString("") { unxml(it.groupValues[1]) }
        }.toList()
        val rels = Regex("<Relationship [^>]*?Id=\"([^\"]+)\"[^>]*?Target=\"([^\"]+)\"").findAll(files["xl/_rels/workbook.xml.rels"] ?: "")
            .associate { it.groupValues[1] to it.groupValues[2] } +
            Regex("<Relationship [^>]*?Target=\"([^\"]+)\"[^>]*?Id=\"([^\"]+)\"").findAll(files["xl/_rels/workbook.xml.rels"] ?: "")
                .associate { it.groupValues[2] to it.groupValues[1] }
        val out = linkedMapOf<String, Map<Int, Map<Int, String>>>()
        Regex("<sheet [^>]*?name=\"([^\"]+)\"[^>]*?r:id=\"([^\"]+)\"").findAll(files["xl/workbook.xml"] ?: "").forEach { m ->
            var t = rels[m.groupValues[2]] ?: return@forEach
            t = if (t.startsWith("/")) t.drop(1) else "xl/" + t.removePrefix("./")
            val xml = files[t] ?: return@forEach
            val rows = sortedMapOf<Int, MutableMap<Int, String>>()
            Regex("<c ([^>]*?)(/>|>(.*?)</c>)", RegexOption.DOT_MATCHES_ALL).findAll(xml).forEach { c ->
                val attrs = c.groupValues[1]; val body = c.groupValues[3]
                val ref = Regex("r=\"([A-Z]+)(\\d+)\"").find(attrs) ?: return@forEach
                val col = ref.groupValues[1].fold(0) { a, ch -> a * 26 + (ch - 'A' + 1) } - 1
                val row = ref.groupValues[2].toInt() - 1
                val type = Regex("t=\"(\\w+)\"").find(attrs)?.groupValues?.get(1) ?: ""
                val v = Regex("<v>(.*?)</v>", RegexOption.DOT_MATCHES_ALL).find(body)?.groupValues?.get(1)
                val value = when (type) {
                    "s" -> shared.getOrElse(v?.toIntOrNull() ?: -1) { "" }
                    "inlineStr" -> Regex("<t[^>]*>(.*?)</t>", RegexOption.DOT_MATCHES_ALL).findAll(body).joinToString("") { unxml(it.groupValues[1]) }
                    else -> v?.let { unxml(it) } ?: ""
                }
                if (value.isNotEmpty()) rows.getOrPut(row) { mutableMapOf() }[col] = value
            }
            out[unxml(m.groupValues[1])] = rows
        }
        return out
    }

    private fun pad(n: Int) = "%02d".format(n)

    /** Excel date (serial number or text dd-mm-yyyy) → LocalDate. */
    fun date(v: String?): LocalDate? {
        val s = v?.trim().orEmpty()
        s.toDoubleOrNull()?.let { if (it > 20000) return LocalDate.of(1899, 12, 30).plusDays(it.toLong()) }
        val m = Regex("^(\\d{1,2})[-./](\\d{1,2})[-./](\\d{2,4})").find(s) ?: return null
        val y = m.groupValues[3].let { if (it.length == 2) "20$it" else it }.toInt()
        return runCatching { LocalDate.of(y, m.groupValues[2].toInt(), m.groupValues[1].toInt()) }.getOrNull()
    }

    /** Excel time (fraction of a day, or text 06:45 / 6.45 / 6:45 PM) → "HH:mm". */
    fun time(v: String?): String {
        val s = v?.trim().orEmpty()
        s.toDoubleOrNull()?.let { d ->
            if (d < 1.0 || d > 20000) {   // Excel time (fraction of a day) or date-time serial
                val mins = (Math.round((d % 1.0) * 1440) % 1440).toInt()
                return "${pad(mins / 60)}:${pad(mins % 60)}"
            }
            if (d < 24) {                 // typed as 9.05 meaning 09:05
                val h = d.toInt(); val m = Math.round((d - h) * 100).toInt()
                if (m < 60) return "${pad(h)}:${pad(m)}"
            }
        }
        val m = Regex("^(\\d{1,2})[:.](\\d{2})\\s*(am|pm)?", RegexOption.IGNORE_CASE).find(s) ?: return ""
        var h = m.groupValues[1].toInt()
        val ap = m.groupValues[3].lowercase()
        if (ap == "pm" && h < 12) h += 12
        if (ap == "am" && h == 12) h = 0
        return "${pad(h)}:${m.groupValues[2]}"
    }

    private fun text(v: String?): String {
        val s = v?.trim().orEmpty()
        val d = s.toDoubleOrNull() ?: return s
        return if (d == Math.floor(d)) d.toLong().toString() else "%.2f".format(d).trimEnd('0').trimEnd('.')
    }

    fun parse(input: InputStream): Result {
        val sheets = readSheets(input)
        val journeys = mutableListOf<JourneyRow>()
        val notes = linkedMapOf<String, String>()
        val js = sheets["Journeys"] ?: sheets.values.firstOrNull { s -> s.values.any { r -> r.values.any { it.trim().equals("Date", true) } } }
        js?.let { rows ->
            val hRow = rows.entries.firstOrNull { (_, r) ->
                r.values.any { it.trim().equals("Date", true) } && r.values.any { it.trim().equals("From", true) }
            } ?: return@let
            val head = hRow.value.mapValues { it.value.trim().lowercase() }
            fun col(re: String) = head.entries.firstOrNull { Regex(re).containsMatchIn(it.value) }?.key ?: -1
            val c = mapOf("sl" to col("^sl"), "fd" to col("^date$"), "ft" to col("^dep"), "fs" to col("^from$"), "td" to col("^arr.*date"),
                "tt" to col("^arr.*time"), "ts" to col("^to$"), "mode" to col("^mode"), "cls" to col("^class"), "fare" to col("^fare"),
                "km" to col("^km"), "wt" to col("^work type"), "off" to col("^office"), "cref" to col("^case"), "purp" to col("^purpose"), "rem" to col("^remark"))
            rows.filterKeys { it > hRow.key }.values.forEach { r ->
                fun g(k: String) = c[k]?.let { if (it >= 0) r[it] else null }
                if (g("sl")?.trim()?.lowercase()?.startsWith("eg") == true) return@forEach
                val fd = date(g("fd")) ?: return@forEach
                if (text(g("fs")).isEmpty() && text(g("ts")).isEmpty()) return@forEach
                val td = date(g("td")) ?: fd
                val f = java.time.format.DateTimeFormatter.ofPattern("dd-MM-yyyy")
                val mode = text(g("mode")).ifEmpty { "Bus" }
                val cls = text(g("cls"))
                journeys += JourneyRow(
                    depDateTime = "${fd.format(f)} ${time(g("ft"))}".trim(), fromPlace = text(g("fs")),
                    arrDateTime = "${td.format(f)} ${time(g("tt"))}".trim(), toPlace = text(g("ts")),
                    modeClass = if (cls.isNotEmpty()) "$mode - $cls" else mode, fare = text(g("fare")), distanceKm = text(g("km")),
                    purpose = text(g("purp")), remarks = text(g("rem")), workType = text(g("wt")), office = text(g("off")), caseRef = text(g("cref")),
                )
            }
        }
        sheets["Daily Diary"]?.forEach { (row, r) ->
            if (row < 3) return@forEach
            val d = date(r[0]) ?: return@forEach
            val t = text(r[2])
            if (t.isNotEmpty()) notes[d.toString()] = t
        }
        return Result(journeys, notes)
    }
}
