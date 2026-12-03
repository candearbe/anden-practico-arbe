package ar.edu.anden

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PanelState(
    val rows: List<Robot> = emptyList(),
    val selectedId: String? = null,
    val lowOnly: Boolean = false,
    val reviewedIds: Set<String> = emptySet(),
    val busy: Boolean = false,
    val status: String = ""
) {
    val detail: Robot? get() = rows.firstOrNull { it.id == selectedId }
    val visibleRows: List<Robot> get() = if (lowOnly) rows.filter { it.battery < 30 } else rows
}

class PanelModel(app: Application, private val savedState: SavedStateHandle) : AndroidViewModel(app) {
    private val repo = FleetRepository(app)
    private val current = MutableStateFlow(PanelState(lowOnly = savedState["lowOnly"] ?: false))
    val state = current.asStateFlow()

    init { load(false) }

    fun inspect(id: String) = current.update { it.copy(selectedId = id) }

    fun setLowOnly(enabled: Boolean) {
        savedState["lowOnly"] = enabled
        current.update { it.copy(lowOnly = enabled) }
    }

    fun markReviewed(id: String) = runOperation {
        withContext(Dispatchers.IO) { repo.markReviewed(id) }
        current.update { it.copy(reviewedIds = it.reviewedIds + id) }
    }

    fun load(remote: Boolean) = runOperation {
        val (rows, reviewed) = withContext(Dispatchers.IO) {
            val rows = if (remote) repo.refresh() else repo.local()
            rows to repo.reviewedIds()
        }
        current.update { it.copy(
            rows = rows,
            selectedId = it.selectedId?.takeIf { id -> rows.any { robot -> robot.id == id } },
            reviewedIds = reviewed,
            status = if (remote) "Actualización recibida" else "Copia local"
        ) }
    }

    private fun runOperation(action: suspend () -> Unit) {
        if (current.value.busy) return
        current.update { it.copy(busy = true) }
        viewModelScope.launch {
            try {
                action()
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: InvalidRound) {
                current.update { it.copy(status = "Ronda rechazada. ${error.message}") }
            } catch (error: Exception) {
                current.update { it.copy(status = "Operación fallida. Podés reintentar.") }
            } finally {
                current.update { it.copy(busy = false) }
            }
        }
    }
    override fun onCleared() { repo.close() }
}
