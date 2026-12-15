package presentation.task

import domain.model.Task

data class TaskUiState(
    val tasks: List<Task> = emptyList(),
    val filteredTasks: List<Task> = emptyList(),
    val searchQuery: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isAddDialogOpen: Boolean = false,
    val editingTask: Task? = null,
    val taskToDelete: Task? = null,
    val pendingTaskToUpdate: Task? = null
)
