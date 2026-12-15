package com.forai.medicalexplorer

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException

/** What an export or an import covers. */
enum class DataScope(val label: String, val detail: String, val key: String) {
    FULL("Full", "Words, terms and app settings", "full"),
    WORDS("Words", "Words only", "words"),
    TERMS("Terms", "Prefixes, roots and suffixes only", "terms")
}

/** Entries the user added or imported. */
class UserData(val components: List<Component>, val words: List<Word>) {
    companion object {
        val Empty = UserData(emptyList(), emptyList())
    }
}

/** What was found inside an imported file. A null list means the file does not have that part. */
class ParsedFile(
    val terms: List<Component>?,
    val words: List<Word>?,
    val settings: AppSettings?
)

class MergeResult(
    val user: UserData,
    val addedTerms: Int,
    val addedWords: Int,
    val duplicates: Int,
    val invalid: Int
)

/** Reads and writes the JSON used by exports and by the private user file. */
object DataFile {
    private const val APP = "medicalexplorer"
    private const val FORMAT = 1

    fun write(
        components: List<Component>,
        words: List<Word>,
        settings: AppSettings?,
        scope: DataScope
    ): String {
        val root = JSONObject()
        root.put("app", APP)
        root.put("format", FORMAT)
        root.put("scope", scope.key)
        root.put("exported", java.time.LocalDate.now().toString())
        if (scope != DataScope.WORDS) root.put("terms", termsToJson(components))
        if (scope != DataScope.TERMS) root.put("words", wordsToJson(words))
        if (scope == DataScope.FULL && settings != null) root.put("settings", settingsToJson(settings))
        return root.toString(2)
    }

    /** Returns null when the text is not a data file. */
    fun parse(text: String, current: AppSettings): ParsedFile? {
        val root = try {
            JSONObject(text.trimStart('\uFEFF'))
        } catch (e: Exception) {
            return null
        }
        val termsJson = root.optJSONArray("terms")
        val wordsJson = root.optJSONArray("words")
        val settingsJson = root.optJSONObject("settings")
        if (termsJson == null && wordsJson == null && settingsJson == null) return null

        var terms: List<Component>? = null
        if (termsJson != null) {
            val list = ArrayList<Component>()
            for (i in 0 until termsJson.length()) {
                val o = termsJson.optJSONObject(i) ?: continue
                val c = termFromJson(o)
                if (c != null) list.add(c)
            }
            terms = list
        }
        var words: List<Word>? = null
        if (wordsJson != null) {
            val list = ArrayList<Word>()
            for (i in 0 until wordsJson.length()) {
                val o = wordsJson.optJSONObject(i) ?: continue
                val w = wordFromJson(o)
                if (w != null) list.add(w)
            }
            words = list
        }
        val settings = if (settingsJson != null) settingsFromJson(settingsJson, current) else null
        return ParsedFile(terms, words, settings)
    }

    private fun termsToJson(components: List<Component>): JSONArray {
        val array = JSONArray()
        for (c in components) {
            val o = JSONObject()
            o.put("type", c.type.label.lowercase())
            o.put("category", c.category)
            o.put("forms", JSONArray(c.forms))
            o.put("meaning", c.meaning)
            if (c.origin.isNotBlank()) o.put("origin", c.origin)
            if (c.example.isNotBlank()) o.put("example", c.example)
            array.put(o)
        }
        return array
    }

    private fun wordsToJson(words: List<Word>): JSONArray {
        val array = JSONArray()
        for (w in words) {
            val o = JSONObject()
            o.put("term", w.term)
            o.put("category", w.category)
            o.put("meaning", w.meaning)
            if (w.origin.isNotBlank()) o.put("origin", w.origin)
            if (w.example.isNotBlank()) o.put("example", w.example)
            array.put(o)
        }
        return array
    }

    private fun settingsToJson(s: AppSettings): JSONObject {
        val o = JSONObject()
        o.put("mode", s.mode.key)
        o.put("palette", s.paletteId)
        o.put("amoled", s.amoled)
        o.put("textSize", s.textSize)
        o.put("showExamples", s.showExamples)
        return o
    }

    private fun settingsFromJson(o: JSONObject, current: AppSettings): AppSettings {
        val palette = o.optString("palette", current.paletteId)
        val paletteKnown = palette == Palettes.DYNAMIC_ID || Palettes.all.any { it.id == palette }
        return AppSettings(
            mode = ThemeMode.fromKey(o.optString("mode", current.mode.key)),
            paletteId = if (paletteKnown) palette else current.paletteId,
            amoled = o.optBoolean("amoled", current.amoled),
            textSize = o.optInt("textSize", current.textSize).coerceIn(0, TextSizes.labels.size - 1),
            showExamples = o.optBoolean("showExamples", current.showExamples)
        )
    }

