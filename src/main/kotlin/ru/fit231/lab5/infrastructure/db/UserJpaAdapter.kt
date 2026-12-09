package ru.fit231.lab5.infrastructure.db

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import ru.fit231.lab5.domain.User
import ru.fit231.lab5.domain.UserRepositoryPort

@Entity
@Table(name = "users")
class UserEntity(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,
    @Column(nullable = false, unique = true)
    var email: String = "",
    @Column(nullable = false)
    var firstName: String = "",
    @Column(nullable = false)
    var lastName: String = "",
    @Column(nullable = false)
    var isActive: Boolean = true
) {
    fun toDomain() = User(requireNotNull(id), email, firstName, lastName, isActive)
}

interface UserJpaRepository : JpaRepository<UserEntity, Long> {
    fun findAllByOrderByIdAsc(): List<UserEntity>
    fun findByEmail(email: String): UserEntity?
}

@Repository
class UserJpaAdapter(private val repository: UserJpaRepository) : UserRepositoryPort {
    override fun findAll(): List<User> =
        repository.findAllByOrderByIdAsc()
            .map { it.toDomain() }

    override fun findById(id: Long) = repository.findById(id).orElse(null)?.toDomain()

    override fun findByEmail(email: String) = repository.findByEmail(email)?.toDomain()

    override fun create(user: User): User =
        repository.save(UserEntity(email = user.email, firstName = user.firstName, lastName = user.lastName, isActive = user.isActive)).toDomain()

    @Transactional
    override fun update(user: User): User? {
        val entity = repository.findById(user.id).orElse(null) ?: return null
        entity.email = user.email
        entity.firstName = user.firstName
        entity.lastName = user.lastName
        entity.isActive = user.isActive
        return entity.toDomain()
    }

    @Transactional
    override fun delete(id: Long): Boolean {
        val entity = repository.findById(id).orElse(null) ?: return false
        repository.delete(entity)
        return true
    }
}
