package cr.ac.utn.taskmanager.data.remote

import cr.ac.utn.taskmanager.domain.model.Person
import cr.ac.utn.taskmanager.domain.repository.IPeopleRepository
import cr.ac.utn.taskmanager.data.remote.PeopleApiService
import retrofit2.http.GET
import retrofit2.http.Path

interface PeopleApiService {

    @GET("api/people")
    suspend fun getPeople(): retrofit2.Response<ApiResponse<List<Person>>>

    @GET("api/people/{id}")
    suspend fun getPersonById(@Path("id") id: Int): retrofit2.Response<ApiResponse<Person>>
}