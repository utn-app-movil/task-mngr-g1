package cr.ac.utn.taskmanager.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cr.ac.utn.taskmanager.TaskManagerApp
import cr.ac.utn.taskmanager.domain.model.Person
import cr.ac.utn.taskmanager.domain.repository.IPeopleRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class PeopleViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: IPeopleRepository =
        (application as TaskManagerApp).peopleRepository

    private val _people = MutableStateFlow<List<Person>>(emptyList())
    val people: StateFlow<List<Person>> = _people.asStateFlow()

    private val _peopleError = MutableStateFlow<String?>(null)
    val peopleError: StateFlow<String?> = _peopleError.asStateFlow()

    init {
        loadPeople()
    }

    fun loadPeople() {
        viewModelScope.launch {

            val result = repository.getPeople()

            result.onSuccess { personList ->

                _people.value = personList

                if (personList.isEmpty()) {
                    _peopleError.value =
                        "La API no devolvió personas"
                } else {
                    _peopleError.value = null
                }
            }

            result.onFailure { exception ->

                _people.value = emptyList()

                _peopleError.value =
                    exception.message
                        ?: "Error al consultar las personas"

                Log.e(
                    "PeopleViewModel",
                    "Error al obtener personas desde la API",
                    exception
                )
            }
        }
    }

    class Factory(
        private val application: Application
    ) : ViewModelProvider.Factory {

        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(
            modelClass: Class<T>
        ): T {

            if (
                modelClass.isAssignableFrom(
                    PeopleViewModel::class.java
                )
            ) {
                return PeopleViewModel(application) as T
            }

            throw IllegalArgumentException(
                "Unknown ViewModel class"
            )
        }
    }
}
