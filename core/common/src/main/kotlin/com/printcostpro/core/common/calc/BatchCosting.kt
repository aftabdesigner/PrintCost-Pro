package com.printcostpro.core.common.calc

data class BatchRun(
    val designWidth: Double,
    val designHeight: Double,
    val quantity: Int,
    val rotated: Boolean,
    val sheets: Int,
    val spare: Int,
    val cost: Double,
    val price: Double,
)

object BatchCosting {
    fun csv(runs: List<BatchRun>): String {
        val header = "Run,Width_in,Height_in,Quantity,Rotation,Sheets,Spare,Cost,Price"
        val rows = runs.mapIndexed { index, run ->
            listOf(
                index + 1,
                run.designWidth,
                run.designHeight,
                run.quantity,
                if (run.rotated) 90 else 0,
                run.sheets,
                run.spare,
                "%.2f".format(run.cost),
                "%.2f".format(run.price),
            ).joinToString(",")
        }
        return (listOf(header) + rows).joinToString("\r\n")
    }

    fun totalCost(runs: List<BatchRun>): Double = runs.sumOf { it.cost }
}
