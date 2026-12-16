package com.example.data.util

object ProfanityFilter {
    private val blockedWords = listOf(
        "anjing", "babi", "bangsat", "kontol", "memek", "ngentot", "jancok",
        "bajingan", "keparat", "tolol", "goblok", "idiot", "brengsek", "asu",
        "fuck", "shit", "bitch", "asshole", "bastard", "dick", "pussy",
        "penipu", "scam", "judi", "slot", "gacor"
    )

    fun containsProfanity(text: String): Boolean {
        val lower = text.lowercase()
        return blockedWords.any { word ->
            Regex("\\b${Regex.escape(word)}\\b").containsMatchIn(lower)
        }
    }

    fun sanitize(text: String): String {
        var result = text
        for (word in blockedWords) {
            val regex = Regex("\\b${Regex.escape(word)}\\b", RegexOption.IGNORE_CASE)
            result = regex.replace(result) { match ->
                val len = match.value.length
                if (len <= 2) "**" else match.value.first() + "*".repeat(len - 2) + match.value.last()
            }
        }
        return result
    }
}
