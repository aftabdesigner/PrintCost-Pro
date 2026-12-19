package com.printcostpro.core.common.calc

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class BatchCostingTest {
    @Test
    fun csv_includesHeaderAndRotation() {
        val csv = BatchCosting.csv(
            listOf(
                BatchRun(5.0, 7.0, 50, true, 2, 16, 70.0, 117.0),
                BatchRun(4.0, 4.0, 100, false, 4, 0, 140.0, 234.0),
            ),
        )
        assertThat(csv).contains("Run,Width_in,Height_in,Quantity,Rotation,Sheets,Spare,Cost,Price")
        assertThat(csv).contains("1,5.0,7.0,50,90,2,16,70.00,117.00")
        assertThat(BatchCosting.totalCost(
            listOf(
                BatchRun(5.0, 7.0, 50, true, 2, 16, 70.0, 117.0),
                BatchRun(4.0, 4.0, 100, false, 4, 0, 140.0, 234.0),
            ),
        )).isWithin(0.001).of(210.0)
    }
}
