package ru.stasoft.mynotes.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId

/** Одна найденная запись «Поле: значение». [num] — число, если значение числовое; [text] — значение как написано. */
class AnEntry(
    val noteId: Long, val noteTitle: String, val date: LocalDate,
    val key: String, val name: String, val num: Double?, val unit: String, val text: String,
)

private val NUM_VAL = Regex("^([+-]?\\d{1,3}(?: \\d{3})+(?:[.,]\\d+)?|[+-]?\\d+(?:[.,]\\d+)?)\\s*(.*)$")

/** «100», «2,5 кг», «1 200 ₽» → число и единица; null — значение не числовое. */
fun parseValue(raw: String): Pair<Double, String>? {
    val s = raw.trim().replace(' ', ' ')
    val m = NUM_VAL.matchEntire(s) ?: return null
    val rest = m.groupValues[2].trim()
    if (rest.isNotEmpty()) {
        if (rest.length > 12 || !(rest[0].isLetter() || rest[0] in "%₽$€°") || rest.count { it.isDigit() } > 1) return null
    }
    val num = m.groupValues[1].replace(" ", "").replace(',', '.').toDoubleOrNull() ?: return null
    return num to rest
}

fun normKey(k: String): String = k.trim().trim('{', '}').trim().lowercase().replace(Regex("\\s+"), " ")

private val SKIP_KEYS = setOf("http", "https", "tel", "mailto", "ftp")

/**
 * Обходит папку [rootId] (null — вся база) и все вложенные, собирает из текстов заметок строки «Поле: значение».
 * Дата записи: дата в названии заметки или ближайшей папки выше, затем строка «Дата:», затем дата создания заметки.
 */
fun scanEntries(notes: List<NoteEntity>, rootId: Long?): List<AnEntry> {
    val byId = notes.associateBy { it.id }
    val kids = notes.groupBy { it.parentId }
    val zone = ZoneId.systemDefault()
    val dayCache = HashMap<Long, LocalDate?>()
    fun folderDay(id: Long?): LocalDate? {
        var cur = id
        var g = 0
        val path = ArrayList<Long>()
        var found: LocalDate? = null
        while (cur != null && g++ < 64) {
            if (dayCache.containsKey(cur)) { found = dayCache[cur]; break }
            path.add(cur)
            val d = dateInTitle(byId[cur]?.title.orEmpty())
            if (d != null) { found = d; break }
            cur = byId[cur]?.parentId
        }
        path.forEach { dayCache[it] = found }
        return found
    }
    val out = ArrayList<AnEntry>()
    fun visit(n: NoteEntity) {
        if (n.body.isNotBlank()) {
            var date: LocalDate? = null
            val lines = n.body.lines()
            for (line in lines) {
                val i = line.indexOf(':')
                if (i <= 0) continue
                val k = normKey(line.substring(0, i))
                val v = line.substring(i + 1).trim()
                if (k.isEmpty() || k.length > 40 || v.isEmpty() || k in SKIP_KEYS || k.all { it.isDigit() } || k.contains('/')) continue
                if (date == null) {
                    date = folderDay(n.id)
                        ?: lines.firstOrNull { it.trim().startsWith("дата", true) && it.contains(':') }?.substringAfter(':')?.let { dateInTitle(it) }
                        ?: java.time.Instant.ofEpochMilli(n.createdAt).atZone(zone).toLocalDate()
                }
                val shownName = line.substring(0, i).trim().trim('{', '}').trim()
                val pv = parseValue(v)
                out.add(AnEntry(n.id, n.title.ifBlank { "Без названия" }, date!!, k, shownName, pv?.first, pv?.second.orEmpty(), v.take(80)))
            }
        }
        kids[n.id]?.forEach { visit(it) }
    }
    if (rootId == null) kids[null]?.forEach { visit(it) } else byId[rootId]?.let { visit(it) }
    return out
}

enum class AnPeriod(val label: String) { ALL("Всё"), MONTH("Этот месяц"), PREV("Прошлый месяц"), D30("30 дней"), YEAR("Этот год") }
enum class AnGroup(val label: String) { DAY("По дням"), WEEK("По неделям"), MONTH("По месяцам"), YEAR("По годам") }

/** Диапазон периода и такой же по длине предыдущий (для сравнения). */
fun periodRange(p: AnPeriod, today: LocalDate = LocalDate.now()): Pair<Pair<LocalDate?, LocalDate?>, Pair<LocalDate?, LocalDate?>?> = when (p) {
    AnPeriod.ALL -> (null to null) to null
    AnPeriod.MONTH -> {
        val s = today.withDayOfMonth(1)
        (s to today) to (s.minusMonths(1) to s.minusDays(1))
    }
    AnPeriod.PREV -> {
        val s = today.withDayOfMonth(1).minusMonths(1)
        val e = today.withDayOfMonth(1).minusDays(1)
        (s to e) to (s.minusMonths(1) to s.minusDays(1))
    }
    AnPeriod.D30 -> (today.minusDays(29) to today) to (today.minusDays(59) to today.minusDays(30))
    AnPeriod.YEAR -> {
        val s = today.withDayOfYear(1)
        (s to today) to (s.minusYears(1) to s.minusDays(1))
    }
}

fun defaultGroup(p: AnPeriod) = when (p) { AnPeriod.MONTH, AnPeriod.PREV, AnPeriod.D30 -> AnGroup.DAY; else -> AnGroup.MONTH }

fun inRange(d: LocalDate, r: Pair<LocalDate?, LocalDate?>) = (r.first == null || !d.isBefore(r.first)) && (r.second == null || !d.isAfter(r.second))

