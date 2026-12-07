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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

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

    init {
        loadAll()
    }
    fun loadAll() {
        loadTasks()
        loadEligibleParents()
        fetchMetrics()
    }

    fun loadTasks() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                repository.getTasks().collect { list ->
                    _tasks.value = list
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Error al cargar las tareas"
            }
            _isLoading.value = false
        }
    }

    private fun loadEligibleParents() {
        viewModelScope.launch {
            try {
                repository.getEligibleParentTasks().collect { list ->
                    _eligibleParentTasks.value = list
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Error al cargar las tareas padre"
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
        _taskMetrics.value = TaskMetrics(
            totalTasks = currentTasks.size,
            pendingCount = currentTasks.count { it.status == TaskStatus.PENDING },
            inProgressCount = currentTasks.count { it.status == TaskStatus.IN_PROGRESS },
            completedCount = currentTasks.count { it.status == TaskStatus.COMPLETED },
            cancelledCount = currentTasks.count { it.status == TaskStatus.CANCELLED }
        )
    }

    fun clearError() {
        _errorMessage.value = null
    }

    suspend fun getTaskById(id: Int): Task? {
        return repository.getById(id)
    }

    fun saveTask(task: Task, onResult: (Boolean, String?, Long) -> Unit) {
        viewModelScope.launch {
            try {
                // una tarea nueva siempre empieza en PENDING (el api tambien lo fuerza)
                val taskToInsert = task.copy(id = 0, status = TaskStatus.PENDING)

                val insertedId = repository.addTask(taskToInsert)
                loadAll()
                onResult(true, null, insertedId)
            } catch (e: Exception) {
                onResult(false, e.message ?: "Error al guardar tarea", 0L)
            }
        }
    }

    fun updateTask(task: Task, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            try {
                // las reglas (completada/cancelada, en progreso a pendiente, fecha vencida,
                // razon de cancelacion) las valida el api y devuelve el mensaje de error
                repository.updateTask(task)
                loadAll()
                onResult(true, null)
            } catch (e: Exception) {
                onResult(false, e.message ?: "Error al actualizar tarea")
            }
        }
    }

    fun removeTask(id: Int, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            try {
                repository.deleteTask(id)
                loadAll()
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