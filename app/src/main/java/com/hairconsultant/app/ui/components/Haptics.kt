package com.hairconsultant.app.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View

/*
 * Small vibrations for moments worth feeling. They go through the view's own haptic feedback, so
 * the phone's "touch feedback" setting still decides whether they play at all.
 */

/** Something finished or was kept: a preview is ready, a look was saved. */
fun View.buzzConfirm() {
    performHapticFeedback(
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY
    )
}

/** The lightest tick, for a slider passing a mark. */
fun View.buzzTick() {
    performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
}
