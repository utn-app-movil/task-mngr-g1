package cr.ac.utn.taskmanager.data.remote

import cr.ac.utn.taskmanager.domain.model.Person
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path

interface PeopleApiService {
    // Confirm these catalog routes against the deployed Swagger contract.
    @GET("api/people")
    suspend fun getPeople(): Response<ApiResponse<List<Person>>>

    @GET("api/people/{id}")
    suspend fun getPersonById(@Path("id") id: Int): Response<ApiResponse<Person>>
}