    private fun termFromJson(o: JSONObject): Component? {
        val type = PartType.parse(o.optString("type")) ?: return null
        val formsJson = o.optJSONArray("forms") ?: return null
        val forms = ArrayList<String>()
        for (i in 0 until formsJson.length()) {
            val form = formsJson.optString(i).trim()
            if (form.isNotEmpty()) forms.add(form)
        }
        if (forms.isEmpty()) return null
        return Component(
            id = o.optString("id"),
            type = type,
            category = o.optString("category"),
            forms = forms,
            meaning = o.optString("meaning"),
            origin = o.optString("origin"),
            example = o.optString("example")
        )
    }

    private fun wordFromJson(o: JSONObject): Word? {
        val term = o.optString("term").trim()
        if (term.isEmpty()) return null
        return Word(
            id = o.optString("id"),
            kind = "derived",
            category = o.optString("category"),
            term = term,
            meaning = o.optString("meaning"),
            origin = o.optString("origin"),
            example = o.optString("example")
        )
    }

    /** Adds the entries of [parsed] that are valid and new. Existing entries are never changed. */
    fun merge(
        parsed: ParsedFile,
        scope: DataScope,
        existingComponents: List<Component>,
        existingWords: List<Word>,
        user: UserData
    ): MergeResult {
        val allComponents = ArrayList(existingComponents)
        val allWords = ArrayList(existingWords)
        val userComponents = ArrayList(user.components)
        val userWords = ArrayList(user.words)
        var addedTerms = 0
        var addedWords = 0
        var duplicates = 0
        var invalid = 0

        if (scope != DataScope.WORDS) {
            for (c in parsed.terms.orEmpty()) {
                val draft = Entries.Draft(
                    c.type, c.forms.joinToString(", "), c.meaning, c.category, c.origin, c.example
                )
                if (Entries.invalid(draft) != null) {
                    invalid++
                } else if (Entries.duplicate(draft, allComponents, allWords)) {
                    duplicates++
                } else {
                    val made = Entries.newComponent(c.type, draft, Entries.newId())
                    allComponents.add(made)
                    userComponents.add(made)
                    addedTerms++
                }
            }
        }
        if (scope != DataScope.TERMS) {
            for (w in parsed.words.orEmpty()) {
                val draft = Entries.Draft(null, w.term, w.meaning, w.category, w.origin, w.example)
                if (Entries.invalid(draft) != null) {
                    invalid++
                } else if (Entries.duplicate(draft, allComponents, allWords)) {
                    duplicates++
                } else {
                    val made = Entries.newWord(draft, Entries.newId())
                    allWords.add(made)
                    userWords.add(made)
                    addedWords++
                }
            }
        }
        return MergeResult(UserData(userComponents, userWords), addedTerms, addedWords, duplicates, invalid)
    }
}

/** Keeps the user's own entries in the app's private storage. */
object UserStore {
    private const val FILE = "user_entries.json"

    fun load(context: Context): UserData {
        val file = File(context.filesDir, FILE)
        if (!file.exists()) return UserData.Empty
        return try {
            val parsed = DataFile.parse(file.readText(Charsets.UTF_8), AppSettings())
                ?: return UserData.Empty
            val components = ArrayList<Component>()
            for (c in parsed.terms.orEmpty()) {
                components.add(
                    c.copy(
                        id = c.id.ifEmpty { Entries.newId() },
                        category = c.category.ifEmpty { Entries.DEFAULT_CATEGORY },
                        custom = true
                    )
                )
            }
            val words = ArrayList<Word>()
            for (w in parsed.words.orEmpty()) {
                words.add(
                    w.copy(
                        id = w.id.ifEmpty { Entries.newId() },
                        category = w.category.ifEmpty { Entries.DEFAULT_CATEGORY },
                        custom = true
                    )
                )
            }
            UserData(components, words)
        } catch (e: Exception) {
            UserData.Empty
        }
    }

    fun save(context: Context, data: UserData) {
        val json = userJson(data)
        val file = File(context.filesDir, FILE)
        val temp = File(context.filesDir, "$FILE.tmp")
        temp.writeText(json, Charsets.UTF_8)
        if (!temp.renameTo(file)) {
            file.delete()
            if (!temp.renameTo(file)) throw IOException("Could not save the file.")
        }
    }

    /** The private file keeps ids, which exports leave out. */
    private fun userJson(data: UserData): String {
        val root = JSONObject()
        root.put("format", 1)
        val terms = JSONArray()
        for (c in data.components) {
            val o = JSONObject()
            o.put("id", c.id)
            o.put("type", c.type.label.lowercase())
            o.put("category", c.category)
            o.put("forms", JSONArray(c.forms))
            o.put("meaning", c.meaning)
            o.put("origin", c.origin)
            o.put("example", c.example)
            terms.put(o)
        }
        val words = JSONArray()
        for (w in data.words) {
            val o = JSONObject()
            o.put("id", w.id)
            o.put("term", w.term)
            o.put("category", w.category)
            o.put("meaning", w.meaning)
            o.put("origin", w.origin)
            o.put("example", w.example)
            words.put(o)
        }
        root.put("terms", terms)
        root.put("words", words)
        return root.toString()
    }
}
