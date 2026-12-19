package com.printcostpro.core.designsystem.motion

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) == 0f
    }
}

fun motionDuration(reduced: Boolean, millis: Int): Int = if (reduced) 0 else millis

@Composable
fun Modifier.pressQuoteStatusBarsPadding(): Modifier = statusBarsPadding()

@Composable
fun Modifier.pressQuoteNavigationBarsPadding(): Modifier = navigationBarsPadding()

@Composable
fun Modifier.pressQuoteSafeDrawingPadding(): Modifier =
    windowInsetsPadding(WindowInsets.statusBars).windowInsetsPadding(WindowInsets.navigationBars)

fun Modifier.splashReveal(progress: Float): Modifier = graphicsLayer {
    val scale = when {
        progress < 0.56f -> 0.7f + (1.05f - 0.7f) * (progress / 0.56f)
        else -> 1.05f + (1f - 1.05f) * ((progress - 0.56f) / 0.44f)
    }
    val rotation = when {
        progress < 0.56f -> -13f + (3f - -13f) * (progress / 0.56f)
        else -> 3f + (0f - 3f) * ((progress - 0.56f) / 0.44f)
    }
    alpha = progress.coerceIn(0f, 1f)
    scaleX = scale
    scaleY = scale
    rotationZ = rotation
}

@Composable
fun Modifier.levitateArtwork(enabled: Boolean = true): Modifier {
    val reduced = rememberReducedMotion()
    if (reduced || !enabled) return this
    val transition = rememberInfiniteTransition(label = "levitate")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(5400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "levitatePhase",
    )
    val density = LocalDensity.current
    val liftPx = with(density) { 4.dp.toPx() }
    return graphicsLayer {
        val wave = if (phase <= 0.45f) phase / 0.45f else 1f - ((phase - 0.45f) / 0.55f)
        translationY = -liftPx * wave
        rotationZ = -2f * wave
    }
}

@Composable
fun Modifier.productSwitch(key: Any): Modifier {
    val reduced = rememberReducedMotion()
    val progress = remember(key) { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(key, reduced) {
        if (reduced) {
            progress.snapTo(1f)
        } else {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(450, easing = FastOutSlowInEasing))
        }
    }
    val density = LocalDensity.current
    val slidePx = with(density) { 22.dp.toPx() }
    return graphicsLayer {
        val t = progress.value
        alpha = 0.1f + 0.9f * t
        translationX = slidePx * (1f - t)
        rotationZ = 7f * (1f - t)
        val scale = 0.9f + 0.1f * t
        scaleX = scale
        scaleY = scale
    }
}

@Composable
fun Modifier.pageEnter(): Modifier {
    val reduced = rememberReducedMotion()
    val progress = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(reduced) {
        if (reduced) progress.snapTo(1f) else progress.animateTo(1f, tween(400, easing = FastOutSlowInEasing))
    }
    val density = LocalDensity.current
    val slidePx = with(density) { 12.dp.toPx() }
    return graphicsLayer {
        val t = progress.value
        alpha = 0.15f + 0.85f * t
        translationY = slidePx * (1f - t)
    }
}

@Composable
fun Modifier.ctaPop(): Modifier {
    val reduced = rememberReducedMotion()
    val progress = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(reduced) {
        if (reduced) progress.snapTo(1f) else progress.animateTo(1f, tween(450, easing = FastOutSlowInEasing))
    }
    val density = LocalDensity.current
    val slidePx = with(density) { 6.dp.toPx() }
    return graphicsLayer {
        val t = progress.value
        alpha = 0.7f + 0.3f * t
        translationY = slidePx * (1f - t)
    }
}

@Composable
fun Modifier.snapSelect(selected: Boolean): Modifier {
    val reduced = rememberReducedMotion()
    val scale = remember { Animatable(1f) }
    LaunchedEffect(selected, reduced) {
        if (!selected) {
            scale.snapTo(1f)
            return@LaunchedEffect
        }
        if (reduced) {
            scale.snapTo(1f)
        } else {
            scale.snapTo(0.88f)
            scale.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 420f))
        }
    }
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
        alpha = if (selected) 1f else 0.92f
    }
}

@Composable
fun Modifier.priceStamp(key: Any): Modifier {
    val reduced = rememberReducedMotion()
    val progress = remember(key) { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(key, reduced) {
        if (reduced) {
            progress.snapTo(1f)
        } else {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(360, easing = FastOutSlowInEasing))
        }
    }
    val density = LocalDensity.current
    val slidePx = with(density) { 6.dp.toPx() }
    return graphicsLayer {
        val t = progress.value
        alpha = 0.4f + 0.6f * t
        translationY = slidePx * (1f - t)
    }
}

@Composable
fun Modifier.methodEnter(index: Int): Modifier {
    val reduced = rememberReducedMotion()
    val progress = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(index, reduced) {
        if (reduced) {
            progress.snapTo(1f)
        } else {
            progress.snapTo(0f)
            progress.animateTo(
                1f,
                tween(340, delayMillis = index * 45, easing = FastOutSlowInEasing),
            )
        }
    }
    return graphicsLayer {
        val t = progress.value
        alpha = t
        translationY = (1f - t) * 12f
    }
}

@Composable
fun Modifier.tileEnter(index: Int): Modifier {
    val reduced = rememberReducedMotion()
    val progress = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(index, reduced) {
        if (reduced) {
            progress.snapTo(1f)
        } else {
            progress.snapTo(0f)
            progress.animateTo(
                1f,
                tween(350, delayMillis = (index * 28).coerceAtMost(220), easing = FastOutSlowInEasing),
            )
        }
    }
    return graphicsLayer {
        val t = progress.value
        val scale = 0.4f + 0.6f * t
        scaleX = scale
        scaleY = scale
        alpha = 0.15f + 0.85f * t
    }
}

@Composable
fun rememberFillProgress(key: Any): Float {
    val reduced = rememberReducedMotion()
    val progress = remember(key) { Animatable(if (reduced) 1f else 0.01f) }
    LaunchedEffect(key, reduced) {
        if (reduced) {
            progress.snapTo(1f)
        } else {
            progress.snapTo(0.01f)
            progress.animateTo(1f, tween(650, easing = LinearEasing))
        }
    }
    return progress.value
}

@Composable
fun Modifier.paperFeed(key: Any): Modifier {
    val reduced = rememberReducedMotion()
    val progress = remember(key) { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(key, reduced) {
        if (reduced) {
            progress.snapTo(1f)
        } else {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(560, easing = FastOutSlowInEasing))
        }
    }
    val density = LocalDensity.current
    val slidePx = with(density) { 22.dp.toPx() }
    return graphicsLayer {
        val t = progress.value
        translationY = -slidePx * (1f - t)
        alpha = 0.35f + 0.65f * t
        clip = true
    }
}

@Composable
fun Modifier.pressScale(pressed: Boolean): Modifier {
    val reduced = rememberReducedMotion()
    return graphicsLayer {
        val scale = if (!reduced && pressed) 0.97f else 1f
        scaleX = scale
        scaleY = scale
    }
}
