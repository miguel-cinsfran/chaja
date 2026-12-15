package com.miguelcinsfran.chaja

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.miguelcinsfran.chaja.ajustes.Ajustes
import com.miguelcinsfran.chaja.aviso.FormatoAviso
import com.miguelcinsfran.chaja.fondo.ResultadoServicio
import com.miguelcinsfran.chaja.registro.Aviso
import com.miguelcinsfran.chaja.registro.EstadoAviso
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

enum class Destino(val tituloRes: Int) {
    Avisos(R.string.titulo_avisos),
    Configuracion(R.string.titulo_configuracion),
    Ayuda(R.string.titulo_ayuda)
}

@Composable
fun PantallaPrincipal(contenedor: Contenedor) {
    var destinoNombre by rememberSaveable { mutableStateOf(Destino.Avisos.name) }
    val destino = Destino.valueOf(destinoNombre)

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
        bottomBar = { BarraInferior(destinoActual = destino, alElegir = { destinoNombre = it.name }) }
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
private fun BarraInferior(destinoActual: Destino, alElegir: (Destino) -> Unit) {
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
                        .selectable(selected = seleccionado, onClick = { alElegir(destino) }, role = Role.Tab)
                        .semantics(mergeDescendants = true) { selected = seleccionado },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(destino.tituloRes),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .background(colorFondo, RoundedCornerShape(8.dp))
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    )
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
private fun PantallaAvisos(
    contenedor: Contenedor,
    mostrarAviso: (String) -> Unit,
    mostrarError: (String) -> Unit,
    alIrAConfiguracion: () -> Unit
) {
    val ajustes by contenedor.repositorioAjustes.ajustes.collectAsState(initial = Ajustes())
    var avisos by remember { mutableStateOf<List<Aviso>>(emptyList()) }
    var cargando by remember { mutableStateOf(true) }
    var revisando by remember { mutableStateOf(false) }
    val alcance = rememberCoroutineScope()
    val textoError = stringResource(R.string.avisos_error)
    val textoRevisado = stringResource(R.string.avisos_revisado)
    val textoErrorRevision = stringResource(R.string.avisos_error_revision)
    LaunchedEffect(Unit) {
        try {
            avisos = contenedor.repositorioAvisos.todos()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            mostrarError(textoError)
        }
        cargando = false
    }
    fun revisar() {
        if (revisando) {
            return
        }
        revisando = true
        alcance.launch {
            try {
                when (contenedor.servicio.ejecutar()) {
                    is ResultadoServicio.Exito -> {
                        avisos = contenedor.repositorioAvisos.todos()
                        mostrarAviso(textoRevisado)
                    }
                    is ResultadoServicio.Error -> mostrarError(textoErrorRevision)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mostrarError(textoErrorRevision)
            } finally {
                revisando = false
            }
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 16.dp)
    ) {
        EncabezadoPantalla(stringResource(R.string.titulo_avisos))
        Text(
            text = ajustes.ultimaRevision?.let {
                stringResource(R.string.avisos_ultima_revision, FormatoAviso.fecha(it))
            } ?: stringResource(R.string.avisos_sin_revision),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 16.dp)
        )
        OutlinedButton(
            onClick = { revisar() },
            enabled = !revisando,
            modifier = Modifier
                .padding(top = 16.dp)
                .heightIn(min = 48.dp)
        ) {
            Text(
                text = if (revisando) {
                    stringResource(R.string.avisos_revisando)
                } else {
                    stringResource(R.string.avisos_revisar_ahora)
                }
            )
        }
        when {
            cargando -> Text(
                text = stringResource(R.string.avisos_cargando),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 16.dp)
            )
            avisos.isEmpty() -> Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.avisos_vacio_titulo),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = stringResource(R.string.avisos_vacio),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (ajustes.departamentos.isEmpty()) {
                        Text(
                            text = stringResource(R.string.avisos_sin_departamentos),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = alIrAConfiguracion,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(stringResource(R.string.avisos_elegir_departamentos))
                    }
                }
            }
            else -> LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(top = 16.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                items(avisos, key = { it.clave }) { aviso ->
                    FilaAviso(aviso)
                }
            }
        }
    }
}

@Composable
private fun FilaAviso(aviso: Aviso) {
    val textoEstado = stringResource(
        when (aviso.estado) {
            EstadoAviso.NUEVO -> R.string.aviso_estado_nuevo
            EstadoAviso.ACTUALIZADO -> R.string.aviso_estado_actualizado
            EstadoAviso.FINALIZADO -> R.string.aviso_estado_finalizado
        }
    )
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = aviso.fenomeno,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            text = stringResource(R.string.aviso_estado, textoEstado),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = stringResource(R.string.aviso_departamentos, aviso.departamentos.joinToString(", ")),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = stringResource(R.string.aviso_emitido, FormatoAviso.fecha(aviso.fechaEmision)),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        aviso.vigenciaFin?.let { fin ->
            Text(
                text = stringResource(R.string.aviso_finalizado_el, FormatoAviso.fecha(fin)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Text(
            text = aviso.texto,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        HorizontalDivider()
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
