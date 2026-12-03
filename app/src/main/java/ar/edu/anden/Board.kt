package ar.edu.anden

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun Board(
    state: PanelState,
    refresh: () -> Unit,
    inspect: (String) -> Unit,
    setLowOnly: (Boolean) -> Unit,
    markReviewed: (String) -> Unit
) {
    val visibleRows = state.visibleRows
    MaterialTheme {
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Button(onClick = refresh, enabled = !state.busy) { Text("Actualizar flota") }
                Text(if (state.busy) "Leyendo…" else state.status)
            }
            item {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Checkbox(checked = state.lowOnly, onCheckedChange = setLowOnly)
                    Text("Solo batería baja")
                }
            }
            state.detail?.let { robot ->
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp)) {
                            Text("Ficha · ${robot.id}", style = MaterialTheme.typography.titleLarge)
                            Text("${robot.sector} · Batería ${robot.battery}%")
                            if (robot.id in state.reviewedIds) {
                                Text("Revisada")
                            } else {
                                OutlinedButton(
                                    onClick = { markReviewed(robot.id) },
                                    enabled = !state.busy
                                ) { Text("Marcar como revisada") }
                            }
                        }
                    }
                }
            }
            item { Text("Unidades (${visibleRows.size})", style = MaterialTheme.typography.titleMedium) }
            items(visibleRows, key = { it.id }) { robot ->
                OutlinedButton(onClick = { inspect(robot.id) }, modifier = Modifier.fillMaxWidth()) {
                    Text("${robot.id} · ${robot.sector} · ${robot.battery}%")
                }
            }
        }
    }
}
