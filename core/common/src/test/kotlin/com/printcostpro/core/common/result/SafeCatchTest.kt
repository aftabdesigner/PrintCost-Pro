package com.printcostpro.core.common.result

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CancellationException
import org.junit.Test

class SafeCatchTest {
    @Test
    fun recordsOrdinaryFailures() {
        val result = catchingNonCancellation<Int> { error("boom") }
        assertThat(result.isFailure).isTrue()
    }

    @Test(expected = CancellationException::class)
    fun rethrowsCancellation() {
        catchingNonCancellation<Int> { throw CancellationException("stop") }
    }
}
