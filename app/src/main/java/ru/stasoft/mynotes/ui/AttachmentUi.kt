package ru.stasoft.mynotes.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.stasoft.mynotes.data.AttachmentEntity
import java.text.DecimalFormat

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun AttachmentStrip(vm: AppViewModel, noteId: Long, readOnly: Boolean) {
    val attachments by remember(noteId) { vm.attachmentsOf(noteId) }.collectAsState(emptyList())
    var selected by remember { mutableStateOf<AttachmentEntity?>(null) }
    var menuFor by remember { mutableStateOf<Long?>(null) }
    var deleting by remember { mutableStateOf<AttachmentEntity?>(null) }
    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val item = selected
        if (uri != null && item != null) vm.saveAttachment(item, uri)
        selected = null
    }
    val pickLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.addAttachment(noteId, uri)
    }

    Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 3.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Файлы", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (!readOnly) IconButton(onClick = { pickLauncher.launch(arrayOf("*/*")) }) {
                Icon(Icons.Filled.AttachFile, contentDescription = "Прикрепить файл")
            }
        }
        if (attachments.isNotEmpty()) LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(attachments, key = { it.id }) { item ->
                Column(Modifier.combinedClickable(onClick = { vm.openAttachment(item) }, onLongClick = { menuFor = item.id }).padding(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Filled.Description, contentDescription = null)
                        Text(item.fileName, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                    }
                    Text(DecimalFormat("#,##0.##").format(item.size / 1024.0) + " КБ", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    DropdownMenu(expanded = menuFor == item.id, onDismissRequest = { menuFor = null }) {
                        DropdownMenuItem(text = { Text("Сохранить") }, leadingIcon = { Icon(Icons.Filled.Download, null) }, onClick = {
                            menuFor = null
                            selected = item
                            saveLauncher.launch(item.fileName)
                        })
                        if (!readOnly) DropdownMenuItem(text = { Text("Удалить") }, leadingIcon = { Icon(Icons.Filled.Delete, null) }, onClick = {
                            menuFor = null
                            deleting = item
                        })
                    }
                }
            }
        }
    }
    deleting?.let { item ->
        AlertDialog(onDismissRequest = { deleting = null }, title = { Text("Удалить вложение?") },
            text = { Text(item.fileName) },
            confirmButton = { androidx.compose.material3.TextButton(onClick = { vm.removeAttachment(item); deleting = null }) { Text("Удалить") } },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { deleting = null }) { Text("Отмена") } })
    }
}
