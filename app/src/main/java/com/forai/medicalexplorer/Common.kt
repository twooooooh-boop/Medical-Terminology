package com.forai.medicalexplorer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun ScreenHeader(title: String, subtitle: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Background and text colour for a component type. */
@Composable
fun partColors(type: PartType): Pair<Color, Color> {
    val c = MaterialTheme.colorScheme
    return when (type) {
        PartType.PREFIX -> Pair(c.tertiaryContainer, c.onTertiaryContainer)
        PartType.ROOT -> Pair(c.primaryContainer, c.onPrimaryContainer)
        PartType.SUFFIX -> Pair(c.secondaryContainer, c.onSecondaryContainer)
    }
}

/** Upper-cases the first letter only. */
fun String.capFirst(): String =
    replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }

/** Term text as shown on screen: suffixes stay as written, everything else starts with a capital. */
fun displayTerm(text: String, type: PartType?): String =
    if (type == PartType.SUFFIX) text else text.capFirst()

/** A calm "paper" background for text areas, a little lighter than the screen in both light and dark mode. */
@Composable
fun paperColor(): Color {
    val c = MaterialTheme.colorScheme
    return if (c.background.luminance() > 0.5f) c.surfaceContainerLowest else c.surfaceContainer
}

@Composable
fun Tag(text: String, background: Color, foreground: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(background)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = foreground
        )
    }
}

@Composable
fun TypeTag(type: PartType, modifier: Modifier = Modifier) {
    val colors = partColors(type)
    Tag(type.label, colors.first, colors.second, modifier)
}
