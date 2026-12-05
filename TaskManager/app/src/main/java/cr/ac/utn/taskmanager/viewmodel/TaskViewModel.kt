package cr.ac.utn.taskmanager.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cr.ac.utn.taskmanager.R
import cr.ac.utn.taskmanager.TaskManagerApp
import cr.ac.utn.taskmanager.domain.model.Task
import cr.ac.utn.taskmanager.domain.model.TaskStatus
import cr.ac.utn.taskmanager.domain.repository.ITaskRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

class TaskViewModel(application: Application):
    AndroidViewModel(application) {

    private val repository: ITaskRepository =
            (application as TaskManagerApp).taskRepository

    val tasks: StateFlow<List<Task>> = repository.getTasks()
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList())

    val eligibleParentTasks: StateFlow<List<Task>> = repository.getEligibleParentTasks()
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

    suspend fun getTaskById(id: Int): Task?{
        return repository.getById(id)
    }

    fun saveTask(task: Task, onResult: (Boolean, String?) -> Unit){
        viewModelScope.launch {
            try {
                val newTask = task.copy(
                    id = 0,
                    status = TaskStatus.PENDING,
                    cancellationReason = null,
                    statusChangeDateTime = LocalDateTime.now()
                )
                repository.addTask(newTask)
                onResult(true, null)
            } catch (e: Exception) {
                onResult(false, e.message)
            }
        }
    }

    fun updateTask(task: Task, onResult: (Boolean, String?) -> Unit){
        viewModelScope.launch {
            try {
                val currentTask = repository.getById(task.id)
                if (currentTask == null) {
                    onResult(false, getText(R.string.TextDataNoFound))
                    return@launch
                }
                if (currentTask.status == TaskStatus.COMPLETED || currentTask.status == TaskStatus.CANCELLED) {
                    onResult(false, getText(R.string.TextTaskNotEditable))
                    return@launch
                }
                if (!isValidStatusChange(currentTask.status, task.status)) {
                    onResult(false, getText(R.string.TextInvalidStatusChange))
                    return@launch
                }
                if (task.status == TaskStatus.CANCELLED && task.cancellationReason.isNullOrBlank()) {
                    onResult(false, getText(R.string.TextCancellationReasonRequired))
                    return@launch
                }
                if (task.status == TaskStatus.IN_PROGRESS && currentTask.status != TaskStatus.IN_PROGRESS
                    && task.dueDate.isBefore(LocalDate.now())) {
                    onResult(false, getText(R.string.TextDueDateExpired))
                    return@launch
                }

                val statusChangeDateTime = if (currentTask.status != task.status) {
                    LocalDateTime.now()
                } else {
                    currentTask.statusChangeDateTime
                }
                val taskToUpdate = task.copy(
                    creationDate = currentTask.creationDate,
                    statusChangeDateTime = statusChangeDateTime,
                    cancellationReason = if (task.status == TaskStatus.CANCELLED) task.cancellationReason else null
                )
                repository.updateTask(taskToUpdate)
                onResult(true, null)
            } catch (e: Exception) {
                onResult(false, e.message)
            }
        }
    }

    fun removeTask(id: Int, onResult: (Boolean, String?) -> Unit){
        viewModelScope.launch {
            try {
                val currentTask = repository.getById(id)
                if (currentTask != null && (currentTask.status == TaskStatus.COMPLETED || currentTask.status == TaskStatus.CANCELLED)) {
                    onResult(false, getText(R.string.TextTaskNotEditable))
                    return@launch
                }
                repository.deleteTask(id)
                onResult(true, null)
            } catch (e: Exception) {
                onResult(false, e.message)
            }
        }
    }

    private fun isValidStatusChange(currentStatus: TaskStatus, newStatus: TaskStatus): Boolean {
        if (currentStatus == newStatus) return true
        return when (currentStatus) {
            TaskStatus.PENDING -> newStatus == TaskStatus.IN_PROGRESS || newStatus == TaskStatus.CANCELLED
            TaskStatus.IN_PROGRESS -> newStatus == TaskStatus.COMPLETED || newStatus == TaskStatus.CANCELLED
            else -> false
        }
    }

    private fun getText(resId: Int): String {
        return getApplication<Application>().getString(resId)
    }

    class Factory (private val application: Application):
        ViewModelProvider.Factory{
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(TaskViewModel::class.java)){
                return TaskViewModel(application) as T
            }else{
                throw IllegalArgumentException("Unknown ViewModel class")
            }
        }

    }
}