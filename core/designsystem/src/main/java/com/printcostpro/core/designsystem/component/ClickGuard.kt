package com.printcostpro.core.designsystem.component

import android.os.SystemClock
import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role

class ClickGuard(
    private val windowMs: Long = 450L,
) {
    @Volatile
    private var lastAcceptedAt: Long = 0L

    @Synchronized
    fun tryAcquire(now: Long = SystemClock.elapsedRealtime()): Boolean {
        if (now - lastAcceptedAt < windowMs) return false
        lastAcceptedAt = now
        return true
    }
}

@Composable
fun rememberClickGuard(windowMs: Long = 450L): ClickGuard {
    return remember { ClickGuard(windowMs) }
}

fun Modifier.safeClickable(
    enabled: Boolean = true,
    clickGuard: ClickGuard,
    role: Role? = Role.Button,
    onClick: () -> Unit,
): Modifier {
    return clickable(enabled = enabled, role = role) {
        if (clickGuard.tryAcquire()) {
            onClick()
        }
    }
}
