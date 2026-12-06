package cr.ac.utn.taskmanager.data.remote

import cr.ac.utn.taskmanager.domain.model.Task
import cr.ac.utn.taskmanager.domain.model.TaskMetrics
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface TaskApiService {

    // Catalog routes require confirmation against the deployed Swagger contract.
    @GET("api/tasks/statuses")
    suspend fun getStatuses(): Response<ApiResponse<List<String>>>

    @GET("api/tasks/priorities")
    suspend fun getPriorities(): Response<ApiResponse<List<String>>>


    @GET("api/tasks")
    suspend fun getTasks(@Query("status") status: String? = null): Response<ApiResponse<List<Task>>>

    @GET("api/tasks/{id}")
    suspend fun getTaskById(@Path("id") id: Int): Response<ApiResponse<Task>>


    @POST("api/tasks")
    suspend fun createTask(@Body task: Task): Response<ApiResponse<Task>>

    @PUT("api/tasks/{id}")
    suspend fun updateTask(
        @Path("id") id: Int,
        @Body task: Task
    ): Response<ApiResponse<Task>>

    @DELETE("api/tasks/{id}")
    suspend fun deleteTask(@Path("id") id: Int): Response<ApiResponse<Any>>

    @GET("api/tasks/metrics")
    suspend fun getTaskMetrics(): Response<ApiResponse<TaskMetrics>>
}
