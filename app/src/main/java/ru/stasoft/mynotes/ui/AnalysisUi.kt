package ru.stasoft.mynotes.ui

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.stasoft.mynotes.data.AnEntry
import ru.stasoft.mynotes.data.AnGroup
import ru.stasoft.mynotes.data.AnPeriod
import ru.stasoft.mynotes.data.FieldStat
import ru.stasoft.mynotes.data.NumResult
import ru.stasoft.mynotes.data.analyzeNumeric
import ru.stasoft.mynotes.data.countValues
import ru.stasoft.mynotes.data.defaultGroup
import ru.stasoft.mynotes.data.fieldStats
import ru.stasoft.mynotes.data.formatNumber
import ru.stasoft.mynotes.data.inRange
import ru.stasoft.mynotes.data.periodRange
import ru.stasoft.mynotes.data.resolveTitle
import ru.stasoft.mynotes.data.scanEntries

private fun num(v: Double, unit: String) = formatNumber(v) + if (unit.isEmpty()) "" else " $unit"

private fun signed(v: Double) = (if (v > 0) "+" else "") + formatNumber(v)

/** Текст результата по числовому полю (для экрана и для «Поделиться»). */
private fun summaryLines(fs: FieldStat, r: NumResult, cumulative: Boolean): List<String> {
    val l = ArrayList<String>()
    l.add((if (cumulative) "Прирост: " else "Итого: ") + num(r.total, fs.unit) + "  ·  записей: ${r.count}")
    if (!cumulative) {
        l.add("Среднее: ${num(r.avg, fs.unit)}  ·  мин ${formatNumber(r.min)}  ·  макс ${formatNumber(r.max)}")
        r.best?.let { (d, v) -> l.add("Больше всего за день: ${num(v, fs.unit)} (${d.dayOfMonth}.${"%02d".format(d.monthValue)}.${d.year})") }
        r.worst?.let { (d, v) -> if (r.best?.first != d) l.add("Меньше всего за день: ${num(v, fs.unit)} (${d.dayOfMonth}.${"%02d".format(d.monthValue)}.${d.year})") }
    }
    r.prevTotal?.let { p ->
        val diff = r.total - p
        val pct = if (p != 0.0) " (" + signed(Math.round(diff / Math.abs(p) * 1000) / 10.0) + "%)" else ""
        l.add("Прошлый период: ${num(p, fs.unit)}, разница ${signed(diff)}$pct")
    }
    return l
}

@Composable
private fun LineChart(values: List<Double>, modifier: Modifier) {
    val color = MaterialTheme.colorScheme.primary
    val grid = MaterialTheme.colorScheme.outlineVariant
    Canvas(modifier) {
        if (values.isEmpty()) return@Canvas
        val lo = minOf(0.0, values.min())
        val hi = maxOf(values.max(), lo + 1e-9)
        val w = size.width
        val h = size.height
        fun x(i: Int) = if (values.size == 1) w / 2 else w * i / (values.size - 1)
        fun y(v: Double) = (h - (v - lo) / (hi - lo) * h).toFloat()
        drawLine(grid, Offset(0f, y(0.0)), Offset(w, y(0.0)), strokeWidth = 2f)
        val path = Path()
        values.forEachIndexed { i, v -> if (i == 0) path.moveTo(x(i), y(v)) else path.lineTo(x(i), y(v)) }
        drawPath(path, color, style = Stroke(width = 5f))
        if (values.size <= 45) values.forEachIndexed { i, v -> drawCircle(color, 6f, Offset(x(i), y(v))) }
    }
}

