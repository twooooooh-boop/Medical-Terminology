package com.forai.medicalexplorer

/** Rules for entries that the user adds or imports. */
object Entries {
    const val DEFAULT_CATEGORY = "Custom"
    private const val MAX_NAME = 80
    private const val MAX_CATEGORY = 60
    private const val MAX_TEXT = 400

    /** What the user typed. [type] is null for a word. For a term, [name] holds the written forms. */
    class Draft(
        val type: PartType?,
        val name: String,
        val meaning: String,
        val category: String,
        val origin: String,
        val example: String
    )

    private var counter = 0L

    fun newId(): String {
        counter++
        return "user-" + System.currentTimeMillis().toString(36) + "-" + counter.toString(36)
    }

    fun keyOf(form: String): String = form.lowercase().trim().replace("-", "")

    /** Turns "a, an" into the written forms of a term. Returns an empty list if a form is not valid. */
    fun parseForms(type: PartType, text: String): List<String> {
        val result = ArrayList<String>()
        for (raw in text.split(',', ';')) {
            val letters = raw.trim().trim('-').trim().lowercase()
            if (letters.isEmpty()) continue
            if (!letters.all { it.isLetter() }) return emptyList()
            val form = if (type == PartType.SUFFIX) "-$letters" else "$letters-"
            if (!result.contains(form)) result.add(form)
        }
        return result
    }

    fun hint(type: PartType): String = when (type) {
        PartType.PREFIX -> "e.g. hyper-"
        PartType.ROOT -> "e.g. gastr-, gastro-"
        PartType.SUFFIX -> "e.g. -itis"
    }

    /** Returns a message when the draft is not usable, otherwise null. */
    fun invalid(d: Draft): String? {
        if (d.name.isBlank()) return if (d.type == null) "Enter the word." else "Enter the term."
        if (d.meaning.isBlank()) return "Enter the meaning."
        if (d.name.trim().length > MAX_NAME) return "The name is too long."
        if (d.category.trim().length > MAX_CATEGORY) return "The category name is too long."
        if (d.meaning.trim().length > MAX_TEXT ||
            d.origin.trim().length > MAX_TEXT ||
            d.example.trim().length > MAX_TEXT
        ) {
            return "One of the texts is too long."
        }
        val type = d.type
        if (type != null && parseForms(type, d.name).isEmpty()) {
            return "Use letters only, for example " + hint(type).removePrefix("e.g. ") + "."
        }
        return null
    }

    fun duplicate(d: Draft, components: List<Component>, words: List<Word>): Boolean {
        val type = d.type
        if (type == null) {
            val term = d.name.trim().lowercase()
            return words.any { it.term.trim().lowercase() == term }
        }
        val keys = parseForms(type, d.name).map { keyOf(it) }
        return components.any { c -> c.type == type && c.forms.any { keyOf(it) in keys } }
    }

    /** Returns a message when the draft cannot be added, otherwise null. */
    fun problem(d: Draft, components: List<Component>, words: List<Word>): String? {
        val bad = invalid(d)
        if (bad != null) return bad
        if (duplicate(d, components, words)) {
            return if (d.type == null) "This word already exists." else "This term already exists."
        }
        return null
    }

    private fun categoryOf(d: Draft): String =
        d.category.trim().ifEmpty { DEFAULT_CATEGORY }

    fun newWord(d: Draft, id: String): Word =
        Word(
            id = id,
            kind = "derived",
            category = categoryOf(d),
            term = d.name.trim(),
            meaning = d.meaning.trim(),
            origin = d.origin.trim(),
            example = d.example.trim(),
            custom = true
        )

    fun newComponent(type: PartType, d: Draft, id: String): Component =
        Component(
            id = id,
            type = type,
            category = categoryOf(d),
            forms = parseForms(type, d.name),
            meaning = d.meaning.trim(),
            origin = d.origin.trim(),
            example = d.example.trim(),
            custom = true
        )
}
