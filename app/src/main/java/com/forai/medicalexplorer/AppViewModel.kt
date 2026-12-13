package com.forai.medicalexplorer

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.List as ListIcon
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

enum class Screen(val label: String, val icon: ImageVector) {
    TRANSLATE("Translate", Icons.Filled.Edit),
    WORDS("Words", Icons.Filled.ListIcon),
    TERMS("Terms", Icons.Filled.Build)
}

sealed interface LoadState {
    object Loading : LoadState

    class Failed(val message: String) : LoadState

    class Ready(
        val translator: Translator,
        val wordItems: List<LibraryItem>,
        val termItems: List<LibraryItem>,
        val wordCategories: List<String>,
        val termCategories: List<String>
    ) : LoadState
}

class AppViewModel(application: Application) : AndroidViewModel(application) {

    var loadState: LoadState by mutableStateOf<LoadState>(LoadState.Loading)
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

    fun load() {
        loadState = LoadState.Loading
        viewModelScope.launch(Dispatchers.Default) {
            try {
                val data = Repository.load(getApplication())
                val wordItems = Library.fromWords(data.words)
                val termItems = Library.fromComponents(data.components)
                loadState = LoadState.Ready(
                    translator = Translator(data.components, data.words, data.rules),
                    wordItems = wordItems,
                    termItems = termItems,
                    wordCategories = Library.categories(wordItems),
                    termCategories = Library.categories(termItems)
                )
            } catch (e: Exception) {
                loadState = LoadState.Failed(e.message ?: "Could not load the data files.")
            }
        }
    }
}
