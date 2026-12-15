package com.forai.medicalexplorer

import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FilledTonalButton
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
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
    onOpen: (DetailInfo) -> Unit,
    onAdd: () -> Unit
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ScreenHeader(
                title = title,
                subtitle = subtitle,
                modifier = Modifier.weight(1f)
            )
            FilledTonalButton(
                onClick = onAdd,
                contentPadding = PaddingValues(start = 12.dp, end = 16.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Add")
            }
        }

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
            modifier = Modifier
                .widthIn(min = 240.dp, max = 320.dp)
                .heightIn(max = 440.dp),
            shape = RoundedCornerShape(20.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 0.dp,
            shadowElevation = 10.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 8.dp)
            )
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 12.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )
            Column(
                modifier = Modifier.padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                MenuRow(
                    text = allLabel,
                    count = null,
                    selected = selected == null,
                    onClick = {
                        onSelect(null)
                        expanded = false
                    }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                for ((name, count) in options) {
                    MenuRow(
                        text = name,
                        count = count,
                        selected = selected == name,
                        onClick = {
                            onSelect(name)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

/** One row of the filter menu: a rounded tile, highlighted when selected. */
@Composable
private fun MenuRow(text: String, count: Int?, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) colors.primaryContainer else colors.surfaceContainerHigh)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = text,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) colors.onPrimaryContainer else colors.onSurface
        )
        if (count != null) {
            Tag(
                text = count.toString(),
                background = if (selected) colors.primary else colors.surfaceVariant,
                foreground = if (selected) colors.onPrimary else colors.onSurfaceVariant
            )
        }
        if (selected) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                tint = colors.onPrimaryContainer
            )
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
    val c = MaterialTheme.colorScheme
    val type = item.detail.partType
    val colors = if (type != null) {
        partColors(type)
    } else {
        Pair(c.primaryContainer, c.onPrimaryContainer)
    }
    val shape = RoundedCornerShape(14.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = endPadding - 4.dp, top = 3.dp, bottom = 3.dp)
            .clip(shape)
            .border(1.dp, c.outlineVariant.copy(alpha = 0.6f), shape)
            .clickable { onOpen(item.detail) }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.first)
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = displayTerm(item.title, type),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.second
            )
            Text(
                text = (type?.label ?: "Word") + if (item.detail.custom) " \u00B7 Custom" else "",
                style = MaterialTheme.typography.labelSmall,
                color = colors.second.copy(alpha = 0.7f)
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(paperColor())
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = item.meaning.capFirst(),
                style = MaterialTheme.typography.bodyMedium,
                color = c.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.category,
                style = MaterialTheme.typography.labelSmall,
                color = c.onSurfaceVariant
            )
        }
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
