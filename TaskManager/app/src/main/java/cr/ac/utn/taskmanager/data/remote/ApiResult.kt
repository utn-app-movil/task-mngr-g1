package cr.ac.utn.taskmanager.data.remote

import com.google.gson.Gson
import retrofit2.Response

fun <T> getResponseData(response: Response<ApiResponse<T>>): T {
    if (!response.isSuccessful) {
        throw Exception(getErrorMessage(response))
    }
    return response.body()?.data ?: throw Exception("Empty server response")
}

fun <T> getErrorMessage(response: Response<ApiResponse<T>>): String {
    return try {
        val error = Gson().fromJson(response.errorBody()?.string(), ApiResponse::class.java)
        error?.message ?: "Server error (${response.code()})"
    } catch (e: Exception) {
        "Server error (${response.code()})"
    }
}
