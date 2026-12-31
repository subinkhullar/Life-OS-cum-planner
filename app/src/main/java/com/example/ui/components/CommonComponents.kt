package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalLifeOSPalette
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    borderColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalLifeOSPalette.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = palette.surfaceGlass,
        border = BorderStroke(1.dp, borderColor ?: palette.border),
        tonalElevation = if (palette.isLight) 2.dp else 0.dp,
        shadowElevation = if (palette.isLight) 6.dp else 0.dp
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: @Composable (() -> Unit)? = null
) {
    val palette = LocalLifeOSPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun StatusPill(
    text: String,
    accent: Boolean = false,
    color: Color? = null
) {
    val palette = LocalLifeOSPalette.current
    val bg = when {
        color != null -> color.copy(alpha = 0.16f)
        accent -> palette.accentSoft
        else -> if (palette.isLight) Color(0x120F172A) else Color(0x14FFFFFF)
    }
    val fg = color ?: if (accent) palette.accent else palette.textSecondary
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .border(1.dp, fg.copy(alpha = 0.25f), RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            maxLines = 1
        )
    }
}

@Composable
fun RoundCheckButton(
    checked: Boolean,
    onToggle: () -> Unit,
    contentDescription: String,
    borderColor: Color? = null,
    testTag: String? = null
) {
    val palette = LocalLifeOSPalette.current
    val strokeColor = borderColor ?: palette.accent
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clip(CircleShape)
            .clickable(onClick = onToggle),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(if (checked) strokeColor else Color.Transparent)
                .border(2.dp, if (checked) strokeColor else strokeColor.copy(alpha = 0.7f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = contentDescription,
                    tint = palette.textOnAccent,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
fun LifeOSLogo(size: Dp = 64.dp, modifier: Modifier = Modifier) {
    val palette = LocalLifeOSPalette.current
    Canvas(modifier = modifier.size(size)) {
        val stroke = this.size.minDimension * 0.08f
        val r = (this.size.minDimension - stroke) / 2f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        drawCircle(
            color = Color.White.copy(alpha = 0.12f),
            radius = r,
            center = center,
            style = Stroke(width = stroke)
        )
        drawArc(
            brush = Brush.sweepGradient(listOf(palette.accent, palette.success, palette.accent)),
            startAngle = -90f,
            sweepAngle = 270f,
            useCenter = false,
            topLeft = Offset(center.x - r, center.y - r),
            size = Size(r * 2f, r * 2f),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        drawCircle(color = palette.surface, radius = r * 0.62f, center = center)
        val starOuter = r * 0.44f
        val starInner = r * 0.14f
        val path = Path()
        for (i in 0 until 8) {
            val angle = Math.toRadians((i * 45.0) - 90.0)
            val rad = if (i % 2 == 0) starOuter else starInner
            val x = center.x + (cos(angle) * rad).toFloat()
            val y = center.y + (sin(angle) * rad).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path, color = palette.accent)
        drawCircle(color = palette.bg, radius = r * 0.09f, center = center)
    }
}

@Composable
fun GlowingScoreRing(
    score: Int,
    size: Dp = 168.dp,
    reducedMotion: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = LocalLifeOSPalette.current
    val animatedScore by animateFloatAsState(
        targetValue = score.coerceIn(0, 100).toFloat(),
        animationSpec = if (reducedMotion) tween(0) else spring(dampingRatio = 0.75f, stiffness = 90f),
        label = "scoreRing"
    )
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 14.dp.toPx()
            val glowStroke = 24.dp.toPx()
            val radius = (this.size.minDimension - glowStroke) / 2f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val topLeft = Offset(center.x - radius, center.y - radius)
            val arcSize = Size(radius * 2f, radius * 2f)

            // Ambient halo glow (glows even at zero per original design)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.accentGlow.copy(alpha = 0.25f), Color.Transparent),
                    center = center,
                    radius = this.size.minDimension * 0.56f
                ),
                radius = this.size.minDimension * 0.56f,
                center = center
            )
            // Track
            drawArc(
                color = if (palette.isLight) Color(0x180F172A) else Color(0x1FFFFFFF),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke)
            )
            // Sweep glow + arc
            val sweep = (animatedScore / 100f) * 360f
            val minSweep = if (sweep > 0.5f) sweep else 4f
            drawArc(
                color = palette.accentGlow.copy(alpha = if (score > 0) 0.35f else 0.2f),
                startAngle = -90f,
                sweepAngle = minSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = glowStroke, cap = StrokeCap.Round)
            )
            drawArc(
                brush = Brush.linearGradient(listOf(palette.accent, palette.success)),
                startAngle = -90f,
                sweepAngle = minSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = score.toString(),
                fontSize = 44.sp,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
            Text(
                text = "LIFE SCORE",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
                letterSpacing = 1.4.sp
            )
        }
    }
}

@Composable
fun LineSparkChart(
    values: List<Float>,
    emptyMessage: String,
    height: Dp = 150.dp,
    maxVal: Float = 100f,
    showAxis: Boolean = true,
    modifier: Modifier = Modifier
) {
    val palette = LocalLifeOSPalette.current
    if (values.isEmpty() || values.all { it <= 0f }) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(height),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = emptyMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val pad = if (showAxis) 24.dp.toPx() else 12.dp.toPx()
        val w = size.width - pad * 2
        val h = size.height - pad * 2

        if (showAxis) {
            listOf(0f, 0.5f, 1f).forEach { frac ->
                val y = pad + h * (1f - frac)
                drawLine(
                    color = palette.border,
                    start = Offset(pad, y),
                    end = Offset(size.width - pad, y),
                    strokeWidth = 1.dp.toPx()
                )
            }
        }

        val stepX = if (values.size > 1) w / (values.size - 1) else 0f
        val path = Path()
        values.forEachIndexed { idx, v ->
            val x = pad + idx * stepX
            val y = pad + h - (v.coerceIn(0f, maxVal) / maxVal) * h
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path = path, color = palette.accent, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
        values.forEachIndexed { idx, v ->
            if (values.size > 35 && idx % (values.size / 20).coerceAtLeast(1) != 0) return@forEachIndexed
            val x = pad + idx * stepX
            val y = pad + h - (v.coerceIn(0f, maxVal) / maxVal) * h
            drawCircle(color = palette.accent, radius = if (showAxis) 3.5.dp.toPx() else 2.5.dp.toPx(), center = Offset(x, y))
        }
    }
}

