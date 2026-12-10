package com.hairconsultant.app.data.remote.gemini

/**
 * The language the consultant answers in: English unless the user's latest message is Tagalog or
 * Taglish. Decided here rather than left to the model, which tends to keep answering in Tagalog
 * once an earlier turn was, even after the user switches back to English.
 */
internal enum class ReplyLanguage(val instruction: String) {
    ENGLISH("English."),
    TAGALOG("Tagalog or Taglish, matching how the user writes.");

    companion object {
        /**
         * Tagalog when the message has two common Tagalog words, or one in a short message
         * ("salamat po", "ano?"). Words that are also English ("may", "at", "na", "din") don't count.
         */
        fun of(message: String): ReplyLanguage {
            val words = message.lowercase().split(Regex("[^\\p{L}]+")).filter { it.isNotEmpty() }
            val tagalog = words.count { it in TAGALOG_WORDS }
            return if (tagalog >= 2 || (tagalog == 1 && words.size <= 3)) TAGALOG else ENGLISH
        }

        private val TAGALOG_WORDS = setOf(
            "ang", "ng", "mga", "sa", "ko", "mo", "ba", "po", "opo", "oo", "ano", "anong", "paano",
            "bakit", "saan", "sino", "kailan", "ilan", "magkano", "gusto", "ayaw", "pwede", "puwede",
            "pede", "yung", "iyong", "yun", "naman", "kasi", "talaga", "sana", "lang", "rin", "natin",
            "namin", "akin", "ako", "ikaw", "siya", "kami", "tayo", "sila", "ito", "iyan", "yan",
            "dito", "diyan", "hindi", "salamat", "maganda", "bagay", "buhok", "gupit", "mukha",
            "maikli", "mahaba", "kulot", "tuwid", "ngayon", "nga", "diba", "kaya", "kung", "pero",
            "ganito", "ganyan", "meron", "wala", "nasa", "pang", "pampa",
        )
    }
}
