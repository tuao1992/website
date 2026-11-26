package com.weldrite.content.html

/**
 * Corrects spelling mistakes in weldrite.in's product copy. Each fix is backed by the
 * product itself: the printed can labels read "FOR POTABLE WATER", for example.
 */
internal object TextFixes {
    private val FIXES = listOf(
        Regex("""\bPortable Water\b""") to "Potable Water",
        Regex("""\bDrairage\b""") to "Drainage",
        Regex("""\bInternatioal\b""") to "International",
    )

    fun apply(text: String): String = FIXES.fold(text) { acc, (pattern, fix) -> pattern.replace(acc, fix) }
}
