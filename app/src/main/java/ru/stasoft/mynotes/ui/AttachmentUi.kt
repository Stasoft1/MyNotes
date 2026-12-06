package ru.stasoft.mynotes.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.stasoft.mynotes.data.AttachmentEntity
import java.text.DecimalFormat

@Composable
fun AttachmentAddButton(vm: AppViewModel, noteId: Long) {
    val pickLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.addAttachment(noteId, uri)
    }
    StripButton(Icons.Filled.AttachFile, "Прикрепить файл") {
        pickLauncher.launch(arrayOf("*/*"))
    }
}

@Composable
fun AttachmentStrip(vm: AppViewModel, noteId: Long, readOnly: Boolean) {
    val attachments by remember(noteId) { vm.attachmentsOf(noteId) }.collectAsState(emptyList())
    var selected by remember { mutableStateOf<AttachmentEntity?>(null) }
    var menuFor by remember { mutableStateOf<Long?>(null) }
    var deleting by remember { mutableStateOf<AttachmentEntity?>(null) }
    var renaming by remember { mutableStateOf<AttachmentEntity?>(null) }
    var renameValue by remember { mutableStateOf("") }
    var filesExpanded by remember(noteId) { mutableStateOf(false) }

    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val item = selected
        if (uri != null && item != null) vm.saveAttachment(item, uri)
        selected = null
    }

    if (attachments.isNotEmpty()) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 3.dp)) {
            Row(
                Modifier.fillMaxWidth()
                    .then(if (attachments.size > 1) Modifier.clickable { filesExpanded = !filesExpanded } else Modifier)
                    .padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (attachments.size > 1) "Файлы (${attachments.size})" else "Файлы",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                if (attachments.size > 1) {
                    Icon(
                        if (filesExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                        contentDescription = if (filesExpanded) "Свернуть файлы" else "Показать файлы",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (attachments.size == 1 || filesExpanded) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                attachments.forEach { item ->
                    Row(
                        Modifier.fillMaxWidth().padding(start = 8.dp, end = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Description, contentDescription = null)
                        Column(
                            Modifier.weight(1f).clickable { vm.openAttachment(item) }
                                .padding(start = 10.dp, top = 5.dp, bottom = 5.dp),
                        ) {
                            Text(item.fileName, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                            Text(
                                DecimalFormat("#,##0.##").format(item.size / 1024.0) + " КБ",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Box {
                            IconButton(onClick = { menuFor = item.id }) {
                                Icon(Icons.Filled.MoreVert, contentDescription = "Действия с файлом")
                            }
                            DropdownMenu(expanded = menuFor == item.id, onDismissRequest = { menuFor = null }) {
                                DropdownMenuItem(text = { Text("Открыть") }, leadingIcon = { Icon(Icons.Filled.Description, null) },
                                    onClick = { menuFor = null; vm.openAttachment(item) })
                                DropdownMenuItem(text = { Text("Скачать") }, leadingIcon = { Icon(Icons.Filled.Download, null) },
                                    onClick = { menuFor = null; selected = item; saveLauncher.launch(item.fileName) })
                                if (!readOnly) DropdownMenuItem(text = { Text("Переименовать") }, leadingIcon = { Icon(Icons.Filled.Edit, null) },
                                    onClick = { menuFor = null; renameValue = item.fileName; renaming = item })
                                if (!readOnly) DropdownMenuItem(text = { Text("Удалить") }, leadingIcon = { Icon(Icons.Filled.Delete, null) },
                                    onClick = { menuFor = null; deleting = item })
                            }
                        }
                    }
                }
            }
            }
        }
    }

    renaming?.let { item ->
        AlertDialog(
            onDismissRequest = { renaming = null },
            title = { Text("Переименовать файл") },
            text = {
                TextField(
                    value = renameValue,
                    onValueChange = { renameValue = it },
                    singleLine = true,
                    label = { Text("Имя файла") },
                )
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    vm.renameAttachment(item, renameValue)
                    renaming = null
                }) { Text("Сохранить") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { renaming = null }) { Text("Отмена") }
            },
        )
    }

    deleting?.let { item ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Удалить вложение?") },
            text = { Text(item.fileName) },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    vm.removeAttachment(item)
                    deleting = null
                }) { Text("Удалить") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { deleting = null }) { Text("Отмена") }
            },
        )
    }
}
