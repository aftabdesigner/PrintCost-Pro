package com.printcostpro.core.common.backup

data class BackupSnapshot(
    val version: Int = 1,
    val jobsJson: String = "[]",
    val recipesJson: String = "[]",
    val profileJson: String = "{}",
    val currencyCode: String = "USD",
    val currencySymbol: String = "$",
    val unit: String = "in",
    val theme: String = "System",
    val language: String = "en",
)

object BackupValidator {
    fun validate(raw: String): Result<BackupSnapshot> {
        val text = raw.trim()
        if (text.isEmpty()) {
            return Result.failure(IllegalArgumentException("That file is not a valid PressQuote backup."))
        }
        if (!text.startsWith("{") || !text.endsWith("}")) {
            return Result.failure(IllegalArgumentException("That file is not a valid PressQuote backup."))
        }
        val jobs = extractArray(text, "jobs")
        val recipes = extractArray(text, "recipes")
        val profile = extractObject(text, "profile")
        if (jobs == null || recipes == null || profile == null) {
            return Result.failure(IllegalArgumentException("That file is not a valid PressQuote backup."))
        }
        val unit = extractString(text, "unit") ?: "in"
        val theme = extractString(text, "theme") ?: "System"
        if (unit !in setOf("in", "cm")) {
            return Result.failure(IllegalArgumentException("That file is not a valid PressQuote backup."))
        }
        if (theme !in setOf("System", "Light", "Dark")) {
            return Result.failure(IllegalArgumentException("That file is not a valid PressQuote backup."))
        }
        return Result.success(
            BackupSnapshot(
                jobsJson = jobs,
                recipesJson = recipes,
                profileJson = profile,
                currencyCode = extractString(text, "code") ?: "USD",
                currencySymbol = extractString(text, "cur") ?: "$",
                unit = unit,
                theme = theme,
                language = extractString(text, "lang") ?: "en",
            ),
        )
    }

    fun encode(snapshot: BackupSnapshot): String {
        return buildString {
            append("{")
            append("\"version\":${snapshot.version},")
            append("\"jobs\":${snapshot.jobsJson},")
            append("\"recipes\":${snapshot.recipesJson},")
            append("\"profile\":${snapshot.profileJson},")
            append("\"code\":\"${snapshot.currencyCode}\",")
            append("\"cur\":\"${snapshot.currencySymbol}\",")
            append("\"unit\":\"${snapshot.unit}\",")
            append("\"theme\":\"${snapshot.theme}\",")
            append("\"lang\":\"${snapshot.language}\"")
            append("}")
        }
    }

    private fun extractString(json: String, key: String): String? {
        val token = "\"$key\""
        val start = json.indexOf(token)
        if (start < 0) return null
        val colon = json.indexOf(':', start + token.length)
        if (colon < 0) return null
        val firstQuote = json.indexOf('"', colon + 1)
        if (firstQuote < 0) return null
        val endQuote = json.indexOf('"', firstQuote + 1)
        if (endQuote < 0) return null
        return json.substring(firstQuote + 1, endQuote)
    }

    private fun extractArray(json: String, key: String): String? = extractBalanced(json, key, '[', ']')

    private fun extractObject(json: String, key: String): String? = extractBalanced(json, key, '{', '}')

    private fun extractBalanced(json: String, key: String, open: Char, close: Char): String? {
        val token = "\"$key\""
        val start = json.indexOf(token)
        if (start < 0) return null
        val begin = json.indexOf(open, start + token.length)
        if (begin < 0) return null
        var depth = 0
        for (i in begin until json.length) {
            when (json[i]) {
                open -> depth++
                close -> {
                    depth--
                    if (depth == 0) return json.substring(begin, i + 1)
                }
            }
        }
        return null
    }
}
