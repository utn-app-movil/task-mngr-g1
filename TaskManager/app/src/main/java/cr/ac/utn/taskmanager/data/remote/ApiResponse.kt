package cr.ac.utn.taskmanager.data.remote

data class ApiResponse<T>(
    val datas: T?,
    val responseCode: String?,
    val message: String?
)
