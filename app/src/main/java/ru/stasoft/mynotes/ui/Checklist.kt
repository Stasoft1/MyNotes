package ru.stasoft.mynotes.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import ru.stasoft.mynotes.data.Span

private const val DONE = "[x] "
private const val RED = "\u2063"
private const val ITEM_NEWLINE = "\u2028"

class CheckItem(val id: Long, text: String, checked: Boolean) {
    var text by mutableStateOf(text)
    var checked by mutableStateOf(checked)
    var red by mutableStateOf(false)
    var fieldValue by mutableStateOf(TextFieldValue(text))
    /** Новый пункт: у пустого пункта показываем флажок, чтобы в него можно было печатать. */
    var draft by mutableStateOf(false)
}

class ChecklistState(body: String) {
    private var nextId = 1L
    val items = mutableStateListOf<CheckItem>().apply {
        val lines = if (body.isEmpty()) emptyList() else body.split("\n").let { l -> if (l.lastOrNull() == "") l.dropLast(1) else l }
        lines.forEach { line ->
            val done = line.startsWith(DONE) || line.startsWith("[X] ")
            val afterDone = if (done) line.drop(DONE.length) else line
            val red = afterDone.startsWith(RED)
            val text = (if (red) afterDone.drop(RED.length) else afterDone).replace(ITEM_NEWLINE, "\n")
            val item = CheckItem(nextId++, text, done)
            item.red = red
            add(item)
        }
    }
    var focusId by mutableLongStateOf(-1L)

    val serialized: String
        get() = items.joinToString("\n") {
            (if (it.checked) DONE else "") + (if (it.red) RED else "") + it.text.replace("\n", ITEM_NEWLINE)
        }

    fun addAfter(index: Int, text: String = ""): CheckItem {
        val item = CheckItem(nextId++, text, false)
        item.draft = true
        items.add((index + 1).coerceIn(0, items.size), item)
        focusId = item.id
        return item
    }

    fun addLines(text: String) {
        text.split("\n").filter { it.isNotBlank() }.forEach { addAfter(items.size - 1, it) }
    }

    fun removeChecked() {
        items.removeAll { it.checked }
    }
}

/** Длина строки пункта в сериализованном тексте: префиксы [x] / красного и текст. */
internal fun checklistLineLength(item: CheckItem): Int =
    (if (item.checked) DONE.length else 0) +
        (if (item.red) RED.length else 0) +
        item.text.replace("\n", ITEM_NEWLINE).length

/** Позиция начала строки пункта [index] в сериализованном тексте. */
internal fun checklistLineStart(items: List<CheckItem>, index: Int): Int =
    items.take(index).sumOf { checklistLineLength(it) + 1 }

/** Позиция начала текста пункта [index] (после префиксов [x] и красного). */
internal fun checklistContentStart(items: List<CheckItem>, index: Int): Int {
    val item = items[index]
    return checklistLineStart(items, index) +
        (if (item.checked) DONE.length else 0) + (if (item.red) RED.length else 0)
}

/**
 * Позиция, куда вставляется (и откуда убирается) префикс «[x] » пункта [index]:
 * это начало строки пункта, потому что «[x] » стоит перед префиксом красного.
 * Не зависит от того, отмечен пункт сейчас или нет.
 */
internal fun checklistDonePrefixStart(items: List<CheckItem>, index: Int): Int =
    checklistLineStart(items, index)

/**
 * Позиция, куда вставляется (и откуда убирается) префикс красного пункта [index]:
 * сразу после префикса «[x] » и перед текстом. Не зависит от того, красный пункт сейчас или нет.
 */
internal fun checklistRedPrefixStart(items: List<CheckItem>, index: Int): Int =
    checklistLineStart(items, index) + (if (items[index].checked) DONE.length else 0)

/**
 * Диапазон, который исчезает из сериализованного текста вместе с пунктом [index]:
 * строка пункта и её разделитель. У последнего пункта удаляется перевод строки перед ним.
 */
internal fun checklistRemovalRange(items: List<CheckItem>, index: Int): Pair<Int, Int> {
    val lineStart = checklistLineStart(items, index)
    val separator = if (index < items.lastIndex || index > 0) 1 else 0
    val start = if (index == items.lastIndex && index > 0) lineStart - 1 else lineStart
    return start to checklistLineLength(items[index]) + separator
}

