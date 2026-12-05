package cr.ac.utn.taskmanager.data.repository

import cr.ac.utn.taskmanager.data.remote.PeopleApiService
import cr.ac.utn.taskmanager.domain.model.Person
import cr.ac.utn.taskmanager.domain.repository.IPeopleRepository

class PeopleRepositoryImpl(
    private val apiService: PeopleApiService
) : IPeopleRepository {

    override suspend fun getPeople(): Result<List<Person>> {
        return try {
            val response = apiService.getPeople()

            if (response.isSuccessful && response.body() != null) {
                val data = response.body()?.datas ?: emptyList()
                Result.success(data)
            } else {
                Result.failure(
                    Exception(response.message() ?: "Error fetching people")
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getPersonById(id: Int): Result<Person?> {
        return try {
            val response = apiService.getPersonById(id)

            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()?.datas)
            } else {
                Result.failure(
                    Exception(response.message() ?: "Error fetching person")
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