/**
 * Универсальный анализ данных: приложение само находит в заметках папки и всех вложенных строки «Поле: значение»,
 * вы отмечаете нужные поля, период и группировку — получаете итоги, таблицу по периодам и график.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalysisDialog(vm: AppViewModel, folderId: Long?, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    var entries by remember { mutableStateOf<List<AnEntry>?>(null) }
    var title by remember { mutableStateOf("вся база") }
    LaunchedEffect(folderId) {
        val notes = vm.allNotesOnce()
        title = folderId?.let { id -> notes.firstOrNull { it.id == id }?.title?.let { resolveTitle(it, null) } } ?: "вся база"
        entries = withContext(Dispatchers.Default) { scanEntries(notes, folderId) }
    }
    var period by remember { mutableStateOf(AnPeriod.ALL) }
    var group by remember { mutableStateOf(defaultGroup(AnPeriod.ALL)) }
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }
    var cumulative by remember { mutableStateOf<Set<String>>(emptySet()) }
    var tab by remember { mutableStateOf(0) }
    var query by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf<String?>(null) }

    val all = entries.orEmpty()
    val (range, prevRange) = remember(period) { periodRange(period) }
    val allStats = remember(all) { fieldStats(all).associateBy { it.key } }
    val listed = remember(all, period, query) {
        fieldStats(all.filter { inRange(it.date, range) }).filter { query.isBlank() || it.name.contains(query, true) }
    }
    val chosen = remember(selected, allStats, listed) { listed.filter { it.key in selected }.mapNotNull { allStats[it.key] } }

    fun shareText(): String = buildString {
        append("Анализ: $title · ${period.label}\n")
        for (fs in chosen) {
            append("\n${fs.name}\n")
            if (fs.isNumeric) {
                val cum = fs.key in cumulative
                val r = analyzeNumeric(fs.entries, range, prevRange, group, cum)
                if (r == null) append("нет данных\n") else {
                    summaryLines(fs, r, cum).forEach { append(it).append('\n') }
                    r.buckets.forEach { append("${it.label}: ${formatNumber(it.value)}\n") }
                }
            } else countValues(fs.entries.filter { inRange(it.date, range) }).take(20).forEach { append("${it.first}: ${it.second}\n") }
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.fillMaxSize()) {
                Text("Анализ данных: $title", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(16.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp)) {
                    AnPeriod.values().forEach { p ->
                        FilterChip(selected = period == p, onClick = { period = p; group = defaultGroup(p) }, label = { Text(p.label) }, modifier = Modifier.padding(end = 6.dp))
                    }
                }
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp)) {
                    AnGroup.values().forEach { g ->
                        FilterChip(selected = group == g, onClick = { group = g }, label = { Text(g.label) }, modifier = Modifier.padding(end = 6.dp))
                    }
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                    TextButton(onClick = { tab = 0 }) { Text(if (tab == 0) "● Поля (${listed.size})" else "Поля (${listed.size})") }
                    TextButton(onClick = { tab = 1 }, enabled = selected.isNotEmpty()) { Text(if (tab == 1) "● Результат" else "Результат") }
                }
                HorizontalDivider()
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when {
                        entries == null -> Text("Ищу данные в заметках…", Modifier.padding(16.dp))
                        tab == 0 -> Column(Modifier.fillMaxSize()) {
                            if (all.isEmpty()) Text("В заметках этой папки и вложенных не нашлось строк вида «Название: значение».", Modifier.padding(16.dp))
                            else {
                                OutlinedTextField(value = query, onValueChange = { query = it }, label = { Text("Поиск поля") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp))
                                LazyColumn(Modifier.fillMaxSize()) {
                                    items(listed, key = { it.key }) { fs ->
                                        Row(Modifier.fillMaxWidth().clickable { selected = if (fs.key in selected) selected - fs.key else selected + fs.key }.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Checkbox(checked = fs.key in selected, onCheckedChange = { selected = if (it) selected + fs.key else selected - fs.key })
                                            Column(Modifier.weight(1f)) {
                                                Text(fs.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(
                                                    if (fs.isNumeric) "${fs.entries.size} зап. · Σ ${num(fs.sum, fs.unit)}" else "${fs.entries.size} знач. (текст, считаем повторы)",
                                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            if (fs.isNumeric && fs.key in selected) {
                                                val cum = fs.key in cumulative
                                                TextButton(onClick = { cumulative = if (cum) cumulative - fs.key else cumulative + fs.key }) { Text(if (cum) "прирост" else "сумма") }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        else -> LazyColumn(Modifier.fillMaxSize().padding(horizontal = 8.dp)) {
                            items(chosen, key = { it.key }) { fs ->
                                Card(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                                    Column(Modifier.padding(12.dp)) {
                                        Text(fs.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        if (fs.isNumeric) {
                                            val cum = fs.key in cumulative
                                            val r = analyzeNumeric(fs.entries, range, prevRange, group, cum)
                                            if (r == null) Text("За выбранный период данных нет", Modifier.padding(top = 4.dp))
                                            else {
                                                summaryLines(fs, r, cum).forEach { Text(it, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 2.dp)) }
                                                if (r.buckets.size > 1) {
                                                    LineChart(r.buckets.map { it.value }, Modifier.fillMaxWidth().height(110.dp).padding(vertical = 8.dp))
                                                    Row(Modifier.fillMaxWidth()) {
                                                        Text(r.buckets.first().label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                                                        Text(r.buckets.last().label, style = MaterialTheme.typography.labelSmall)
                                                    }
                                                }
                                                Spacer(Modifier.height(6.dp))
                                                val rows = r.buckets.takeLast(100)
                                                rows.forEachIndexed { i, b ->
                                                    val id = "${fs.key}#$i"
                                                    Row(Modifier.fillMaxWidth().clickable { expanded = if (expanded == id) null else id }.padding(vertical = 3.dp)) {
                                                        Text(b.label, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                                                        Text("×${b.count}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(end = 12.dp))
                                                        Text(num(b.value, fs.unit), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                                    }
                                                    if (expanded == id) b.notes.forEach { (nid, nt) ->
                                                        Text("→ $nt", Modifier.fillMaxWidth().clickable { onDismiss(); vm.followNoteLink(nid) { } }.padding(start = 12.dp, top = 2.dp, bottom = 2.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                                    }
                                                }
                                            }
                                        } else {
                                            val counts = countValues(fs.entries.filter { inRange(it.date, range) })
                                            Text("Значений: ${counts.sumOf { it.second }}, разных: ${counts.size}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 2.dp, bottom = 6.dp))
                                            counts.take(20).forEachIndexed { i, c ->
                                                val id = "${fs.key}@$i"
                                                Row(Modifier.fillMaxWidth().clickable { expanded = if (expanded == id) null else id }.padding(vertical = 3.dp)) {
                                                    Text(c.first, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Text("×${c.second}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                                }
                                                if (expanded == id) c.third.forEach { (nid, nt) ->
                                                    Text("→ $nt", Modifier.fillMaxWidth().clickable { onDismiss(); vm.followNoteLink(nid) { } }.padding(start = 12.dp, top = 2.dp, bottom = 2.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                HorizontalDivider()
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(8.dp)) {
                    if (tab == 1 && chosen.isNotEmpty()) {
                        TextButton(onClick = {
                            val i = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, shareText())
                            ctx.startActivity(Intent.createChooser(i, "Поделиться").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }) { Text("Поделиться") }
                        if (folderId != null) TextButton(onClick = {
                            vm.declareVars(folderId, chosen.filter { it.isNumeric }.map { it.name to (it.key in cumulative) }) { n ->
                                vm.message = if (n > 0) "Переменных добавлено в папку: $n" else "Такие переменные в папке уже есть"
                            }
                        }) { Text("Сделать переменными папки") }
                    }
                    TextButton(onClick = onDismiss) { Text("Закрыть") }
                }
            }
        }
    }
}
