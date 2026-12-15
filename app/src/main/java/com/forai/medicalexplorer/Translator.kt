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
    private val byKey: Map<String, List<Component>>

    init {
        val map = HashMap<String, Component>()
        val all = HashMap<String, MutableList<Component>>()
        for (component in components) {
            for (form in component.forms) {
                val key = keyOf(form)
                if (key.isEmpty()) continue
                if (!map.containsKey(key)) {
                    map[key] = component
                }
                val list = all.getOrPut(key) { ArrayList() }
                if (!list.contains(component)) list.add(component)
            }
        }
        dictionary = map
        byKey = all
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

        // First look for a complete, valid way to build the word. If there is one, use it.
        val strict = segment(clean.filter { it.isLetter() })
        if (strict != null) {
            return Translation(
                input = clean,
                outcome = Outcome.TRANSLATED,
                headline = headlineOf(strict),
                parts = strict,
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

    private fun headlineOf(parts: List<Part>): String {
        val joined = parts.joinToString(", ") { firstMeaning(it.component.meaning) }
        val capitalised = if (joined.isEmpty()) joined else joined.substring(0, 1).uppercase() + joined.substring(1)
        return "$capitalised related"
    }

    private fun typeIndex(type: PartType): Int = when (type) {
        PartType.PREFIX -> 1
        PartType.ROOT -> 2
        PartType.SUFFIX -> 3
    }

    /**
     * Whether a component of [type] may follow a part of kind [prev] (0 = start, 1 = prefix, 2 = root, 3 = suffix),
     * with [gap] combining vowels (0 or 1) in between.
     */
    private fun allowed(prev: Int, type: PartType, first: Char, gap: Int): Boolean {
        return when (prev) {
            0 -> gap == 0 && (type == PartType.PREFIX || type == PartType.ROOT)
            1 -> gap == 0 && type == PartType.ROOT
            2 -> when (type) {
                PartType.PREFIX -> false
                PartType.ROOT -> gap == (if (rules.vowelRootToRoot) 1 else 0)
                PartType.SUFFIX ->
                    gap == (if (rules.vowelRootToConsonantSuffix && !rules.isVowel(first)) 1 else 0)
            }
            else -> false
        }
    }

    /**
     * Finds the best complete way to build [text] as [optional prefix] + roots + [optional suffix],
     * with combining vowels where the rules ask for them. Returns null when no such way exists.
     * Fewer, longer components win.
     */
    private fun segment(text: String): List<Part>? {
        val n = text.length
        if (n == 0) return null
        val inf = Int.MAX_VALUE / 2
        val size = (n + 1) * 4
        // cost[pos * 4 + prev] = cheapest way to finish from pos when the previous part had kind prev.
        val cost = IntArray(size) { inf }
        val stepStart = IntArray(size)
        val stepLength = IntArray(size)
        val stepComponent = arrayOfNulls<Component>(size)
        cost[n * 4 + 2] = 0
        cost[n * 4 + 3] = 0

        for (pos in n - 1 downTo 0) {
            for (prev in 0..2) {
                var best = inf
                var bestStart = 0
                var bestLength = 0
                var bestComponent: Component? = null
                for (gap in 0..1) {
                    val start = pos + gap
                    if (start >= n) continue
                    if (gap == 1 && !rules.isVowel(text[pos])) continue
                    val maxLength = minOf(n - start, rules.maxComponentLength)
                    for (length in 1..maxLength) {
                        val candidates = byKey[text.substring(start, start + length)] ?: continue
                        for (component in candidates) {
                            if (!allowed(prev, component.type, text[start], gap)) continue
                            val rest = cost[(start + length) * 4 + typeIndex(component.type)]
                            if (rest >= inf) continue
                            val total = rest + 1000 - length * length
                            if (total < best) {
                                best = total
                                bestStart = start
                                bestLength = length
                                bestComponent = component
                            }
                        }
                    }
                }
                val index = pos * 4 + prev
                cost[index] = best
                stepStart[index] = bestStart
                stepLength[index] = bestLength
                stepComponent[index] = bestComponent
            }
        }

        if (cost[0] >= inf) return null
        val parts = ArrayList<Part>()
        var pos = 0
        var prev = 0
        while (pos < n) {
            val index = pos * 4 + prev
            val component = stepComponent[index] ?: return null
            val start = stepStart[index]
            val end = start + stepLength[index]
            parts.add(Part(text.substring(start, end), component, start, end))
            pos = end
            prev = typeIndex(component.type)
        }
        return parts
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
