package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private val GLYPHS: Map<Char, List<String>> = mapOf(
    'B' to listOf("#######..","########.","##....###","##.....##","##....###","#######..","#######..","##....###","##.....##","##....###","########.","#######.."),
    'A' to listOf("..#####..",".#######.","###...###","##.....##","##.....##","#########","#########","##.....##","##.....##","##.....##","##.....##","##.....##"),
    'Y' to listOf("##.....##","##.....##","###...###",".#######.","..#####..","...###...","...###...","...###...","...###...","...###...","...###...","...###..."),
    'T' to listOf("#########","#########","...###...","...###...","...###...","...###...","...###...","...###...","...###...","...###...","...###...","...###..."),
    'S' to listOf(".#######.","#########","###....##","##.......","###......",".#######.","..#######","......###",".......##","##....###","#########",".#######."),
    'I' to listOf("######","######","..##..","..##..","..##..","..##..","..##..","..##..","..##..","..##..","######","######"),
    'N' to listOf("##.....##","###....##","####...##","#####..##","##.###.##","##..#####","##...####","##....###","##.....##","##.....##","##.....##","##.....##"),
    'G' to listOf("..######.",".########","###....##","##.......","##.......","##...####","##...####","##.....##","##.....##","###...###",".########","..######."),
    'R' to listOf("#######..","########.","##....###","##.....##","##....###","########.","#######..","##..###..","##...###.","##....###","##.....##","##.....##"),
    'D' to listOf("######...","#######..","##...###.","##....##.","##.....##","##.....##","##.....##","##.....##","##....##.","##...###.","#######..","######..."),
    'C' to listOf("..######.",".########","###....##","##.......","##.......","##.......","##.......","##.......","##.......","###....##",".########","..######."),
    'O' to listOf("..#####..",".#######.","###...###","##.....##","##.....##","##.....##","##.....##","##.....##","##.....##","###...###",".#######.","..#####..")
)

private val LETTER_PALETTES = listOf(
    Color(0xFF7C3AED) to Color(0xFFEC4899),
    Color(0xFFEC4899) to Color(0xFFFB7185),
    Color(0xFFF43F5E) to Color(0xFFFB923C),
    Color(0xFFF97316) to Color(0xFFFACC15),
    Color(0xFF06B6D4) to Color(0xFF3B82F6),
    Color(0xFF10B981) to Color(0xFFA3E635),
    Color(0xFFA855F7) to Color(0xFF38BDF8),
    Color(0xFFF59E0B) to Color(0xFFF43F5E)
)

private val BG_COLORS = listOf(
    Color(0xFF7C3AED),
    Color(0xFFEC4899),
    Color(0xFFFB923C),
    Color(0xFFFACC15),
    Color(0xFF06B6D4),
    Color(0xFF10B981),
    Color(0xFF00FF88)
)

private data class MatrixDot(val gx: Int, val gy: Int, val color: Color)

private data class BgParticle(
    var x: Float,
    var y: Float,
    val vx: Float,
    val vy: Float,
    val size: Float,
    val color: Color,
    val alpha: Float,
    var tw: Float
)

