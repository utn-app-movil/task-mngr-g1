
package cr.ac.utn.taskmanager.data.remote

import com.google.gson.annotations.SerializedName

data class ApiResponse<T>(
    @SerializedName(value = "data", alternate = ["datas"])
    val data: T?,
    val responseCode: String?,
    val message: String?
) {
    val datas: T?
        get() = data
}
