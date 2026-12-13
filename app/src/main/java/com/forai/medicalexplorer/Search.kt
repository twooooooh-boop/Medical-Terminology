package com.forai.medicalexplorer

/** One row in the Words or Terms list. */
class LibraryItem(
    val id: String,
    val title: String,
    val category: String,
    val meaning: String,
    val badge: String,
    forms: List<String>,
    val detail: DetailInfo
) {
    /** Lower case forms without hyphens, used for searching and sorting. */
    private val forms: List<String> = forms.map { it.lowercase().replace("-", "") }
    private val meaningLower: String = meaning.lowercase()
    private val categoryLower: String = category.lowercase()

    val sortKey: String = this.forms.firstOrNull() ?: ""

    val letter: Char
        get() {
            val first = sortKey.firstOrNull()
            return if (first != null && first.isLetter()) first.uppercaseChar() else '#'
        }

    /** 0 means no match. Higher is a better match. [query] must be lower case and trimmed. */
    fun score(query: String): Int {
        val q = query.replace("-", "")
        var best = 0
        for (form in forms) {
            val s = when {
                form == q -> 100
                form.startsWith(q) -> 80
                form.contains(q) -> 60
                else -> 0
            }
            if (s > best) best = s
        }
        if (best == 0 && meaningLower.contains(query)) best = 30
        if (best == 0 && categoryLower.contains(query)) best = 10
        return best
    }
}

object Library {
    fun fromComponents(components: List<Component>): List<LibraryItem> =
        components.map {
            LibraryItem(it.id, it.term, it.category, it.meaning, it.type.label, it.forms, it.toDetail())
        }

    fun fromWords(words: List<Word>): List<LibraryItem> =
        words.map {
            LibraryItem(it.id, it.term, it.category, it.meaning, "Word", listOf(it.term), it.toDetail())
        }

    fun filter(
        items: List<LibraryItem>,
        query: String,
        badge: String?,
        category: String?
    ): List<LibraryItem> {
        val q = query.lowercase().trim()
        val base = items.filter {
            (badge == null || it.badge == badge) && (category == null || it.category == category)
        }
        if (q.isEmpty()) return base.sortedBy { it.sortKey }
        val scored = ArrayList<Pair<LibraryItem, Int>>()
        for (item in base) {
            val s = item.score(q)
            if (s > 0) scored.add(Pair(item, s))
        }
        scored.sortWith(compareByDescending<Pair<LibraryItem, Int>> { it.second }.thenBy { it.first.sortKey })
        return scored.map { it.first }
    }

    fun categories(items: List<LibraryItem>): List<String> =
        items.map { it.category }.distinct().sorted()
}
