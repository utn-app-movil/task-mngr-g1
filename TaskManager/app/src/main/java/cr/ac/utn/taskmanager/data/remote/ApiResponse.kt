package cr.ac.utn.taskmanager.data.remote

import com.google.gson.Gson
import com.google.gson.JsonParseException
import retrofit2.Response
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

data class ApiResponse<T>(
    val data: T?,
    val responseCode: String?,
    val message: String?
)

/** Extrae el "message" del cuerpo de error (400, 404, 409...). */
fun Response<*>.parseApiError(): String {
    val fallback = "Error en el servidor (${code()})"
    return try {
        val json = errorBody()?.string()
        if (json.isNullOrBlank()) fallback
        else Gson().fromJson(json, ApiResponse::class.java)?.message
            ?.takeIf { it.isNotBlank() } ?: fallback
    } catch (e: Exception) {
        fallback
    }
}

/** Mensajes amigables para fallos de red. */
fun Throwable.toUserMessage(): String = when (this) {
    is UnknownHostException, is ConnectException ->
        "Sin conexión con el servidor. Verifique su internet."
    is SocketTimeoutException ->
        "El servidor tardó demasiado en responder. Intente de nuevo."
    is JsonParseException -> "Respuesta inválida del servidor."
    else -> message ?: "Error inesperado"
}