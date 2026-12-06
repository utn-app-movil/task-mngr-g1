package cr.ac.utn.taskmanager.domain.model

data class TaskMetrics(
    val totalTasks: Int = 0,
    val pendingCount: Int = 0,
    val inProgressCount: Int = 0,
    val completedCount: Int = 0,
    val cancelledCount: Int = 0
)
