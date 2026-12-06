package cr.ac.utn.taskmanager.data.local

import cr.ac.utn.taskmanager.domain.model.Task
import cr.ac.utn.taskmanager.domain.model.TaskMetrics
import cr.ac.utn.taskmanager.domain.repository.ITaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class TaskRoomRepository(private val taskDao: TaskDao) : ITaskRepository {

    override fun getTasks(): Flow<List<Task>> {
        return taskDao.getAllTasks().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun getTasksByStatus(statusFilter: String?): Flow<List<Task>> {
        return taskDao.getAllTasks().map { entities ->
            val tasks = entities.map { it.toDomain() }
            if (statusFilter.isNullOrBlank() || statusFilter == "TODAS") {
                tasks
            } else {
                tasks.filter { it.status.name.equals(statusFilter, ignoreCase = true) }
            }
        }
    }

    override fun getEligibleParentTasks(): Flow<List<Task>> {
        return taskDao.getEligibleParentTasks().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun getById(id: Int): Task? {
        return taskDao.getTaskById(id)?.toDomain()
    }

    override suspend fun addTask(task: Task): Long {
        return taskDao.insertTask(task.toEntity())
    }

    override suspend fun updateTask(task: Task) {
        taskDao.updateTask(task.toEntity())
    }

    override suspend fun deleteTask(id: Int) {
        taskDao.deleteTaskById(id)
    }

    override suspend fun getTaskMetrics(): TaskMetrics? {
        return null
    }
}
