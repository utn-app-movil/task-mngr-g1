package cr.ac.utn.taskmanager.domain.repository

import cr.ac.utn.taskmanager.domain.model.Person

interface IPeopleRepository {
    suspend fun getPeople(): Result<List<Person>>
    suspend fun getPersonById(id: Int): Result<Person?>
}

