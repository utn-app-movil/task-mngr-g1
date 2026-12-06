package cr.ac.utn.taskmanager.data.repository

import com.google.gson.Gson
import cr.ac.utn.taskmanager.data.remote.ApiResponse
import cr.ac.utn.taskmanager.data.remote.TaskApiService
import cr.ac.utn.taskmanager.domain.model.Task
import cr.ac.utn.taskmanager.domain.model.TaskMetrics
import cr.ac.utn.taskmanager.domain.model.TaskStatus
import cr.ac.utn.taskmanager.domain.repository.ITaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import retrofit2.Response

class TaskRemoteRepository(
    private val apiService: TaskApiService
) : ITaskRepository {

    override fun getTasks(): Flow<List<Task>> =
        getTasksByStatus(null)

    override fun getTasksByStatus(
        statusFilter: String?
    ): Flow<List<Task>> = flow {
        val response = apiService.getTasks(statusFilter)
        if (!response.isSuccessful) {
            throw Exception(parseErrorResponse(response))
        }
        val tasks = response.body()?.data
            ?: throw Exception("Task list not received")
        emit(tasks)
    }

    override fun getEligibleParentTasks(): Flow<List<Task>> = flow {
        val response = apiService.getTasks()
        if (!response.isSuccessful) {
            throw Exception(parseErrorResponse(response))
        }
        val allTasks = response.body()?.data
            ?: throw Exception("Task list not received")
        emit(allTasks.filter {
            (it.parentTaskId == null || it.parentTaskId == 0) &&
                    (it.status == TaskStatus.PENDING ||
                            it.status == TaskStatus.IN_PROGRESS)
        })
    }

    override suspend fun getById(id: Int): Task? {
        val response = apiService.getTaskById(id)
        if (response.code() == 404) return null
        if (!response.isSuccessful) {
            throw Exception(parseErrorResponse(response))
        }
        return response.body()?.data
            ?: throw Exception("Task information not received")
    }

    override suspend fun addTask(task: Task): Long {
        val response = apiService.createTask(task)

        if (response.isSuccessful && response.body() != null) {
            val created = response.body()?.data
            return created?.id?.toLong()
                ?: throw Exception("Task ID not received")
        } else {
            val errorMsg = parseErrorResponse(response)
            throw Exception(errorMsg)
        }
    }

    override suspend fun updateTask(task: Task) {
        val response = apiService.updateTask(task.id, task)

        if (!response.isSuccessful) {
            val errorMsg = parseErrorResponse(response)
            throw Exception(errorMsg)
        }
    }

    override suspend fun deleteTask(id: Int) {
        val response = apiService.deleteTask(id)

        if (!response.isSuccessful) {
            val errorMsg = parseErrorResponse(response)
            throw Exception(errorMsg)
        }
    }

    override suspend fun getTaskMetrics(): TaskMetrics? {
        val response = apiService.getTaskMetrics()
        if (!response.isSuccessful) {
            throw Exception(parseErrorResponse(response))
        }
        return response.body()?.data
            ?: throw Exception("Task metrics not received")
    }

    private fun <T> parseErrorResponse(
        response: Response<ApiResponse<T>>
    ): String {
        return try {
            val errorJson = response.errorBody()?.string()

            val errorResponse = Gson().fromJson(
                errorJson,
                ApiResponse::class.java
            )

            errorResponse?.message
                ?: "Error en el servidor (${response.code()})"

        } catch (e: Exception) {
            "Error en el servidor (${response.code()})"
        }
    }
}