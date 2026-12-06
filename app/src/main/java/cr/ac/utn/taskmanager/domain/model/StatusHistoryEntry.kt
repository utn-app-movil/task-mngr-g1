package cr.ac.utn.taskmanager.domain.model

data class StatusHistoryEntry(
    val status: TaskStatus,
    val dateTime: String
)
