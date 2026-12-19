package com.printcostpro.core.common.firstrun

enum class FirstRunDestination {
    SPLASH,
    LANGUAGE,
    ONBOARDING,
    JOB_CHOICES,
}

data class FirstRunSnapshot(
    val destination: FirstRunDestination,
    val onboardingIndex: Int = 0,
    val firstRunComplete: Boolean = false,
)

object FirstRunFlow {
    const val ONBOARDING_PAGE_COUNT = 3

    fun afterSplash(firstRunComplete: Boolean): FirstRunSnapshot {
        return if (firstRunComplete) {
            FirstRunSnapshot(
                destination = FirstRunDestination.JOB_CHOICES,
                firstRunComplete = true,
            )
        } else {
            FirstRunSnapshot(destination = FirstRunDestination.LANGUAGE)
        }
    }

    fun continueFromLanguage(current: FirstRunSnapshot): FirstRunSnapshot {
        return current.copy(
            destination = FirstRunDestination.ONBOARDING,
            onboardingIndex = 0,
            firstRunComplete = false,
        )
    }

    fun continueOnboarding(current: FirstRunSnapshot): FirstRunSnapshot {
        val next = current.onboardingIndex + 1
        return if (next >= ONBOARDING_PAGE_COUNT) {
            complete()
        } else {
            current.copy(
                destination = FirstRunDestination.ONBOARDING,
                onboardingIndex = next,
                firstRunComplete = false,
            )
        }
    }

    fun skipOnboarding(): FirstRunSnapshot = complete()

    fun backOnboarding(current: FirstRunSnapshot): FirstRunSnapshot {
        return if (current.onboardingIndex > 0) {
            current.copy(
                destination = FirstRunDestination.ONBOARDING,
                onboardingIndex = current.onboardingIndex - 1,
                firstRunComplete = false,
            )
        } else {
            current.copy(
                destination = FirstRunDestination.LANGUAGE,
                onboardingIndex = 0,
                firstRunComplete = false,
            )
        }
    }

    fun complete(): FirstRunSnapshot = FirstRunSnapshot(
        destination = FirstRunDestination.JOB_CHOICES,
        firstRunComplete = true,
    )
}
