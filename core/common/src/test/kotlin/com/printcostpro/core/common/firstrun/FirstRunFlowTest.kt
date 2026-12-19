package com.printcostpro.core.common.firstrun

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class FirstRunFlowTest {
    @Test
    fun freshInstall_goesSplashThenLanguageThenOnboardingThenJobChoices() {
        val afterSplash = FirstRunFlow.afterSplash(firstRunComplete = false)
        assertThat(afterSplash.destination).isEqualTo(FirstRunDestination.LANGUAGE)
        assertThat(afterSplash.firstRunComplete).isFalse()

        val afterLanguage = FirstRunFlow.continueFromLanguage(afterSplash)
        assertThat(afterLanguage.destination).isEqualTo(FirstRunDestination.ONBOARDING)
        assertThat(afterLanguage.onboardingIndex).isEqualTo(0)
        assertThat(afterLanguage.firstRunComplete).isFalse()

        val pageTwo = FirstRunFlow.continueOnboarding(afterLanguage)
        assertThat(pageTwo.destination).isEqualTo(FirstRunDestination.ONBOARDING)
        assertThat(pageTwo.onboardingIndex).isEqualTo(1)

        val pageThree = FirstRunFlow.continueOnboarding(pageTwo)
        assertThat(pageThree.destination).isEqualTo(FirstRunDestination.ONBOARDING)
        assertThat(pageThree.onboardingIndex).isEqualTo(2)

        val finished = FirstRunFlow.continueOnboarding(pageThree)
        assertThat(finished.destination).isEqualTo(FirstRunDestination.JOB_CHOICES)
        assertThat(finished.firstRunComplete).isTrue()
    }

    @Test
    fun skipOnboarding_marksFirstRunCompleteAndOpensJobChoices() {
        val skipped = FirstRunFlow.skipOnboarding()
        assertThat(skipped.destination).isEqualTo(FirstRunDestination.JOB_CHOICES)
        assertThat(skipped.firstRunComplete).isTrue()
    }

    @Test
    fun completingOnboarding_marksFirstRunComplete() {
        val lastPage = FirstRunSnapshot(
            destination = FirstRunDestination.ONBOARDING,
            onboardingIndex = 2,
        )
        val finished = FirstRunFlow.continueOnboarding(lastPage)
        assertThat(finished.firstRunComplete).isTrue()
        assertThat(finished.destination).isEqualTo(FirstRunDestination.JOB_CHOICES)
    }

    @Test
    fun returningUser_skipsLanguageAndOnboarding() {
        val launch = FirstRunFlow.afterSplash(firstRunComplete = true)
        assertThat(launch.destination).isEqualTo(FirstRunDestination.JOB_CHOICES)
        assertThat(launch.firstRunComplete).isTrue()
    }

    @Test
    fun backFromOnboarding_returnsToPreviousSlideThenLanguage() {
        val pageThree = FirstRunSnapshot(
            destination = FirstRunDestination.ONBOARDING,
            onboardingIndex = 2,
        )
        val pageTwo = FirstRunFlow.backOnboarding(pageThree)
        assertThat(pageTwo.destination).isEqualTo(FirstRunDestination.ONBOARDING)
        assertThat(pageTwo.onboardingIndex).isEqualTo(1)

        val pageOne = FirstRunFlow.backOnboarding(pageTwo)
        assertThat(pageOne.onboardingIndex).isEqualTo(0)

        val language = FirstRunFlow.backOnboarding(pageOne)
        assertThat(language.destination).isEqualTo(FirstRunDestination.LANGUAGE)
        assertThat(language.firstRunComplete).isFalse()
    }

    @Test
    fun persistedCompletion_survivesSubsequentLaunches() {
        val store = InMemoryFirstRunStore()
        assertThat(store.firstRunComplete).isFalse()

        val firstLaunch = FirstRunFlow.afterSplash(store.firstRunComplete)
        assertThat(firstLaunch.destination).isEqualTo(FirstRunDestination.LANGUAGE)

        val completed = FirstRunFlow.continueOnboarding(
            FirstRunSnapshot(destination = FirstRunDestination.ONBOARDING, onboardingIndex = 2),
        )
        store.persist(completed)
        assertThat(store.firstRunComplete).isTrue()

        val returning = FirstRunFlow.afterSplash(store.firstRunComplete)
        assertThat(returning.destination).isEqualTo(FirstRunDestination.JOB_CHOICES)
    }

    @Test
    fun skipPersistence_preventsRepeatingContinueScreens() {
        val store = InMemoryFirstRunStore()
        store.persist(FirstRunFlow.skipOnboarding())
        val returning = FirstRunFlow.afterSplash(store.firstRunComplete)
        assertThat(returning.destination).isEqualTo(FirstRunDestination.JOB_CHOICES)
        assertThat(returning.firstRunComplete).isTrue()
    }

    private class InMemoryFirstRunStore {
        var firstRunComplete: Boolean = false
            private set

        fun persist(snapshot: FirstRunSnapshot) {
            if (snapshot.firstRunComplete) {
                firstRunComplete = true
            }
        }
    }
}
