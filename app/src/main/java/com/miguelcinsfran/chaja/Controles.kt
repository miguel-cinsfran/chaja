package com.miguelcinsfran.chaja

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.miguelcinsfran.chaja.registro.EstadoAviso
import kotlinx.coroutines.launch

enum class Destino(val tituloRes: Int, val iconoRes: Int) {
    Avisos(R.string.titulo_avisos, R.drawable.ic_avisos),
    Configuracion(R.string.titulo_configuracion, R.drawable.ic_configuracion),
    Ayuda(R.string.titulo_ayuda, R.drawable.ic_ayuda)
}

@Composable
fun PantallaPrincipal(contenedor: Contenedor) {
    var destinoNombre by rememberSaveable { mutableStateOf(Destino.Avisos.name) }
    val destino = Destino.valueOf(destinoNombre)
    val avisos by contenedor.repositorioAvisos.avisos.collectAsState(initial = null)
    var anillarCampana by remember { mutableStateOf(false) }
    var conteoNuevosAnterior by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(avisos) {
        val lista = avisos ?: return@LaunchedEffect
        val conteo = lista.count { it.estado == EstadoAviso.NUEVO }
        val anterior = conteoNuevosAnterior
        conteoNuevosAnterior = conteo
        if (anterior != null && conteo > anterior) {
            anillarCampana = true
        }
    }

    // Aviso visible único: el Snackbar del Scaffold es a la vez la región
    // viva que anuncia el lector, sin nodos ocultos aparte.
    val snackbarHostState = remember { SnackbarHostState() }
    val alcance = rememberCoroutineScope()
    val mostrarAviso: (String) -> Unit = { texto ->
        alcance.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(texto, duration = SnackbarDuration.Short)
        }
    }
    val mostrarError: (String) -> Unit = { texto ->
        alcance.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(texto, duration = SnackbarDuration.Long)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            BarraInferior(
                destinoActual = destino,
                alElegir = { destinoNombre = it.name },
                anillarCampana = anillarCampana,
                alTerminarCampana = { anillarCampana = false }
            )
        }
    ) { paddingInterno ->
        Box(modifier = Modifier.fillMaxSize().padding(paddingInterno)) {
            when (destino) {
                Destino.Avisos -> PantallaAvisos(
                    contenedor,
                    mostrarAviso,
                    mostrarError,
                    alIrAConfiguracion = { destinoNombre = Destino.Configuracion.name }
                )
                Destino.Configuracion -> PantallaConfiguracion(contenedor, mostrarAviso, mostrarError)
                Destino.Ayuda -> PantallaAyuda()
            }
        }
    }
}

@Composable
private fun BarraInferior(
    destinoActual: Destino,
    alElegir: (Destino) -> Unit,
    anillarCampana: Boolean,
    alTerminarCampana: () -> Unit
) {
    var pulsosConfiguracion by remember { mutableStateOf<Int?>(null) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(MaterialTheme.colorScheme.outlineVariant)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 8.dp)
        ) {
            Destino.entries.forEach { destino ->
                val seleccionado = destino == destinoActual
                val colorFondo = if (seleccionado) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    Color.Transparent
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .selectable(
                            selected = seleccionado,
                            onClick = {
                                if (destino == Destino.Configuracion) {
                                    pulsosConfiguracion = (pulsosConfiguracion ?: 0) + 1
                                }
                                alElegir(destino)
                            },
                            role = Role.Tab
                        )
                        .semantics(mergeDescendants = true) { selected = seleccionado },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .background(colorFondo, RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (destino == Destino.Avisos && anillarCampana) {
                            IconoAnillando(
                                painter = painterResource(destino.iconoRes),
                                activo = true,
                                alTerminar = alTerminarCampana,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(24.dp)
                            )
                        } else if (destino == Destino.Configuracion) {
                            IconoPulso(
                                painter = painterResource(destino.iconoRes),
                                disparador = pulsosConfiguracion,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(24.dp),
                                duracionMs = 350
                            )
                        } else {
                            Icon(
                                painter = painterResource(destino.iconoRes),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Text(
                            text = stringResource(destino.tituloRes),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            softWrap = true,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EncabezadoPantalla(titulo: String) {
    val foco = remember { FocusRequester() }
    LaunchedEffect(Unit) { foco.requestFocus() }
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = titulo,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .focusRequester(foco)
                .semantics { heading() }
                .focusable()
                .fillMaxWidth()
        )
    }
}

@Composable
private fun SeccionAyuda(tituloRes: Int, textoRes: Int) {
    Text(
        text = stringResource(tituloRes),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(top = 24.dp).semantics { heading() }
    )
    Text(
        text = stringResource(textoRes),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 8.dp)
    )
}

@Composable
private fun PantallaAyuda() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp)
    ) {
        EncabezadoPantalla(stringResource(R.string.titulo_ayuda))
        SeccionAyuda(R.string.ayuda_que_hace_titulo, R.string.ayuda_que_hace)
        SeccionAyuda(R.string.ayuda_como_avisa_titulo, R.string.ayuda_como_avisa)
        SeccionAyuda(R.string.ayuda_datos_titulo, R.string.ayuda_datos)
        SeccionAyuda(R.string.ayuda_privacidad_titulo, R.string.ayuda_privacidad)
        SeccionAyuda(R.string.ayuda_limites_titulo, R.string.ayuda_limites)
    }
}
