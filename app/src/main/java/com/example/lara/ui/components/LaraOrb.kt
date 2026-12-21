package com.example.lara.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.lara.data.OrbState
import com.example.ui.theme.Alabaster
import com.example.ui.theme.AshSlate
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.PhosphorMint
import com.example.ui.theme.SignalVermilion
import com.example.ui.theme.TungstenAmber
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Machined studio-hardware voice dial inspired by analog acoustic gear.
 * Replaces generic glowing AI spheres with crisp chronograph ticks, rotary sweeps,
 * and a live radial waveform meter.
 */
@Composable
fun LaraOrb(
    orbState: OrbState,
    rmsLevel: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "lara_dial")

    val sweepAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
        ),
        label = "sweep_angle",
    )

    val wavePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
        ),
        label = "wave_phase",
    )

    val breathe by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "breathe",
    )

    val stateColor by animateColorAsState(
        targetValue = when (orbState) {
            OrbState.IDLE -> Alabaster
            OrbState.LISTENING -> SignalVermilion
            OrbState.THINKING -> TungstenAmber
            OrbState.SPEAKING -> PhosphorMint
        },
        animationSpec = tween(260),
        label = "dial_state_color",
    )

    val smoothedRms by animateFloatAsState(
        targetValue = if (orbState == OrbState.LISTENING) rmsLevel else 0f,
        animationSpec = spring(stiffness = 320f),
        label = "rms_smooth",
    )

    val orbCd = stringResource(R.string.orb_cd)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(264.dp)
            .testTag("lara_orb_button")
            .semantics { contentDescription = orbCd }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerR = size.minDimension * 0.46f
            val tickInnerR = outerR - 8.dp.toPx()
            val ringR = outerR - 20.dp.toPx()
            val coreR = size.minDimension * 0.24f

            // Subtle outer machined housing ring
            drawCircle(
                color = HairlineBorder,
                radius = outerR,
                center = center,
                style = Stroke(width = 1.dp.toPx()),
            )

            // 60 precision chronograph tick marks
            for (i in 0 until 60) {
                val angleDeg = i * 6f
                val rad = Math.toRadians((angleDeg - 90f).toDouble())
                val isMajor = i % 5 == 0
                val inner = if (isMajor) tickInnerR - 5.dp.toPx() else tickInnerR
                val activeWave = when (orbState) {
                    OrbState.LISTENING -> {
                        val norm = abs(sin(rad * 3.0 + wavePhase.toDouble())).toFloat()
                        norm < (0.35f + smoothedRms * 0.65f)
                    }
                    OrbState.SPEAKING -> {
                        val norm = abs(sin(rad * 4.0 - wavePhase.toDouble())).toFloat()
                        norm > 0.42f
                    }
                    OrbState.THINKING -> {
                        val delta = ((angleDeg - sweepAngle + 360f) % 360f)
                        delta < 85f
                    }
                    OrbState.IDLE -> i % 15 == 0
                }
                val tickColor = when {
                    activeWave && orbState != OrbState.IDLE -> stateColor
                    isMajor -> AshSlate
                    else -> HairlineBorder
                }
                val start = Offset(
                    center.x + (cos(rad) * inner).toFloat(),
                    center.y + (sin(rad) * inner).toFloat(),
                )
                val end = Offset(
                    center.x + (cos(rad) * (outerR - 2.dp.toPx())).toFloat(),
                    center.y + (sin(rad) * (outerR - 2.dp.toPx())).toFloat(),
                )
                drawLine(
                    color = tickColor,
                    start = start,
                    end = end,
                    strokeWidth = if (isMajor) 2.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Square,
                )
            }

            // Inner acoustic bezel plate
            drawCircle(
                color = GraphiteCard,
                radius = ringR,
                center = center,
            )
            drawCircle(
                color = HairlineBorder,
                radius = ringR,
                center = center,
                style = Stroke(width = 1.dp.toPx()),
            )

            // Rotary precision arc indicator for THINKING
            if (orbState == OrbState.THINKING) {
                rotate(degrees = sweepAngle, pivot = center) {
                    drawArc(
                        color = TungstenAmber,
                        startAngle = 0f,
                        sweepAngle = 72f,
                        useCenter = false,
                        topLeft = Offset(center.x - ringR + 4.dp.toPx(), center.y - ringR + 4.dp.toPx()),
                        size = Size((ringR - 4.dp.toPx()) * 2f, (ringR - 4.dp.toPx()) * 2f),
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Butt),
                    )
                    drawArc(
                        color = TungstenAmber.copy(alpha = 0.25f),
                        startAngle = 180f,
                        sweepAngle = 48f,
                        useCenter = false,
                        topLeft = Offset(center.x - ringR + 4.dp.toPx(), center.y - ringR + 4.dp.toPx()),
                        size = Size((ringR - 4.dp.toPx()) * 2f, (ringR - 4.dp.toPx()) * 2f),
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Butt),
                    )
                }
            }

            // Radial 32-bar studio audio meter inside bezel for LISTENING / SPEAKING
            if (orbState == OrbState.LISTENING || orbState == OrbState.SPEAKING) {
                val barCount = 32
                val barBaseR = coreR + 10.dp.toPx()
                val maxBarLen = (ringR - barBaseR) - 6.dp.toPx()
                for (i in 0 until barCount) {
                    val rad = Math.toRadians((i * (360f / barCount) - 90f).toDouble())
                    val harmonic = abs(sin(rad * 3.0 + wavePhase * (if (orbState == OrbState.SPEAKING) 1.6 else 1.0))).toFloat()
                    val amp = if (orbState == OrbState.LISTENING) {
                        (0.22f + smoothedRms * 0.55f + harmonic * 0.35f).coerceIn(0.15f, 1f)
                    } else {
                        (0.25f + harmonic * 0.7f).coerceIn(0.18f, 1f)
                    }
                    val len = maxBarLen * amp
                    drawLine(
                        color = stateColor.copy(alpha = 0.35f + amp * 0.65f),
                        start = Offset(
                            center.x + (cos(rad) * barBaseR).toFloat(),
                            center.y + (sin(rad) * barBaseR).toFloat(),
                        ),
                        end = Offset(
                            center.x + (cos(rad) * (barBaseR + len)).toFloat(),
                            center.y + (sin(rad) * (barBaseR + len)).toFloat(),
                        ),
                        strokeWidth = 2.5.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }

            // Tactile machined center cap button
            val buttonScale = if (orbState == OrbState.IDLE) breathe else 1f
            val capR = coreR * (if (orbState == OrbState.LISTENING) 1.03f + smoothedRms * 0.04f else buttonScale)
            drawCircle(
                color = if (orbState == OrbState.LISTENING) SignalVermilion else GraphiteElevated,
                radius = capR,
                center = center,
            )
            drawCircle(
                color = if (orbState == OrbState.IDLE) HairlineBorder else stateColor,
                radius = capR,
                center = center,
                style = Stroke(width = if (orbState == OrbState.IDLE) 1.5.dp.toPx() else 2.dp.toPx()),
            )

            // Signature top status LED dot on cap rim when IDLE
            if (orbState == OrbState.IDLE) {
                drawCircle(
                    color = SignalVermilion,
                    radius = 3.5.dp.toPx(),
                    center = Offset(center.x, center.y - capR + 11.dp.toPx()),
                )
            }
        }

        val icon = if (orbState == OrbState.LISTENING || orbState == OrbState.SPEAKING) {
            Icons.Rounded.GraphicEq
        } else {
            Icons.Rounded.Mic
        }
        val iconTint = when (orbState) {
            OrbState.LISTENING -> Alabaster
            OrbState.THINKING -> TungstenAmber
            OrbState.SPEAKING -> PhosphorMint
            OrbState.IDLE -> Alabaster
        }

        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(30.dp),
        )
    }
}
