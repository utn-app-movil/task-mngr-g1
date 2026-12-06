package cr.ac.utn.taskmanager

import android.app.Application
import cr.ac.utn.taskmanager.data.local.AppDatabase
import cr.ac.utn.taskmanager.data.local.TaskRoomRepository
import cr.ac.utn.taskmanager.data.remote.RetrofitClient
import cr.ac.utn.taskmanager.data.repository.PeopleRepositoryImpl
import cr.ac.utn.taskmanager.data.repository.ProductRepositoryImpl
import cr.ac.utn.taskmanager.data.repository.TaskRemoteRepository
import cr.ac.utn.taskmanager.domain.repository.IPeopleRepository
import cr.ac.utn.taskmanager.domain.repository.IProductRepository
import cr.ac.utn.taskmanager.domain.repository.ITaskRepository

class TaskManagerApp : Application() {

    val database: AppDatabase by lazy {
        AppDatabase.getDatabase(this)
    }

    val taskRoomRepository: ITaskRepository by lazy {
        TaskRoomRepository(database.taskDao())
    }

    val taskRepository: ITaskRepository by lazy {
        TaskRemoteRepository(RetrofitClient.taskApiService)
    }

    val taskRemoteRepository: ITaskRepository by lazy {
        TaskRemoteRepository(RetrofitClient.taskApiService)
    }

    val productRepository: IProductRepository by lazy {
        ProductRepositoryImpl(RetrofitClient.apiService)
    }

    val peopleRepository: IPeopleRepository by lazy {
        PeopleRepositoryImpl(RetrofitClient.peopleApiService)
    }
}
