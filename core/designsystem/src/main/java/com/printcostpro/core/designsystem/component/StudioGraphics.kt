package com.printcostpro.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

const val PQ_P_PATH = "M80 76H236C350 76 342 236 235 236H156V322H80ZM156 131V178H216C252 178 253 131 216 131Z"
const val PQ_Q_PATH =
    "M323 193C406 213 435 307 384 371L435 422L420 437H369L342 411C263 461 166 403 166 319C166 269 189 248 224 248C274 248 310 229 323 193ZM234 312C234 384 343 384 343 312C343 240 234 240 234 312Z"

@Composable
fun StudioRibbons(
    modifier: Modifier = Modifier,
    color: Color = Color.White.copy(alpha = 0.45f),
    progress: Float = 1f,
) {
    Canvas(modifier.fillMaxSize()) {
        val travel = (1f - progress.coerceIn(0f, 1f))
        translate(left = -size.width * 0.15f * travel, top = size.height * 0.08f * travel) {
            rotate(degrees = -7f, pivot = Offset(size.width / 2f, size.height * 0.7f)) {
                val sx = size.width / 390f
                val sy = size.height / 500f
                scale(sx, sy, pivot = Offset.Zero) {
                    repeat(26) { i ->
                        val path = Path().apply {
                            moveTo(-20f, 200f + 10f * i)
                            cubicTo(120f, 500f - 6f * i, 258f, -145f + 13f * i, 425f, 85f + 11f * i)
                        }
                        drawPath(path, color = color.copy(alpha = color.alpha * progress.coerceIn(0.05f, 1f)), style = Stroke(width = 0.9f))
                    }
                }
            }
        }
    }
}

@Composable
fun StudioDotField(
    modifier: Modifier = Modifier,
    color: Color = Color.White.copy(alpha = 0.28f),
) {
    Canvas(modifier.fillMaxSize()) {
        val step = 7.dp.toPx()
        var y = 0f
        while (y < size.height * 0.42f) {
            var x = 0f
            val fade = (1f - (y / (size.height * 0.42f))).coerceIn(0f, 1f)
            while (x < size.width) {
                drawCircle(color = color.copy(alpha = color.alpha * fade), radius = 1.05f, center = Offset(x, y))
                x += step
            }
            y += step
        }
    }
}

@Composable
fun AssemblingPqMark(
    pProgress: Float,
    qProgress: Float,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier) {
        val pPath = PathParser().parsePathString(PQ_P_PATH).toPath()
        val qPath = PathParser().parsePathString(PQ_Q_PATH).toPath()
        val sx = size.width / 392f
        val sy = size.height / 396f
        scale(sx, sy, pivot = Offset.Zero) {
            translate(left = -60f, top = -60f) {
                val pAlpha = pProgress.coerceIn(0f, 1f)
                val qAlpha = qProgress.coerceIn(0f, 1f)
                translate(left = -90f * (1f - pAlpha), top = -60f * (1f - pAlpha)) {
                    rotate(-13f * (1f - pAlpha), pivot = Offset(158f, 199f)) {
                        drawPath(pPath, Color(0xFFF9FAED).copy(alpha = pAlpha))
                    }
                }
                translate(left = 110f * (1f - qAlpha), top = 45f * (1f - qAlpha)) {
                    rotate(58f * (1f - qAlpha), pivot = Offset(300f, 315f)) {
                        drawPath(qPath, Color(0xFFDBFF46).copy(alpha = qAlpha))
                    }
                }
            }
        }
    }
}

@Composable
fun StudioGlobe(
    modifier: Modifier = Modifier,
    spin: Float = 1f,
) {
    Canvas(modifier) {
        val appear = spin.coerceIn(0f, 1f)
        scale(0.55f + 0.45f * appear, pivot = Offset(size.width / 2f, size.height / 2f)) {
            rotate(-65f * (1f - appear) - 20f, pivot = Offset(size.width / 2f, size.height / 2f)) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val r = size.minDimension * 0.42f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF7AA1FF), Color(0xFF2149F5), Color(0xFF0D219A)),
                        center = Offset(cx - r * 0.35f, cy - r * 0.4f),
                        radius = r * 1.4f,
                    ),
                    radius = r,
                    center = Offset(cx, cy),
                )
                val stroke = Stroke(width = 1.4f, cap = StrokeCap.Round)
                val line = Color(0xFFEFFAFF).copy(alpha = 0.85f * appear)
                drawOval(line, topLeft = Offset(cx - r * 0.41f, cy - r), size = Size(r * 0.82f, r * 2f), style = stroke)
                drawOval(line, topLeft = Offset(cx - r * 0.77f, cy - r), size = Size(r * 1.54f, r * 2f), style = stroke)
                drawLine(line, Offset(cx - r, cy), Offset(cx + r, cy), strokeWidth = 1.4f)
                drawArc(line, 200f, 140f, false, Offset(cx - r * 0.9f, cy - r * 0.55f), Size(r * 1.8f, r * 0.5f), style = stroke)
                drawArc(line, 20f, 140f, false, Offset(cx - r * 0.9f, cy + r * 0.05f), Size(r * 1.8f, r * 0.5f), style = stroke)
            }
        }
        val orbit = Path().apply {
            moveTo(size.width * 0.08f, size.height * 0.52f)
            cubicTo(size.width * -0.05f, size.height * 0.72f, size.width * 0.35f, size.height * 0.82f, size.width * 0.52f, size.height * 0.78f)
            cubicTo(size.width * 0.78f, size.height * 0.72f, size.width * 1.05f, size.height * 0.58f, size.width * 0.78f, size.height * 0.50f)
        }
        drawPath(orbit, Color(0xFFA0B7FF).copy(alpha = appear), style = Stroke(width = 2.2f))
    }
}

@Composable
fun StudioFlower(
    modifier: Modifier = Modifier,
    color: Color = Color(0xFFDAFF41),
) {
    Canvas(modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        repeat(6) { i ->
            rotate(i * 60f, pivot = Offset(cx, cy)) {
                drawOval(
                    color = color,
                    topLeft = Offset(cx - size.width * 0.13f, cy - size.height * 0.42f),
                    size = Size(size.width * 0.26f, size.height * 0.48f),
                )
            }
        }
        drawCircle(Color(0xFF2B1C75), radius = size.minDimension * 0.09f, center = Offset(cx, cy))
    }
}
