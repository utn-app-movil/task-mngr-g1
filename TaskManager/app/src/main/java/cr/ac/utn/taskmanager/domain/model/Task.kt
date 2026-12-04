package cr.ac.utn.taskmanager.domain.model

import java.time.LocalDate
import java.time.LocalDateTime

data class Task(
    val id: Int = 0,
    val title: String,
    val description: String,
    val dueDate: LocalDate,
    val creationDate: LocalDate = LocalDate.now(),
    val status: TaskStatus = TaskStatus.PENDING,
    val assignedTo: String,
    val priority: TaskPriority,
    val notes: String,
    val parentTaskId: Int? = null,
    val cancellationReason: String? = null,
    val statusChangeDateTime: LocalDateTime? = null,
    val productId: Int? = null,
    val productNombre: String? = null,
    val statusHistory: List<StatusHistoryEntry>? = emptyList()
)
