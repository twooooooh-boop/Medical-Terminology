package com.forai.medicalexplorer

enum class PartType(val label: String) {
    PREFIX("Prefix"),
    ROOT("Root"),
    SUFFIX("Suffix");

    companion object {
        fun parse(text: String): PartType? =
            values().firstOrNull { it.label.equals(text.trim(), ignoreCase = true) }
    }
}

/** A prefix, root or suffix. A component can have several written forms, e.g. "a-" and "an-". */
data class Component(
    val id: String,
    val type: PartType,
    val category: String,
    val forms: List<String>,
    val meaning: String,
    val origin: String = "",
    val example: String = ""
) {
    val term: String = forms.joinToString(", ")
}

/** A complete medical word with its meaning. */
data class Word(
    val id: String,
    val kind: String,
    val category: String,
    val term: String,
    val meaning: String,
    val origin: String = "",
    val example: String = ""
)

/** Everything the detail sheet needs to show one entry. */
data class DetailInfo(
    val title: String,
    val kind: String,
    val category: String,
    val meaning: String,
    val origin: String,
    val example: String,
    val partType: PartType?
)

fun Component.toDetail(): DetailInfo =
    DetailInfo(term, type.label, category, meaning, origin, example, type)

fun Word.toDetail(): DetailInfo =
    DetailInfo(term, "Word", category, meaning, origin, example, null)

data class AppData(
    val components: List<Component>,
    val words: List<Word>,
    val rules: Rules,
    val examples: List<String> = emptyList()
)
