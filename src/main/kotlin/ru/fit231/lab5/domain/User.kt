package ru.fit231.lab5.domain

data class User(
    val id: Long,
    val email: String,
    val firstName: String,
    val lastName: String,
    val isActive: Boolean
)

interface UserRepositoryPort {
    fun findAll(): List<User>
    fun findById(id: Long): User?
    fun findByEmail(email: String): User?
    fun create(user: User): User
    fun update(user: User): User?
    fun delete(id: Long): Boolean
}
