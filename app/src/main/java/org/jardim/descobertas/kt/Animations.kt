// Utilitários leves de animação (GPU via graphicsLayer + Canvas único).
package org.jardim.descobertas.kt

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val BURST_COLORS = listOf(
    Color(0xFFE9BD68), // dourado
    Color(0xFF347B65), // verde jardim
    Color(0xFFEB6D58), // coral
    Color(0xFF589CD4), // azul
    Color(0xFF9B86BD), // lavanda
    Color(0xFF7CB78F), // folha
)

@Composable
fun rememberPressScale(pressed: Boolean, target: Float = 0.93f): Float {
    val scale by animateFloatAsState(
        targetValue = if (pressed) target else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "pressScale",
    )
    return scale
}

data class ShakeValues(val offsetXdp: Float, val rotationDeg: Float)

@Composable
fun rememberShake(serial: Int): ShakeValues {
    val offsetX = remember { Animatable(0f) }
    val rotation = remember { Animatable(0f) }
    LaunchedEffect(serial) {
        if (serial > 0) {
            val steps = listOf(
                -14f to -3f,
                14f to 3f,
                -10f to -2f,
                10f to 2f,
                -5f to -1f,
                5f to 1f,
                0f to 0f,
            )
            for ((dx, rot) in steps) {
                offsetX.animateTo(dx, tween(55, easing = FastOutSlowInEasing))
                rotation.snapTo(rot)
            }
            rotation.animateTo(0f, tween(40))
        } else {
            offsetX.snapTo(0f)
            rotation.snapTo(0f)
        }
    }
    return ShakeValues(offsetX.value, rotation.value)
}

@Composable
fun rememberPopScale(active: Boolean, settleScale: Float = 1f, peakScale: Float = 1.14f): Float {
    val scale = remember { Animatable(if (active) settleScale else 1f) }
    LaunchedEffect(active) {
        if (active) {
            scale.animateTo(peakScale, tween(130, easing = FastOutSlowInEasing))
            scale.animateTo(settleScale, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
        } else {
            scale.animateTo(1f, tween(120))
        }
    }
    return scale.value
}

@Composable
fun rememberAppearPop(key: Any, startScale: Float = 0.72f, peakScale: Float = 1.1f): Float {
    val scale = remember(key) { Animatable(startScale) }
    LaunchedEffect(key) {
        scale.animateTo(peakScale, tween(140, easing = FastOutSlowInEasing))
        scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
    }
    return scale.value
}

private data class Particle(
    val angle: Double,
    val speed: Float,
    val size: Float,
    val color: Color,
    val kind: Int, // 0 = círculo, 1 = estrela, 2 = pétala
    val spin: Float,
)

/**
 * Explosão leve de partículas em um único Canvas (não bloqueia toques).
 * Dispara toda vez que `trigger` muda para um valor não nulo/ativo.
 */
@Composable
fun CelebrationBurst(active: Boolean, triggerKey: Any, modifier: Modifier = Modifier) {
    val progress = remember(triggerKey) { Animatable(0f) }
    val particles = remember {
        List(22) { i ->
            val r = Rng(1000L + i * 7919L)
            val angle = -PI * 0.92 + (i.toDouble() / 21.0) * PI * 0.84 + (r.next() - 0.5) * 0.22
            Particle(
                angle = angle,
                speed = 150f + r.next().toFloat() * 210f,
                size = 7f + r.next().toFloat() * 7f,
                color = BURST_COLORS[i % BURST_COLORS.size],
                kind = i % 3,
                spin = (r.next().toFloat() - 0.5f) * 320f,
            )
        }
    }

    LaunchedEffect(active, triggerKey) {
        if (active) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
        } else {
            progress.snapTo(0f)
        }
    }

    val p = progress.value
    if (p <= 0f || p >= 1f) return

    Canvas(modifier.fillMaxSize()) {
        val origin = Offset(size.width / 2f, size.height * 0.42f)
        val alpha = (1f - p * p).coerceIn(0f, 1f)
        val gravity = 280f * density
        val radiusPx = density

        for (pt in particles) {
            val dist = pt.speed * radiusPx * (p * 0.95f)
            val x = origin.x + (cos(pt.angle) * dist).toFloat()
            val y = origin.y + (sin(pt.angle) * dist).toFloat() + gravity * p * p * 0.45f
            val r = pt.size * radiusPx * (1f - 0.35f * p)
            val col = pt.color.copy(alpha = alpha)

            when (pt.kind) {
                0 -> drawCircle(color = col, radius = r, center = Offset(x, y))
                1 -> rotate(degrees = pt.spin * p, pivot = Offset(x, y)) {
                    val path = Path().apply {
                        for (k in 0 until 8) {
                            val ang = k * PI / 4.0
                            val rad = if (k % 2 == 0) r * 1.25f else r * 0.5f
                            val px = x + (cos(ang) * rad).toFloat()
                            val py = y + (sin(ang) * rad).toFloat()
                            if (k == 0) moveTo(px, py) else lineTo(px, py)
                        }
                        close()
                    }
                    drawPath(path, color = col)
                }
                else -> rotate(degrees = pt.spin * p, pivot = Offset(x, y)) {
                    drawOval(
                        color = col,
                        topLeft = Offset(x - r * 1.15f, y - r * 0.65f),
                        size = androidx.compose.ui.geometry.Size(r * 2.3f, r * 1.3f),
                    )
                }
            }
        }
    }
}
