package com.miguelcinsfran.chaja

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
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
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.miguelcinsfran.chaja.ajustes.Ajustes
import com.miguelcinsfran.chaja.aviso.FormatoAviso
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
                Destino.Avisos -> PantallaAvisos(contenedor, mostrarError)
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
private fun EncabezadoPantalla(titulo: String) {
    val foco = remember { FocusRequester() }
    LaunchedEffect(Unit) { foco.requestFocus() }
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

@Composable
private fun PantallaAvisos(contenedor: Contenedor, mostrarError: (String) -> Unit) {
    var avisos by remember { mutableStateOf<List<Aviso>>(emptyList()) }
    var cargando by remember { mutableStateOf(true) }
    val textoError = stringResource(R.string.avisos_error)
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
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 16.dp)
    ) {
        EncabezadoPantalla(stringResource(R.string.titulo_avisos))
        when {
            cargando -> Text(
                text = stringResource(R.string.avisos_cargando),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 16.dp)
            )
            avisos.isEmpty() -> Text(
                text = stringResource(R.string.avisos_vacio),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 16.dp)
            )
            else -> LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(top = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(avisos, key = { it.clave }) { aviso ->
                    TarjetaAviso(aviso)
                }
            }
        }
    }
}

@Composable
private fun TarjetaAviso(aviso: Aviso) {
    val textoEstado = stringResource(
        when (aviso.estado) {
            EstadoAviso.NUEVO -> R.string.aviso_estado_nuevo
            EstadoAviso.ACTUALIZADO -> R.string.aviso_estado_actualizado
            EstadoAviso.FINALIZADO -> R.string.aviso_estado_finalizado
        }
    )
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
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
        }
    }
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
        Text(
            text = stringResource(R.string.ayuda_texto),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 16.dp)
        )
    }
}

@Composable
private fun PantallaConfiguracion(
    contenedor: Contenedor,
    mostrarAviso: (String) -> Unit,
    mostrarError: (String) -> Unit
) {
    val contexto = LocalContext.current
    val ajustes by contenedor.repositorioAjustes.ajustes.collectAsState(initial = Ajustes())
    var seleccionados by remember { mutableStateOf<Set<String>>(emptySet()) }
    LaunchedEffect(ajustes.departamentos) {
        seleccionados = ajustes.departamentos.toSet()
    }
    var notificacionesHabilitadas by remember { mutableStateOf(estanHabilitadasLasNotificaciones(contexto)) }

    val textoGuardada = stringResource(R.string.configuracion_guardada)
    val textoSinDepartamentos = stringResource(R.string.configuracion_sin_departamentos)
    val textoNoGuardada = stringResource(R.string.configuracion_no_guardada)
    val textoConcedidas = stringResource(R.string.notificaciones_concedidas)
    val textoDenegadas = stringResource(R.string.notificaciones_denegadas)
    val alcance = rememberCoroutineScope()

    val lanzadorPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        notificacionesHabilitadas = estanHabilitadasLasNotificaciones(contexto)
        if (concedido) {
            mostrarAviso(textoConcedidas)
        } else {
            mostrarError(textoDenegadas)
        }
    }
    val lanzadorAjustes = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        notificacionesHabilitadas = estanHabilitadasLasNotificaciones(contexto)
    }

    val mostrarBotonPermiso = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(
            contexto,
            Manifest.permission.POST_NOTIFICATIONS
        ) != PackageManager.PERMISSION_GRANTED

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        EncabezadoPantalla(stringResource(R.string.titulo_configuracion))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.configuracion_departamentos_titulo),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = stringResource(R.string.configuracion_departamentos_ayuda),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LugaresParaguay.todos.forEach { lugar ->
                val marcado = lugar in seleccionados
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .toggleable(value = marcado, role = Role.Checkbox) { seleccionado ->
                            seleccionados = if (seleccionado) {
                                seleccionados + lugar
                            } else {
                                seleccionados - lugar
                            }
                        }
                        .semantics(mergeDescendants = true) {},
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = marcado, onCheckedChange = null)
                    Text(
                        text = lugar,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
            Button(
                onClick = {
                    alcance.launch {
                        try {
                            contenedor.repositorioAjustes.guardarDepartamentos(seleccionados)
                            if (seleccionados.isEmpty()) {
                                mostrarAviso(textoSinDepartamentos)
                            } else {
                                mostrarAviso(textoGuardada)
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            mostrarError(textoNoGuardada)
                        }
                    }
                },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.guardar_configuracion))
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = stringResource(R.string.configuracion_notificaciones_titulo),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = stringResource(
                    if (notificacionesHabilitadas) {
                        R.string.notificaciones_permitidas
                    } else {
                        R.string.notificaciones_no_permitidas
                    }
                ),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (mostrarBotonPermiso) {
                Button(
                    onClick = { lanzadorPermiso.launch(Manifest.permission.POST_NOTIFICATIONS) },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.permitir_notificaciones))
                }
            }
            OutlinedButton(
                onClick = {
                    val intencion = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, contexto.packageName)
                    lanzadorAjustes.launch(intencion)
                },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.abrir_ajustes_notificaciones))
            }
        }
    }
}

private fun estanHabilitadasLasNotificaciones(contexto: Context): Boolean {
    if (!NotificationManagerCompat.from(contexto).areNotificationsEnabled()) {
        return false
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(
            contexto,
            Manifest.permission.POST_NOTIFICATIONS
        ) != PackageManager.PERMISSION_GRANTED
    ) {
        return false
    }
    return true
}