@Composable
fun IntroSplashOverlay(
    visible: Boolean,
    onFinish: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(animationSpec = tween(480))
    ) {
        val dots = remember {
            val list = mutableListOf<MatrixDot>()
            var li = 0
            val cols = 78
            listOf("BABY", "TASTING", "TRADING", "COIN").forEachIndexed { wi, word ->
                var ww = 0
                for (i in word.indices) {
                    ww += GLYPHS.getValue(word[i])[0].length + if (i < word.length - 1) 2 else 0
                }
                var sx = (cols - ww) / 2
                val sy = 8 + wi * 21
                for (ch in word) {
                    val gl = GLYPHS.getValue(ch)
                    val (c1, c2) = LETTER_PALETTES[li++ % LETTER_PALETTES.size]
                    for (c in gl[0].indices) {
                        for (r in gl.indices) {
                            if (gl[r][c] == '#') {
                                val t = r.toFloat() / (gl.size - 1).toFloat()
                                val color = Color(
                                    red = c1.red + (c2.red - c1.red) * t,
                                    green = c1.green + (c2.green - c1.green) * t,
                                    blue = c1.blue + (c2.blue - c1.blue) * t,
                                    alpha = 1f
                                )
                                list.add(MatrixDot(sx + c, sy + r, color))
                            }
                        }
                    }
                    sx += gl[0].length + 2
                }
            }
            list.toList()
        }

        val particles = remember {
            val rnd = Random(42)
            List(56) {
                BgParticle(
                    x = rnd.nextFloat(),
                    y = rnd.nextFloat(),
                    vx = (rnd.nextFloat() - 0.5f) * 0.04f,
                    vy = (if (rnd.nextBoolean()) 1f else -1f) * (0.04f + rnd.nextFloat() * 0.08f),
                    size = if (rnd.nextFloat() < 0.7f) 3f else 5f,
                    color = BG_COLORS[rnd.nextInt(BG_COLORS.size)],
                    alpha = 0.25f + rnd.nextFloat() * 0.6f,
                    tw = rnd.nextFloat() * 6f
                )
            }
        }

        var elapsedNanos by remember { mutableLongStateOf(0L) }

        LaunchedEffect(visible) {
            if (!visible) return@LaunchedEffect
            val startNanos = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                elapsedNanos = now - startNanos
                val sec = elapsedNanos / 1_000_000_000f
                if (sec >= 3.6f) {
                    onFinish()
                    break
                }
            }
        }

        val elapsedSec = elapsedNanos / 1_000_000_000f
        val buildDuration = 1.6f
        val holdDuration = 1.1f
        val smokeDuration = 0.9f

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val gridStep = 24.dp.toPx()
                val gridColor = Color(0x14E6A856)

                var gx = gridStep
                while (gx < w) {
                    drawLine(gridColor, Offset(gx, 0f), Offset(gx, h), strokeWidth = 1f)
                    gx += gridStep
                }
                var gy = gridStep
                while (gy < h) {
                    drawLine(gridColor, Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
                    gy += gridStep
                }

                for (p in particles) {
                    val px = ((p.x + p.vx * elapsedSec) % 1f + 1f) % 1f * w
                    val py = ((p.y + p.vy * elapsedSec) % 1f + 1f) % 1f * h
                    val a = max(0.12f, p.alpha * (0.65f + 0.35f * sin(p.tw + elapsedSec * 3f)))
                    val snapX = (px / 3f).roundToInt() * 3f
                    val snapY = (py / 3f).roundToInt() * 3f
                    drawRect(
                        color = p.color.copy(alpha = a),
                        topLeft = Offset(snapX, snapY),
                        size = Size(p.size.dp.toPx(), p.size.dp.toPx())
                    )
                }

                val scanY = ((elapsedSec * 140f) % (h + 40f))
                drawRect(
                    color = Color(0x1800FF88),
                    topLeft = Offset(0f, scanY),
                    size = Size(w, 2.dp.toPx())
                )

                val cols = 78f
                val rows = 90f
                val pad = 24.dp.toPx()
                val cs = max(2.5f, floor(min((w - pad * 2f) / cols, (h - pad * 2f) / rows)))
                val ds = max(2f, cs - if (cs >= 7f) 2f else 1f)
                val originX = (w - cols * cs) / 2f
                val originY = (h - rows * cs) / 2f

                val visibleLimit = if (elapsedSec < buildDuration) {
                    ((elapsedSec / buildDuration) * dots.size).toInt().coerceIn(0, dots.size)
                } else {
                    dots.size
                }

                val smokeProgress = if (elapsedSec > buildDuration + holdDuration) {
                    ((elapsedSec - buildDuration - holdDuration) / smokeDuration).coerceIn(0f, 1f)
                } else 0f

                for (i in 0 until visibleLimit) {
                    val d = dots[i]
                    if (smokeProgress > 0f) {
                        val fade = (1f - smokeProgress).pow(1.3f)
                        val rise = smokeProgress * (12f + (i % 7) * 3f) * cs
                        val drift = sin(i * 0.7f + elapsedSec * 4f) * smokeProgress * 5f * cs
                        drawRect(
                            color = d.color.copy(alpha = fade * 0.85f),
                            topLeft = Offset(originX + d.gx * cs + drift, originY + d.gy * cs - rise),
                            size = Size(ds, ds)
                        )
                    } else {
                        val shimmer = if (elapsedSec >= buildDuration) {
                            0.78f + 0.22f * sin(elapsedSec * 4.5f - d.gx * 0.14f - d.gy * 0.08f)
                        } else 1f
                        drawRect(
                            color = d.color.copy(alpha = shimmer),
                            topLeft = Offset(originX + d.gx * cs, originY + d.gy * cs),
                            size = Size(ds, ds)
                        )
                    }
                }
            }

            Surface(
                color = Color.White.copy(alpha = 0.09f),
                shape = CircleShape,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 12.dp, end = 14.dp)
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onFinish)
                    .testTag("intro_skip_button")
            ) {
                Text(
                    text = "Skip ›",
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
        }
    }
}
