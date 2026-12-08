package io.github.mrlouix.sonorama.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.mrlouix.sonorama.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Durée du coucher de lune et du lever de soleil. */
internal const val SPLASH_ANIMATION_MS = 3_400

/** Pause sur le soleil levé avant d'entrer dans l'appli. */
internal const val SPLASH_HOLD_MS = 800

/** Après « Passer », le cercle reste au moins ce temps, pour ne pas clignoter. */
internal const val SPLASH_MIN_SPIN_MS = 600L

/** Attente maximale de l'appli après la fin de l'animation ou l'appui sur « Passer ». */
internal const val SPLASH_MAX_WAIT_MS = 2_000L

/**
 * Écran de chargement : le logo en plein écran, où la lune passe derrière l'horizon puis le soleil se lève.
 * En bas, un conseil d'utilisation tiré au hasard. « Passer » remplace le bouton par un cercle de
 * chargement ; l'écran se ferme dès que l'appli est prête ([ready]), et au plus tard après [SPLASH_MAX_WAIT_MS].
 */
@Composable
fun SplashScreen(ready: Boolean, onFinished: () -> Unit, modifier: Modifier = Modifier) {
    val isReady by rememberUpdatedState(ready)
    val finish by rememberUpdatedState(onFinished)
    val progress = remember { Animatable(0f) }
    var skipped by rememberSaveable { mutableStateOf(false) }
    var waiting by remember { mutableStateOf(false) }

    suspend fun leaveWhenReady() {
        withTimeoutOrNull(SPLASH_MAX_WAIT_MS) { snapshotFlow { isReady }.first { it } }
        finish()
    }

    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(SPLASH_ANIMATION_MS, easing = LinearEasing))
        delay(SPLASH_HOLD_MS.toLong())
        waiting = true
        leaveWhenReady()
    }
    LaunchedEffect(skipped) {
        if (!skipped) return@LaunchedEffect
        delay(SPLASH_MIN_SPIN_MS)
        leaveWhenReady()
    }

    val tips = stringArrayResource(R.array.splash_tips) + stringArrayResource(R.array.splash_tips_upcoming)
    val tipIndex = rememberSaveable { Random.nextInt(tips.size) }
    val appName = stringResource(R.string.app_name)

    BoxWithConstraints(modifier.fillMaxSize()) {
        Canvas(
            Modifier
                .fillMaxSize()
                .semantics { contentDescription = appName },
        ) { drawSunrise(progress.value) }

        // Bouton au tiers inférieur de l'écran, centré sur cette ligne.
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .offset(y = maxHeight * 2 / 3 - 24.dp)
                .heightIn(min = 48.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (skipped || waiting) {
                val loading = stringResource(R.string.splash_loading)
                CircularProgressIndicator(
                    modifier = Modifier
                        .size(40.dp)
                        .semantics { contentDescription = loading },
                    color = Sun,
                    trackColor = Color.White.copy(alpha = 0.15f),
                )
            } else {
                FilledTonalButton(
                    onClick = { skipped = true },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = Color.White.copy(alpha = 0.16f),
                        contentColor = Color.White,
                    ),
                ) { Text(stringResource(R.string.splash_skip)) }
            }
        }

        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.splash_tip_label),
                style = MaterialTheme.typography.labelMedium,
                color = Sun,
            )
            Text(
                text = tips[tipIndex],
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.92f),
                textAlign = TextAlign.Center,
                // Une ligne prévue ; deux tolérées pour les grandes tailles de police.
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

// ------------------------------------------------------------------ dessin

private val Sun = Color(0xFFFFCC66)
private val Hills = Color(0xFF66CCCC)
private val NightTop = Color(0xFF040C18)
private val NightBottom = Color(0xFF003366)
private val DawnTop = Color(0xFF003366)
private val DawnBottom = Color(0xFF1F5C8A)
private val DawnGlow = Color(0xFFFFB870)

