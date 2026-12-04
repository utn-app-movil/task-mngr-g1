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

    @GET("")
    suspend fun getTasks(@Query("status") status: String? = null): Response<ApiResponse<List<Task>>>

    @GET("")
    suspend fun getTaskById(@Path("id") id: Int): Response<ApiResponse<Task>>


    @POST("")
    suspend fun createTask(@Body task: Task): Response<ApiResponse<Task>>

    @PUT("")
    suspend fun updateTask(
        @Path("id") id: Int,
        @Body task: Task
    ): Response<ApiResponse<Task>>

    @DELETE("")
    suspend fun deleteTask(@Path("id") id: Int): Response<ApiResponse<Any>>

    @GET("")
    suspend fun getTaskMetrics(): Response<ApiResponse<TaskMetrics>>
}
