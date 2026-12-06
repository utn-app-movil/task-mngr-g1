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

    override fun getTasks(): Flow<List<Task>> = getTasksByStatus(null)

    override fun getTasksByStatus(statusFilter: String?): Flow<List<Task>> = flow {
        val response = apiService.getTasks(statusFilter)
        emit(readData(response))
    }

    override fun getEligibleParentTasks(): Flow<List<Task>> = flow {
        val tasks = readData(apiService.getTasks())
        emit(tasks.filter {
            (it.parentTaskId == null || it.parentTaskId == 0) &&
                (it.status == TaskStatus.PENDING || it.status == TaskStatus.IN_PROGRESS)
        })
    }

    override suspend fun getById(id: Int): Task? {
        val response = apiService.getTaskById(id)
        if (response.code() == 404) return null
        return readData(response)
    }

    override suspend fun addTask(task: Task): Long {
        return readData(apiService.createTask(task)).id.toLong()
    }

    override suspend fun updateTask(task: Task) {
        readData(apiService.updateTask(task.id, task))
    }

    override suspend fun deleteTask(id: Int) {
        val response = apiService.deleteTask(id)
        if (!response.isSuccessful) throw Exception(parseErrorResponse(response))
    }

    override suspend fun getTaskMetrics(): TaskMetrics {
        return readData(apiService.getTaskMetrics())
    }

    private fun <T> readData(response: Response<ApiResponse<T>>): T {
        if (!response.isSuccessful) throw Exception(parseErrorResponse(response))
        return response.body()?.data ?: throw Exception("Respuesta vacía del servidor")
    }

    private fun <T> parseErrorResponse(response: Response<ApiResponse<T>>): String {
        return try {
            val errorJson = response.errorBody()?.string()
            val errorResponse = Gson().fromJson(errorJson, ApiResponse::class.java)
            errorResponse?.message ?: "Error en el servidor (${response.code()})"
        } catch (e: Exception) {
            "Error en el servidor (${response.code()})"
        }
    }
}
