package cr.ac.utn.taskmanager.data.repository

import android.util.Log
import com.google.gson.Gson
import cr.ac.utn.taskmanager.data.remote.ApiResponse
import cr.ac.utn.taskmanager.data.remote.TaskApiService
import cr.ac.utn.taskmanager.domain.model.Task
import cr.ac.utn.taskmanager.domain.model.TaskMetrics
import cr.ac.utn.taskmanager.domain.model.TaskStatus
import cr.ac.utn.taskmanager.domain.repository.ITaskRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import retrofit2.Response

class TaskRemoteRepository(
    private val apiService: TaskApiService
) : ITaskRepository {

    private val tag = "TaskManagerAPI"

    override fun getTasks(): Flow<List<Task>> {
        return getTasksByStatus(null)
    }

    override fun getTasksByStatus(
        statusFilter: String?
    ): Flow<List<Task>> = flow {

        val response = apiService.getTasks(statusFilter)

        if (response.isSuccessful) {

            val tasks = response.body()?.datas
                ?: throw Exception(
                    "La API no devolvió datos de tareas"
                )

            emit(tasks)

        } else {
            throw Exception(parseErrorResponse(response))
        }

    }.catch { e ->

        if (e is CancellationException) throw e

        Log.e(
            tag,
            "Error al consultar tareas: ${e.message}",
            e
        )

        emit(emptyList())
    }

    override fun getEligibleParentTasks(): Flow<List<Task>> = flow {

        val response = apiService.getTasks()

        if (response.isSuccessful) {

            val allTasks = response.body()?.datas
                ?: throw Exception(
                    "La API no devolvió tareas disponibles"
                )

            val eligible = allTasks.filter {
                it.status == TaskStatus.PENDING ||
                        it.status == TaskStatus.IN_PROGRESS
            }

            emit(eligible)

        } else {
            throw Exception(parseErrorResponse(response))
        }

    }.catch { e ->

        if (e is CancellationException) throw e

        Log.e(
            tag,
            "Error al consultar tareas padre: ${e.message}",
            e
        )

        emit(emptyList())
    }

    override suspend fun getById(id: Int): Task? {

        return try {

            val response = apiService.getTaskById(id)

            when {

                response.isSuccessful -> {
                    response.body()?.datas
                        ?: throw Exception(
                            "La API no devolvió los datos de la tarea"
                        )
                }

                response.code() == 404 -> {
                    null
                }

                else -> {
                    throw Exception(parseErrorResponse(response))
                }
            }

        } catch (e: Exception) {

            if (e !is CancellationException) {
                Log.e(
                    tag,
                    "Error al buscar tarea $id: ${e.message}",
                    e
                )
            }

            throw e
        }
    }

    override suspend fun addTask(task: Task): Long {

        val response = apiService.createTask(task)

        if (!response.isSuccessful) {
            throw Exception(parseErrorResponse(response))
        }

        val createdTask = response.body()?.datas
            ?: throw Exception(
                "La API respondió, pero no devolvió la tarea creada"
            )

        if (createdTask.id <= 0) {
            throw Exception(
                "La API no devolvió un ID válido"
            )
        }

        if (createdTask.title.trim() != task.title.trim()) {
            throw Exception(
                "El servidor devolvió una tarea distinta a la enviada"
            )
        }

        val verification = apiService.getTaskById(createdTask.id)

        if (!verification.isSuccessful) {
            throw Exception(
                "La API indicó el ID ${createdTask.id}, " +
                        "pero no se pudo verificar su contenido. " +
                        "No vuelvas a guardarla antes de revisar el servidor."
            )
        }

        val verifiedTask = verification.body()?.datas

        if (verifiedTask == null ||
            verifiedTask.id != createdTask.id ||
            verifiedTask.title.trim() != task.title.trim()
        ) {
            throw Exception(
                "El ID ${createdTask.id} corresponde a otra tarea " +
                        "o el servidor todavía no muestra el registro creado. " +
                        "No repitas el guardado sin comprobarlo."
            )
        }

        return createdTask.id.toLong()
    }


    override suspend fun updateTask(task: Task) {

        try {

            val response = apiService.updateTask(
                task.id,
                task
            )

            if (!response.isSuccessful) {
                throw Exception(parseErrorResponse(response))
            }

            Log.d(
                tag,
                "Tarea ${task.id} actualizada correctamente"
            )

        } catch (e: Exception) {

            if (e !is CancellationException) {
                Log.e(
                    tag,
                    "Error al actualizar tarea: ${e.message}",
                    e
                )
            }

            throw e
        }
    }

    override suspend fun deleteTask(id: Int) {

        try {

            val response = apiService.deleteTask(id)

            if (!response.isSuccessful) {
                throw Exception(parseErrorResponse(response))
            }

            Log.d(
                tag,
                "Tarea $id eliminada correctamente"
            )

        } catch (e: Exception) {

            if (e !is CancellationException) {
                Log.e(
                    tag,
                    "Error al eliminar tarea: ${e.message}",
                    e
                )
            }

            throw e
        }
    }

    override suspend fun getTaskMetrics(): TaskMetrics? {

        return try {

            val response = apiService.getTaskMetrics()

            if (response.isSuccessful) {

                response.body()?.datas

            } else {

                Log.e(
                    tag,
                    "Error al consultar métricas: " +
                            parseErrorResponse(response)
                )

                null
            }

        } catch (e: Exception) {

            if (e is CancellationException) throw e

            Log.e(
                tag,
                "Error al consultar estadísticas: ${e.message}",
                e
            )

            null
        }
    }

    private fun <T> parseErrorResponse(
        response: Response<ApiResponse<T>>
    ): String {

        return try {

            val errorJson = response.errorBody()?.string()

            val errorResponse =
                if (!errorJson.isNullOrBlank()) {
                    Gson().fromJson(
                        errorJson,
                        ApiResponse::class.java
                    )
                } else {
                    null
                }

            val responseCode =
                errorResponse?.responseCode ?: "ERROR"

            val message =
                errorResponse?.message
                    ?: response.message()
                    ?: "Error desconocido"

            "HTTP ${response.code()} - $responseCode: $message"

        } catch (e: Exception) {

            "HTTP ${response.code()} - " +
                    response.message().ifBlank {
                        "Error de comunicación con el servidor"
                    }
        }
    }
}
