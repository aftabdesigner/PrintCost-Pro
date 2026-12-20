package com.printcostpro.core.common.text

object PhoneNumbers {
    private val allowed = Regex("[^0-9+\\-() ]")

    fun sanitize(raw: String): String = raw.replace(allowed, "")

    fun isValidOrBlank(raw: String): Boolean = sanitize(raw) == raw
}
