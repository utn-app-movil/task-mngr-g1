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
import java.io.IOException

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
            return try {
                val response = apiService.createTask(task)
                if (response.isSuccessful && response.body() != null) {
                    val created = response.body()?.data
                    created?.id?.toLong() ?: 1L
                } else {
                    val errorMsg = parseErrorResponse(response)
                    throw Exception(errorMsg)
                }
            } catch (e: IOException) {
                throw Exception("[NETWORK_ERROR] Error de conexión a red: ${e.localizedMessage ?: "Verifique su conexión a internet"}")
            } catch (e: Exception) {
                throw e
            }
        }

        override suspend fun updateTask(task: Task) {
                try {
                    val response = apiService.updateTask(task.id, task)
                    if (!response.isSuccessful) {
                        val errorMsg = parseErrorResponse(response)
                        throw Exception(errorMsg)
                    }
                } catch (e: IOException) {
                    throw Exception("[NETWORK_ERROR] Error de conexión a red: ${e.localizedMessage ?: "Verifique su conexión a internet"}")
                } catch (e: Exception) {
                    throw e
                }
            }

            override suspend fun deleteTask(id: Int) {
                    try {
                        val response = apiService.deleteTask(id)
                        if (!response.isSuccessful) {
                            val errorMsg = parseErrorResponse(response)
                            throw Exception(errorMsg)
                        }
                    } catch (e: IOException) {
                        throw Exception("[NETWORK_ERROR] Error de conexión a red: ${e.localizedMessage ?: "Verifique su conexión a internet"}")
                    } catch (e: Exception) {
                        throw e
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
                        if (errorResponse != null) {
                            val code = errorResponse.responseCode ?: "ERROR_${response.code()}"
                            val msg = errorResponse.message ?: "Error desconocido"
                            "[$code] $msg"
                        } else {
                            "[SERVER_ERROR_${response.code()}] Error en el servidor"
                        }
                    } catch (e: Exception) {
                        "[PARSE_ERROR] Error en el servidor (${response.code()})"
                    }
                }
            }