package com.forai.medicalexplorer

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import kotlin.random.Random

@Composable
fun TranslateScreen(
    input: String,
    onInput: (String) -> Unit,
    translator: Translator,
    examples: List<String>,
    showExamples: Boolean,
    onOpen: (DetailInfo) -> Unit
) {
    val translation = remember(translator, input) { translator.translate(input) }
    val focusManager = LocalFocusManager.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            ScreenHeader(
                title = "Translate",
                subtitle = "Break a medical word into its parts"
            )
        }

        item {
            OutlinedTextField(
                value = input,
                onValueChange = { text ->
                    onInput(text.filter { c -> c.isLetter() || c == '-' || c == ' ' })
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = MaterialTheme.shapes.large,
                label = { Text("Medical word") },
                placeholder = { Text("e.g. gastroenteritis") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (input.isNotEmpty()) {
                        IconButton(onClick = { onInput("") }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear")
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
            )
        }

        if (translation == null) {
            if (showExamples) {
                item { ExamplesCard(pool = examples, onPick = onInput) }
            }
            item { HowItWorksCard() }
        } else {
            item { ResultCard(translation, onOpen) }
            if (translation.parts.isNotEmpty() && translation.outcome != Outcome.EXACT) {
                item { Breakdown(translation, onOpen) }
            }
            val known = translation.knownWord
            if (known != null) {
                item { KnownWordCard(known, onOpen) }
            }
            if (translation.errors.isNotEmpty()) {
                item { ErrorsCard(translation.errors) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExamplesCard(pool: List<String>, onPick: (String) -> Unit) {
    // A new set of words is picked every time this screen opens and every time the app comes back to the front.
    var seed by remember { mutableStateOf(Random.nextInt()) }
    val firstStart = remember { booleanArrayOf(true) }
    LifecycleStartEffect(Unit) {
        if (firstStart[0]) {
            firstStart[0] = false
        } else {
            seed = Random.nextInt()
        }
        onStopOrDispose { }
    }
    val picks = remember(pool, seed) { pool.shuffled(Random(seed)).take(6) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Try an example",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (word in picks) {
                    AssistChip(onClick = { onPick(word) }, label = { Text(word.capFirst()) })
                }
            }
        }
    }
}

@Composable
private fun HowItWorksCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "How it works",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TypeTag(PartType.PREFIX)
                TypeTag(PartType.ROOT)
                TypeTag(PartType.SUFFIX)
            }
            Text(
                text = "Most medical words are built from an optional prefix at the start, one or more roots that carry the main meaning, and a suffix at the end.",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = "Roots are joined to each other, and to most suffixes, by a combining vowel (usually o).",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun ResultCard(translation: Translation, onOpen: (DetailInfo) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val ok = translation.outcome == Outcome.EXACT || translation.outcome == Outcome.TRANSLATED
    val container = if (ok) colors.primaryContainer else colors.surfaceVariant
    val content = if (ok) colors.onPrimaryContainer else colors.onSurfaceVariant

    val exactPart = if (translation.outcome == Outcome.EXACT) translation.parts.firstOrNull() else null
    var cardModifier = Modifier.fillMaxWidth()
    if (exactPart != null) {
        cardModifier = cardModifier.clickable { onOpen(exactPart.component.toDetail()) }
    }

    Card(
        modifier = cardModifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = container, contentColor = content)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val label = when (translation.outcome) {
                Outcome.EXACT -> "EXACT MATCH"
                Outcome.TRANSLATED -> "MEANING"
                Outcome.UNRESOLVED -> "NO FULL TRANSLATION"
                Outcome.UNRECOGNIZED -> "NOTHING RECOGNISED"
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = translation.headline.capFirst(),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            if (exactPart != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TypeTag(exactPart.type)
                    Text(
                        text = displayTerm(exactPart.component.term, exactPart.type),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            if (translation.outcome == Outcome.UNRESOLVED) {
                Text(
                    text = "Some parts were found, but the word breaks a rule. Each part could mean:",
                    style = MaterialTheme.typography.bodyMedium
                )
                for (suggestion in translation.suggestions) {
                    Text(
                        text = "\u2022 ${suggestion.capFirst()}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Breakdown(translation: Translation, onOpen: (DetailInfo) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Breakdown",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (part in translation.parts) {
                val colors = partColors(part.type)
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.first)
                        .clickable { onOpen(part.component.toDetail()) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = displayTerm(part.chunk, part.type),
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
            }
        }

        for (part in translation.parts) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpen(part.component.toDetail()) },
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TypeTag(part.type)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "${displayTerm(part.chunk, part.type)} = ${part.component.meaning.capFirst()}",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = displayTerm(part.component.term, part.type),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KnownWordCard(word: Word, onOpen: (DetailInfo) -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpen(word.toDetail()) },
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "FOUND IN WORDS",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Text(
                text = word.meaning.capFirst(),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Text(
                text = word.category,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@Composable
private fun ErrorsCard(errors: List<String>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.Warning, contentDescription = null)
                Text(
                    text = "Problems found",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            for (error in errors) {
                Text(text = error, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
