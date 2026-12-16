package com.miguelcinsfran.chaja

import android.content.Context
import android.provider.Settings
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlin.math.PI
import kotlin.math.sin

internal fun animacionesDelSistemaActivas(contexto: Context): Boolean =
    Settings.Global.getFloat(
        contexto.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f
    ) != 0f

@Composable
private fun animacionesActivas(): Boolean {
    val contexto = LocalContext.current
    var activas by remember {
        mutableStateOf(animacionesDelSistemaActivas(contexto))
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        activas = animacionesDelSistemaActivas(contexto)
    }
    return activas
}

@Composable
fun IconoAnillando(
    painter: Painter,
    activo: Boolean,
    alTerminar: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color
) {
    var rotacion by remember { mutableStateOf(0f) }
    val alTerminarActual by rememberUpdatedState(alTerminar)
    val activas = animacionesActivas()
    // El reloj propio de fotogramas no depende de los tiempos de Compose,
    // pero con la escala del sistema en 0 no hay bucle y se avisa al terminar.
    LaunchedEffect(activo, activas) {
        if (!activo) {
            rotacion = 0f
            return@LaunchedEffect
        }
        if (!activas) {
            rotacion = 0f
            alTerminarActual()
            return@LaunchedEffect
        }
        var inicioNanos: Long? = null
        var terminado = false
        while (!terminado) {
            withFrameNanos { ahoraNanos ->
                if (inicioNanos == null) {
                    inicioNanos = ahoraNanos
                }
                val t = (((ahoraNanos - inicioNanos!!) / 1_000_000.0) / 650.0)
                    .coerceIn(0.0, 1.0)
                rotacion = (12.0 * sin(2.0 * PI * t * 4.0) * (1.0 - t)).toFloat()
                if (t >= 1.0) {
                    terminado = true
                }
            }
        }
        rotacion = 0f
        alTerminarActual()
    }
    Icon(
        painter = painter,
        contentDescription = null,
        tint = tint,
        modifier = modifier.graphicsLayer {
            rotationZ = rotacion
            transformOrigin = TransformOrigin(0.5f, 0.15f)
        }
    )
}

@Composable
fun IconoGirando(
    painter: Painter,
    activo: Boolean,
    modifier: Modifier = Modifier,
    tint: Color
) {
    var rotacion by remember { mutableStateOf(0f) }
    val activas = animacionesActivas()
    LaunchedEffect(activo, activas) {
        if (!activo || !activas) {
            rotacion = 0f
            return@LaunchedEffect
        }
        var inicioNanos: Long? = null
        while (true) {
            withFrameNanos { ahoraNanos ->
                if (inicioNanos == null) {
                    inicioNanos = ahoraNanos
                }
                val transcurridoMs = (ahoraNanos - inicioNanos!!) / 1_000_000.0
                rotacion = ((transcurridoMs % 1200.0) / 1200.0 * 360.0).toFloat()
            }
        }
    }
    Icon(
        painter = painter,
        contentDescription = null,
        tint = tint,
        modifier = modifier.graphicsLayer {
            rotationZ = rotacion
        }
    )
}

@Composable
fun IconoPulso(
    painter: Painter,
    disparador: Any?,
    modifier: Modifier = Modifier,
    tint: Color,
    escalaMaxima: Float = 1.12f,
    duracionMs: Long = 450
) {
    var escala by remember { mutableStateOf(1f) }
    // El anterior empieza en null: una fila que entra con un aviso nuevo pulsa al componerse,
    // y quien guarda empieza en null para no pulsar solo por abrir la pantalla.
    var anterior by remember { mutableStateOf<Any?>(null) }
    val activas = animacionesActivas()
    LaunchedEffect(disparador, activas) {
        if (disparador == null) {
            anterior = null
            escala = 1f
            return@LaunchedEffect
        }
        if (!activas) {
            anterior = disparador
            escala = 1f
            return@LaunchedEffect
        }
        if (disparador == anterior) {
            return@LaunchedEffect
        }
        anterior = disparador
        var inicioNanos: Long? = null
        var terminado = false
        while (!terminado) {
            withFrameNanos { ahoraNanos ->
                if (inicioNanos == null) {
                    inicioNanos = ahoraNanos
                }
                val t = (((ahoraNanos - inicioNanos!!) / 1_000_000.0) / duracionMs.toDouble())
                    .coerceIn(0.0, 1.0)
                escala = (1.0 + (escalaMaxima.toDouble() - 1.0) * sin(PI * t)).toFloat()
                if (t >= 1.0) {
                    terminado = true
                }
            }
        }
        escala = 1f
    }
    Icon(
        painter = painter,
        contentDescription = null,
        tint = tint,
        modifier = modifier.graphicsLayer {
            scaleX = escala
            scaleY = escala
        }
    )
}
