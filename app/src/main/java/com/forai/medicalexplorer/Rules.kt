package com.forai.medicalexplorer

/** Translator rules. They are loaded from assets/data/rules.json; these defaults are used if a value is missing. */
data class Rules(
    val vowels: String = "aeiou",
    val maxComponentLength: Int = 14,
    val minRoots: Int = 1,
    val maxPrefixes: Int = 1,
    val maxSuffixes: Int = 1,
    val prefixMustBeFirst: Boolean = true,
    val suffixMustBeLast: Boolean = true,
    val vowelRootToRoot: Boolean = true,
    val vowelRootToConsonantSuffix: Boolean = true,
    val maxVowelsPerJoint: Int = 1,
    val messages: Messages = Messages()
) {
    data class Messages(
        val noRoot: String = "Word must contain at least one root",
        val manyPrefixes: String = "Only one prefix is allowed",
        val manySuffixes: String = "Only one suffix is allowed",
        val prefixFirst: String = "Prefix must be the first component",
        val suffixLast: String = "Suffix must be the last component",
        val needVowelRootRoot: String = "Root-to-root connection requires exactly one combining vowel",
        val needVowelRootSuffix: String = "Root-to-suffix connection requires exactly one combining vowel",
        val extraVowels: String = "More than one combining vowel found between components",
        val unrecognized: String = "Unrecognized character(s)"
    )

    fun isVowel(c: Char): Boolean = vowels.indexOf(c) >= 0
}
