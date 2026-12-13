package com.forai.medicalexplorer

import android.os.Bundle
import androidx.activity.ComponentActivity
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MedicalExplorerTheme {
                AppRoot()
            }
        }
    }
}

@Composable
fun AppRoot(vm: AppViewModel = viewModel()) {
    val state = vm.loadState
    val imeOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    BackHandler(enabled = vm.detail == null && vm.screen != Screen.TRANSLATE) {
        vm.screen = Screen.TRANSLATE
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (!imeOpen) {
                NavigationBar {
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
                                onOpen = { vm.detail = it }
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
                                onOpen = { vm.detail = it }
                            )
                        }
                    }
                }
            }
        }
    }

    val info = vm.detail
    if (info != null) {
        DetailSheet(info = info, onDismiss = { vm.detail = null })
    }
}
