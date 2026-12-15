package com.forai.medicalexplorer

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

private val LightScrim = android.graphics.Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
private val DarkScrim = android.graphics.Color.argb(0x80, 0x1b, 0x1b, 0x1b)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: AppViewModel = viewModel()
            val settings = vm.settings
            val dark = isDarkTheme(settings.mode)

            DisposableEffect(dark) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    ) { dark },
                    navigationBarStyle = SystemBarStyle.auto(LightScrim, DarkScrim) { dark }
                )
                onDispose { }
            }

            MedicalExplorerTheme(settings = settings, dark = dark) {
                AppRoot(vm)
            }
        }
    }
}

@Composable
fun AppRoot(vm: AppViewModel) {
    val state = vm.loadState
    val imeOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    // null = no dialog, true = adding a term, false = adding a word
    var adding by remember { mutableStateOf<Boolean?>(null) }

    BackHandler(enabled = vm.detail == null && vm.screen != Screen.TRANSLATE) {
        vm.screen = Screen.TRANSLATE
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (!imeOpen) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                    for (item in Screen.values()) {
                        NavigationBarItem(
                            selected = vm.screen == item,
                            onClick = { vm.screen = item },
                            icon = { Icon(item.icon, contentDescription = null) },
                            label = { Text(item.label) }
                        )
                    }
                }
            }
        }
    ) { inner ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .consumeWindowInsets(inner)
                .imePadding()
        ) {
            when (state) {
                is LoadState.Loading -> {
                    CircularProgressIndicator(Modifier.align(Alignment.Center))
                }

                is LoadState.Failed -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "Could not load the data",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                        Button(onClick = { vm.load() }) { Text("Try again") }
                    }
                }

                is LoadState.Ready -> {
                    Crossfade(targetState = vm.screen, label = "screen") { screen ->
                        when (screen) {
                            Screen.TRANSLATE -> TranslateScreen(
                                input = vm.translateInput,
                                onInput = { vm.translateInput = it },
                                translator = state.translator,
                                examples = state.examples,
                                showExamples = vm.settings.showExamples,
                                onOpen = { vm.detail = it }
                            )

                            Screen.WORDS -> LibraryScreen(
                                title = "Words",
                                subtitle = "Common medical words and their meanings",
                                items = state.wordItems,
                                categories = state.wordCategories,
                                query = vm.wordsQuery,
                                onQuery = { vm.wordsQuery = it },
                                category = vm.wordsCategory,
                                onCategory = { vm.wordsCategory = it },
                                badges = emptyList(),
                                badge = null,
                                onBadge = {},
                                onOpen = { vm.detail = it },
                                onAdd = { adding = false }
                            )

                            Screen.TERMS -> LibraryScreen(
                                title = "Terms",
                                subtitle = "Prefixes, roots and suffixes",
                                items = state.termItems,
                                categories = state.termCategories,
                                query = vm.termsQuery,
                                onQuery = { vm.termsQuery = it },
                                category = vm.termsCategory,
                                onCategory = { vm.termsCategory = it },
                                badges = listOf("Prefix", "Root", "Suffix"),
                                badge = vm.termsType,
                                onBadge = { vm.termsType = it },
                                onOpen = { vm.detail = it },
                                onAdd = { adding = true }
                            )

                            Screen.SETTINGS -> SettingsScreen(
                                settings = vm.settings,
                                onChange = { vm.updateSettings(it) },
                                termCount = state.termItems.size,
                                wordCount = state.wordItems.size,
                                customTermCount = state.data.components.count { it.custom },
                                customWordCount = state.data.words.count { it.custom },
                                onExport = { uri, scope -> vm.exportTo(uri, scope) },
                                onImport = { uri, scope -> vm.importFrom(uri, scope) }
                            )
                        }
                    }
                }
            }
        }
    }

    val info = vm.detail
    if (info != null && state is LoadState.Ready) {
        DetailSheet(
            info = info,
            translator = state.translator,
            onOpen = { vm.detail = it },
            onDelete = { vm.deleteCustom(it) },
            onDismiss = { vm.detail = null }
        )
    }

    val addingTerm = adding
    if (addingTerm != null && state is LoadState.Ready) {
        AddEntryDialog(
            isTerm = addingTerm,
            categories = if (addingTerm) state.termCategories else state.wordCategories,
            onSubmit = { vm.addEntry(it) },
            onDismiss = { adding = null }
        )
    }

    val notice = vm.notice
    if (notice != null) {
        AlertDialog(
            onDismissRequest = { vm.notice = null },
            text = { Text(notice) },
            confirmButton = {
                TextButton(onClick = { vm.notice = null }) { Text("OK") }
            }
        )
    }
}
