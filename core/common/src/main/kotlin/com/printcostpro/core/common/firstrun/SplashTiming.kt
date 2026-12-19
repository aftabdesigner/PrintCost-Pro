package com.printcostpro.core.common.firstrun

object SplashTiming {
    const val FIRST_LAUNCH_MS = 1_950L
    const val RETURNING_MS = 1_350L
    const val REPLAY_MS = 1_750L
    const val REDUCED_MOTION_MS = 0L

    fun durationMs(
        firstLaunch: Boolean,
        replay: Boolean,
        reducedMotion: Boolean,
        warmResume: Boolean,
    ): Long {
        if (reducedMotion || warmResume) return REDUCED_MOTION_MS
        return when {
            replay -> REPLAY_MS
            firstLaunch -> FIRST_LAUNCH_MS
            else -> RETURNING_MS
        }
    }
}
