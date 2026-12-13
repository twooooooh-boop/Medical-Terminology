package com.forai.medicalexplorer

/** One recognised component inside the typed word. [end] is exclusive. */
data class Part(
    val chunk: String,
    val component: Component,
    val start: Int,
    val end: Int
) {
    val type: PartType get() = component.type
}

enum class Outcome {
    /** The typed text is exactly one known component. */
    EXACT,

    /** The word was split into valid components and a meaning was built. */
    TRANSLATED,

    /** Some components were found but the word breaks a rule. */
    UNRESOLVED,

    /** Nothing in the text was recognised. */
    UNRECOGNIZED
}

data class Translation(
    val input: String,
    val outcome: Outcome,
    val headline: String,
    val parts: List<Part>,
    val errors: List<String>,
    val suggestions: List<String>,
    val knownWord: Word?
)

class Translator(
    private val components: List<Component>,
    private val words: List<Word>,
    private val rules: Rules = Rules()
) {
    private val dictionary: Map<String, Component>

    init {
        val map = HashMap<String, Component>()
        for (component in components) {
            for (form in component.forms) {
                val key = keyOf(form)
                if (key.isNotEmpty() && !map.containsKey(key)) {
                    map[key] = component
                }
            }
        }
        dictionary = map
    }

    private fun keyOf(form: String): String = form.lowercase().trim().replace("-", "")

    private class Decomposed(
        val parts: List<Part>,
        val unknown: List<Pair<Int, Char>>
    )

    private class Assembly(val headline: String?, val error: String?)

    fun translate(rawInput: String): Translation? {
        val clean = rawInput.lowercase().trim()
        if (clean.isEmpty()) return null

        val knownWord = words.firstOrNull { it.term.lowercase() == clean }

        val exact = components.firstOrNull { it.term.lowercase() == clean }
        if (exact != null) {
            return Translation(
                input = clean,
                outcome = Outcome.EXACT,
                headline = exact.meaning,
                parts = listOf(Part(clean, exact, 0, clean.length)),
                errors = emptyList(),
                suggestions = emptyList(),
                knownWord = knownWord
            )
        }

        val decomposed = decompose(clean)
        val parts = decomposed.parts

        val jointErrors = ArrayList<String>()
        val jointPositions = HashSet<Int>()
        for (i in 0 until parts.size - 1) {
            val a = parts[i]
            val b = parts[i + 1]
            if (needsJoint(a, b)) {
                val vowels = ArrayList<Char>()
                for (p in a.end until b.start) {
                    val c = clean[p]
                    if (rules.isVowel(c)) {
                        vowels.add(c)
                        jointPositions.add(p)
                    }
                }
                if (vowels.size > rules.maxVowelsPerJoint) {
                    val extras = vowels.drop(rules.maxVowelsPerJoint)
                    jointErrors.add(
                        rules.messages.extraVowels + "\nExtra vowel(s): " + extras.joinToString(", ")
                    )
                }
            }
        }

        val unknownText = StringBuilder()
        for ((pos, ch) in decomposed.unknown) {
            if (!jointPositions.contains(pos)) unknownText.append(ch)
        }

        if (parts.isEmpty()) {
            val errors = ArrayList<String>()
            errors.add(rules.messages.unrecognized + ": " + unknownText)
            return Translation(
                input = clean,
                outcome = Outcome.UNRECOGNIZED,
                headline = "No match found",
                parts = emptyList(),
                errors = errors,
                suggestions = emptyList(),
                knownWord = knownWord
            )
        }

        val assembly = assemble(parts, clean)

        val errors = ArrayList<String>()
        if (assembly.error != null) errors.add(assembly.error)
        errors.addAll(jointErrors)
        if (unknownText.isNotEmpty()) {
            errors.add(rules.messages.unrecognized + ": " + unknownText)
        }

        val headline = assembly.headline
        return if (headline != null) {
            Translation(clean, Outcome.TRANSLATED, headline, parts, errors, emptyList(), knownWord)
        } else {
            Translation(
                clean,
                Outcome.UNRESOLVED,
                "No match found",
                parts,
                errors,
                parts.map { it.component.meaning },
                knownWord
            )
        }
    }

    private fun decompose(input: String): Decomposed {
        val parts = ArrayList<Part>()
        val unknown = ArrayList<Pair<Int, Char>>()
        var pos = 0
        while (pos < input.length) {
            var found: Component? = null
            var foundLength = 0
            var length = minOf(input.length - pos, rules.maxComponentLength)
            while (length >= 1) {
                val candidate = dictionary[input.substring(pos, pos + length)]
                if (candidate != null) {
                    found = candidate
                    foundLength = length
                    break
                }
                length--
            }
            if (found != null) {
                parts.add(Part(input.substring(pos, pos + foundLength), found, pos, pos + foundLength))
                pos += foundLength
            } else {
                val ch = input[pos]
                if (ch != '-' && ch != ',' && ch != ' ') {
                    unknown.add(Pair(pos, ch))
                }
                pos++
            }
        }
        return Decomposed(parts, unknown)
    }

    /** True when a combining vowel is required between two neighbouring parts. */
    private fun needsJoint(a: Part, b: Part): Boolean {
        if (a.type != PartType.ROOT) return false
        if (b.type == PartType.ROOT) return rules.vowelRootToRoot
        if (b.type == PartType.SUFFIX) {
            return rules.vowelRootToConsonantSuffix && !rules.isVowel(b.chunk[0])
        }
        return false
    }

    private fun countVowels(text: String, from: Int, to: Int): Int {
        var count = 0
        for (p in from until to) {
            if (rules.isVowel(text[p])) count++
        }
        return count
    }

    private fun assemble(parts: List<Part>, clean: String): Assembly {
        val prefixCount = parts.count { it.type == PartType.PREFIX }
        val suffixCount = parts.count { it.type == PartType.SUFFIX }
        val rootCount = parts.count { it.type == PartType.ROOT }

        if (rootCount < rules.minRoots) return Assembly(null, rules.messages.noRoot)
        if (prefixCount > rules.maxPrefixes) return Assembly(null, rules.messages.manyPrefixes)
        if (suffixCount > rules.maxSuffixes) return Assembly(null, rules.messages.manySuffixes)

        for (i in parts.indices) {
            val m = parts[i]
            if (rules.prefixMustBeFirst && m.type == PartType.PREFIX && i != 0) {
                return Assembly(null, rules.messages.prefixFirst)
            }
            if (rules.suffixMustBeLast && m.type == PartType.SUFFIX && i != parts.size - 1) {
                return Assembly(null, rules.messages.suffixLast)
            }
        }

        for (i in 0 until parts.size - 1) {
            val a = parts[i]
            val b = parts[i + 1]
            if (needsJoint(a, b) && countVowels(clean, a.end, b.start) == 0) {
                val message = if (b.type == PartType.ROOT) {
                    rules.messages.needVowelRootRoot
                } else {
                    rules.messages.needVowelRootSuffix
                }
                return Assembly(null, message)
            }
        }

        val pieces = parts.map { firstMeaning(it.component.meaning) }
        val joined = pieces.joinToString(", ")
        val capitalised = if (joined.isEmpty()) joined else joined.substring(0, 1).uppercase() + joined.substring(1)
        return Assembly("$capitalised related", null)
    }

    private fun firstMeaning(meaning: String): String {
        val first = meaning.split(',').firstOrNull { it.isNotEmpty() }
        return first?.trim() ?: meaning
    }
}
