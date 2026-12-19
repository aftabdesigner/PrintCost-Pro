package com.printcostpro.feature.recipes

import com.google.common.truth.Truth.assertThat
import com.printcostpro.core.common.model.CostRecipe
import com.printcostpro.core.common.model.PrintMode
import org.junit.Test

class RecipeDuplicateTest {
    @Test
    fun duplicate_clearsIdAndRenames() {
        val original = CostRecipe(
            id = 9L,
            name = "Left chest polo",
            mode = PrintMode.EMBROIDERY,
            payloadJson = "{}",
            updatedAtEpochMs = 1L,
        )
        val copy = original.copy(id = 0L, name = "${original.name} copy")
        assertThat(copy.id).isEqualTo(0L)
        assertThat(copy.name).isEqualTo("Left chest polo copy")
        assertThat(copy.payloadJson).isEqualTo(original.payloadJson)
    }

    @Test
    fun names_areUniquePerMethodIgnoringCaseAndTrim() {
        val existing = listOf("Left chest polo")
        assertThat(
            com.printcostpro.core.common.quote.NameUniqueness.isDuplicate(" left Chest Polo ", existing),
        ).isTrue()
        assertThat(
            com.printcostpro.core.common.quote.NameUniqueness.isDuplicate("Right chest polo", existing),
        ).isFalse()
    }
}