// Tracés repris de res/drawable/ic_launcher_foreground.xml (cadre de 108 × 108).
private val hillsPath: Path = parse(
    "M54.06,71.76q-11.37,0 -22.74,0c-0.78,0 -1.5,-0.15 -2.12,-0.65a2.81,2.81 135,0 1,-0.48 -3.9c1.08,-1.49 2.21,-2.96 3.31,-4.44 0.33,-0.44 0.64,-0.89 0.99,-1.31 2.16,-2.55 5.76,-2.16 7.32,0.79 0.29,0.54 0.53,1.1 0.8,1.64a5.76,5.76 69.74,0 0,1.65 2.04c2.08,1.62 4.98,1.18 6.56,-1 0.27,-0.37 0.49,-0.78 0.73,-1.18 1.5,-2.5 4.45,-2.94 6.6,-0.97a5.59,5.59 135,0 0,0.44 0.36c1.3,0.98 2.77,0.82 3.78,-0.46 0.95,-1.2 1.86,-2.44 2.8,-3.65a5.74,5.74 135,0 1,3.75 -2.24c2.34,-0.35 4.27,0.49 5.73,2.31 1.57,1.97 3.06,4.01 4.57,6.02 0.54,0.7 1.09,1.39 1.58,2.12 1.14,1.74 0.26,3.98 -1.72,4.43a4.74,4.74 0,0 1,-1 0.07q-11.28,0 -22.55,0Z",
)
private val wavePath: Path = parse(
    "M38.67,45.81c0.93,-0.06 1.65,0.36 2.24,1.05a6.21,6.21 45,0 1,1.16 2.15c0.61,1.86 0.87,3.8 1.22,5.72 0.34,1.86 0.72,3.7 1.13,5.54a4.68,4.68 0,0 0,0.6 1.38c0.36,0.59 0.84,0.62 1.17,0.03a17.55,17.55 114.48,0 0,1.13 -2.58c0.36,-1.03 0.58,-2.11 0.96,-3.13a10.22,10.22 59.22,0 1,1.08 -2.19c1.26,-1.85 3.45,-2.08 5.03,-0.51 0.69,0.69 1.21,1.55 1.83,2.32a10.9,10.9 45,0 0,1.11 1.28c0.66,0.61 1.37,0.64 2.14,0.18 1,-0.6 1.61,-1.54 2.1,-2.54 0.65,-1.34 1.19,-2.73 1.78,-4.1 0.54,-1.28 1.13,-2.53 2.14,-3.53 0.98,-0.97 2.13,-1.31 3.46,-0.93a3.59,3.59 0,0 1,1.65 1.11,9.23 9.23,45 0,1 1.56,2.5c0.54,1.21 1.06,2.42 1.64,3.6s1.38,2.16 2.54,2.81a4.17,4.17 135,0 0,1.98 0.58,2.38 2.38,0 0,1 0.44,0.04 1.11,1.11 0,0 1,0.94 1.22c-0.05,0.57 -0.49,0.96 -1.13,0.96 -1.84,0 -3.39,-0.7 -4.72,-1.92s-2.11,-2.75 -2.82,-4.36q-0.74,-1.67 -1.58,-3.29a2.94,2.94 0,0 0,-0.78 -0.89c-0.49,-0.39 -1.04,-0.38 -1.49,0.06a4.68,4.68 0,0 0,-0.95 1.24c-0.56,1.13 -1.05,2.29 -1.55,3.44 -0.6,1.39 -1.2,2.77 -2.12,3.99 -0.61,0.81 -1.3,1.55 -2.22,2.01 -1.5,0.75 -2.96,0.65 -4.24,-0.43 -0.71,-0.6 -1.26,-1.39 -1.86,-2.12 -0.4,-0.48 -0.72,-1.04 -1.14,-1.5 -0.72,-0.79 -1.44,-0.74 -2,0.17a9.46,9.46 135,0 0,-0.86 1.88c-0.5,1.43 -0.88,2.89 -1.43,4.3a6.84,6.84 0,0 1,-1.24 2.02c-1.17,1.32 -3,1.18 -4.08,-0.24a7.9,7.9 0,0 1,-1.41 -3.27c-0.49,-2.47 -0.92,-4.95 -1.41,-7.42 -0.21,-1.05 -0.5,-2.08 -0.8,-3.11a2.8,2.8 0,0 0,-0.51 -0.93c-0.41,-0.51 -0.85,-0.51 -1.26,-0.02a2.82,2.82 0,0 0,-0.51 0.86c-0.39,1.08 -0.75,2.18 -1.08,3.29 -0.46,1.52 -0.98,3 -1.97,4.26a6.24,6.24 135,0 1,-5.07 2.49c-0.87,0.01 -1.34,-0.82 -0.96,-1.6a0.96,0.96 0,0 1,0.79 -0.56c0.36,-0.05 0.72,-0.06 1.06,-0.13 1.48,-0.34 2.5,-1.26 3.12,-2.61 0.38,-0.84 0.64,-1.73 0.93,-2.6 0.38,-1.13 0.71,-2.29 1.15,-3.39a6.24,6.24 0,0 1,0.99 -1.59A2.52,2.52 112.49,0 1,38.67 45.81Z",
)
private val moonPath: Path = parse(
    "M48.25,42.14a6.07,6.07 0,0 1,3.98 -5.74,1.22 1.22,0 0,1 0.47,-0.14c0.23,0 0.54,0.03 0.65,0.18s0.06,0.45 0,0.66c-0.2,0.59 -0.53,1.15 -0.65,1.75 -0.69,3.45 2.44,6.57 5.89,5.9 0.11,-0.02 0.22,-0.09 0.32,-0.07 0.23,0.04 0.6,0.05 0.7,0.2a0.83,0.83 45,0 1,-0.11 0.73,6.03 6.03,135 0,1 -4,2.61A6.14,6.14 45,0 1,48.25 42.14Z",
)

private fun parse(data: String): Path = PathParser().parsePathString(data).toPath()

private const val VIEWPORT = 108f

