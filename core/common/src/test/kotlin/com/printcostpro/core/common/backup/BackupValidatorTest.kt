package com.printcostpro.core.common.backup

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class BackupValidatorTest {
    @Test
    fun validBackup_isAccepted() {
        val raw = BackupValidator.encode(
            BackupSnapshot(
                jobsJson = "[]",
                recipesJson = "[]",
                profileJson = "{\"shopName\":\"Studio\"}",
                unit = "in",
                theme = "System",
            ),
        )
        val result = BackupValidator.validate(raw)
        assertThat(result.isSuccess).isTrue()
        assertThat(result.getOrNull()?.unit).isEqualTo("in")
    }

    @Test
    fun invalidBackup_isRejected() {
        assertThat(BackupValidator.validate("not-json").isFailure).isTrue()
        assertThat(BackupValidator.validate("{\"jobs\":[]}").isFailure).isTrue()
        assertThat(
            BackupValidator.validate(
                "{\"jobs\":[],\"recipes\":[],\"profile\":{},\"unit\":\"yards\",\"theme\":\"System\"}",
            ).isFailure,
        ).isTrue()
    }
}
