package cr.ac.utn.taskmanager

import com.google.gson.GsonBuilder
import com.google.gson.reflect.TypeToken
import cr.ac.utn.taskmanager.data.remote.ApiResponse
import cr.ac.utn.taskmanager.data.remote.LocalDateAdapter
import cr.ac.utn.taskmanager.data.remote.LocalDateTimeAdapter
import cr.ac.utn.taskmanager.data.remote.requireData
import cr.ac.utn.taskmanager.data.remote.requireSuccess
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import retrofit2.Response
import java.time.LocalDate
import java.time.LocalDateTime

class ApiContractTest {
    private val gson = GsonBuilder()
        .registerTypeAdapter(LocalDate::class.java, LocalDateAdapter())
        .registerTypeAdapter(LocalDateTime::class.java, LocalDateTimeAdapter())
        .create()

    @Test fun datesUseIsoFormat() {
        val date = LocalDate.of(2026, 12, 5)
        val dateTime = date.atTime(14, 30, 0)
        assertEquals("\"2026-12-05\"", gson.toJson(date, LocalDate::class.java))
        assertEquals("\"2026-12-05T14:30:00\"", gson.toJson(dateTime, LocalDateTime::class.java))
        assertEquals(date, gson.fromJson("\"2026-12-05\"", LocalDate::class.java))
        assertEquals(dateTime, gson.fromJson("\"2026-12-05T14:30:00\"", LocalDateTime::class.java))
    }

    @Test fun envelopeUsesData() {
        val type = object : TypeToken<ApiResponse<List<String>>>() {}.type
        val envelope = gson.fromJson<ApiResponse<List<String>>>(
            """{"data":["PENDING"],"responseCode":"OK","message":"OK"}""", type
        )
        assertEquals(listOf("PENDING"), envelope.data)
    }

    @Test fun missingPayloadIsNotSuccess() {
        val response = Response.success(ApiResponse<String>(null, "OK", null))
        assertThrows(IllegalStateException::class.java) { response.requireData() }
    }

    @Test fun conflictPreservesServerMessage() {
        val errorBody = """{"data":null,"responseCode":"TASK_IMMUTABLE","message":"Tarea inmutable"}"""
            .toResponseBody("application/json".toMediaType())
        val response = Response.error<ApiResponse<Any>>(409, errorBody)
        val error = assertThrows(IllegalStateException::class.java) { response.requireSuccess() }
        assertEquals("Tarea inmutable", error.message)
    }
}
