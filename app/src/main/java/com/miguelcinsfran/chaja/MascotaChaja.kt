package com.miguelcinsfran.chaja

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import kotlinx.coroutines.delay

enum class EstadoMascota {
    Quieta,
    Revisando
}

private val intervalosParpadeo = listOf(4200, 5200, 3900, 4800)

private fun animacionesDelSistemaActivas(contexto: Context): Boolean =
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
    var parpadeando by remember { mutableStateOf(false) }
    LaunchedEffect(puedeAnimar) {
        if (!puedeAnimar) {
            parpadeando = false
            return@LaunchedEffect
        }
        var indice = 0
        while (true) {
            delay(intervalosParpadeo[indice % intervalosParpadeo.size].toLong())
            parpadeando = true
            delay(140)
            parpadeando = false
            indice++
        }
    }
    val inclinacion by animateFloatAsState(
        targetValue = if (puedeAnimar && estado == EstadoMascota.Revisando) -2.5f else 0f,
        animationSpec = tween(300)
    )
    if (puedeAnimar) {
        MascotaAnimada(modifier, inclinacion, parpadeando)
    } else {
        DibujoMascota(modifier, 1f, inclinacion, false)
    }
}

@Composable
private fun MascotaAnimada(modifier: Modifier, inclinacion: Float, parpadeando: Boolean) {
    val transicion = rememberInfiniteTransition()
    // Cada tramo dura la mitad porque el ciclo ida y vuelta suma ambos.
    val escala by transicion.animateFloat(
        initialValue = 1f,
        targetValue = 1.018f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600),
            repeatMode = RepeatMode.Reverse
        )
    )
    val balanceo by transicion.animateFloat(
        initialValue = -1.2f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(2300),
            repeatMode = RepeatMode.Reverse
        )
    )
    DibujoMascota(modifier, escala, balanceo + inclinacion, parpadeando)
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
                val ancho = size.width * 0.022f
                val alto = size.height * 0.010f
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