@Composable
fun BarChart(
    values: List<Float>,
    emptyMessage: String,
    barColor: Color? = null,
    height: Dp = 140.dp,
    maxScale: Float? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalLifeOSPalette.current
    val fill = barColor ?: palette.success
    if (values.isEmpty() || values.all { it <= 0f }) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(height),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = emptyMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val pad = 16.dp.toPx()
        val w = size.width - pad * 2
        val h = size.height - pad * 2
        val maxV = maxScale ?: values.maxOrNull()?.coerceAtLeast(1f) ?: 1f
        val slot = w / values.size
        val barW = (slot * 0.62f).coerceAtLeast(2.dp.toPx())

        values.forEachIndexed { idx, v ->
            val bh = (v.coerceIn(0f, maxV) / maxV) * h
            val x = pad + idx * slot + (slot - barW) / 2f
            val y = pad + h - bh
            drawRoundRect(
                color = fill,
                topLeft = Offset(x, y),
                size = Size(barW, bh.coerceAtLeast(if (v > 0) 3.dp.toPx() else 0f)),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
        }
    }
}

@Composable
fun DualLineChart(
    seriesA: List<Float>,
    seriesB: List<Float>,
    labelA: String,
    labelB: String,
    emptyMessage: String,
    height: Dp = 170.dp
) {
    val palette = LocalLifeOSPalette.current
    if ((seriesA.isEmpty() || seriesA.all { it <= 0f }) && (seriesB.isEmpty() || seriesB.all { it <= 0f })) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = emptyMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                textAlign = TextAlign.Center
            )
        }
        return
    }
    Column {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("● $labelA", style = MaterialTheme.typography.labelSmall, color = palette.accent)
            Text("● $labelB", style = MaterialTheme.typography.labelSmall, color = palette.success)
        }
        Spacer(Modifier.height(6.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height - 24.dp)
        ) {
            val pad = 16.dp.toPx()
            val w = size.width - pad * 2
            val h = size.height - pad * 2
            val maxV = maxOf(10f, seriesA.maxOrNull() ?: 0f, seriesB.maxOrNull() ?: 0f)
            val count = maxOf(seriesA.size, seriesB.size)
            val stepX = if (count > 1) w / (count - 1) else 0f

            fun drawSeries(vals: List<Float>, color: Color) {
                if (vals.isEmpty()) return
                val p = Path()
                vals.forEachIndexed { idx, v ->
                    val x = pad + idx * stepX
                    val y = pad + h - (v.coerceIn(0f, maxV) / maxV) * h
                    if (idx == 0) p.moveTo(x, y) else p.lineTo(x, y)
                }
                drawPath(p, color = color, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
            }
            drawSeries(seriesA, palette.accent)
            drawSeries(seriesB, palette.success)
        }
    }
}

@Composable
fun EmptyStateInline(
    icon: ImageVector,
    message: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalLifeOSPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (palette.isLight) Color(0x0A0F172A) else Color(0x0AFFFFFF))
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = palette.textMuted, modifier = Modifier.size(20.dp))
        Text(message, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
    }
}

@Composable
fun CelebrationOverlay(
    reducedMotion: Boolean,
    onDismiss: () -> Unit
) {
    val palette = LocalLifeOSPalette.current
    val particles = remember {
        val colors = listOf(palette.accent, palette.success, palette.warning, Color.White)
        List(72) {
            val angle = Random.nextFloat() * 2f * Math.PI.toFloat()
            val speed = 0.2f + Random.nextFloat() * 0.7f
            Triple(
                Offset(cos(angle) * speed, sin(angle) * speed),
                colors[Random.nextInt(colors.size)],
                4f + Random.nextFloat() * 6f
            )
        }
    }
    var progress by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        if (!reducedMotion) {
            for (i in 0..60) {
                progress = i / 60f
                delay(24)
            }
        } else {
            progress = 1f
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xC8080B12))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        if (!reducedMotion) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                particles.forEach { (vel, col, sz) ->
                    val x = cx + vel.x * progress * size.width * 0.65f
                    val y = cy + vel.y * progress * size.height * 0.55f + (progress * progress * 160f)
                    val alpha = (1f - progress * 0.85f).coerceIn(0f, 1f)
                    drawRect(color = col.copy(alpha = alpha), topLeft = Offset(x, y), size = Size(sz.dp.toPx(), sz.dp.toPx()))
                }
            }
        }
        GlassCard(
            modifier = Modifier
                .padding(24.dp)
                .width(340.dp),
            contentPadding = PaddingValues(28.dp),
            borderColor = palette.accent.copy(alpha = 0.5f)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                LifeOSLogo(size = 72.dp)
                Spacer(Modifier.height(14.dp))
                Text(
                    "100 / 100",
                    style = MaterialTheme.typography.displayLarge,
                    color = palette.accent
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Mastered Day Achieved!",
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.textPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Every scheduled fundamental completed today. Keep building this extraordinary momentum.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.textOnAccent),
                    modifier = Modifier.testTag("close_celebration_button")
                ) {
                    Text("Continue")
                }
            }
        }
    }
}
