package de.stefandrexler.bauwonggame.repo

import de.stefandrexler.bauwonggame.model.Person
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Spielerliste. Änderungen werden von [AppStorage] automatisch gespeichert. */
object PeopleRepository {
    private val _people = MutableStateFlow<List<Person>>(emptyList())
    val people: StateFlow<List<Person>> = _people.asStateFlow()

    fun getAll(): List<Person> = _people.value

    fun replaceAll(people: List<Person>) {
        _people.value = people.toList()
    }

    fun add(person: Person) {
        _people.update { it + person }
    }

    fun remove(person: Person) {
        _people.update { it - person }
    }

    fun update(old: Person, new: Person) {
        _people.update { list ->
            val index = list.indexOf(old)
            if (index < 0) list else list.toMutableList().also { it[index] = new }
        }
    }

    fun move(fromIndex: Int, toIndex: Int) {
        _people.update { list ->
            if (fromIndex !in list.indices || toIndex !in list.indices) list
            else list.toMutableList().also { it.add(toIndex, it.removeAt(fromIndex)) }
        }
    }

    fun swap(index1: Int, index2: Int) {
        _people.update { list ->
            if (index1 !in list.indices || index2 !in list.indices) list
            else list.toMutableList().also {
                it[index1] = list[index2]
                it[index2] = list[index1]
            }
        }
    }

    fun random(): Person? = _people.value.randomOrNull()
}
