package cr.ac.utn.taskmanager.data.repository

import cr.ac.utn.taskmanager.domain.model.Person
import cr.ac.utn.taskmanager.domain.repository.IPeopleRepository

import cr.ac.utn.taskmanager.data.remote.getErrorMessage
import kotlinx.coroutines.CancellationException
import cr.ac.utn.taskmanager.data.remote.PeopleApiService

class PeopleRepositoryImpl(
    private val apiService: PeopleApiService
) : IPeopleRepository {

    override suspend fun getPeople(): Result<List<Person>> {
        return try {
            val response = apiService.getPeople()
            if (response.isSuccessful && response.body()?.data != null) {
                val data = response.body()?.data ?: emptyList()
                Result.success(data)
            } else {
                Result.failure(Exception(getErrorMessage(response)))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getPersonById(id: Int): Result<Person?> {
        return try {
            val response = apiService.getPersonById(id)
            if (response.isSuccessful && response.body()?.data != null) {
                Result.success(response.body()?.data)
            } else {
                Result.failure(Exception(getErrorMessage(response)))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
