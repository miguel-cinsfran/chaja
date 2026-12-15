package com.miguelcinsfran.chaja

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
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

private enum class OpcionAvisos {
    Vigentes,
    Historial
}

@Composable
fun PantallaAvisos(
    contenedor: Contenedor,
    mostrarAviso: (String) -> Unit,
    mostrarError: (String) -> Unit,
    alIrAConfiguracion: () -> Unit
) {
    val ajustes by contenedor.repositorioAjustes.ajustes.collectAsState(initial = Ajustes())
    val avisos by contenedor.repositorioAvisos.avisos.collectAsState(initial = null)
    var revisando by remember { mutableStateOf(false) }
    var opcionNombre by rememberSaveable { mutableStateOf(OpcionAvisos.Vigentes.name) }
    val opcion = OpcionAvisos.valueOf(opcionNombre)
    val enHistorial = opcion == OpcionAvisos.Historial
    val visibles = avisos.orEmpty().filter { aviso ->
        if (enHistorial) {
            aviso.estado == EstadoAviso.FINALIZADO
        } else {
            aviso.estado == EstadoAviso.NUEVO || aviso.estado == EstadoAviso.ACTUALIZADO
        }
    }
    val alcance = rememberCoroutineScope()
    val textoRevisado = stringResource(R.string.avisos_revisado)
    val textoErrorRevision = stringResource(R.string.avisos_error_revision)
    fun revisar() {
        if (revisando) {
            return
        }
        revisando = true
        alcance.launch {
            try {
                when (contenedor.servicio.ejecutar()) {
                    is ResultadoServicio.Exito -> {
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f)) {
                EncabezadoPantalla(stringResource(R.string.titulo_avisos))
            }
            Spacer(modifier = Modifier.width(8.dp))
            MascotaChaja(
                estado = if (revisando) EstadoMascota.Revisando else EstadoMascota.Quieta,
                modifier = Modifier.size(96.dp)
            )
        }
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
            IconoGirando(
                painter = painterResource(R.drawable.ic_revisar),
                activo = revisando,
                tint = LocalContentColor.current,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = if (revisando) {
                    stringResource(R.string.avisos_revisando)
                } else {
                    stringResource(R.string.avisos_revisar_ahora)
                },
                modifier = Modifier.padding(start = 8.dp)
            )
        }
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp)
        ) {
            SegmentedButton(
                selected = !enHistorial,
                onClick = { opcionNombre = OpcionAvisos.Vigentes.name },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                icon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_vigentes),
                        contentDescription = null,
                        tint = LocalContentColor.current,
                        modifier = Modifier.size(24.dp)
                    )
                },
                label = { Text(stringResource(R.string.vigentes)) }
            )
            SegmentedButton(
                selected = enHistorial,
                onClick = { opcionNombre = OpcionAvisos.Historial.name },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                icon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_historial),
                        contentDescription = null,
                        tint = LocalContentColor.current,
                        modifier = Modifier.size(24.dp)
                    )
                },
                label = { Text(stringResource(R.string.historial)) }
            )
        }
        when {
            avisos == null -> Text(
                text = stringResource(R.string.avisos_cargando),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 16.dp)
            )
            visibles.isEmpty() && enHistorial -> Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.historial_vacio_titulo),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = stringResource(R.string.historial_vacio),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            visibles.isEmpty() -> Card(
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
                        Icon(
                            painter = painterResource(R.drawable.ic_departamentos),
                            contentDescription = null,
                            tint = LocalContentColor.current,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = stringResource(R.string.avisos_elegir_departamentos),
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }
            }
            else -> LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(top = 16.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                items(visibles, key = { it.clave }) { aviso ->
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
    val iconoEstado = when (aviso.estado) {
        EstadoAviso.NUEVO -> R.drawable.ic_estado_nuevo
        EstadoAviso.ACTUALIZADO -> R.drawable.ic_estado_actualizado
        EstadoAviso.FINALIZADO -> R.drawable.ic_estado_finalizado
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
    ) {
        if (aviso.estado == EstadoAviso.NUEVO) {
            IconoPulso(
                painter = painterResource(iconoEstado),
                disparador = aviso.clave.takeIf { aviso.estado == EstadoAviso.NUEVO },
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(24.dp)
            )
        } else {
            Icon(
                painter = painterResource(iconoEstado),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(
            modifier = Modifier.weight(1f),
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
}
