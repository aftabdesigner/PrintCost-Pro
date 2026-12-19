package com.printcostpro.core.common.quote

object NameUniqueness {
    fun normalize(value: String): String = value.trim().lowercase()

    fun isDuplicate(
        candidate: String,
        existing: Iterable<String>,
        ignore: String? = null,
    ): Boolean {
        val needle = normalize(candidate)
        if (needle.isEmpty()) return false
        val ignored = ignore?.let(::normalize)
        return existing.any { value ->
            val current = normalize(value)
            current == needle && current != ignored
        }
    }
}
