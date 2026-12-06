package cr.ac.utn.taskmanager.data.remote

import com.google.gson.annotations.SerializedName

data class ApiResponse<T>(
    @SerializedName("data")
    val data: T?,
    @SerializedName("responseCode")
    val responseCode: String?,
    @SerializedName("message")
    val message: String?
) {
    val datas: T? get() = data
}
