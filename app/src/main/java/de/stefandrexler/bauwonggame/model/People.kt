package de.stefandrexler.bauwonggame.model

enum class Gender {
    MALE, FEMALE
}

data class Person(
    val name: String,
    val gender: Gender = Gender.MALE
)

