package com.forai.medicalexplorer

import android.content.Context
import org.json.JSONObject

/** Loads the JSON files in assets/data. */
object Repository {

    fun load(context: Context): AppData {
        val components = parseComponents(readAsset(context, "data/components.json"))
        val words = parseWords(readAsset(context, "data/words.json"))
        val rules = parseRules(readAsset(context, "data/rules.json"))
        val examples = try {
            parseExamples(readAsset(context, "data/examples.json"))
        } catch (e: Exception) {
            emptyList()
        }
        val user = UserStore.load(context)
        return AppData(components + user.components, words + user.words, rules, examples)
    }

    private fun parseExamples(text: String): List<String> {
        val array = JSONObject(text).getJSONArray("words")
        val list = ArrayList<String>(array.length())
        for (i in 0 until array.length()) {
            val word = array.optString(i).trim()
            if (word.isNotEmpty()) list.add(word)
        }
        return list
    }

    private fun readAsset(context: Context, path: String): String =
        context.assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() }

    private fun parseComponents(text: String): List<Component> {
        val array = JSONObject(text).getJSONArray("entries")
        val list = ArrayList<Component>(array.length())
        for (i in 0 until array.length()) {
            val o = array.getJSONObject(i)
            val type = PartType.parse(o.optString("type")) ?: continue
            val formsJson = o.optJSONArray("forms") ?: continue
            val forms = ArrayList<String>()
            for (j in 0 until formsJson.length()) {
                val form = formsJson.optString(j).trim()
                if (form.isNotEmpty()) forms.add(form)
            }
            if (forms.isEmpty()) continue
            list.add(
                Component(
                    id = o.optString("id", "c$i"),
                    type = type,
                    category = o.optString("category", "General"),
                    forms = forms,
                    meaning = o.optString("meaning"),
                    origin = o.optString("origin"),
                    example = o.optString("example")
                )
            )
        }
        return list
    }

    private fun parseWords(text: String): List<Word> {
        val array = JSONObject(text).getJSONArray("entries")
        val list = ArrayList<Word>(array.length())
        for (i in 0 until array.length()) {
            val o = array.getJSONObject(i)
            val term = o.optString("term").trim()
            if (term.isEmpty()) continue
            list.add(
                Word(
                    id = o.optString("id", "w$i"),
                    kind = o.optString("kind", "derived"),
                    category = o.optString("category", "General"),
                    term = term,
                    meaning = o.optString("meaning"),
                    origin = o.optString("origin"),
                    example = o.optString("example")
                )
            )
        }
        return list
    }

    private fun parseRules(text: String): Rules {
        val d = Rules()
        val root = JSONObject(text)
        val structure = root.optJSONObject("structure")
        val vowel = root.optJSONObject("combiningVowel")
        val msg = root.optJSONObject("messages")
        val dm = d.messages
        return Rules(
            vowels = root.optString("vowels", d.vowels).lowercase(),
            maxComponentLength = root.optInt("maxComponentLength", d.maxComponentLength),
            minRoots = structure?.optInt("minRoots", d.minRoots) ?: d.minRoots,
            maxPrefixes = structure?.optInt("maxPrefixes", d.maxPrefixes) ?: d.maxPrefixes,
            maxSuffixes = structure?.optInt("maxSuffixes", d.maxSuffixes) ?: d.maxSuffixes,
            prefixMustBeFirst = structure?.optBoolean("prefixMustBeFirst", d.prefixMustBeFirst) ?: d.prefixMustBeFirst,
            suffixMustBeLast = structure?.optBoolean("suffixMustBeLast", d.suffixMustBeLast) ?: d.suffixMustBeLast,
            vowelRootToRoot = vowel?.optBoolean("rootToRoot", d.vowelRootToRoot) ?: d.vowelRootToRoot,
            vowelRootToConsonantSuffix = vowel?.optBoolean("rootToConsonantSuffix", d.vowelRootToConsonantSuffix)
                ?: d.vowelRootToConsonantSuffix,
            maxVowelsPerJoint = vowel?.optInt("maxPerJoint", d.maxVowelsPerJoint) ?: d.maxVowelsPerJoint,
            messages = Rules.Messages(
                noRoot = msg?.optString("noRoot", dm.noRoot) ?: dm.noRoot,
                manyPrefixes = msg?.optString("manyPrefixes", dm.manyPrefixes) ?: dm.manyPrefixes,
                manySuffixes = msg?.optString("manySuffixes", dm.manySuffixes) ?: dm.manySuffixes,
                prefixFirst = msg?.optString("prefixFirst", dm.prefixFirst) ?: dm.prefixFirst,
                suffixLast = msg?.optString("suffixLast", dm.suffixLast) ?: dm.suffixLast,
                needVowelRootRoot = msg?.optString("needVowelRootRoot", dm.needVowelRootRoot) ?: dm.needVowelRootRoot,
                needVowelRootSuffix = msg?.optString("needVowelRootSuffix", dm.needVowelRootSuffix)
                    ?: dm.needVowelRootSuffix,
                extraVowels = msg?.optString("extraVowels", dm.extraVowels) ?: dm.extraVowels,
                unrecognized = msg?.optString("unrecognized", dm.unrecognized) ?: dm.unrecognized
            )
        )
    }
}
