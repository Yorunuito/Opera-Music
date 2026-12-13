package com.yorunuito.operamusic.downloader

object CookieHelper {
    private val SIGNED_IN_COOKIE_NAMES = setOf(
        "SAPISID",
        "__Secure-3PAPISID",
        "__Secure-1PSID",
        "LOGIN_INFO",
        "SID",
    )

    fun buildNetscapeCookies(domainToCookieHeader: Map<String, String>): String {
        val sb = StringBuilder("# Netscape HTTP Cookie File\n")
        val seen = mutableSetOf<Pair<String, String>>()
        for ((rawDomain, header) in domainToCookieHeader) {
            val domain = if (rawDomain.startsWith(".")) rawDomain else ".$rawDomain"
            val parts = header.split(';')
            for (part in parts) {
                val trimmed = part.trim()
                val eq = trimmed.indexOf('=')
                if (eq <= 0) continue
                val name = trimmed.substring(0, eq).trim()
                val value = trimmed.substring(eq + 1).trim()
                if (name.isEmpty()) continue
                if (!seen.add(domain to name)) continue
                sb.append(domain)
                    .append("\tTRUE\t/\tTRUE\t2147483647\t")
                    .append(name)
                    .append('\t')
                    .append(value)
                    .append('\n')
            }
        }
        return sb.toString()
    }

    fun hasSignedInYoutubeCookies(rawText: String): Boolean {
        if (rawText.isBlank()) return false
        return SIGNED_IN_COOKIE_NAMES.any { name ->
            rawText.contains("\t$name\t") || rawText.contains("$name=")
        }
    }

    fun isYoutubeSignInRequiredError(msg: String?): Boolean {
        if (msg.isNullOrBlank()) return false
        val lower = msg.lowercase()
        return lower.contains("sign in to confirm") ||
            lower.contains("login_required") ||
            lower.contains("--cookies-from-browser") ||
            lower.contains("confirm you’re not a bot") ||
            lower.contains("confirm you're not a bot")
    }
}
