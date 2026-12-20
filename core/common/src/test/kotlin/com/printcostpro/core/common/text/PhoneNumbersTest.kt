package com.printcostpro.core.common.text

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class PhoneNumbersTest {
    @Test
    fun sanitize_stripsLettersAndKeepsPhoneSymbols() {
        assertThat(PhoneNumbers.sanitize("12rty3")).isEqualTo("123")
        assertThat(PhoneNumbers.sanitize("+1 (555) 010-99")).isEqualTo("+1 (555) 010-99")
        assertThat(PhoneNumbers.sanitize("abc")).isEmpty()
        assertThat(PhoneNumbers.isValidOrBlank("+92 300 1234567")).isTrue()
        assertThat(PhoneNumbers.isValidOrBlank("12rty3")).isFalse()
    }
}
