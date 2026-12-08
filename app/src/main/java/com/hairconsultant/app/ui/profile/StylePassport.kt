package com.hairconsultant.app.ui.profile

import com.hairconsultant.app.domain.model.Consultation

/** The numbers on Profile's style passport, read from the user's History. */
data class StylePassport(
    /** Consultations that got as far as a generated preview of the user in a cut. */
    val previews: Int,
    /** Different cuts the user has picked. */
    val cutsTried: Int,
    /** The cut picked most often; on a tie, the one picked most recently. Null before any pick. */
    val topCut: String?
)

/** [history] is newest first, as Profile gets it. */
fun stylePassport(history: List<Consultation>): StylePassport {
    val picked = history.mapNotNull { it.selectedHaircut }
    val timesPicked = picked.groupingBy { it.id }.eachCount()
    // distinctBy keeps each cut's newest pick, and maxByOrNull the first of equal counts: the newest.
    val distinct = picked.distinctBy { it.id }
    return StylePassport(
        previews = history.count { it.resultImageUrl != null },
        cutsTried = distinct.size,
        topCut = distinct.maxByOrNull { timesPicked.getValue(it.id) }?.name
    )
}
