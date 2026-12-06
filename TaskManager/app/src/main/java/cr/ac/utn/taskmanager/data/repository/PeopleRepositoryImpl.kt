package cr.ac.utn.taskmanager.data.repository

import cr.ac.utn.taskmanager.data.remote.PeopleApiService
import cr.ac.utn.taskmanager.data.remote.apiResult
import cr.ac.utn.taskmanager.data.remote.requireData
import cr.ac.utn.taskmanager.domain.model.Person
import cr.ac.utn.taskmanager.domain.repository.IPeopleRepository

class PeopleRepositoryImpl(private val apiService: PeopleApiService) : IPeopleRepository {
    override suspend fun getPeople(): Result<List<Person>> = apiResult {
        apiService.getPeople().requireData()
    }

    override suspend fun getPersonById(id: Int): Result<Person?> = apiResult {
        val response = apiService.getPersonById(id)
        if (response.code() == 404) null else response.requireData()
    }
}
