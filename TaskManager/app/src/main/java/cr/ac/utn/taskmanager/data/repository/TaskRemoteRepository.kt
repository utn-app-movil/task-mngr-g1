package cr.ac.utn.taskmanager.data.repository

import com.google.gson.Gson
import cr.ac.utn.taskmanager.data.remote.ApiResponse
import cr.ac.utn.taskmanager.data.remote.TaskApiService
import cr.ac.utn.taskmanager.domain.model.Task
import cr.ac.utn.taskmanager.domain.model.TaskMetrics
import cr.ac.utn.taskmanager.domain.model.TaskStatus
import cr.ac.utn.taskmanager.domain.repository.ITaskRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import retrofit2.Response

class TaskRemoteRepository(
    private val apiService: TaskApiService
) : ITaskRepository {

    override fun getTasks(): Flow<List<Task>> = getTasksByStatus(null)

    override fun getTasksByStatus(statusFilter: String?): Flow<List<Task>> = flow {
        try {
            val response = apiService.getTasks(statusFilter)
            if (response.isSuccessful && response.body() != null) {
                emit(response.body()?.data ?: emptyList())
            } else {
                emit(emptyList())
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emit(emptyList())
        }
    }

    override fun getEligibleParentTasks(): Flow<List<Task>> = flow {
        try {
            val response = apiService.getTasks()
            if (response.isSuccessful && response.body() != null) {
                val allTasks = response.body()?.data ?: emptyList()
                val eligible = allTasks.filter {
                    (it.parentTaskId == null || it.parentTaskId == 0) &&
                            (it.status == TaskStatus.PENDING || it.status == TaskStatus.IN_PROGRESS)
                }
                emit(eligible)
            } else {
                emit(emptyList())
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emit(emptyList())
        }
    }

    override suspend fun getById(id: Int): Task? {
        return try {
            val response = apiService.getTaskById(id)
            if (response.isSuccessful) {
                response.body()?.data
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
    }

    override suspend fun addTask(task: Task): Long {
        val response = apiService.createTask(task)
        if (response.isSuccessful && response.body() != null) {
            val created = response.body()?.data
            return created?.id?.toLong() ?: throw Exception("Empty server response")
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
        return try {
            val response = apiService.getTaskMetrics()
            if (response.isSuccessful) {
                response.body()?.data
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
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
