package cr.ac.utn.taskmanager.data.remote

import com.google.gson.Gson
import retrofit2.Response
import kotlinx.coroutines.CancellationException

internal fun <T> Response<ApiResponse<T>>.requireSuccess() {
    if (isSuccessful) return
    val message = try {
        Gson().fromJson(errorBody()?.string(), ApiResponse::class.java)?.message
    } catch (e: Exception) {
        null
    }
    throw IllegalStateException(message?.takeIf { it.isNotBlank() } ?: "Error HTTP ${code()}")
}

internal fun <T> Response<ApiResponse<T>>.requireData(): T {
    requireSuccess()
    return body()?.data ?: throw IllegalStateException("La API no devolvió datos (${code()})")
}

internal suspend fun <T> apiResult(block: suspend () -> T): Result<T> = try {
    Result.success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Result.failure(e)
}
