package com.printcostpro.app.splash

import com.google.common.truth.Truth.assertThat
import com.printcostpro.core.common.firstrun.FirstRunDestination
import com.printcostpro.core.common.firstrun.FirstRunFlow
import com.printcostpro.core.common.firstrun.FirstRunSnapshot
import org.junit.Test

class SplashFirstRunTest {
    @Test
    fun firstRunSteps_followLanguageThenThreeOnboardingPages() {
        var snapshot = FirstRunFlow.afterSplash(firstRunComplete = false)
        assertThat(snapshot.destination).isEqualTo(FirstRunDestination.LANGUAGE)

        snapshot = FirstRunFlow.continueFromLanguage(snapshot)
        assertThat(snapshot.destination).isEqualTo(FirstRunDestination.ONBOARDING)
        assertThat(snapshot.onboardingIndex).isEqualTo(0)

        snapshot = FirstRunFlow.continueOnboarding(snapshot)
        snapshot = FirstRunFlow.continueOnboarding(snapshot)
        assertThat(snapshot.onboardingIndex).isEqualTo(2)
        assertThat(snapshot.firstRunComplete).isFalse()

        snapshot = FirstRunFlow.continueOnboarding(snapshot)
        assertThat(snapshot.destination).isEqualTo(FirstRunDestination.JOB_CHOICES)
        assertThat(snapshot.firstRunComplete).isTrue()
    }

    @Test
    fun skipAndComplete_persistSoReturningLaunchOpensJobChoices() {
        val skipped = FirstRunFlow.skipOnboarding()
        assertThat(FirstRunFlow.afterSplash(skipped.firstRunComplete).destination)
            .isEqualTo(FirstRunDestination.JOB_CHOICES)

        val completed = FirstRunFlow.complete()
        assertThat(FirstRunFlow.afterSplash(completed.firstRunComplete).destination)
            .isEqualTo(FirstRunDestination.JOB_CHOICES)
    }

    @Test
    fun unfinishedFirstRun_doesNotSkipLanguageOnNextColdLaunch() {
        val inProgress = FirstRunSnapshot(destination = FirstRunDestination.ONBOARDING, onboardingIndex = 1)
        assertThat(inProgress.firstRunComplete).isFalse()
        assertThat(FirstRunFlow.afterSplash(inProgress.firstRunComplete).destination)
            .isEqualTo(FirstRunDestination.LANGUAGE)
    }
}
