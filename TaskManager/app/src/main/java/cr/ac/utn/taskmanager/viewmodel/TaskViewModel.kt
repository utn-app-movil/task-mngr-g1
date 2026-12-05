package cr.ac.utn.taskmanager.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cr.ac.utn.taskmanager.TaskManagerApp
import cr.ac.utn.taskmanager.domain.model.Task
import cr.ac.utn.taskmanager.domain.model.TaskMetrics
import cr.ac.utn.taskmanager.domain.model.TaskStatus
import cr.ac.utn.taskmanager.domain.repository.ITaskRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

class TaskViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ITaskRepository = (application as TaskManagerApp).taskRepository

    private val _currentStatusFilter = MutableStateFlow<String?>(null)

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun clearError() {
        _error.value = null
    }

    private fun errorMessage(e: Exception, fallback: String): String {
        if (e is CancellationException) throw e
        return if (e is IOException) {
            "Unable to connect to the server. Please check your internet connection."
        } else {
            e.message ?: fallback
        }
    }

    val tasks: StateFlow<List<Task>> = repository.getTasks()
        .catch { e ->
            if (e !is Exception) throw e
            _error.value = errorMessage(e, "Unable to load tasks")
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

    val eligibleParentTasks: StateFlow<List<Task>> = repository.getEligibleParentTasks()
        .catch { e ->
            if (e !is Exception) throw e
            _error.value = errorMessage(e, "Unable to load parent tasks")
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

    private val _taskMetrics = MutableStateFlow<TaskMetrics?>(null)
    val taskMetrics: StateFlow<TaskMetrics?> = _taskMetrics.asStateFlow()

    init {
        fetchMetrics()
    }

    fun fetchMetrics() {
        viewModelScope.launch {
            try {
                _taskMetrics.value = repository.getTaskMetrics()
                    ?: throw Exception("Task metrics not received")
            } catch (e: Exception) {
                _taskMetrics.value = null
                _error.value = errorMessage(e, "Unable to load metrics")
            }
        }
    }

    suspend fun getTaskById(id: Int): Task? {
        return try {
            repository.getById(id)
        } catch (e: Exception) {
            throw Exception(errorMessage(e, "Unable to load task"), e)
        }
    }

    fun saveTask(task: Task, onResult: (Boolean, String?, Long) -> Unit) {
        viewModelScope.launch {
            try {
                val taskToInsert = task.copy(
                    id = 0,
                    status = TaskStatus.PENDING,
                    creationDate = LocalDate.now(),
                    statusChangeDateTime = LocalDateTime.now()
                )

                val insertedId = repository.addTask(taskToInsert)
                fetchMetrics()
                onResult(true, null, insertedId)
            } catch (e: Exception) {
                onResult(false, errorMessage(e, "Error al guardar tarea"), 0L)
            }
        }
    }

    fun updateTask(task: Task, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            try {
                val existingTask = repository.getById(task.id)
                if (existingTask == null) {
                    onResult(false, "La tarea no existe")
                    return@launch
                }

                if (existingTask.status == TaskStatus.COMPLETED || existingTask.status == TaskStatus.CANCELLED) {
                    onResult(false, "Una tarea completada o cancelada no se puede modificar")
                    return@launch
                }

                val currentStatus = existingTask.status
                val newStatus = task.status

                if (currentStatus == TaskStatus.IN_PROGRESS && newStatus == TaskStatus.PENDING) {
                    onResult(false, "Una tarea en progreso no puede moverse a estado Pendiente")
                    return@launch
                }

                if (newStatus == TaskStatus.IN_PROGRESS && task.dueDate.isBefore(LocalDate.now())) {
                    onResult(false, "No se puede mover a En Progreso porque la fecha de vencimiento es menor a la fecha actual")
                    return@launch
                }

                if (newStatus == TaskStatus.CANCELLED && task.cancellationReason.isNullOrBlank()) {
                    onResult(false, "Debe indicar la razón de cancelación")
                    return@launch
                }

                val updatedStatusDateTime = if (currentStatus != newStatus) {
                    LocalDateTime.now()
                } else {
                    existingTask.statusChangeDateTime
                }

                val taskToUpdate = task.copy(
                    statusChangeDateTime = updatedStatusDateTime
                )

                repository.updateTask(taskToUpdate)
                fetchMetrics()
                onResult(true, null)
            } catch (e: Exception) {
                onResult(false, errorMessage(e, "Error al actualizar tarea"))
            }
        }
    }

    fun removeTask(id: Int, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            try {
                val existingTask = repository.getById(id)
                if (existingTask != null && (existingTask.status == TaskStatus.COMPLETED || existingTask.status == TaskStatus.CANCELLED)) {
                    onResult(false, "Una tarea completada o cancelada no se puede eliminar/modificar")
                    return@launch
                }

                repository.deleteTask(id)
                fetchMetrics()
                onResult(true, null)
            } catch (e: Exception) {
                onResult(false, errorMessage(e, "Error al eliminar tarea"))
            }
        }
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(TaskViewModel::class.java)) {
                return TaskViewModel(application) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
