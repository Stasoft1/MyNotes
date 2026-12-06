package ru.stasoft.mynotes.ui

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

@Composable
fun ChecklistBody(
    state: ChecklistState,
    readOnly: Boolean,
    spans: List<Span>,
    onSelectionChange: (TextRange) -> Unit,
    onTextEdit: (Int, Int, Int, TextRange) -> Unit,
    onPrefixEdit: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val items = state.items
    LazyColumn(modifier) {
        items(items, key = { it.id }) { item ->
            val index = items.indexOf(item)
            val itemStart = items.take(index).sumOf {
                (if (it.checked) DONE.length else 0) +
                    (if (it.red) RED.length else 0) +
                    it.text.replace("\n", ITEM_NEWLINE).length + 1
            } + (if (item.checked) DONE.length else 0) + (if (item.red) RED.length else 0)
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
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 1.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppCheckbox(
                    checked = item.checked,
                    enabled = !readOnly,
                    onCheckedChange = {
                        onPrefixEdit(itemStart, if (it) DONE.length else -DONE.length)
                        item.checked = it
                    },
                )
                BasicTextField(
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
                            item.fieldValue = value
                            onTextEdit(
                                itemStart + prefix,
                                removed,
                                inserted,
                                TextRange(itemStart + value.selection.start, itemStart + value.selection.end),
                            )
                        }
                    },
                    readOnly = readOnly,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (item.checked) 0.4f else 1f),
                        textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None,
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    visualTransformation = SpanTransformation(itemSpans),
                    modifier = Modifier.weight(1f)
                        .heightIn(min = 36.dp)
                        .padding(vertical = 2.dp)
                        .focusRequester(focus)
                        .onFocusChanged { if (it.isFocused) onSelectionChange(TextRange(itemStart)) },
                    decorationBox = { innerTextField -> innerTextField() },
                )
                if (!readOnly) {
                    IconButton(onClick = { items.remove(item) }) {
                        Icon(Icons.Filled.Close, "Удалить пункт")
                    }
                }
            }
        }
        if (!readOnly) {
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                    TextButton(onClick = { state.addAfter(items.size - 1) }) { Text("+ Добавить пункт") }
                    if (items.any { it.checked }) {
                        TextButton(onClick = { state.removeChecked() }) { Text("Удалить отмеченные") }
                    }
                }
            }
        }
    }
}
