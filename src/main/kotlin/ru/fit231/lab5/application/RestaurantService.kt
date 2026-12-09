package ru.fit231.lab5.application

import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import ru.fit231.lab5.domain.Restaurant
import ru.fit231.lab5.domain.RestaurantRepositoryPort

@Service
class RestaurantService(private val repository: RestaurantRepositoryPort) {
    private val logger = LoggerFactory.getLogger(javaClass)

    fun list() = repository.findAll()

    fun find(id: Long) = repository.findById(id) ?: throw NotFoundException("Restaurant", id)

    fun create(restaurant: Restaurant): Restaurant {
        requireAvailableName(restaurant)
        val saved = repository.create(restaurant)
        logger.atInfo().addKeyValue("event", "restaurant_created").addKeyValue("id", saved.id).log("Restaurant created")
        return saved
    }

    fun update(id: Long, restaurant: Restaurant): Restaurant {
        find(id)
        val updated = restaurant.copy(id = id)
        requireAvailableName(updated)
        return repository.update(updated) ?: throw NotFoundException("Restaurant", id)
    }

    fun delete(id: Long) {
        if (!repository.delete(id)) throw NotFoundException("Restaurant", id)
        logger.atInfo().addKeyValue("event", "restaurant_deleted").addKeyValue("id", id).log("Restaurant deleted")
    }

    fun menu(id: Long) = repository.findMenu(id) ?: throw NotFoundException("Restaurant", id)

    private fun requireAvailableName(restaurant: Restaurant) {
        val existing = repository.findByName(restaurant.name)
        if (existing != null && existing.id != restaurant.id) {
            throw AlreadyExistsException("Restaurant with this name already exists")
        }
    }
}