class FieldStat(val key: String, val name: String, val entries: List<AnEntry>) {
    val numericCount = entries.count { it.num != null }
    val isNumeric = numericCount >= entries.size - numericCount
    val unit: String = entries.filter { it.num != null && it.unit.isNotEmpty() }.groupingBy { it.unit }.eachCount().maxByOrNull { it.value }?.key.orEmpty()
    val sum: Double = entries.sumOf { it.num ?: 0.0 }
}

fun fieldStats(entries: List<AnEntry>): List<FieldStat> =
    entries.groupBy { it.key }.map { (k, v) ->
        val name = v.groupingBy { it.name }.eachCount().maxByOrNull { it.value }?.key ?: k
        FieldStat(k, name, v)
    }.sortedByDescending { it.entries.size }

private fun bucketStart(d: LocalDate, g: AnGroup): LocalDate = when (g) {
    AnGroup.DAY -> d
    AnGroup.WEEK -> d.with(DayOfWeek.MONDAY)
    AnGroup.MONTH -> d.withDayOfMonth(1)
    AnGroup.YEAR -> d.withDayOfYear(1)
}

private fun nextBucket(b: LocalDate, g: AnGroup): LocalDate = when (g) {
    AnGroup.DAY -> b.plusDays(1)
    AnGroup.WEEK -> b.plusWeeks(1)
    AnGroup.MONTH -> b.plusMonths(1)
    AnGroup.YEAR -> b.plusYears(1)
}

fun bucketLabel(b: LocalDate, g: AnGroup): String = when (g) {
    AnGroup.DAY -> "%02d.%02d.%02d".format(b.dayOfMonth, b.monthValue, b.year % 100)
    AnGroup.WEEK -> "нед. %02d.%02d".format(b.dayOfMonth, b.monthValue)
    AnGroup.MONTH -> "%02d.%d".format(b.monthValue, b.year)
    AnGroup.YEAR -> b.year.toString()
}

class Bucket(val start: LocalDate, val label: String, val value: Double, val count: Int, val notes: List<Pair<Long, String>>)

class NumResult(
    val total: Double, val count: Int, val avg: Double, val min: Double, val max: Double,
    val best: Pair<LocalDate, Double>?, val worst: Pair<LocalDate, Double>?,
    val buckets: List<Bucket>, val prevTotal: Double?,
)

/** Прирост показаний (счётчик, пробег): наибольшее показание периода минус наибольшее до него. */
private fun cumTotal(all: List<AnEntry>, from: LocalDate?, to: LocalDate?): Double? {
    val inR = all.filter { e -> e.num != null && (from == null || !e.date.isBefore(from)) && (to == null || !e.date.isAfter(to)) }
    if (inR.isEmpty()) return null
    val hi = inR.maxOf { it.num!! }
    val before = if (from == null) null else all.filter { it.num != null && it.date.isBefore(from) }.maxOfOrNull { it.num!! }
    return hi - (before ?: inR.minOf { it.num!! })
}

/**
 * Анализ числового поля. [all] — все записи поля (нужны для прироста), [range] — выбранный период,
 * [prev] — предыдущий такой же период, [cumulative] — считать прирост показаний, а не сумму.
 */
fun analyzeNumeric(all: List<AnEntry>, range: Pair<LocalDate?, LocalDate?>, prev: Pair<LocalDate?, LocalDate?>?, group: AnGroup, cumulative: Boolean): NumResult? {
    val nums = all.filter { it.num != null }
    val inR = nums.filter { inRange(it.date, range) }
    if (inR.isEmpty()) return null
    val first = bucketStart(inR.minOf { it.date }, group)
    val last = bucketStart(inR.maxOf { it.date }, group)
    val byBucket = inR.groupBy { bucketStart(it.date, group) }
    val buckets = ArrayList<Bucket>()
    var b = first
    var guard = 0
    while (!b.isAfter(last) && guard++ < 2000) {
        val es = byBucket[b].orEmpty()
        val end = nextBucket(b, group).minusDays(1)
        val v = if (cumulative) cumTotal(nums, b, end) else es.sumOf { it.num!! }
        if (v != null || !cumulative) {
            buckets.add(Bucket(b, bucketLabel(b, group), v ?: 0.0, es.size, es.map { it.noteId to it.noteTitle }.distinct().take(12)))
        }
        b = nextBucket(b, group)
    }
    val total = if (cumulative) cumTotal(nums, range.first, range.second) ?: 0.0 else inR.sumOf { it.num!! }
    val perDay = if (cumulative) emptyMap() else inR.groupBy { it.date }.mapValues { (_, v) -> v.sumOf { it.num!! } }
    val prevTotal = prev?.let { pr ->
        if (cumulative) cumTotal(nums, pr.first, pr.second)
        else nums.filter { inRange(it.date, pr) }.takeIf { it.isNotEmpty() }?.sumOf { it.num!! }
    }
    val vals = inR.map { it.num!! }
    return NumResult(
        total, inR.size, vals.average(), vals.min(), vals.max(),
        perDay.maxByOrNull { it.value }?.let { it.key to it.value },
        perDay.minByOrNull { it.value }?.let { it.key to it.value },
        buckets, prevTotal,
    )
}

/** Для текстовых полей: сколько раз встретилось каждое значение. */
fun countValues(entries: List<AnEntry>): List<Triple<String, Int, List<Pair<Long, String>>>> =
    entries.groupBy { it.text.trim().lowercase() }.map { (_, v) ->
        Triple(v.first().text.trim(), v.size, v.map { it.noteId to it.noteTitle }.distinct().take(12))
    }.sortedByDescending { it.second }
