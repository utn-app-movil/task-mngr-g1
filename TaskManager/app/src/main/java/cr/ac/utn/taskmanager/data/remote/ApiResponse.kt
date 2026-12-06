package cr.ac.utn.taskmanager.data.remote

data class ApiResponse<T>(
    val data: T?,
    val datas: T? = null,
    val responseCode: String?,
    val message: String?
) {
    val resultData: T?
        get() = data ?: datas
}
