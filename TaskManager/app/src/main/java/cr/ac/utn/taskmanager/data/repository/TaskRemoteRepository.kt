package cr.ac.utn.taskmanager.data.repository

import cr.ac.utn.taskmanager.data.remote.TaskApiService
import cr.ac.utn.taskmanager.data.remote.getResponseData
import cr.ac.utn.taskmanager.domain.model.Task
import cr.ac.utn.taskmanager.domain.model.TaskMetrics
import cr.ac.utn.taskmanager.domain.model.TaskStatus
import cr.ac.utn.taskmanager.domain.repository.ITaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class TaskRemoteRepository(
    private val apiService: TaskApiService
) : ITaskRepository {

    override fun getTasks(): Flow<List<Task>> = getTasksByStatus(null)

    override fun getTasksByStatus(statusFilter: String?): Flow<List<Task>> = flow {
        emit(getResponseData(apiService.getTasks(statusFilter)))
    }

    override fun getEligibleParentTasks(): Flow<List<Task>> = flow {
        val tasks = getResponseData(apiService.getTasks())
        emit(tasks.filter {
            (it.parentTaskId == null || it.parentTaskId == 0) &&
                (it.status == TaskStatus.PENDING || it.status == TaskStatus.IN_PROGRESS)
        })
    }

    override suspend fun getById(id: Int): Task? {
        val response = apiService.getTaskById(id)
        if (response.code() == 404) return null
        return getResponseData(response)
    }

    override suspend fun addTask(task: Task): Long {
        return getResponseData(apiService.createTask(task)).id.toLong()
    }

    override suspend fun updateTask(task: Task) {
        getResponseData(apiService.updateTask(task.id, task))
    }

    override suspend fun deleteTask(id: Int) {
        getResponseData(apiService.deleteTask(id))
    }

    override suspend fun getTaskMetrics(): TaskMetrics {
        return getResponseData(apiService.getTaskMetrics())
    }
}
