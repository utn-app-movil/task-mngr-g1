package cr.ac.utn.taskmanager.domain.repository

import cr.ac.utn.taskmanager.domain.model.Task
import cr.ac.utn.taskmanager.domain.model.TaskMetrics
import cr.ac.utn.taskmanager.domain.model.TaskStatus
import cr.ac.utn.taskmanager.domain.model.TaskPriority
import kotlinx.coroutines.flow.Flow

interface ITaskRepository {
    fun getTasks(): Flow<List<Task>>
    fun getTasksByStatus(statusFilter: String? = null): Flow<List<Task>>
    fun getEligibleParentTasks(): Flow<List<Task>>
    suspend fun getById(id: Int): Task?
    suspend fun addTask(task: Task): Long
    suspend fun updateTask(task: Task)
    suspend fun deleteTask(id: Int)
    suspend fun getTaskMetrics(): TaskMetrics?
    suspend fun getStatuses(): List<TaskStatus> = error("Catálogo no disponible en repositorio local")
    suspend fun getPriorities(): List<TaskPriority> = error("Catálogo no disponible en repositorio local")
}
