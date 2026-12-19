package com.printcostpro.core.common.locale

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class LocaleCatalogTest {
    @Test
    fun twentyOneLanguages_areSearchable() {
        assertThat(LocaleCatalog.locales).hasSize(21)
        assertThat(LocaleCatalog.search("span").map { it.code }).contains("es")
        assertThat(LocaleCatalog.search("zzzz")).isEmpty()
    }

    @Test
    fun missingTranslation_fallsBackToEnglish() {
        assertThat(LocaleCatalog.t("es", "Continue")).isEqualTo("Continuar")
        assertThat(LocaleCatalog.t("es", "Unknown key")).isEqualTo("Unknown key")
        assertThat(LocaleCatalog.t("xx", "Continue")).isEqualTo("Continue")
    }
}
