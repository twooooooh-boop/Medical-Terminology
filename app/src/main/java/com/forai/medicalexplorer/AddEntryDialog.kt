package com.forai.medicalexplorer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp

/**
 * Form for adding a word or a term. [onSubmit] returns a message when the entry is not accepted,
 * or null when it was added.
 */
@Composable
fun AddEntryDialog(
    isTerm: Boolean,
    categories: List<String>,
    onSubmit: (Entries.Draft) -> String?,
    onDismiss: () -> Unit
) {
    var type by remember { mutableStateOf(PartType.ROOT) }
    var name by remember { mutableStateOf("") }
    var meaning by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var origin by remember { mutableStateOf("") }
    var example by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var menuOpen by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isTerm) "Add a term" else "Add a word") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isTerm) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (option in PartType.values()) {
                            FilterChip(
                                selected = type == option,
                                onClick = {
                                    type = option
                                    error = null
                                },
                                label = { Text(option.label) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        error = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(if (isTerm) "Term" else "Word") },
                    placeholder = { Text(if (isTerm) Entries.hint(type) else "e.g. gastritis") },
                    supportingText = {
                        if (isTerm) Text("Separate spelling variants with commas")
                    },
                    singleLine = true
                )

                OutlinedTextField(
                    value = meaning,
                    onValueChange = {
                        meaning = it
                        error = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Meaning") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    minLines = 2,
                    maxLines = 4
                )

                Box {
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Category") },
                        placeholder = { Text(Entries.DEFAULT_CATEGORY) },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        singleLine = true,
                        trailingIcon = {
                            IconButton(onClick = { menuOpen = true }) {
                                Icon(
                                    imageVector = Icons.Filled.ArrowDropDown,
                                    contentDescription = "Choose a category"
                                )
                            }
                        }
                    )
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                        modifier = Modifier.heightIn(max = 320.dp)
                    ) {
                        for (option in categories) {
                            DropdownMenuItem(
                                text = { Text(option) },
                                onClick = {
                                    category = option
                                    menuOpen = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = origin,
                    onValueChange = { origin = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Origin (optional)") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    singleLine = true
                )

                OutlinedTextField(
                    value = example,
                    onValueChange = { example = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Example (optional)") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    minLines = 1,
                    maxLines = 3
                )

                val message = error
                if (message != null) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val draft = Entries.Draft(
                    if (isTerm) type else null,
                    name,
                    meaning,
                    category,
                    origin,
                    example
                )
                val result = onSubmit(draft)
                if (result == null) {
                    onDismiss()
                } else {
                    error = result
                }
            }) { Text("Add") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
