package cr.ac.utn.taskmanager.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cr.ac.utn.taskmanager.R
import cr.ac.utn.taskmanager.TaskManagerApp
import cr.ac.utn.taskmanager.domain.model.Task
import cr.ac.utn.taskmanager.domain.model.TaskMetrics
import cr.ac.utn.taskmanager.domain.model.TaskStatus
import cr.ac.utn.taskmanager.domain.repository.ITaskRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.IOException
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job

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
    private var currentStatusFilter: String? = null
    private var tasksJob: Job? = null

    init {
        refreshAll()
    }

    fun refreshAll() {
        loadTasks()
        loadEligibleParents()
        fetchMetrics()
    }

    fun setStatusFilter(status: String?) {
        if (status == currentStatusFilter) return
        currentStatusFilter = status
        loadTasks()
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun loadTasks() {
        tasksJob?.cancel()
        tasksJob = viewModelScope.launch {
            _isLoading.value = true
            try {
                repository.getTasksByStatus(currentStatusFilter).collect { list ->
                    _tasks.value = list
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorMessage.value = getErrorText(e)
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
                    calculateLocalMetrics()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private suspend fun calculateLocalMetrics() {
        var allTasks: List<Task> = emptyList()
        repository.getTasks().collect { allTasks = it }

        _taskMetrics.value = TaskMetrics(
            totalTasks = allTasks.size,
            pendingCount = allTasks.count { it.status == TaskStatus.PENDING },
            inProgressCount = allTasks.count { it.status == TaskStatus.IN_PROGRESS },
            completedCount = allTasks.count { it.status == TaskStatus.COMPLETED },
            cancelledCount = allTasks.count { it.status == TaskStatus.CANCELLED }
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
                    cancellationReason = null,
                    creationDate = LocalDate.now(),
                    statusChangeDateTime = LocalDateTime.now()
                )

                val insertedId = repository.addTask(taskToInsert)
                refreshAll()
                onResult(true, null, insertedId)
            } catch (e: Exception) {
                onResult(false, getErrorText(e), 0L)
            }
        }
    }

    fun updateTask(task: Task, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            try {
                val existingTask = repository.getById(task.id)
                if (existingTask == null) {
                    onResult(false, getApplication<Application>().getString(R.string.TextTaskNotExist))
                    return@launch
                }

                val newStatusDateTime = if (existingTask.status != task.status) {
                    LocalDateTime.now()
                } else {
                    existingTask.statusChangeDateTime
                }

                repository.updateTask(task.copy(statusChangeDateTime = newStatusDateTime))
                refreshAll()
                onResult(true, null)
            } catch (e: Exception) {
                onResult(false, getErrorText(e))
            }
        }
    }

    fun removeTask(id: Int, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            try {
                repository.deleteTask(id)
                refreshAll()
                onResult(true, null)
            } catch (e: Exception) {
                onResult(false, getErrorText(e))
            }
        }
    }

    private fun getErrorText(e: Exception): String {
        return if (e is IOException) {
            getApplication<Application>().getString(R.string.TextNoConnection)
        } else {
            e.message ?: getApplication<Application>().getString(R.string.TextErrorGeneric)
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
