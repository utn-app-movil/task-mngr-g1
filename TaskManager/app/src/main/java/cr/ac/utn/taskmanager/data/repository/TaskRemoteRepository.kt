package cr.ac.utn.taskmanager.data.repository

import android.util.Log
import cr.ac.utn.taskmanager.data.remote.TaskApiService
import cr.ac.utn.taskmanager.data.remote.parseApiError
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
        emit(fetchTasks(statusFilter))
    }

    override fun getEligibleParentTasks(): Flow<List<Task>> = flow {
        val eligible = fetchTasks(null).filter {
            (it.parentTaskId == null || it.parentTaskId == 0) &&
                    (it.status == TaskStatus.PENDING || it.status == TaskStatus.IN_PROGRESS)
        }
        emit(eligible)
    }

    private suspend fun fetchTasks(statusFilter: String?): List<Task> {
        Log.d("TaskRemote", "fetchTasks status=$statusFilter")
        val status = statusFilter?.takeUnless { it.isBlank() || it == "TODAS" }
        val response = apiService.getTasks(status)
        if (!response.isSuccessful) throw Exception(response.parseApiError())
        return response.body()?.data ?: emptyList()
    }

    override suspend fun getById(id: Int): Task? {
        val response = apiService.getTaskById(id)
        return when {
            response.isSuccessful -> response.body()?.data
            response.code() == 404 -> null
            else -> throw Exception(response.parseApiError())
        }
    }

    override suspend fun addTask(task: Task): Long {
        val response = apiService.createTask(task)
        if (!response.isSuccessful) throw Exception(response.parseApiError())
        val created = response.body()?.data ?: throw Exception("El servidor no devolvió la tarea creada")
        return created.id.toLong()
    }

    override suspend fun updateTask(task: Task) {
        val response = apiService.updateTask(task.id, task)
        if (!response.isSuccessful) throw Exception(response.parseApiError())
    }

    override suspend fun deleteTask(id: Int) {
        val response = apiService.deleteTask(id)
        if (!response.isSuccessful) throw Exception(response.parseApiError())
    }

    override suspend fun getTaskMetrics(): TaskMetrics? {
        return try {
            val response = apiService.getTaskMetrics()
            if (response.isSuccessful) response.body()?.data
            else {
                Log.w("TaskRemoteRepository", "Metrics error: ${response.parseApiError()}")
                null
            }
        } catch (e: Exception) {
            Log.w("TaskRemoteRepository", "Metrics failure", e)
            null
        }
    }
}