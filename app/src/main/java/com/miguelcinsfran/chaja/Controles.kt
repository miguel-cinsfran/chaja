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

enum class Destino(val titulo: String) {
    Avisos("Avisos"),
    Configuracion("Configuración"),
    Ayuda("Ayuda")
}

// Los 18 lugares que ofrece el combo de Configuración: la capital y los
// 17 departamentos, en este orden.
object LugaresParaguay {
    val todos: List<String> = listOf(
        "Asunción (capital)",
        "Alto Paraguay",
        "Alto Paraná",
        "Amambay",
        "Boquerón",
        "Caaguazú",
        "Caazapá",
        "Canindeyú",
        "Central",
        "Concepción",
        "Cordillera",
        "Guairá",
        "Itapúa",
        "Misiones",
        "Ñeembucú",
        "Paraguarí",
        "Presidente Hayes",
        "San Pedro"
    )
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
                        text = destino.titulo,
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
        EncabezadoPantalla("Avisos")
        Text(
            text = "No hay avisos. Cuando la Dirección de Meteorología e Hidrología publique uno para sus departamentos, lo verá aquí. Elija sus departamentos en Configuración.",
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
        EncabezadoPantalla("Ayuda")
        Text(
            text = "Chaja es una app de avisos del clima para Paraguay. En esta etapa se está construyendo la pantalla de controles y todavía no hay avisos ni datos reales. Más adelante, Chaja va a mostrar avisos por tormentas, lluvias intensas y resúmenes diarios para los departamentos que elija en Configuración.",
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
    var frecuencia by rememberSaveable { mutableStateOf("Resumen diario") }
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
        EncabezadoPantalla("Configuración")

        OutlinedTextField(
            value = nombreDelLugar,
            onValueChange = { nombreDelLugar = it },
            label = { Text("Nombre del lugar") },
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
                text = "Avisos de lluvia",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 8.dp)
            )
        }

        Column(modifier = Modifier.selectableGroup()) {
            listOf("Resumen diario", "Solo tormentas", "Nunca").forEach { opcion ->
                val elegida = frecuencia == opcion
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .selectable(selected = elegida, onClick = { frecuencia = opcion }, role = Role.RadioButton)
                        .semantics(mergeDescendants = true) { selected = elegida },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = elegida, onClick = null)
                    Text(
                        text = opcion,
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Intensidad",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "$intensidad de 10",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.clearAndSetSemantics {}
                )
            }
            Slider(
                value = intensidad.toFloat(),
                onValueChange = { intensidad = it.toInt().coerceIn(1, 10) },
                onValueChangeFinished = { mostrarAviso("Intensidad: $intensidad de 10") },
                valueRange = 1f..10f,
                steps = 8,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics {
                        contentDescription = "Intensidad"
                        stateDescription = "$intensidad de 10"
                    }
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = { mostrarAviso("Configuración guardada.") },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Guardar configuración")
            }
            FilledTonalButton(
                onClick = { mostrarAviso("Aviso de prueba.") },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Probar aviso")
            }
            OutlinedButton(
                onClick = { mostrarError("Sin conexión. Revise la conexión a internet e inténtelo de nuevo.") },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Sin conexión")
            }
        }

        Column {
            val estadoDetalles = if (detallesAbiertos) "Desplegado" else "Contraído"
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
                    text = "Detalles",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = if (detallesAbiertos) "▴" else "▾",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.clearAndSetSemantics {}
                )
            }
            if (detallesAbiertos) {
                Text(
                    text = "Datos adicionales de esta prueba de controles.",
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
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focoCombo)
            .focusable()
            .clickable { abierto = true }
            .semantics(mergeDescendants = true) {
                role = Role.DropdownList
                contentDescription = "Departamento: $valor"
            },
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Departamento",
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
                    text = "▼",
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
            Text("Más opciones")
        }
        DropdownMenu(
            expanded = abierto,
            onDismissRequest = {
                abierto = false
                focoBoton.requestFocus()
            }
        ) {
            listOf("Restablecer configuración", "Copiar configuración", "Acerca de esta prueba").forEach { opcion ->
                DropdownMenuItem(
                    text = { Text(opcion) },
                    onClick = {
                        abierto = false
                        mostrarAviso("Acción de prueba: $opcion")
                        focoBoton.requestFocus()
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }
    }
}
