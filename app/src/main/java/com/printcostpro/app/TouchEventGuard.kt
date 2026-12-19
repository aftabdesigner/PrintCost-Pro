package com.printcostpro.app

import com.printcostpro.core.designsystem.component.ClickGuard

class TouchEventGuard(
    private val clickGuard: ClickGuard = ClickGuard(windowMs = 280L),
) {
    fun allowClick(): Boolean = clickGuard.tryAcquire()
}
