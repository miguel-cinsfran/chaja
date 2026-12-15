package com.miguelcinsfran.chaja

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.miguelcinsfran.chaja.ajustes.Ajustes
import com.miguelcinsfran.chaja.fondo.ProgramacionTrabajo
import com.miguelcinsfran.chaja.ubicacion.ARCHIVO_LIMITES
import com.miguelcinsfran.chaja.ubicacion.MapaDepartamentos
import com.miguelcinsfran.chaja.ubicacion.UbicacionAndroid
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PantallaConfiguracion(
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
    var intervaloSeleccionado by remember { mutableStateOf(ajustes.intervaloMinutos) }
    LaunchedEffect(ajustes.intervaloMinutos) {
        intervaloSeleccionado = ajustes.intervaloMinutos
    }
    var notificacionesHabilitadas by remember { mutableStateOf(estanHabilitadasLasNotificaciones(contexto)) }
    var ubicacionEnCurso by remember { mutableStateOf(false) }
    var dialogoAbierto by remember { mutableStateOf(false) }
    var dialogoEstabaAbierto by remember { mutableStateOf(false) }
    var pulsosGuardar by remember { mutableStateOf<Int?>(null) }
    var pulsosUbicacion by remember { mutableStateOf<Int?>(null) }
    var anillarNotificaciones by remember { mutableStateOf(false) }
    val focoControl = remember { FocusRequester() }
    LaunchedEffect(dialogoAbierto) {
        if (dialogoAbierto) {
            dialogoEstabaAbierto = true
        } else if (dialogoEstabaAbierto) {
            dialogoEstabaAbierto = false
            focoControl.requestFocus()
        }
    }

    val textoGuardada = stringResource(R.string.configuracion_guardada)
    val textoSinDepartamentos = stringResource(R.string.configuracion_sin_departamentos)
    val textoNoGuardada = stringResource(R.string.configuracion_no_guardada)
    val textoConcedidas = stringResource(R.string.notificaciones_concedidas)
    val textoDenegadas = stringResource(R.string.notificaciones_denegadas)
    val textoSinPermisoUbicacion = stringResource(R.string.ubicacion_sin_permiso)
    val textoErrorUbicacion = stringResource(R.string.ubicacion_error)
    val textoSinDepartamento = stringResource(R.string.ubicacion_sin_departamento)
    val plantillaPropuesta = stringResource(R.string.ubicacion_propuesta)
    val opcionesIntervalo = listOf(
        15 to stringResource(R.string.intervalo_15), 30 to stringResource(R.string.intervalo_30),
        60 to stringResource(R.string.intervalo_60))
    val resumenDepartamentos = when {
        seleccionados.isEmpty() -> stringResource(R.string.departamentos_ninguno)
        seleccionados.size == 1 -> stringResource(R.string.departamentos_uno)
        else -> stringResource(R.string.departamentos_varios, seleccionados.size)
    }
    val textoY = stringResource(R.string.departamentos_y)
    val fraseDepartamentos = if (seleccionados.isEmpty()) {
        stringResource(R.string.configuracion_departamentos_ninguno)
    } else {
        val ordenados = LugaresParaguay.todos.filter { it in seleccionados }
        val nombres = if (ordenados.size == 1) {
            ordenados.first()
        } else {
            ordenados.dropLast(1).joinToString(", ") + textoY + ordenados.last()
        }
        stringResource(R.string.configuracion_departamentos_actual, nombres)
    }
    val alcance = rememberCoroutineScope()

    fun leerUbicacion() {
        if (ubicacionEnCurso) {
            return
        }
        ubicacionEnCurso = true
        alcance.launch {
            try {
                val punto = UbicacionAndroid(contexto).leer()
                if (punto == null) {
                    mostrarError(textoErrorUbicacion)
                } else {
                    val nombre = withContext(Dispatchers.IO) {
                        val textoGeoJson = contexto.assets.open(ARCHIVO_LIMITES)
                            .bufferedReader(Charsets.UTF_8).use { it.readText() }
                        MapaDepartamentos.departamentoDe(
                            MapaDepartamentos.parsearGeoJson(textoGeoJson),
                            punto.first,
                            punto.second
                        )
                    }
                    if (nombre == null) {
                        mostrarError(textoSinDepartamento)
                    } else {
                        seleccionados = seleccionados + nombre
                        mostrarAviso(plantillaPropuesta.format(nombre))
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mostrarError(textoErrorUbicacion)
            } finally {
                ubicacionEnCurso = false
            }
        }
    }

    val lanzadorPermiso =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
            notificacionesHabilitadas = estanHabilitadasLasNotificaciones(contexto)
            if (concedido) {
                mostrarAviso(textoConcedidas)
            } else {
                mostrarError(textoDenegadas)
            }
        }
    val lanzadorAjustes =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            notificacionesHabilitadas = estanHabilitadasLasNotificaciones(contexto)
        }
    val lanzadorUbicacion =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
            if (concedido) {
                leerUbicacion()
            } else {
                mostrarError(textoSinPermisoUbicacion)
            }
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(R.drawable.ic_ubicacion),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = stringResource(R.string.configuracion_departamentos_titulo),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(start = 8.dp).semantics { heading() }
                )
            }
            Text(
                text = fraseDepartamentos,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = { dialogoAbierto = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .focusRequester(focoControl)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_departamentos),
                    contentDescription = null,
                    tint = LocalContentColor.current,
                    modifier = Modifier.size(24.dp)
                )
                Column(modifier = Modifier.weight(1f).padding(start = 8.dp)) {
                    Text(
                        text = stringResource(R.string.abrir_departamentos),
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        text = resumenDepartamentos,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
            OutlinedButton(
                onClick = {
                    pulsosUbicacion = (pulsosUbicacion ?: 0) + 1
                    if (ContextCompat.checkSelfPermission(
                            contexto,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                    ) {
                        leerUbicacion()
                    } else {
                        lanzadorUbicacion.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                    }
                },
                enabled = !ubicacionEnCurso,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                IconoPulso(
                    painter = painterResource(R.drawable.ic_ubicacion),
                    disparador = pulsosUbicacion,
                    tint = LocalContentColor.current,
                    modifier = Modifier.size(24.dp),
                    duracionMs = 350
                )
                Text(
                    text = stringResource(R.string.usar_ubicacion),
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(R.drawable.ic_frecuencia),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = stringResource(R.string.configuracion_intervalo_titulo),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 8.dp).semantics { heading() }
                )
            }
            Text(
                text = stringResource(R.string.configuracion_intervalo_ayuda),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Column(modifier = Modifier.selectableGroup()) {
                opcionesIntervalo.forEach { (minutos, etiqueta) ->
                    val elegido = intervaloSeleccionado == minutos
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            .selectable(selected = elegido, onClick = { intervaloSeleccionado = minutos }, role = Role.RadioButton)
                            .semantics(mergeDescendants = true) {},
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = elegido, onClick = null)
                        Text(text = etiqueta, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
            Button(
                onClick = {
                    alcance.launch {
                        try {
                            contenedor.repositorioAjustes.guardarDepartamentos(seleccionados)
                            contenedor.repositorioAjustes.guardarIntervalo(intervaloSeleccionado)
                            ProgramacionTrabajo.programar(contexto, intervaloSeleccionado, actualizar = true)
                            pulsosGuardar = (pulsosGuardar ?: 0) + 1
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
                IconoPulso(
                    painter = painterResource(R.drawable.ic_guardar),
                    disparador = pulsosGuardar,
                    tint = LocalContentColor.current,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = stringResource(R.string.guardar_configuracion),
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(R.drawable.ic_notificaciones),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = stringResource(R.string.configuracion_notificaciones_titulo),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(start = 8.dp).semantics { heading() }
                )
            }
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
                    onClick = {
                        anillarNotificaciones = true
                        lanzadorPermiso.launch(Manifest.permission.POST_NOTIFICATIONS)
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    if (anillarNotificaciones) {
                        IconoAnillando(
                            painter = painterResource(R.drawable.ic_notificaciones),
                            activo = true,
                            alTerminar = { anillarNotificaciones = false },
                            tint = LocalContentColor.current,
                            modifier = Modifier.size(24.dp)
                        )
                    } else {
                        Icon(
                            painter = painterResource(R.drawable.ic_notificaciones),
                            contentDescription = null,
                            tint = LocalContentColor.current,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.permitir_notificaciones),
                        modifier = Modifier.padding(start = 8.dp)
                    )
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
                Icon(
                    painter = painterResource(R.drawable.ic_notificaciones),
                    contentDescription = null,
                    tint = LocalContentColor.current,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = stringResource(R.string.abrir_ajustes_notificaciones),
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }
    }

    if (dialogoAbierto) {
        AlertDialog(
            onDismissRequest = { dialogoAbierto = false },
            title = {
                Text(text = stringResource(R.string.configuracion_departamentos_titulo))
            },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 480.dp)) {
                    items(LugaresParaguay.todos, key = { it }) { lugar ->
                        val marcado = lugar in seleccionados
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .toggleable(
                                    value = marcado,
                                    role = Role.Checkbox
                                ) { seleccionado ->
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
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { dialogoAbierto = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.cerrar_departamentos))
                }
            }
        )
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
