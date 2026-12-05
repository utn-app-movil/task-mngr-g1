package cr.ac.utn.taskmanager.data.remote

import com.google.gson.annotations.SerializedName

data class ApiResponse<T>(
    @SerializedName("data")
    val datas: T?,
    val responseCode: String?,
    val message: String?
)
