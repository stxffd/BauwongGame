package de.stefandrexler.bauwonggame.repo

import de.stefandrexler.bauwonggame.model.Person

object PeopleRepository {
    private val people = mutableListOf<Person>()

    fun getAll(): List<Person> = people.toList()

    fun add(person: Person) {
        people.add(person)
    }

    fun remove(person: Person) {
        people.remove(person)
    }

    fun update(old: Person, new: Person) {
        val index = people.indexOf(old)
        if (index >= 0) {
            people[index] = new
        }
    }

    fun move(fromIndex: Int, toIndex: Int) {
        if (fromIndex in people.indices && toIndex in people.indices) {
            val person = people.removeAt(fromIndex)
            people.add(toIndex, person)
        }
    }

    fun swap(index1: Int, index2: Int) {
        if (index1 in people.indices && index2 in people.indices) {
            val temp = people[index1]
            people[index1] = people[index2]
            people[index2] = temp
        }
    }

    fun random(): Person? = people.randomOrNull()
}
