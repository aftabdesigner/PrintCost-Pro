package com.printcostpro.core.common.locale

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class AppLocaleSupportTest {
    @Test
    fun rtlAndTranslations_resolveForRequestedLanguages() {
        assertThat(AppLocaleSupport.isRtl("ur")).isTrue()
        assertThat(AppLocaleSupport.isRtl("ar-SA")).isTrue()
        assertThat(AppLocaleSupport.isRtl("es")).isFalse()
        assertThat(AppLocaleSupport.isRtl("hi")).isFalse()
        assertThat(AppLocaleSupport.isRtl("bn")).isFalse()
        assertThat(LocaleCatalog.t("ur", "Home")).isEqualTo("ہوم")
        assertThat(LocaleCatalog.t("es", "Home")).isEqualTo("Inicio")
        assertThat(LocaleCatalog.t("ar", "Settings")).isEqualTo("الإعدادات")
        assertThat(LocaleCatalog.t("hi", "New job")).isEqualTo("नया काम")
        assertThat(LocaleCatalog.t("bn", "Quotes")).isEqualTo("কোটেশন")
    }
}
