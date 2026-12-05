package cr.ac.utn.taskmanager.viewmodel

import android.app.Application
import android.util.Log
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

class TaskViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ITaskRepository =
        (application as TaskManagerApp).taskRepository

    private val _tasks = MutableStateFlow<List<Task>>(emptyList())
    val tasks: StateFlow<List<Task>> = _tasks.asStateFlow()

    private val _eligibleParentTasks =
        MutableStateFlow<List<Task>>(emptyList())

    val eligibleParentTasks: StateFlow<List<Task>> =
        _eligibleParentTasks.asStateFlow()

    private val _taskMetrics = MutableStateFlow<TaskMetrics?>(null)
    val taskMetrics: StateFlow<TaskMetrics?> =
        _taskMetrics.asStateFlow()

    private var currentStatusFilter: String? = null
    private var tasksJob: Job? = null
    private var parentsJob: Job? = null

    init {
        refreshData()
    }

    fun refreshData() {
        fetchTasks()
        fetchEligibleParentTasks()
        fetchMetrics()
    }

    fun filterTasksByStatus(status: String?) {
        currentStatusFilter =
            if (status == "TODAS") null else status

        fetchTasks()
    }

    fun fetchTasks() {
        tasksJob?.cancel()

        tasksJob = viewModelScope.launch {
            try {
                repository.getTasksByStatus(
                    currentStatusFilter
                ).collect { taskList ->

                    _tasks.value = taskList
                }

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {
                Log.e(
                    "TaskManagerAPI",
                    "Error al consultar tareas: ${e.message}",
                    e
                )

                _tasks.value = emptyList()
            }
        }
    }

    fun fetchEligibleParentTasks() {
        parentsJob?.cancel()

        parentsJob = viewModelScope.launch {
            try {
                repository.getEligibleParentTasks().collect { parents ->
                    _eligibleParentTasks.value = parents
                }

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {
                Log.e(
                    "TaskManagerAPI",
                    "Error al consultar tareas padre",
                    e
                )

                _eligibleParentTasks.value = emptyList()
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
                    Log.e(
                        "TaskManagerAPI",
                        "No se pudieron obtener las estadísticas desde la API"
                    )
                }

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {
                Log.e(
                    "TaskManagerAPI",
                    "Error al consultar estadísticas: ${e.message}",
                    e
                )
            }
        }
    }

    suspend fun getTaskById(id: Int): Task? {
        return repository.getById(id)
    }

    fun saveTask(
        task: Task,
        onResult: (Boolean, String?, Long) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val taskToInsert = task.copy(
                    id = 0,
                    status = TaskStatus.PENDING,
                    creationDate = LocalDate.now(),
                    statusChangeDateTime = LocalDateTime.now()
                )

                val insertedId = repository.addTask(taskToInsert)

                refreshData()

                onResult(true, null, insertedId)

            } catch (e: Exception) {
                onResult(
                    false,
                    e.message ?: "Error al guardar tarea",
                    0L
                )
            }
        }
    }

    fun updateTask(
        task: Task,
        onResult: (Boolean, String?) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val existingTask = repository.getById(task.id)

                if (existingTask == null) {
                    onResult(false, "La tarea no existe")
                    return@launch
                }

                if (
                    existingTask.status == TaskStatus.COMPLETED ||
                    existingTask.status == TaskStatus.CANCELLED
                ) {
                    onResult(
                        false,
                        "Una tarea completada o cancelada no se puede modificar"
                    )
                    return@launch
                }

                val currentStatus = existingTask.status
                val newStatus = task.status

                if (
                    currentStatus == TaskStatus.IN_PROGRESS &&
                    newStatus == TaskStatus.PENDING
                ) {
                    onResult(
                        false,
                        "Una tarea en progreso no puede volver a Pendiente"
                    )
                    return@launch
                }

                if (
                    newStatus == TaskStatus.IN_PROGRESS &&
                    task.dueDate.isBefore(LocalDate.now())
                ) {
                    onResult(
                        false,
                        "La fecha de vencimiento ya pasó"
                    )
                    return@launch
                }

                if (
                    newStatus == TaskStatus.CANCELLED &&
                    task.cancellationReason.isNullOrBlank()
                ) {
                    onResult(
                        false,
                        "Debe indicar la razón de cancelación"
                    )
                    return@launch
                }

                val updatedStatusDateTime =
                    if (currentStatus != newStatus) {
                        LocalDateTime.now()
                    } else {
                        existingTask.statusChangeDateTime
                    }

                val taskToUpdate = task.copy(
                    statusChangeDateTime = updatedStatusDateTime
                )

                repository.updateTask(taskToUpdate)

                refreshData()

                onResult(true, null)

            } catch (e: Exception) {
                onResult(
                    false,
                    e.message ?: "Error al actualizar tarea"
                )
            }
        }
    }

    fun removeTask(
        id: Int,
        onResult: (Boolean, String?) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val existingTask = repository.getById(id)

                if (
                    existingTask != null &&
                    (
                            existingTask.status == TaskStatus.COMPLETED ||
                                    existingTask.status == TaskStatus.CANCELLED
                            )
                ) {
                    onResult(
                        false,
                        "Una tarea completada o cancelada no se puede eliminar"
                    )
                    return@launch
                }

                repository.deleteTask(id)

                refreshData()

                onResult(true, null)

            } catch (e: Exception) {
                onResult(
                    false,
                    e.message ?: "Error al eliminar tarea"
                )
            }
        }
    }

    class Factory(
        private val application: Application
    ) : ViewModelProvider.Factory {

        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(
            modelClass: Class<T>
        ): T {
            if (
                modelClass.isAssignableFrom(
                    TaskViewModel::class.java
                )
            ) {
                return TaskViewModel(application) as T
            }

            throw IllegalArgumentException(
                "Unknown ViewModel class"
            )
        }
    }
}
