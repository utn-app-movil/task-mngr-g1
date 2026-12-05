package cr.ac.utn.taskmanager

import com.google.gson.JsonParser
import cr.ac.utn.taskmanager.data.remote.RetrofitClient
import cr.ac.utn.taskmanager.data.remote.TaskApiService
import cr.ac.utn.taskmanager.data.repository.TaskRemoteRepository
import cr.ac.utn.taskmanager.domain.model.Task
import cr.ac.utn.taskmanager.domain.model.TaskPriority
import cr.ac.utn.taskmanager.domain.model.TaskStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.*
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.time.LocalDate

class TaskRemoteRepositoryTest {
    private val taskJson = """{"id":7,"title":"Test task","description":"Test description",
        "dueDate":"2027-06-15","creationDate":"2026-12-05","status":"PENDING",
        "assignedTo":"Test Person","priority":"HIGH","notes":"",
        "statusChangeDateTime":"2026-12-05T10:30:00","parentTaskId":null,"productId":null}"""

    private fun repository(code: Int, body: String, checkRequest: (Request) -> Unit = {}): TaskRemoteRepository {
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            checkRequest(chain.request())
            Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
                .code(code).message("Test response").body(body.toResponseBody()).build()
        }.build()
        val service = Retrofit.Builder().baseUrl("https://test.invalid/").client(client)
            .addConverterFactory(GsonConverterFactory.create(RetrofitClient.gson)).build()
            .create(TaskApiService::class.java)
        return TaskRemoteRepository(service)
    }

    @Test
    fun readsDataEnvelopeAndSendsStatusFilter() = runBlocking {
        val repo = repository(200, """{"data":[$taskJson],"responseCode":"TASKS_FOUND"}""") {
            assertEquals("/api/tasks", it.url.encodedPath)
            assertEquals("PENDING", it.url.queryParameter("status"))
        }
        val task = repo.getTasksByStatus("PENDING").first().single()
        assertEquals(7, task.id)
        assertEquals(LocalDate.of(2027, 6, 15), task.dueDate)
        assertEquals(10, task.statusChangeDateTime?.hour)
    }

    @Test
    fun sendsEnteredValuesAndNullsWhenUpdating() = runBlocking {
        val repo = repository(200, """{"data":$taskJson}""") {
            assertEquals("PUT", it.method)
            assertEquals("/api/tasks/7", it.url.encodedPath)
            val buffer = Buffer()
            it.body!!.writeTo(buffer)
            val json = JsonParser.parseString(buffer.readUtf8()).asJsonObject
            assertEquals("Entered title", json["title"].asString)
            assertEquals("2027-06-15", json["dueDate"].asString)
            assertEquals("IN_PROGRESS", json["status"].asString)
            assertEquals("MEDIUM", json["priority"].asString)
            assertEquals("Test Person", json["assignedTo"].asString)
            assertTrue(json["parentTaskId"].isJsonNull)
            assertTrue(json["productId"].isJsonNull)
        }
        repo.updateTask(Task(7, "Entered title", "Description", LocalDate.of(2027, 6, 15),
            status = TaskStatus.IN_PROGRESS, assignedTo = "Test Person", priority = TaskPriority.MEDIUM, notes = ""))
    }

    @Test
    fun returnsRealCreatedIdAndUsesDeleteEndpoint() = runBlocking {
        val task = RetrofitClient.gson.fromJson(taskJson, Task::class.java)
        val createdId = repository(201, """{"data":$taskJson}""") {
            assertEquals("POST", it.method)
            assertEquals("/api/tasks", it.url.encodedPath)
        }.addTask(task.copy(id = 0))
        assertEquals(7L, createdId)
        repository(200, """{"data":true}""") {
            assertEquals("DELETE", it.method)
            assertEquals("/api/tasks/7", it.url.encodedPath)
        }.deleteTask(7)
    }

    @Test
    fun showsApiValidationMessage() = runBlocking {
        try {
            repository(409, """{"data":null,"responseCode":"TASK_HAS_SUBTASKS","message":"Task has subtasks"}""").deleteTask(7)
            fail("Expected API validation error")
        } catch (e: Exception) {
            assertEquals("Task has subtasks", e.message)
        }
    }

    @Test
    fun distinguishesMissingTaskFromNetworkFailure() = runBlocking {
        assertNull(repository(404, """{"data":null,"responseCode":"TASK_NOT_FOUND"}""").getById(7))
        try {
            repository(200, "") { throw IOException("No connection") }.getById(7)
            fail("Expected connection error")
        } catch (e: IOException) {
            assertEquals("No connection", e.message)
        }
    }

    @Test
    fun doesNotReportServerFailureAsEmptyList() = runBlocking {
        try {
            repository(503, "Service unavailable").getTasks().first()
            fail("Expected server error")
        } catch (e: Exception) {
            assertEquals("Server error (503)", e.message)
        }
    }

    @Test
    fun readsMetricsFromDedicatedEndpoint() = runBlocking {
        val metrics = repository(200, """{"data":{"totalTasks":4,"pendingCount":1,"inProgressCount":1,"completedCount":1,"cancelledCount":1}}""") {
            assertEquals("/api/tasks/metrics", it.url.encodedPath)
        }.getTaskMetrics()
        assertEquals(4, metrics.totalTasks)
        assertEquals(1, metrics.completedCount)
    }
}
