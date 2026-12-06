package cr.ac.utn.taskmanager.data.repository

import cr.ac.utn.taskmanager.data.remote.TaskApiService
import cr.ac.utn.taskmanager.data.remote.requireData
import cr.ac.utn.taskmanager.data.remote.requireSuccess
import cr.ac.utn.taskmanager.domain.model.Task
import cr.ac.utn.taskmanager.domain.model.TaskMetrics
import cr.ac.utn.taskmanager.domain.model.TaskPriority
import cr.ac.utn.taskmanager.domain.model.TaskStatus
import cr.ac.utn.taskmanager.domain.repository.ITaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

class TaskRemoteRepository(private val apiService: TaskApiService) : ITaskRepository {
    override fun getTasks(): Flow<List<Task>> = getTasksByStatus(null)

    override fun getTasksByStatus(statusFilter: String?): Flow<List<Task>> = flow {
        emit(apiService.getTasks(statusFilter).requireData())
    }

    override fun getEligibleParentTasks(): Flow<List<Task>> = getTasks().map { tasks ->
        tasks.filter {
            (it.parentTaskId == null || it.parentTaskId == 0) &&
                (it.status == TaskStatus.PENDING || it.status == TaskStatus.IN_PROGRESS)
        }
    }

    override suspend fun getById(id: Int): Task? {
        val response = apiService.getTaskById(id)
        return if (response.code() == 404) null else response.requireData()
    }

    override suspend fun addTask(task: Task): Long {
        val id = apiService.createTask(task).requireData().id
        check(id > 0) { "La API no devolvió un ID válido" }
        return id.toLong()
    }

    override suspend fun updateTask(task: Task) {
        apiService.updateTask(task.id, task).requireSuccess()
    }

    override suspend fun deleteTask(id: Int) {
        apiService.deleteTask(id).requireSuccess()
    }

    override suspend fun getTaskMetrics(): TaskMetrics = apiService.getTaskMetrics().requireData()

    override suspend fun getStatuses(): List<TaskStatus> = apiService.getStatuses().requireData()
        .map { TaskStatus.valueOf(it) }.distinct()

    override suspend fun getPriorities(): List<TaskPriority> = apiService.getPriorities().requireData()
        .map { TaskPriority.valueOf(it) }.distinct()
}
