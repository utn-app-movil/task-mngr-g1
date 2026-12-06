package cr.ac.utn.taskmanager.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cr.ac.utn.taskmanager.TaskManagerApp
import cr.ac.utn.taskmanager.data.remote.toUserMessage
import cr.ac.utn.taskmanager.domain.model.Task
import cr.ac.utn.taskmanager.domain.model.TaskMetrics
import cr.ac.utn.taskmanager.domain.model.TaskStatus
import cr.ac.utn.taskmanager.domain.repository.ITaskRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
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

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private var statusFilter: String? = null
    private var loadJob: Job? = null

    fun clearError() { _errorMessage.value = null }

    /** null = todas; si no, "PENDING", "IN_PROGRESS", etc. (filtra en el API con ?status=) */
    fun setStatusFilter(status: String?) {
        if (status == statusFilter) return
        statusFilter = status
        loadTasks()
    }

    fun refresh() {
        loadTasks()
        fetchMetrics()
    }

    fun loadTasks() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _isLoading.value = true
            Log.d("TaskVM", "loadTasks status=$statusFilter")
            try {
                repository.getTasksByStatus(statusFilter).collect { _tasks.value = it }
            } catch (e: Exception) {
                Log.e("TaskVM", "loadTasks failed", e)
                _errorMessage.value = e.toUserMessage()
            } finally {
                if (isActive) _isLoading.value = false
            }
        }
    }

    fun loadEligibleParents() {
        viewModelScope.launch {
            try {
                repository.getEligibleParentTasks().collect { _eligibleParentTasks.value = it }
            } catch (e: Exception) {
                _errorMessage.value = e.toUserMessage()
            }
        }
    }

    fun fetchMetrics() {
        viewModelScope.launch {
            repository.getTaskMetrics()?.let { _taskMetrics.value = it }
        }
    }

    suspend fun getTaskById(id: Int): Task? = repository.getById(id)

    fun saveTask(task: Task, onResult: (Boolean, String?, Long) -> Unit) {
        viewModelScope.launch {
            try {
                val taskToInsert = task.copy(
                    id = 0,
                    status = TaskStatus.PENDING, // regla: toda tarea nueva inicia Pendiente
                    cancellationReason = null,
                    creationDate = LocalDate.now(),
                    statusChangeDateTime = LocalDateTime.now()
                )
                val insertedId = repository.addTask(taskToInsert)
                fetchMetrics()
                loadEligibleParents()
                onResult(true, null, insertedId)
            } catch (e: Exception) {
                onResult(false, e.toUserMessage(), 0L)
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
                if (newStatus == TaskStatus.IN_PROGRESS && currentStatus != newStatus &&
                    task.dueDate.isBefore(LocalDate.now())
                ) {
                    onResult(false, "No se puede mover a En Progreso porque la fecha de vencimiento es menor a la fecha actual")
                    return@launch
                }
                if (newStatus == TaskStatus.CANCELLED && task.cancellationReason.isNullOrBlank()) {
                    onResult(false, "Debe indicar la razón de cancelación")
                    return@launch
                }

                val taskToUpdate = task.copy(
                    statusChangeDateTime = if (currentStatus != newStatus) LocalDateTime.now()
                    else existingTask.statusChangeDateTime
                )
                repository.updateTask(taskToUpdate)
                fetchMetrics()
                loadEligibleParents()
                onResult(true, null)
            } catch (e: Exception) {
                onResult(false, e.toUserMessage())
            }
        }
    }

    fun removeTask(id: Int, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            try {
                val existingTask = repository.getById(id)
                if (existingTask != null &&
                    (existingTask.status == TaskStatus.COMPLETED || existingTask.status == TaskStatus.CANCELLED)
                ) {
                    onResult(false, "Una tarea completada o cancelada no se puede eliminar")
                    return@launch
                }
                repository.deleteTask(id)
                fetchMetrics()
                loadEligibleParents()
                onResult(true, null)
            } catch (e: Exception) {
                onResult(false, e.toUserMessage())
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