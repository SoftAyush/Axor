package com.axor.search

/**
 * Utility to split text into normalized tokens.
 */
object Tokenizer {
    private val delimiters = Regex("[\\s\\p{Punct}]+")

    /**
     * Splits text into lowercase alphanumeric tokens.
     */
    fun tokenize(text: String): Set<String> {
        return text.lowercase()
            .split(delimiters)
            .filter { it.isNotEmpty() && it.any { char -> char.isLetterOrDigit() } }
            .toSet()
    }
}
