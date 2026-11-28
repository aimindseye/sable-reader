package org.sableos.reader.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.sableos.reader.model.PublicationKind
import org.sableos.reader.model.SupportedFiles

private const val PREFS = "sable_reader_file_picker"
private const val KEY_TREE = "tree"
private const val LIST_MAX_HEIGHT_DP = 320

/**
 * The Add button's file list. Android's own picker cannot hide files by name, so this lists a folder the reader chose
 * once (remembered) and shows only the folders in it and the files [scope]'s tab can open (see [SupportedFiles]):
 * tick one or more and press Add. "All files" opens Android's own picker for a file that is labelled oddly.
 */
@Composable
fun SupportedFilePicker(
    scope: PublicationKind?,
    onPick: (List<Uri>) -> Unit,
    onBrowseAll: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    var root by remember { mutableStateOf(prefs.getString(KEY_TREE, null)?.let(Uri::parse)) }
    val chooseFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { tree ->
        if (tree != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(tree, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            prefs.edit().putString(KEY_TREE, tree.toString()).apply()
            root = tree
        }
    }
    val rootDoc = remember(root) { root?.let { runCatching { DocumentFile.fromTreeUri(context, it) }.getOrNull() } }
    var stack by remember(root) { mutableStateOf<List<DocumentFile>>(emptyList()) }
    val current = stack.lastOrNull() ?: rootDoc
    var entries by remember { mutableStateOf<List<DocumentFile>?>(null) }
    val selected = remember { mutableStateListOf<Uri>() }

    LaunchedEffect(current) {
        entries = null
        entries = current?.let { dir ->
            withContext(Dispatchers.IO) {
                runCatching {
                    dir.listFiles()
                        .filter { it.isDirectory || SupportedFiles.matches(it.name, scope) }
                        .sortedWith(compareBy({ !it.isDirectory }, { it.name?.lowercase() }))
                }.getOrDefault(emptyList())
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add ${SupportedFiles.label(scope)}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (rootDoc == null) {
                    Text("Choose the folder where your files are. The Reader remembers it and lists only the files it can open.")
                    TextButton(onClick = { chooseFolder.launch(null) }) { Text("Choose folder") }
                } else {
                    Text(current?.name.orEmpty(), style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    FileList(
                        entries = entries,
                        selected = selected,
                        canGoUp = stack.isNotEmpty(),
                        onUp = { stack = stack.dropLast(1) },
                        onOpen = { stack = stack + it },
                        scope = scope,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = { chooseFolder.launch(null) }) { Text("Change folder") }
                        TextButton(onClick = onBrowseAll) { Text("All files…") }
                    }
                }
                if (rootDoc == null) TextButton(onClick = onBrowseAll) { Text("All files…") }
            }
        },
        confirmButton = {
            TextButton(onClick = { onPick(selected.toList()) }, enabled = selected.isNotEmpty()) {
                Text(if (selected.isEmpty()) "Add" else "Add ${selected.size}")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

@Composable
private fun FileList(
    entries: List<DocumentFile>?,
    selected: MutableList<Uri>,
    canGoUp: Boolean,
    onUp: () -> Unit,
    onOpen: (DocumentFile) -> Unit,
    scope: PublicationKind?,
) {
    when {
        entries == null -> Text("Reading the folder…")
        else -> LazyColumn(Modifier.fillMaxWidth().heightIn(max = LIST_MAX_HEIGHT_DP.dp)) {
            if (canGoUp) item { FileRow("Back up one folder", null, onClick = onUp) }
            items(entries, key = { it.uri.toString() }) { file ->
                val name = file.name ?: "(no name)"
                if (file.isDirectory) {
                    FileRow("📁 $name", null) { onOpen(file) }
                } else {
                    val on = file.uri in selected
                    FileRow(name, on) { if (on) selected.remove(file.uri) else selected.add(file.uri) }
                }
            }
            if (entries.isEmpty()) {
                item { Text("No ${SupportedFiles.label(scope)} here.", Modifier.padding(vertical = 8.dp)) }
            }
        }
    }
}

/** One list row: a name, with a tick box when [checked] is not null; the whole row is the tap target (keyboard too). */
@Composable
private fun FileRow(text: String, checked: Boolean?, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp)
            .semantics(mergeDescendants = true) { contentDescription = text },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (checked != null) Checkbox(checked = checked, onCheckedChange = null)
        Text(text, style = MaterialTheme.typography.bodyLarge, maxLines = 2, modifier = Modifier.weight(1f))
    }
}
