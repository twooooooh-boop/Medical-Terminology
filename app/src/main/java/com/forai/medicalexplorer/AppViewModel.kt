package com.forai.medicalexplorer

import android.app.Application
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
        val examples: List<String>
    ) : LoadState
}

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

    init {
        load()
    }

    fun updateSettings(new: AppSettings) {
        settings = new
        SettingsStore.save(getApplication<Application>(), new)
    }

    fun load() {
        loadState = LoadState.Loading
        viewModelScope.launch(Dispatchers.Default) {
            try {
                val data = Repository.load(getApplication<Application>())
                val wordItems = Library.fromWords(data.words)
                val termItems = Library.fromComponents(data.components)
                loadState = LoadState.Ready(
                    translator = Translator(data.components, data.words, data.rules),
                    wordItems = wordItems,
                    termItems = termItems,
                    wordCategories = Library.categories(wordItems),
                    termCategories = Library.categories(termItems),
                    examples = if (data.examples.size >= 6) data.examples else FallbackExamples
                )
            } catch (e: Exception) {
                loadState = LoadState.Failed(e.message ?: "Could not load the data files.")
            }
        }
    }
}