/** Диапазоны удаления для всех отмеченных пунктов (позиции — в старом тексте). */
internal fun checklistRemovalRangesForChecked(items: List<CheckItem>): List<Pair<Int, Int>> =
    items.indices.filter { items[it].checked }.map { checklistRemovalRange(items, it) }

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChecklistBody(
    state: ChecklistState,
    readOnly: Boolean,
    preview: Boolean = false,
    spans: List<Span>,
    onSelectionChange: (TextRange) -> Unit,
    onTextEdit: (Int, Int, Int, TextRange) -> Unit,
    onPrefixEdit: (Int, Int) -> Unit,
    onRemoveRanges: (List<Pair<Int, Int>>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val items = state.items
    // Интервал между строками задач — своя настройка, не зависит от «Размера строк».
    val checkSpace = LocalCheckSpacing.current.dp
    val checkPad = checkSpace / 2f
    val checkMin = 28.dp + checkSpace
    LazyColumn(modifier) {
        items(items, key = { it.id }) { item ->
            val index = items.indexOf(item)
            val itemStart = checklistContentStart(items, index)
            val itemSpans = spans.mapNotNull { span ->
                val from = itemStart
                val to = from + item.text.length
                val start = maxOf(span.start, from)
                val end = minOf(span.end, to)
                if (end > start) span.copy(start = start - from, end = end - from) else null
            }
            val focus = remember { FocusRequester() }
            LaunchedEffect(state.focusId) {
                if (state.focusId == item.id) {
                    try { focus.requestFocus() } catch (_: Exception) { }
                }
            }
            // Долгое нажатие переключает красный цвет: включить и снова выключить.
            val setRed = { value: Boolean ->
                if (item.red != value) {
                    val start = checklistRedPrefixStart(items, index)
                    item.red = value
                    onPrefixEdit(start, if (value) RED.length else -RED.length)
                }
            }
            // Пустая строка из импорта остаётся пустой строкой без флажка. Тап по ней — начать ввод.
            if (item.text.isEmpty() && !item.draft) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = checkMin)
                        .padding(horizontal = 8.dp)
                        .then(
                            if (!readOnly && !preview) Modifier.clickable {
                                item.draft = true
                                state.focusId = item.id
                            } else Modifier,
                        ),
                )
            } else {
            val itemTextStyle = MaterialTheme.typography.bodyLarge.copy(
                color = (if (item.red) Color(0xFFE53935) else MaterialTheme.colorScheme.onSurface)
                    .copy(alpha = if (item.checked) 0.4f else 1f),
                fontWeight = if (item.red) FontWeight.Bold else null,
                textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None,
            )
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = checkPad)
                    .then(
                        if (preview && !readOnly) Modifier.combinedClickable(
                            onClick = { },
                            onLongClick = { setRed(!item.red) },
                        ) else Modifier,
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppCheckbox(
                    checked = item.checked,
                    enabled = !readOnly,
                    onCheckedChange = {
                        // Префикс «[x] » стоит в начале строки пункта, а не перед его текстом.
                        onPrefixEdit(checklistDonePrefixStart(items, index), if (it) DONE.length else -DONE.length)
                        item.checked = it
                    },
                )
                if (preview && !readOnly) {
                    // В просмотре — обычный текст: поле ввода забирало касание себе, и красный не переключался.
                    Text(
                        text = SpanTransformation(itemSpans).filter(AnnotatedString(item.text)).text,
                        style = itemTextStyle,
                        modifier = Modifier.weight(1f)
                            .heightIn(min = checkMin)
                            .padding(vertical = checkPad),
                    )
                } else BasicTextField(
                    value = item.fieldValue,
                    onValueChange = { value ->
                        val old = item.text
                        val fresh = value.text
                        if (old == fresh) {
                            item.fieldValue = value
                            onSelectionChange(TextRange(itemStart + value.selection.start, itemStart + value.selection.end))
                        } else {
                            var prefix = 0
                            while (prefix < minOf(old.length, fresh.length) && old[prefix] == fresh[prefix]) prefix++
                            var suffix = 0
                            while (suffix < minOf(old.length - prefix, fresh.length - prefix) &&
                                old[old.length - 1 - suffix] == fresh[fresh.length - 1 - suffix]) suffix++
                            val removed = old.length - prefix - suffix
                            val inserted = fresh.length - prefix - suffix
                            item.text = fresh
                            if (fresh.isEmpty()) item.draft = true
                            item.fieldValue = value
                            onTextEdit(
                                itemStart + prefix,
                                removed,
                                inserted,
                                TextRange(itemStart + value.selection.start, itemStart + value.selection.end),
                            )
                        }
                    },
                    readOnly = readOnly || preview,
                    textStyle = itemTextStyle,
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    visualTransformation = SpanTransformation(itemSpans),
                    modifier = Modifier.weight(1f)
                        .heightIn(min = checkMin)
                        .padding(vertical = checkPad)
                        .focusRequester(focus)
                        .onFocusChanged { if (it.isFocused) onSelectionChange(TextRange(itemStart)) },
                    decorationBox = { innerTextField -> innerTextField() },
                )
                if (!readOnly && !preview) {
                    IconButton(onClick = {
                        val (removeStart, length) = checklistRemovalRange(items, index)
                        items.remove(item)
                        onRemoveRanges(listOf(removeStart to length))
                    }) {
                        Icon(Icons.Filled.Close, "Удалить пункт")
                    }
                }
            }
            }
        }
        if (!readOnly && !preview) {
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                    TextButton(onClick = { state.addAfter(items.size - 1) }) { Text("+ Добавить пункт") }
                    if (items.any { it.checked }) {
                        TextButton(onClick = {
                            val ranges = checklistRemovalRangesForChecked(items)
                            state.removeChecked()
                            onRemoveRanges(ranges)
                        }) { Text("Удалить отмеченные") }
                    }
                }
            }
        }
    }
}
