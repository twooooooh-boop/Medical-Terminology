package com.forai.medicalexplorer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailSheet(info: DetailInfo, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val c = MaterialTheme.colorScheme

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = c.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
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
