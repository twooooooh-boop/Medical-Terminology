package com.forai.medicalexplorer

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private val IndexLetters: List<Char> = ('A'..'Z').toList() + '#'

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LibraryScreen(
    title: String,
    subtitle: String,
    items: List<LibraryItem>,
    categories: List<String>,
    query: String,
    onQuery: (String) -> Unit,
    category: String?,
    onCategory: (String?) -> Unit,
    badges: List<String>,
    badge: String?,
    onBadge: (String?) -> Unit,
    onOpen: (DetailInfo) -> Unit
) {
    val results = remember(items, query, category, badge) {
        Library.filter(items, query, badge, category)
    }
    val searching = query.isNotBlank()
    val grouped = remember(results, searching) {
        if (searching) emptyMap<Char, List<LibraryItem>>() else results.groupBy { it.letter }
    }
    val headerIndex = remember(grouped) {
        val map = HashMap<Char, Int>()
        var position = 0
        for ((letter, group) in grouped) {
            map[letter] = position
            position += 1 + group.size
        }
        map
    }
    val showIndex = !searching && results.isNotEmpty()

    val typeOptions = remember(items) {
        val counts = items.groupingBy { it.badge }.eachCount()
        badges.map { Pair(it, counts[it] ?: 0) }
    }
    val categoryOptions = remember(items, badge) {
        items
            .filter { badge == null || it.badge == badge }
            .groupingBy { it.category }
            .eachCount()
            .toList()
            .sortedBy { it.first }
    }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    var activeLetter by remember { mutableStateOf<Char?>(null) }

    LaunchedEffect(query, category, badge) {
        listState.scrollToItem(0)
    }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(
            title = title,
            subtitle = subtitle,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp)
        )

        OutlinedTextField(
            value = query,
            onValueChange = onQuery,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 8.dp),
            singleLine = true,
            shape = MaterialTheme.shapes.large,
            placeholder = { Text("Search term or meaning") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQuery("") }) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear search")
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() })
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (badges.isNotEmpty()) {
                FilterMenu(
                    modifier = Modifier.weight(0.8f),
                    label = "Type",
                    allLabel = "All types",
                    options = typeOptions,
                    selected = badge,
                    onSelect = onBadge
                )
            }
            FilterMenu(
                modifier = Modifier.weight(1.2f),
                label = "Category",
                allLabel = "All categories",
                options = categoryOptions,
                selected = category,
                onSelect = onCategory
            )
        }

        Text(
            text = "${results.size} of ${items.size} entries",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 4.dp)
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val endPadding = if (showIndex) 34.dp else 20.dp

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                if (results.isEmpty()) {
                    item(key = "empty") { EmptyState() }
                } else if (!searching) {
                    for ((letter, group) in grouped) {
                        stickyHeader(key = "header-$letter") { LetterHeader(letter, endPadding) }
                        items(group, key = { it.id }) { row ->
                            LibraryRow(row, endPadding, onOpen)
                        }
                    }
                } else {
                    items(results, key = { it.id }) { row ->
                        LibraryRow(row, endPadding, onOpen)
                    }
                }
            }

            if (showIndex) {
                AlphabetIndex(
                    letters = IndexLetters,
                    available = grouped.keys,
                    modifier = Modifier.align(Alignment.CenterEnd),
                    onSelect = { letter ->
                        activeLetter = letter
                        val target = headerIndex[letter]
                        if (target != null) {
                            scope.launch { listState.scrollToItem(target) }
                        }
                    },
                    onRelease = { activeLetter = null }
                )
            }

            val bubble = activeLetter
            if (bubble != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(76.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = bubble.toString(),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }
}

/** A drop-down menu used for the Type and Category filters. */
@Composable
private fun FilterMenu(
    modifier: Modifier,
    label: String,
    allLabel: String,
    options: List<Pair<String, Int>>,
    selected: String?,
    onSelect: (String?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val shape = MaterialTheme.shapes.medium
    val active = selected != null

    Box(modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(
                    if (active) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surface
                )
                .border(
                    width = 1.dp,
                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    shape = shape
                )
                .clickable { expanded = true }
                .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = selected ?: allLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 420.dp)
        ) {
            DropdownMenuItem(
                text = { Text(allLabel) },
                onClick = {
                    onSelect(null)
                    expanded = false
                },
                trailingIcon = {
                    if (selected == null) Icon(Icons.Filled.Check, contentDescription = null)
                }
            )
            for ((name, count) in options) {
                DropdownMenuItem(
                    text = { Text("$name ($count)") },
                    onClick = {
                        onSelect(name)
                        expanded = false
                    },
                    trailingIcon = {
                        if (selected == name) Icon(Icons.Filled.Check, contentDescription = null)
                    }
                )
            }
        }
    }
}

/** The A-Z strip on the right edge. Touch or drag it to jump through the list. */
@Composable
private fun AlphabetIndex(
    letters: List<Char>,
    available: Set<Char>,
    modifier: Modifier,
    onSelect: (Char) -> Unit,
    onRelease: () -> Unit
) {
    fun letterAt(y: Float, height: Float): Char? {
        if (height <= 0f) return null
        val index = ((y / height) * letters.size).toInt().coerceIn(0, letters.size - 1)
        for (j in index until letters.size) {
            if (letters[j] in available) return letters[j]
        }
        for (j in index downTo 0) {
            if (letters[j] in available) return letters[j]
        }
        return null
    }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(28.dp)
            .pointerInput(letters, available) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val first = letterAt(down.position.y, size.height.toFloat())
                    if (first != null) onSelect(first)
                    down.consume()
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: break
                        if (!change.pressed) break
                        val letter = letterAt(change.position.y, size.height.toFloat())
                        if (letter != null) onSelect(letter)
                        change.consume()
                    }
                    onRelease()
                }
            }
            .padding(vertical = 6.dp)
    ) {
        for (letter in letters) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = letter.toString(),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (letter in available) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                    }
                )
            }
        }
    }
}

@Composable
private fun LetterHeader(letter: Char, endPadding: androidx.compose.ui.unit.Dp) {
    Text(
        text = letter.toString(),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(start = 20.dp, end = endPadding, top = 6.dp, bottom = 6.dp)
    )
}

@Composable
private fun LibraryRow(
    item: LibraryItem,
    endPadding: androidx.compose.ui.unit.Dp,
    onOpen: (DetailInfo) -> Unit
) {
    val type = item.detail.partType
    val colors = if (type != null) {
        partColors(type)
    } else {
        Pair(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpen(item.detail) }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = endPadding, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(colors.first),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = item.letter.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.second
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = item.meaning,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (type != null) "${type.label} \u00B7 ${item.category}" else item.category,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        HorizontalDivider(
            modifier = Modifier.padding(start = 76.dp, end = endPadding),
            color = MaterialTheme.colorScheme.outlineVariant
        )
    }
}

@Composable
private fun EmptyState() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text("No results", style = MaterialTheme.typography.titleMedium)
        Text(
            "Try a different spelling or clear the filters.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
