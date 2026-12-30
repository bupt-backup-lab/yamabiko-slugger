package com.theslugger.yamabiko.data

/**
 * Parses, formats, and transforms Android package name lists for clipboard import/export
 * and batch selection operations (ClashMetaForAndroid / ExclaveForAndroid compatible).
 */
object AppPackageListCodec {
    private val SEGMENT_REGEX = Regex("^[a-zA-Z0-9_]+$")
    private val FIRST_SEGMENT_REGEX = Regex("^[a-zA-Z][a-zA-Z0-9_]*$")
    private val TOKEN_SPLIT_REGEX = Regex("[\\s,;|\"'\\[\\](){}]+")
    private val LINE_SPLIT_REGEX = Regex("\\r?\\n")

    /**
     * Validates an Android application package name (at least 2 dot-separated segments,
     * first segment starts with an ASCII letter so IPs like `1.1.1.1` are rejected).
     */
    fun isValidPackageName(raw: String): Boolean {
        if (raw.isEmpty() || raw.length > 255) return false
        if (raw.contains("://") || raw.contains('/') || raw.contains('\\') ||
            raw.contains('@') || raw.contains('?') || raw.contains('=')
        ) {
            return false
        }
        val parts = raw.split('.')
        if (parts.size < 2) return false
        if (!FIRST_SEGMENT_REGEX.matches(parts[0])) return false
        for (i in 1 until parts.size) {
            if (!SEGMENT_REGEX.matches(parts[i])) return false
        }
        return true
    }

    /**
     * Extracts all valid Android package names from arbitrary clipboard text:
     * - Plain newline / comma / semicolon / space-separated lists
     * - Clash / Mihomo YAML list entries (`- com.android.chrome`)
     * - JSON arrays / objects (`["com.android.chrome", "org.telegram.messenger"]`)
     * - `adb shell pm list packages` output (`package:com.android.chrome`)
     * - Lines with `#` or `//` comments
     *
     * Preserves all valid package names (including apps not installed on the current device)
     * in encounter order without duplicates.
     */
    fun parseClipboardPackages(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        val result = LinkedHashSet<String>()
        for (rawLine in raw.split(LINE_SPLIT_REGEX)) {
            val cleanedLine = stripComments(rawLine)
            if (cleanedLine.isBlank()) continue
            for (rawToken in cleanedLine.split(TOKEN_SPLIT_REGEX)) {
                val candidate = normalizeToken(rawToken) ?: continue
                if (isValidPackageName(candidate)) {
                    result.add(candidate)
                }
            }
        }
        return result.toList()
    }

    fun formatPackages(packages: Collection<String>): String {
        return packages
            .asSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .sorted()
            .joinToString("\n")
    }

    /**
     * Inverts selection only for packages currently shown in [visiblePackages],
     * preserving selections outside the active search/filter scope.
     */
    fun invertSelection(visiblePackages: Collection<String>, currentSelected: Set<String>): Set<String> {
        val next = LinkedHashSet(currentSelected)
        for (pkg in visiblePackages) {
            if (!next.add(pkg)) {
                next.remove(pkg)
            }
        }
        return next
    }

    private fun stripComments(line: String): String {
        var s = line
        val hashIdx = s.indexOf('#')
        if (hashIdx >= 0) {
            s = s.substring(0, hashIdx)
        }
        var searchFrom = 0
        while (true) {
            val slashIdx = s.indexOf("//", startIndex = searchFrom)
            if (slashIdx < 0) break
            val isUrlScheme = slashIdx > 0 && s[slashIdx - 1] == ':'
            if (!isUrlScheme) {
                s = s.substring(0, slashIdx)
                break
            }
            searchFrom = slashIdx + 2
        }
        return s
    }

    private fun normalizeToken(rawToken: String): String? {
        var token = rawToken.trim()
        if (token.isEmpty()) return null
        while (token.startsWith('-')) {
            token = token.drop(1).trimStart()
        }
        if (token.startsWith("package:", ignoreCase = true)) {
            token = token.substring("package:".length).trim()
        }
        token = token.trimEnd(':', ',', ';')
        if (token.isEmpty()) return null
        return token
    }
}
