package com.printcostpro.app

import com.google.common.truth.Truth.assertThat
import com.printcostpro.core.common.locale.AppLocaleSupport
import org.junit.Test

class StartupLocaleSafetyTest {
    @Test
    fun localeResolution_staysSafeForColdStartDefaults() {
        assertThat(AppLocaleSupport.normalize(null)).isEqualTo("en")
        assertThat(AppLocaleSupport.languageTag("en")).isEqualTo("en-US")
        assertThat(AppLocaleSupport.isRtl("ur")).isTrue()
        assertThat(AppLocaleSupport.isRtl("ar")).isTrue()
        assertThat(AppLocaleSupport.isRtl("en")).isFalse()
    }
}
