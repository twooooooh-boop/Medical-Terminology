package com.forai.medicalexplorer

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailSheet(
    info: DetailInfo,
    translator: Translator,
    onOpen: (DetailInfo) -> Unit,
    onDelete: (DetailInfo) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scroll = rememberScrollState()
    val c = MaterialTheme.colorScheme

    // For a word, work out which terms it is built from.
    val translation = remember(info, translator) {
        if (info.partType == null && info.title.all { it.isLetter() }) {
            translator.translate(info.title)
        } else {
            null
        }
    }

    LaunchedEffect(info) { scroll.scrollTo(0) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = c.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scroll)
                .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DetailCard(
                label = "Term",
                background = c.primaryContainer,
                foreground = c.onPrimaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = displayTerm(info.title, info.partType),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = c.onPrimaryContainer
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DetailCard(
                    label = "Type",
                    background = c.tertiaryContainer,
                    foreground = c.onTertiaryContainer,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Text(
                        text = info.kind,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = c.onTertiaryContainer
                    )
                }
                DetailCard(
                    label = "Category",
                    background = c.secondaryContainer,
                    foreground = c.onSecondaryContainer,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Text(
                        text = info.category,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = c.onSecondaryContainer
                    )
                }
            }

            DetailCard(
                label = "Meaning",
                background = paperColor(),
                foreground = c.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, c.outlineVariant)
            ) {
                Text(
                    text = info.meaning.capFirst(),
                    style = MaterialTheme.typography.titleMedium,
                    color = c.onSurface
                )
            }

            // Only show a breakdown when the whole word is built from at least two known parts.
            if (translation != null &&
                translation.outcome == Outcome.TRANSLATED &&
                translation.parts.size >= 2
            ) {
                BuiltFromCard(translation, onOpen)
            }

            if (info.origin.isNotBlank()) {
                DetailCard(
                    label = "Origin",
                    background = c.surfaceVariant,
                    foreground = c.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = info.origin.capFirst(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.onSurfaceVariant
                    )
                }
            }

            if (info.example.isNotBlank()) {
                DetailCard(
                    label = "Example",
                    background = c.surfaceContainerHigh,
                    foreground = c.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = info.example.capFirst(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.onSurface
                    )
                }
            }

            if (info.custom) {
                CustomEntryFooter(onDelete = {
                    onDelete(info)
                    onDismiss()
                })
            }
        }
    }
}

/** Shown for entries the user added: lets the person remove them again. */
@Composable
private fun CustomEntryFooter(onDelete: () -> Unit) {
    var confirming by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Added by you",
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedButton(onClick = { confirming = true }) {
            Text("Delete")
        }
    }
    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text("Delete this entry?") },
            text = { Text("It will be removed from your lists. Built-in entries are not affected.") },
            confirmButton = {
                TextButton(onClick = {
                    confirming = false
                    onDelete()
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { confirming = false }) { Text("Cancel") }
            }
        )
    }
}

/** One section of the detail sheet, with its own soft background colour. */
@Composable
private fun DetailCard(
    label: String,
    background: Color,
    foreground: Color,
    modifier: Modifier = Modifier,
    border: BorderStroke? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    var cardModifier = modifier
        .clip(shape)
        .background(background)
    if (border != null) {
        cardModifier = cardModifier.border(border, shape)
    }
    Column(
        modifier = cardModifier.padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = foreground.copy(alpha = 0.65f)
        )
        content()
    }
}

/** Shows the prefix / root / suffix combination that a word is made of. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BuiltFromCard(translation: Translation, onOpen: (DetailInfo) -> Unit) {
    val c = MaterialTheme.colorScheme
    DetailCard(
        label = "Built from",
        background = c.surfaceContainerHigh,
        foreground = c.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val last = translation.parts.size - 1
            for ((index, part) in translation.parts.withIndex()) {
                val colors = partColors(part.type)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.first)
                            .clickable { onOpen(part.component.toDetail()) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = displayTerm(part.chunk, part.type),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.second
                        )
                        Text(
                            text = part.type.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.second.copy(alpha = 0.75f)
                        )
                    }
                    if (index < last) {
                        Text(
                            text = "+",
                            style = MaterialTheme.typography.titleMedium,
                            color = c.onSurfaceVariant
                        )
                    }
                }
            }
        }

        for (part in translation.parts) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(paperColor())
                    .clickable { onOpen(part.component.toDetail()) }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TypeTag(part.type)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = "${displayTerm(part.chunk, part.type)} = ${part.component.meaning.capFirst()}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = c.onSurface
                    )
                    Text(
                        text = displayTerm(part.component.term, part.type),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.onSurfaceVariant
                    )
                }
            }
        }
    }
}
