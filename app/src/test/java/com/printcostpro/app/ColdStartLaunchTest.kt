package com.printcostpro.app

import android.graphics.drawable.VectorDrawable
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [31, 34], application = HiltTestApplication::class)
class ColdStartLaunchTest {
    @get:Rule
    val hiltRule = HiltAndroidRule(this)

    @Before
    fun inject() {
        hiltRule.inject()
    }

    @Test
    fun splashIcon_isVectorDrawable() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val drawable = context.getDrawable(R.drawable.pressquote_splash_icon)
        assertThat(drawable).isInstanceOf(VectorDrawable::class.java)
    }

    @Test
    fun startingTheme_exposesCobaltSplashAndPostTheme() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val attrs = context.obtainStyledAttributes(
            R.style.Theme_PrintCostPro_Starting,
            intArrayOf(
                androidx.core.splashscreen.R.attr.windowSplashScreenBackground,
                androidx.core.splashscreen.R.attr.postSplashScreenTheme,
                androidx.core.splashscreen.R.attr.windowSplashScreenAnimatedIcon,
            ),
        )
        try {
            assertThat(attrs.getColor(0, 0)).isEqualTo(0xFF193FEB.toInt())
            assertThat(attrs.getResourceId(1, 0)).isEqualTo(R.style.Theme_PrintCostPro)
            assertThat(attrs.getResourceId(2, 0)).isEqualTo(R.drawable.pressquote_splash_icon)
        } finally {
            attrs.recycle()
        }
    }

    @Test
    fun mainActivity_coldStart_doesNotCrash() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        assertThat(activity.isFinishing).isFalse()
        assertThat(activity.isDestroyed).isFalse()
        controller.pause().stop().destroy()
    }
}
