package com.miguelcinsfran.chaja

import android.content.Context
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

enum class EstadoMascota {
    Quieta,
    Revisando
}

private val intervalosParpadeo = listOf(3800, 4800, 4200, 5200)

internal fun animacionesDelSistemaActivas(contexto: Context): Boolean =
    Settings.Global.getFloat(
        contexto.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f
    ) != 0f

@Composable
fun MascotaChaja(estado: EstadoMascota, modifier: Modifier = Modifier) {
    val contexto = LocalContext.current
    var animacionesActivas by remember {
        mutableStateOf(animacionesDelSistemaActivas(contexto))
    }
    val propietarioVida = LocalLifecycleOwner.current
    var enPrimerPlano by remember {
        mutableStateOf(
            propietarioVida.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        )
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        animacionesActivas = animacionesDelSistemaActivas(contexto)
        enPrimerPlano = true
    }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        enPrimerPlano = false
    }
    val puedeAnimar = enPrimerPlano && animacionesActivas
    val estadoActual by rememberUpdatedState(estado)
    var escala by remember { mutableStateOf(1f) }
    var balanceo by remember { mutableStateOf(0f) }
    var inclinacion by remember { mutableStateOf(0f) }
    var parpadeando by remember { mutableStateOf(false) }
    // El tiempo de los fotogramas no depende de los tiempos de Compose,
    // pero con la escala del sistema en 0 la mascota queda quieta.
    LaunchedEffect(puedeAnimar) {
        if (!puedeAnimar) {
            parpadeando = false
            escala = 1f
            balanceo = 0f
            inclinacion = 0f
            return@LaunchedEffect
        }
        var inicioNanos: Long? = null
        var ultimoNanos: Long? = null
        var indiceParpadeo = 0
        var proximoParpadeoMs = intervalosParpadeo[0].toDouble()
        var finParpadeoMs = 0.0
        while (true) {
            withFrameNanos { ahoraNanos ->
                if (inicioNanos == null) {
                    inicioNanos = ahoraNanos
                    ultimoNanos = ahoraNanos
                }
                val dtMs = (ahoraNanos - (ultimoNanos ?: ahoraNanos)) / 1_000_000.0
                ultimoNanos = ahoraNanos
                val transcurridoMs =
                    (ahoraNanos - (inicioNanos ?: ahoraNanos)) / 1_000_000.0

                val respiracion =
                    (1.0 - cos(2.0 * PI * transcurridoMs / 3200.0)) / 2.0
                escala = 1f + 0.025f * respiracion.toFloat()
                balanceo = (2.0 * sin(2.0 * PI * transcurridoMs / 4600.0)).toFloat()

                val objetivo = if (estadoActual == EstadoMascota.Revisando) -3f else 0f
                val factor = (1.0 - exp(-dtMs / 100.0)).toFloat()
                inclinacion += (objetivo - inclinacion) * factor

                if (!parpadeando && transcurridoMs >= proximoParpadeoMs) {
                    parpadeando = true
                    finParpadeoMs = transcurridoMs + 160.0
                } else if (parpadeando && transcurridoMs >= finParpadeoMs) {
                    parpadeando = false
                    indiceParpadeo++
                    proximoParpadeoMs = transcurridoMs +
                        intervalosParpadeo[indiceParpadeo % intervalosParpadeo.size]
                }
            }
        }
    }
    if (puedeAnimar) {
        DibujoMascota(modifier, escala, balanceo + inclinacion, parpadeando)
    } else {
        DibujoMascota(modifier, 1f, 0f, false)
    }
}

@Composable
private fun DibujoMascota(
    modifier: Modifier,
    escala: Float,
    rotacion: Float,
    parpadeando: Boolean
) {
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = escala
                scaleY = escala
                rotationZ = rotacion
            }
            .clearAndSetSemantics {}
    ) {
        Image(
            painter = painterResource(R.drawable.mascota_chaja),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
        if (parpadeando) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val ancho = size.width * 0.024f
                val alto = size.height * 0.012f
                drawOval(
                    color = Color(0xFF5F5E59),
                    topLeft = Offset(
                        x = size.width * 0.1748f - ancho / 2,
                        y = size.height * 0.2148f - alto / 2
                    ),
                    size = Size(width = ancho, height = alto)
                )
            }
        }
    }
}