/** Étendue du dessin dans le cadre de l'icône : des collines (x) et du haut du halo au bas des collines (y). */
private const val LOGO_WIDTH = 51.2f
private const val LOGO_HEIGHT = 44f
private val LOGO_CENTER = Offset(54.2f, 49.8f)
private val GlowCenter = Offset(53.95f, 42.28f)
private const val GLOW_RADIUS = 14.51f

/** Bas des collines : la lune et le soleil n'existent qu'au-dessus de cette ligne. */
private const val HORIZON = 71.76f

/**
 * La lune se couche sur un quart d'ellipse vers la droite : elle glisse d'abord de côté, puis plonge.
 * Sa descente suffit à la cacher entièrement derrière les collines.
 */
private const val MOON_ARC_X = 16f
private const val MOON_DROP = 29f

/**
 * Le soleil se lève de l'autre côté, sur un quart d'ellipse plus étroit : il monte d'abord tout droit,
 * puis s'incline vers sa place finale, qu'il atteint à l'horizontale. Il part de ce décalage.
 */
private const val SUN_ARC_X = 10f
private const val SUN_DROP = 34f
private const val SUN_RADIUS = 7.5f

/** Décalage sur un quart d'ellipse de demi-axes [width] et [height] : nul à 0, ([width], [height]) à 1. */
private fun arc(progress: Float, width: Float, height: Float): Offset {
    val angle = progress * (PI.toFloat() / 2f)
    return Offset(width * sin(angle), height * (1f - cos(angle)))
}

/** Étoiles de la nuit, en fractions de l'écran ; fixes d'un lancement à l'autre. */
private val Stars: List<Triple<Float, Float, Float>> = Random(7).let { r ->
    List(28) { Triple(r.nextFloat(), r.nextFloat() * 0.5f, 0.6f + r.nextFloat() * 0.9f) }
}

/** Avancement de [t] dans [start]..[end], ramené à 0..1 avec une courbe douce. */
private fun phase(t: Float, start: Float, end: Float): Float =
    FastOutSlowInEasing.transform(((t - start) / (end - start)).coerceIn(0f, 1f))

private fun DrawScope.drawSunrise(t: Float) {
    val moon = phase(t, 0.05f, 0.5f)
    val sun = phase(t, 0.4f, 0.95f)

    // Ciel : de la nuit à l'aube.
    drawRect(Brush.verticalGradient(listOf(lerp(NightTop, DawnTop, sun), lerp(NightBottom, DawnBottom, sun))))
    for ((x, y, radius) in Stars) {
        drawCircle(Color.White, radius = radius * density, center = Offset(x * size.width, y * size.height), alpha = 0.7f * (1f - sun))
    }

    // Le dessin du logo (collines, onde et halo) occupe 80 % de la largeur, ou 38 % de la hauteur en paysage,
    // centré vers 35 % de la hauteur pour laisser la place au bouton et au conseil.
    val ratio = minOf(size.width * 0.8f / LOGO_WIDTH, size.height * 0.38f / LOGO_HEIGHT)
    val left = size.width / 2f - LOGO_CENTER.x * ratio
    val top = size.height * 0.35f - LOGO_CENTER.y * ratio
    val box = VIEWPORT * ratio
    val moonShift = arc(moon, MOON_ARC_X, MOON_DROP)
    // Même ellipse parcourue à rebours et en miroir : de bas à gauche vers le centre.
    val sunCenter = GlowCenter + arc(1f - sun, -SUN_ARC_X, SUN_DROP)

    // Lueur chaude de l'aube autour du soleil, sur tout l'écran.
    if (sun > 0f) {
        val center = Offset(left + sunCenter.x * ratio, top + sunCenter.y * ratio)
        val radius = box * 0.42f
        drawCircle(
            Brush.radialGradient(listOf(DawnGlow.copy(alpha = 0.35f * sun), Color.Transparent), center, radius),
            radius = radius,
            center = center,
        )
    }

    withTransform({
        translate(left, top)
        scale(ratio, ratio, pivot = Offset.Zero)
    }) {
        // Halo de la lune (celui de l'icône), qui la suit et s'éteint à son coucher.
        drawGlow(GlowCenter + moonShift, GLOW_RADIUS, 0.45f * (1f - moon))
        // Halo du soleil, qui grandit en montant.
        drawGlow(sunCenter, GLOW_RADIUS * (1f + 0.5f * sun), 0.5f * sun)

        clipRect(left = 0f, top = 0f, right = VIEWPORT, bottom = HORIZON) {
            translate(left = moonShift.x, top = moonShift.y) { drawPath(moonPath, Sun) }
            if (sun > 0f) drawCircle(Sun, radius = SUN_RADIUS, center = sunCenter)
        }
        drawPath(hillsPath, Hills)
        drawPath(wavePath, Sun)
    }
}

private fun DrawScope.drawGlow(center: Offset, radius: Float, alpha: Float) {
    if (alpha <= 0f) return
    drawCircle(
        Brush.radialGradient(listOf(Sun.copy(alpha = alpha), Sun.copy(alpha = 0f)), center, radius),
        radius = radius,
        center = center,
    )
}
