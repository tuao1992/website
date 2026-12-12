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

    // Ball-valve sizes run 1/2″, 3/4″, 1″, 11/4″, 11/2″, 2″ on the site: the space in "1 1/4″"
    // was lost. Anchored to the whole cell, so quantities and other text are never touched.
    private val LOST_SPACE_SIZE = Regex("""^1(1/[24])(["″”]?)$""")

    fun cell(text: String): String =
        LOST_SPACE_SIZE.matchEntire(text)?.let { "1 ${it.groupValues[1]}${it.groupValues[2]}" } ?: text
}
