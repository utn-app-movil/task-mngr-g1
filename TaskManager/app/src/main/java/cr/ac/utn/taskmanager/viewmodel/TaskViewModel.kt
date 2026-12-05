package cr.ac.utn.taskmanager.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cr.ac.utn.taskmanager.TaskManagerApp
import cr.ac.utn.taskmanager.data.remote.RetrofitClient
import cr.ac.utn.taskmanager.domain.model.Task
import cr.ac.utn.taskmanager.domain.model.TaskMetrics
import cr.ac.utn.taskmanager.domain.model.TaskPriority
import cr.ac.utn.taskmanager.domain.model.TaskStatus
import cr.ac.utn.taskmanager.domain.repository.ITaskRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

class TaskViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ITaskRepository = (application as TaskManagerApp).taskRepository

    private val _tasks = MutableStateFlow<List<Task>>(emptyList())
    val tasks: StateFlow<List<Task>> = _tasks.asStateFlow()

    private val _eligibleParentTasks = MutableStateFlow<List<Task>>(emptyList())
    val eligibleParentTasks: StateFlow<List<Task>> = _eligibleParentTasks.asStateFlow()

    private val _taskMetrics = MutableStateFlow<TaskMetrics?>(null)
    val taskMetrics: StateFlow<TaskMetrics?> = _taskMetrics.asStateFlow()

    private val _statuses = MutableStateFlow<List<TaskStatus>>(TaskStatus.entries)
    val statuses: StateFlow<List<TaskStatus>> = _statuses.asStateFlow()

    private val _priorities = MutableStateFlow<List<TaskPriority>>(TaskPriority.entries)
    val priorities: StateFlow<List<TaskPriority>> = _priorities.asStateFlow()

    init {
        refreshAll()
    }

    fun refreshAll() {
        loadTasks()
        fetchMetrics()
        fetchCatalogs()
    }

    fun loadTasks() {
        viewModelScope.launch {
            repository.getTasks().collect { list ->
                _tasks.value = list
                _eligibleParentTasks.value = list.filter {
                    (it.parentTaskId == null || it.parentTaskId == 0) &&
                            (it.status == TaskStatus.PENDING || it.status == TaskStatus.IN_PROGRESS)
                }
            }
        }
    }

    private fun fetchCatalogs() {
        viewModelScope.launch {
            try {
                val statusResponse = RetrofitClient.taskApiService.getStatuses()
                if (statusResponse.isSuccessful) {
                    val rawStatuses = statusResponse.body()?.data.orEmpty()
                    val parsedStatuses = rawStatuses.mapNotNull { value ->
                        TaskStatus.entries.firstOrNull { it.name.equals(value.trim(), ignoreCase = true) }
                    }
                    if (parsedStatuses.isNotEmpty()) {
                        _statuses.value = parsedStatuses
                    }
                }
            } catch (_: Exception) {
                // Mantiene respaldo local TaskStatus.entries si el endpoint no responde
            }

            try {
                val priorityResponse = RetrofitClient.taskApiService.getPriorities()
                if (priorityResponse.isSuccessful) {
                    val rawPriorities = priorityResponse.body()?.data.orEmpty()
                    val parsedPriorities = rawPriorities.mapNotNull { value ->
                        TaskPriority.entries.firstOrNull { it.name.equals(value.trim(), ignoreCase = true) }
                    }
                    if (parsedPriorities.isNotEmpty()) {
                        _priorities.value = parsedPriorities
                    }
                }
            } catch (_: Exception) {
                // Mantiene respaldo local TaskPriority.entries si el endpoint no responde
            }
        }
    }

    fun fetchMetrics() {
        viewModelScope.launch {
            try {
                val metrics = repository.getTaskMetrics()
                if (metrics != null) {
                    _taskMetrics.value = metrics
                } else {
                    calculateLocalMetrics()
                }
            } catch (e: Exception) {
                calculateLocalMetrics()
            }
        }
    }

    private fun calculateLocalMetrics() {
        val currentTasks = _tasks.value
        val pending = currentTasks.count { it.status == TaskStatus.PENDING }
        val inProgress = currentTasks.count { it.status == TaskStatus.IN_PROGRESS }
        val completed = currentTasks.count { it.status == TaskStatus.COMPLETED }
        val cancelled = currentTasks.count { it.status == TaskStatus.CANCELLED }
        _taskMetrics.value = TaskMetrics(
            totalTasks = currentTasks.size,
            pendingCount = pending,
            inProgressCount = inProgress,
            completedCount = completed,
            cancelledCount = cancelled
        )
    }

    suspend fun getTaskById(id: Int): Task? {
        return repository.getById(id)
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
                refreshAll()
                onResult(true, null, insertedId)
            } catch (e: Exception) {
                onResult(false, e.message ?: "Error al guardar tarea", 0L)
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
                refreshAll()
                onResult(true, null)
            } catch (e: Exception) {
                onResult(false, e.message ?: "Error al actualizar tarea")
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
                refreshAll()
                onResult(true, null)
            } catch (e: Exception) {
                onResult(false, e.message ?: "Error al eliminar tarea")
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