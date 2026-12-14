package com.example.voice

object BanglaSentenceChunker {
    private const val DEFAULT_MAX_CHUNK_CHARS = 240
    private val URL_REGEX = Regex("""https?://\S+""")
    private val MARKDOWN_CHARS_REGEX = Regex("""[*_`#~>\[\]]+""")
    private val WHITESPACE_REGEX = Regex("""[ \t]+""")
    private val SENTENCE_SPLIT_REGEX = Regex("""(?<=[।.!?])\s+|\n+""")
    private val BENGALI_CHAR_REGEX = Regex("""[\u0980-\u09FF]""")

    fun containsBengaliScript(text: String): Boolean {
        return BENGALI_CHAR_REGEX.containsMatchIn(text)
    }

    fun cleanForSpeech(raw: String): String {
        if (raw.isBlank()) return ""
        return raw
            .replace(URL_REGEX, " link ")
            .replace(MARKDOWN_CHARS_REGEX, " ")
            .replace("•", ". ")
            .replace("—", ", ")
            .replace(WHITESPACE_REGEX, " ")
            .trim()
    }

    fun chunk(rawText: String, maxChunkChars: Int = DEFAULT_MAX_CHUNK_CHARS): List<String> {
        val cleaned = cleanForSpeech(rawText)
        if (cleaned.isBlank()) return emptyList()

        val limit = maxChunkChars.coerceAtLeast(40)
        val rawSentences = cleaned.split(SENTENCE_SPLIT_REGEX)
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val chunks = mutableListOf<String>()
        for (sentence in rawSentences) {
            if (sentence.length <= limit) {
                chunks.add(sentence)
            } else {
                chunks.addAll(splitByWords(sentence, limit))
            }
        }
        return chunks
    }

    /**
     * Fallback transliteration used only when a device lacks an installed Bengali TTS voice pack,
     * allowing an English TTS engine to speak Bengali text phonetically rather than failing silently.
     */
    fun transliterateBanglaToPhoneticLatin(input: String): String {
        if (!containsBengaliScript(input)) return input
        val normalized = input
            .replace("\u09A1\u09BC", "\u09DC")
            .replace("\u09A2\u09BC", "\u09DD")
            .replace("\u09AF\u09BC", "\u09DF")
        val out = StringBuilder(normalized.length * 2)
        for (ch in normalized) {
            val mapped = BANGLA_PHONETIC_MAP[ch]
            if (mapped != null) {
                out.append(mapped)
            } else {
                out.append(ch)
            }
        }
        return out.toString()
            .replace("।", ".")
            .replace(WHITESPACE_REGEX, " ")
            .trim()
    }

    private fun splitByWords(sentence: String, limit: Int): List<String> {
        val words = sentence.split(Regex("""\s+""")).filter { it.isNotBlank() }
        if (words.isEmpty()) return emptyList()

        val result = mutableListOf<String>()
        val current = StringBuilder()

        for (word in words) {
            if (word.length > limit) {
                if (current.isNotEmpty()) {
                    result.add(current.toString().trim())
                    current.clear()
                }
                var start = 0
                while (start < word.length) {
                    val end = (start + limit).coerceAtMost(word.length)
                    result.add(word.substring(start, end))
                    start = end
                }
                continue
            }

            if (current.isEmpty()) {
                current.append(word)
            } else if (current.length + 1 + word.length <= limit) {
                current.append(' ').append(word)
            } else {
                result.add(current.toString().trim())
                current.clear()
                current.append(word)
            }
        }
        if (current.isNotEmpty()) {
            result.add(current.toString().trim())
        }
        return result
    }

    private val BANGLA_PHONETIC_MAP: Map<Char, String> = mapOf(
        'অ' to "o", 'আ' to "a", 'ই' to "i", 'ঈ' to "ee", 'উ' to "u", 'ঊ' to "oo",
        'ঋ' to "ri", 'এ' to "e", 'ঐ' to "oi", 'ও' to "o", 'ঔ' to "ou",
        'া' to "a", 'ি' to "i", 'ী' to "ee", 'ু' to "u", 'ূ' to "oo",
        'ৃ' to "ri", 'ে' to "e", 'ৈ' to "oi", 'ো' to "o", 'ৌ' to "ou",
        'ক' to "k", 'খ' to "kh", 'গ' to "g", 'ঘ' to "gh", 'ঙ' to "ng",
        'চ' to "ch", 'ছ' to "chh", 'জ' to "j", 'ঝ' to "jh", 'ঞ' to "n",
        'ট' to "t", 'ঠ' to "th", 'ড' to "d", 'ঢ' to "dh", 'ণ' to "n",
        'ত' to "t", 'থ' to "th", 'দ' to "d", 'ধ' to "dh", 'ন' to "n",
        'প' to "p", 'ফ' to "f", 'ব' to "b", 'ভ' to "bh", 'ম' to "m",
        'য' to "j", 'র' to "r", 'ল' to "l", 'শ' to "sh", 'ষ' to "sh",
        'স' to "s", 'হ' to "h",
        '\u09DC' to "r", '\u09DD' to "rh", '\u09DF' to "y",
        'ৎ' to "t", 'ং' to "ng", 'ঃ' to "h", 'ঁ' to "", '্' to "", '়' to "",
        '০' to "0", '১' to "1", '২' to "2", '৩' to "3", '৪' to "4",
        '৫' to "5", '৬' to "6", '৭' to "7", '৮' to "8", '৯' to "9",
    )
}
