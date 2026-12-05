package cr.ac.utn.taskmanager.data.remote

import com.google.gson.annotations.SerializedName

data class ApiResponse<T>(
    @SerializedName("datas") private val _datas: T? = null,
    @SerializedName("data") private val _data: T? = null,
    @SerializedName("responseCode") val responseCode: String? = null,
    @SerializedName("message") val message: String? = null
) {
    val datas: T?
        get() = _datas ?: _data
}
