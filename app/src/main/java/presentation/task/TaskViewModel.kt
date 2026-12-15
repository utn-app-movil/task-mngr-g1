package presentation.task

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import domain.model.Task
import domain.repository.ITaskRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class TaskViewModel(
    private val repository: ITaskRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TaskUiState())
    val uiState: StateFlow<TaskUiState> = _uiState.asStateFlow()

    init {
        observeTasks()
    }

    private fun observeTasks() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            repository.observeTasks()
                .catch { exception ->
                    _uiState.update {
                        it.copy(
                            errorMessage = exception.message ?: "Failed to load tasks",
                            isLoading = false
                        )
                    }
                }
                .collect { tasks ->
                    _uiState.update { state ->
                        state.copy(
                            tasks = tasks,
                            filteredTasks = filterTaskList(tasks, state.searchQuery),
                            isLoading = false
                        )
                    }
                }
        }
    }

    private fun filterTaskList(tasks: List<Task>, query: String): List<Task> {
        if (query.isBlank()) return tasks
        return tasks.filter { task ->
            task.title.contains(query, ignoreCase = true) ||
                    task.description.contains(query, ignoreCase = true)
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { state ->
            state.copy(
                searchQuery = query,
                filteredTasks = filterTaskList(state.tasks, query)
            )
        }
    }

    fun openAddTaskDialog() {
        _uiState.update { it.copy(isAddDialogOpen = true) }
    }

    fun closeAddTaskDialog() {
        _uiState.update { it.copy(isAddDialogOpen = false) }
    }

    fun addTask(title: String, description: String) {
        if (title.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Task title cannot be empty") }
            return
        }
        viewModelScope.launch {
            repository.addTask(
                Task(title = title.trim(), description = description.trim())
            )
            closeAddTaskDialog()
        }
    }

    fun selectTaskForEdit(task: Task) {
        _uiState.update { it.copy(editingTask = task) }
    }

    fun dismissEditDialog() {
        _uiState.update { it.copy(editingTask = null) }
    }

    fun requestUpdateTask(task: Task) {
        if (task.title.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Task title cannot be empty") }
            return
        }
        _uiState.update { it.copy(pendingTaskToUpdate = task) }
    }

    fun confirmUpdateTask() {
        val taskToUpdate = _uiState.value.pendingTaskToUpdate ?: return
        viewModelScope.launch {
            repository.updateTask(taskToUpdate)
            _uiState.update {
                it.copy(
                    pendingTaskToUpdate = null,
                    editingTask = null
                )
            }
        }
    }

    fun dismissUpdateDialog() {
        _uiState.update { it.copy(pendingTaskToUpdate = null) }
    }

    fun requestDeleteTask(task: Task) {
        _uiState.update { it.copy(taskToDelete = task) }
    }

    fun confirmDeleteTask() {
        val taskToDelete = _uiState.value.taskToDelete ?: return
        viewModelScope.launch {
            repository.deleteTask(taskToDelete)
            _uiState.update {
                it.copy(
                    taskToDelete = null,
                    editingTask = if (it.editingTask?.id == taskToDelete.id) null else it.editingTask
                )
            }
        }
    }

    fun dismissDeleteDialog() {
        _uiState.update { it.copy(taskToDelete = null) }
    }

    fun toggleTaskCompletion(task: Task) {
        viewModelScope.launch {
            repository.updateTask(task.copy(completed = !task.completed))
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
