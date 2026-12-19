package com.printcostpro.app.debug

import androidx.compose.runtime.Composable

@Composable
fun DebugStateLauncherRoute(
    onOpen: (Int, Boolean) -> Unit,
    onClose: () -> Unit,
) {
    onClose()
}

@Composable
fun DebugStateHost(
    stateId: Int,
    dark: Boolean,
    onClose: () -> Unit,
    onOpenPaywall: (String) -> Unit,
) {
    onClose()
}
