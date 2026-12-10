package com.hairconsultant.app.data.remote.gemini

private val BOLD = Regex("""\*\*(.+?)\*\*|__(.+?)__""")
private val ITALIC = Regex("""(?<![\w*])\*(?=\S)(.+?)(?<=\S)\*(?![\w*])""")
private val HEADING = Regex("""(?m)^#{1,6}[ \t]+""")

/**
 * The reply without markdown marks: the chat draws text as-is, so the newer Gemini models'
 * **bold** style names showed up with their asterisks. Keeps everything else, like "#2" guards.
 */
internal fun String.withoutMarkdown(): String =
    replace(BOLD) { it.groupValues[1].ifEmpty { it.groupValues[2] } }
        .replace(ITALIC) { it.groupValues[1] }
        .replace(HEADING, "")
        .replace("**", "")
