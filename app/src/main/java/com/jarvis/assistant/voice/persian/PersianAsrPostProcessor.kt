package com.jarvis.assistant.voice.persian

/**
 * Persian ASR typography cleanup based on the model author's published post-processor.
 * This normalizes orthography and spacing without rewriting recognized words.
 */
object PersianAsrPostProcessor {
    private const val ZWNJ = '\u200C'
    private const val LETTERS = "آابپتثجچحخدذرزژسشصضطظعغفقکگلمنوهی"
    private const val LETTERS_WITHOUT_Y = "آابپتثجچحخدذرزژسشصضطظعغفقکگلمنوه"

    private val miSpace = Regex("(?<![${LETTERS}])(ن?می)\\s+([${LETTERS}]+)(?![${LETTERS}])")
    private val miAttached = Regex("(?<![${LETTERS}])(ن?می)(باش(?:م|ی|د|یم|ید|ند)?|توان(?:م|ی|د|یم|ید|ند)?|شود|شد|کرد|کند|دارد)(?![${LETTERS}])")
    private val haAttached = Regex("([${LETTERS_WITHOUT_Y}]ه)(های(?:م|ت|ش|مان|تان|شان|ی)?|ها)(?![${LETTERS}])")
    private val haSpace = Regex("([${LETTERS}]+)\\s+(های(?:م|ت|ش|مان|تان|شان|ی)?|ها)(?![${LETTERS}])")
    private val silentHSuffix = Regex("([${LETTERS_WITHOUT_Y}]ه)(ای|ام|ات|اش|اید|اند|ی)(?![${LETTERS}])")
    private val tarSuffix = Regex("([${LETTERS_WITHOUT_Y}]ه)(تر|ترین)(?![${LETTERS}])")

    private val compounds = listOf(
        Regex("بین\\s+الملل(ی)?") to "بین${ZWNJ}الملل$1",
        Regex("گران\\s+قیمت") to "گران${ZWNJ}قیمت",
        Regex("فوق\\s+العاده") to "فوق${ZWNJ}العاده",
        Regex("گفت\\s+و\\s+گو") to "گفت${ZWNJ}وگو",
        Regex("جست\\s+و\\s+جو") to "جست${ZWNJ}وجو",
        Regex("پیش\\s+بینی") to "پیش${ZWNJ}بینی",
        Regex("اندازه\\s+گیری") to "اندازه${ZWNJ}گیری",
        Regex("منحصر\\s+به\\s+فرد(ی)?") to "منحصر${ZWNJ}به${ZWNJ}فرد$1",
    )

    fun stripWakePrefix(raw: String, wakePhrase: String = ""): String {
        var text = raw.trim()
        if (wakePhrase.isNotBlank()) {
            val custom = Regex("^" + Regex.escape(wakePhrase.trim()) + "[\\s،؛:,.!?-]*", RegexOption.IGNORE_CASE)
            text = custom.replaceFirst(text, "")
        }
        val prefixes = listOf(
            Regex("^(?:hey\\s+)?jarvis[\\s،؛:,.!?-]*", RegexOption.IGNORE_CASE),
            Regex("^(?:هی\\s+)?جارویس[\\s،؛:,.!?-]*"),
        )
        prefixes.forEach { text = it.replaceFirst(text, "") }
        return text.trim()
    }

    fun process(raw: String): String {
        var text = raw.replace('ي', 'ی').replace('ك', 'ک')
        text = miSpace.replace(text) { match ->
            val prefix = match.groupValues[1]
            val stem = match.groupValues[2]
            if (stem in setOf("ان", "وه", "ز", "هن", "راث", "لاد", "خ")) match.value
            else "$prefix$ZWNJ$stem"
        }
        text = miAttached.replace(text, "$1$ZWNJ$2")
        text = haAttached.replace(text, "$1$ZWNJ$2")
        text = haSpace.replace(text, "$1$ZWNJ$2")
        text = silentHSuffix.replace(text, "$1$ZWNJ$2")
        text = tarSuffix.replace(text, "$1$ZWNJ$2")
        compounds.forEach { (pattern, replacement) -> text = pattern.replace(text, replacement) }

        return text
            .replace(Regex("\\s*${ZWNJ}\\s*"), ZWNJ.toString())
            .replace(Regex("${ZWNJ}+"), ZWNJ.toString())
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
