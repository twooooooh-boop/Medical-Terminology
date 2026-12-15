package com.forai.medicalexplorer

import android.app.Application
import android.net.Uri
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.List as ListIcon
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

enum class Screen(val label: String, val icon: ImageVector) {
    TRANSLATE("Translate", Icons.Filled.Edit),
    WORDS("Words", Icons.Filled.ListIcon),
    TERMS("Terms", Icons.Filled.Build),
    SETTINGS("Settings", Icons.Filled.Settings)
}

sealed interface LoadState {
    object Loading : LoadState

    class Failed(val message: String) : LoadState

    class Ready(
        val translator: Translator,
        val wordItems: List<LibraryItem>,
        val termItems: List<LibraryItem>,
        val wordCategories: List<String>,
        val termCategories: List<String>,
        val examples: List<String>,
        val data: AppData
    ) : LoadState
}

private const val MaxImportBytes = 10 * 1024 * 1024

private val FallbackExamples = listOf(
    "gastritis",
    "cardiology",
    "arthritis",
    "dermatitis",
    "nephritis",
    "hepatitis"
)

class AppViewModel(application: Application) : AndroidViewModel(application) {

    var loadState: LoadState by mutableStateOf<LoadState>(LoadState.Loading)
        private set

    var settings by mutableStateOf(SettingsStore.load(application))
        private set

    var screen by mutableStateOf(Screen.TRANSLATE)

    var translateInput by mutableStateOf("")

    var wordsQuery by mutableStateOf("")
    var wordsCategory by mutableStateOf<String?>(null)

    var termsQuery by mutableStateOf("")
    var termsType by mutableStateOf<String?>(null)
    var termsCategory by mutableStateOf<String?>(null)

    var detail by mutableStateOf<DetailInfo?>(null)

    /** A message for the person, shown in a dialog until dismissed. */
    var notice by mutableStateOf<String?>(null)

    init {
        load()
    }

    fun updateSettings(new: AppSettings) {
        settings = new
        SettingsStore.save(getApplication<Application>(), new)
    }

    private fun build(): LoadState.Ready {
        val data = Repository.load(getApplication<Application>())
        val wordItems = Library.fromWords(data.words)
        val termItems = Library.fromComponents(data.components)
        return LoadState.Ready(
            translator = Translator(data.components, data.words, data.rules),
            wordItems = wordItems,
            termItems = termItems,
            wordCategories = Library.categories(wordItems),
            termCategories = Library.categories(termItems),
            examples = if (data.examples.size >= 6) data.examples else FallbackExamples,
            data = data
        )
    }

    fun load() {
        loadState = LoadState.Loading
        viewModelScope.launch(Dispatchers.Default) {
            try {
                loadState = build()
            } catch (e: Exception) {
                loadState = LoadState.Failed(e.message ?: "Could not load the data files.")
            }
        }
    }

    /** Reloads the lists after the user's entries changed, without showing the loading screen. */
    private fun refresh() {
        try {
            loadState = build()
        } catch (e: Exception) {
            loadState = LoadState.Failed(e.message ?: "Could not load the data files.")
        }
    }

    /** Adds one word or term. Returns a message when it cannot be added, otherwise null. */
    fun addEntry(draft: Entries.Draft): String? {
        val ready = loadState as? LoadState.Ready
            ?: return "The data is still loading. Try again in a moment."
        val problem = Entries.problem(draft, ready.data.components, ready.data.words)
        if (problem != null) return problem
        val app = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val user = UserStore.load(app)
                val id = Entries.newId()
                val type = draft.type
                val updated = if (type == null) {
                    UserData(user.components, user.words + Entries.newWord(draft, id))
                } else {
                    UserData(user.components + Entries.newComponent(type, draft, id), user.words)
                }
                UserStore.save(app, updated)
                refresh()
            } catch (e: Exception) {
                notice = "The entry could not be saved."
            }
        }
        return null
    }

    /** Deletes an entry that the user added. Built-in entries are never deleted. */
    fun deleteCustom(info: DetailInfo) {
        if (!info.custom || info.id.isEmpty()) return
        val app = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val user = UserStore.load(app)
                val updated = UserData(
                    user.components.filter { it.id != info.id },
                    user.words.filter { it.id != info.id }
                )
                UserStore.save(app, updated)
                refresh()
            } catch (e: Exception) {
                notice = "The entry could not be deleted."
            }
        }
    }

    fun exportTo(uri: Uri, scope: DataScope) {
        val ready = loadState as? LoadState.Ready
        if (ready == null) {
            notice = "The data is still loading. Try again in a moment."
            return
        }
        val app = getApplication<Application>()
        val current = settings
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val text = DataFile.write(ready.data.components, ready.data.words, current, scope)
                val stream = app.contentResolver.openOutputStream(uri, "wt")
                    ?: throw java.io.IOException("No output")
                stream.use { it.write(text.toByteArray(Charsets.UTF_8)) }
                notice = when (scope) {
                    DataScope.FULL -> "Exported ${ready.data.words.size} words, ${ready.data.components.size} terms and your settings."
                    DataScope.WORDS -> "Exported ${ready.data.words.size} words."
                    DataScope.TERMS -> "Exported ${ready.data.components.size} terms."
                }
            } catch (e: Exception) {
                notice = "The export failed. Choose another location and try again."
            }
        }
    }

    fun importFrom(uri: Uri, scope: DataScope) {
        val ready = loadState as? LoadState.Ready
        if (ready == null) {
            notice = "The data is still loading. Try again in a moment."
            return
        }
        val app = getApplication<Application>()
        val current = settings
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val text = readText(app, uri)
                val parsed = DataFile.parse(text, current)
                if (parsed == null) {
                    notice = "This file is not a Medical Explorer data file."
                    return@launch
                }
                if (scope == DataScope.WORDS && parsed.words == null) {
                    notice = "This file has no words to import."
                    return@launch
                }
                if (scope == DataScope.TERMS && parsed.terms == null) {
                    notice = "This file has no terms to import."
                    return@launch
                }

                val result = DataFile.merge(
                    parsed,
                    scope,
                    ready.data.components,
                    ready.data.words,
                    UserStore.load(app)
                )
                val added = result.addedTerms + result.addedWords
                if (added > 0) {
                    UserStore.save(app, result.user)
                    refresh()
                }
                var settingsApplied = false
                if (scope == DataScope.FULL && parsed.settings != null) {
                    updateSettings(parsed.settings)
                    settingsApplied = true
                }

                val lines = ArrayList<String>()
                if (scope != DataScope.TERMS) lines.add("${result.addedWords} words added")
                if (scope != DataScope.WORDS) lines.add("${result.addedTerms} terms added")
                if (result.duplicates > 0) lines.add("${result.duplicates} skipped because they already exist")
                if (result.invalid > 0) lines.add("${result.invalid} skipped because they were incomplete")
                if (settingsApplied) lines.add("Settings restored")
                notice = lines.joinToString("\n")
            } catch (e: Exception) {
                notice = "The file could not be read."
            }
        }
    }

    private fun readText(app: Application, uri: Uri): String {
        val stream = app.contentResolver.openInputStream(uri)
            ?: throw java.io.IOException("No input")
        stream.use { input ->
            val out = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(16 * 1024)
            var total = 0
            while (true) {
                val n = input.read(buffer)
                if (n < 0) break
                total += n
                if (total > MaxImportBytes) throw java.io.IOException("Too large")
                out.write(buffer, 0, n)
            }
            return String(out.toByteArray(), Charsets.UTF_8)
        }
    }
}
