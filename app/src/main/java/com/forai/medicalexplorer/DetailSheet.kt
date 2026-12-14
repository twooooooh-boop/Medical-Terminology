package com.forai.medicalexplorer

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
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scroll = rememberScrollState()
    val c = MaterialTheme.colorScheme

    // For a word, work out which terms it is built from.
    val translation = remember(info, translator) {
        if (info.partType == null) translator.translate(info.title) else null
    }

    LaunchedEffect(info) { scroll.scrollTo(0) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = c.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scroll)
                .padding(start = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DetailCard(
                label = "Term",
                background = c.primary,
                foreground = c.onPrimary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = info.title,
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = c.onPrimary
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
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
                        style = MaterialTheme.typography.titleMedium,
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
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = c.onSecondaryContainer
                    )
                }
            }

            DetailCard(
                label = "Meaning",
                background = c.primaryContainer,
                foreground = c.onPrimaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = info.meaning,
                    style = MaterialTheme.typography.titleLarge,
                    color = c.onPrimaryContainer
                )
            }

            if (translation != null &&
                translation.parts.isNotEmpty() &&
                translation.outcome != Outcome.EXACT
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
                        text = info.origin,
                        style = MaterialTheme.typography.bodyLarge,
                        color = c.onSurfaceVariant
                    )
                }
            }

            if (info.example.isNotBlank()) {
                DetailCard(
                    label = "Example",
                    background = c.surfaceContainerHighest,
                    foreground = c.onSurface,
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, c.outlineVariant)
                ) {
                    Text(
                        text = info.example,
                        style = MaterialTheme.typography.bodyLarge,
                        color = c.onSurface
                    )
                }
            }
        }
    }
}

/** One section of the detail sheet, with its own background colour. */
@Composable
private fun DetailCard(
    label: String,
    background: Color,
    foreground: Color,
    modifier: Modifier = Modifier,
    border: BorderStroke? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    var cardModifier = modifier
        .clip(shape)
        .background(background)
    if (border != null) {
        cardModifier = cardModifier.border(border, shape)
    }
    Column(
        modifier = cardModifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = foreground.copy(alpha = 0.75f)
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
        background = c.secondary,
        foreground = c.onSecondary,
        modifier = Modifier.fillMaxWidth()
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val last = translation.parts.size - 1
            for ((index, part) in translation.parts.withIndex()) {
                val colors = partColors(part.type)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.first)
                            .clickable { onOpen(part.component.toDetail()) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = part.chunk,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.second
                        )
                        Text(
                            text = part.type.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.second
                        )
                    }
                    if (index < last) {
                        Text(
                            text = "+",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = c.onSecondary
                        )
                    }
                }
            }
        }

        for (part in translation.parts) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(c.onSecondary.copy(alpha = 0.14f))
                    .clickable { onOpen(part.component.toDetail()) }
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TypeTag(part.type)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "${part.chunk} = ${part.component.meaning}",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = c.onSecondary
                    )
                    Text(
                        text = part.component.term,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.onSecondary.copy(alpha = 0.75f)
                    )
                }
            }
        }

        if (translation.outcome == Outcome.TRANSLATED) {
            Text(
                text = "Together: ${translation.headline}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = c.onSecondary
            )
        } else {
            Text(
                text = "This word does not split cleanly, so only the parts that were recognised are shown.",
                style = MaterialTheme.typography.bodySmall,
                color = c.onSecondary.copy(alpha = 0.8f)
            )
        }
    }
}
