package cr.ac.utn.taskmanager.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cr.ac.utn.taskmanager.TaskManagerApp
import cr.ac.utn.taskmanager.domain.model.Person
import cr.ac.utn.taskmanager.domain.repository.IPeopleRepository
import cr.ac.utn.taskmanager.util.util
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class PeopleViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: IPeopleRepository = (application as TaskManagerApp).peopleRepository

    private val _people = MutableStateFlow<List<Person>>(emptyList())
    val people: StateFlow<List<Person>> = _people.asStateFlow()

    init {
        loadPeople()
    }

    fun loadPeople() {
        viewModelScope.launch {
            val result = repository.getPeople()
            result.onSuccess { personList ->
                if (personList.isNotEmpty()) {
                    _people.value = personList
                } else {
                    loadFallbackPeople()
                }
            }.onFailure {
                loadFallbackPeople()
            }
        }
    }

    private fun loadFallbackPeople() {
        val fallbackNames = util.loadPeopleFromAssets(getApplication())
        if (fallbackNames.isNotEmpty()) {
            _people.value = fallbackNames.mapIndexed { index, name ->
                Person(id = index + 1, name = name)
            }
        }
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(PeopleViewModel::class.java)) {
                return PeopleViewModel(application) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
