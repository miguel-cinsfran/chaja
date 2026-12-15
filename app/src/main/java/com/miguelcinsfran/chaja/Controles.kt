package com.miguelcinsfran.chaja

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

enum class Destino(val tituloRes: Int) {
    Avisos(R.string.titulo_avisos),
    Configuracion(R.string.titulo_configuracion),
    Ayuda(R.string.titulo_ayuda)
}

@Composable
fun PantallaPrincipal() {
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
                Destino.Avisos -> PantallaAvisos()
                Destino.Configuracion -> PantallaConfiguracion(mostrarAviso, mostrarError)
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
private fun PantallaAvisos() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp)
    ) {
        EncabezadoPantalla(stringResource(R.string.titulo_avisos))
        Text(
            text = stringResource(R.string.avisos_vacio),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 16.dp)
        )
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
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = 16.dp)
        )
    }
}

@Composable
private fun PantallaConfiguracion(mostrarAviso: (String) -> Unit, mostrarError: (String) -> Unit) {
    var nombreDelLugar by rememberSaveable { mutableStateOf("") }
    var avisosDeLluvia by rememberSaveable { mutableStateOf(true) }
    var frecuencia by rememberSaveable { mutableStateOf(R.string.frecuencia_resumen_diario) }
    var departamento by rememberSaveable { mutableStateOf(LugaresParaguay.todos.first()) }
    var intensidad by rememberSaveable { mutableStateOf(5) }
    var detallesAbiertos by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        EncabezadoPantalla(stringResource(R.string.titulo_configuracion))

        OutlinedTextField(
            value = nombreDelLugar,
            onValueChange = { nombreDelLugar = it },
            label = { Text(stringResource(R.string.nombre_del_lugar)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .toggleable(value = avisosDeLluvia, role = Role.Checkbox) { avisosDeLluvia = it }
                .semantics(mergeDescendants = true) {},
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(checked = avisosDeLluvia, onCheckedChange = null)
            Text(
                text = stringResource(R.string.avisos_de_lluvia),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 8.dp)
            )
        }

        Column(modifier = Modifier.selectableGroup()) {
            listOf(R.string.frecuencia_resumen_diario, R.string.frecuencia_solo_tormentas, R.string.frecuencia_nunca).forEach { opcionRes ->
                val elegida = frecuencia == opcionRes
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .selectable(selected = elegida, onClick = { frecuencia = opcionRes }, role = Role.RadioButton)
                        .semantics(mergeDescendants = true) { selected = elegida },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = elegida, onClick = null)
                    Text(
                        text = stringResource(opcionRes),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
        }

        ComboDepartamento(
            valor = departamento,
            alElegir = { departamento = it }
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val textoIntensidad = stringResource(R.string.intensidad)
            val valorIntensidad = stringResource(R.string.intensidad_valor, intensidad)
            val mensajeIntensidad = stringResource(R.string.intensidad_completa, intensidad)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = textoIntensidad,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = valorIntensidad,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.clearAndSetSemantics {}
                )
            }
            Slider(
                value = intensidad.toFloat(),
                onValueChange = { intensidad = it.toInt().coerceIn(1, 10) },
                onValueChangeFinished = { mostrarAviso(mensajeIntensidad) },
                valueRange = 1f..10f,
                steps = 8,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics {
                        contentDescription = textoIntensidad
                        stateDescription = valorIntensidad
                    }
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val mensajeGuardada = stringResource(R.string.configuracion_guardada)
            val mensajePrueba = stringResource(R.string.aviso_de_prueba)
            val mensajeSinConexion = stringResource(R.string.sin_conexion_mensaje)
            Button(
                onClick = { mostrarAviso(mensajeGuardada) },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.guardar_configuracion))
            }
            FilledTonalButton(
                onClick = { mostrarAviso(mensajePrueba) },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.probar_aviso))
            }
            OutlinedButton(
                onClick = { mostrarError(mensajeSinConexion) },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.sin_conexion))
            }
        }

        Column {
            val estadoDetalles = stringResource(if (detallesAbiertos) R.string.detalles_desplegado else R.string.detalles_contraido)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { detallesAbiertos = !detallesAbiertos }
                    .semantics(mergeDescendants = true) {
                        role = Role.Button
                        stateDescription = estadoDetalles
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.detalles),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = stringResource(if (detallesAbiertos) R.string.simbolo_desplegado else R.string.simbolo_contraido),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.clearAndSetSemantics {}
                )
            }
            if (detallesAbiertos) {
                Text(
                    text = stringResource(R.string.detalles_datos_adicionales),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }

        MenuMasOpciones(mostrarAviso)
    }
}

@Composable
private fun ComboDepartamento(valor: String, alElegir: (String) -> Unit) {
    var abierto by rememberSaveable { mutableStateOf(false) }
    val focoCombo = remember { FocusRequester() }
    val descripcionDepartamento = stringResource(R.string.departamento_valor, valor)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focoCombo)
            .focusable()
            .clickable { abierto = true }
            .semantics(mergeDescendants = true) {
                role = Role.DropdownList
                contentDescription = descripcionDepartamento
            },
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.departamento),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = valor,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = stringResource(R.string.simbolo_menu_desplegable),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.clearAndSetSemantics {}
                )
            }
            DropdownMenu(
                expanded = abierto,
                onDismissRequest = {
                    abierto = false
                    focoCombo.requestFocus()
                }
            ) {
                LugaresParaguay.todos.forEach { opcion ->
                    DropdownMenuItem(
                        text = { Text(opcion) },
                        onClick = {
                            abierto = false
                            alElegir(opcion)
                            focoCombo.requestFocus()
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MenuMasOpciones(mostrarAviso: (String) -> Unit) {
    var abierto by rememberSaveable { mutableStateOf(false) }
    val focoBoton = remember { FocusRequester() }
    Box {
        Button(
            onClick = { abierto = true },
            modifier = Modifier.heightIn(min = 48.dp).focusRequester(focoBoton)
        ) {
            Text(stringResource(R.string.mas_opciones))
        }
        DropdownMenu(
            expanded = abierto,
            onDismissRequest = {
                abierto = false
                focoBoton.requestFocus()
            }
        ) {
            listOf(R.string.opcion_restablecer_configuracion, R.string.opcion_copiar_configuracion, R.string.opcion_acerca_de_esta_prueba).forEach { opcionRes ->
                val textoOpcion = stringResource(opcionRes)
                val mensajeAccion = stringResource(R.string.accion_de_prueba, textoOpcion)
                DropdownMenuItem(
                    text = { Text(textoOpcion) },
                    onClick = {
                        abierto = false
                        mostrarAviso(mensajeAccion)
                        focoBoton.requestFocus()
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }
    }
}
