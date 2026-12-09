package ru.fit231.lab5.web

import com.jayway.jsonpath.JsonPath
import jakarta.persistence.EntityManager
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActions
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.*
import org.springframework.transaction.annotation.Transactional
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.postgresql.PostgreSQLContainer

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@Testcontainers
class RestaurantIntegrationTest {
    companion object {
        @JvmField
        @Container
        @ServiceConnection
        val postgres = PostgreSQLContainer("postgres:17-alpine")
    }

    @Autowired
    private lateinit var mvc: MockMvc

    @Autowired
    private lateinit var entityManager: EntityManager

    @Test
    fun `список без ресторанов пуст`() {
        mvc.perform(get("/api/v1/restaurants"))
            .andExpect(status().isOk)
            .andExpect(content().json("[]"))
    }

    @Test
    fun `список содержит созданный ресторан`() {
        val id = createRestaurant()
        mvc.perform(get("/api/v1/restaurants"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$[0].id").value(id))
            .andExpect(jsonPath("$[0].name").value("Бегемаг"))
    }

    @Test
    fun `ресторан доступен по id после создания`() {
        val id = createRestaurant()
        mvc.perform(get("/api/v1/restaurants/{id}", id))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.id").value(id))
            .andExpect(jsonPath("$.address").value("ул Красная 3"))
    }

    @Test
    fun `несуществующий ресторан возвращает 404 без стека`() {
        notFound(getRestaurant(999999))
            .andExpect(jsonPath("$.trace").doesNotExist())
    }

    @Test
    fun `создание без названия и адреса возвращает ошибки обоих полей`() {
        mvc.perform(post("/api/v1/restaurants").contentType(APPLICATION_JSON).content("""{"name":" "}"""))
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.errors.name").isString)
            .andExpect(jsonPath("$.errors.address").isString)
    }

    @Test
    fun `повторное имя ресторана возвращает конфликт`() {
        createRestaurant()
        mvc.perform(post("/api/v1/restaurants").contentType(APPLICATION_JSON).content(restaurantJson()))
            .andExpect(status().isConflict)
            .andExpect(jsonPath("$.status").value(409))
            .andExpect(jsonPath("$.message").isString)
    }

    @Test
    fun `обновление сохраняет новый адрес`() {
        val id = createRestaurant()
        mvc.perform(put("/api/v1/restaurants/{id}", id).contentType(APPLICATION_JSON)
            .content(restaurantJson(address = "ул Мира 7")))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.id").value(id))
            .andExpect(jsonPath("$.address").value("ул Мира 7"))
        getRestaurant(id).andExpect(status().isOk).andExpect(jsonPath("$.address").value("ул Мира 7"))
    }

    @Test
    fun `обновление с пустым адресом возвращает ошибку поля`() {
        val id = createRestaurant()
        mvc.perform(put("/api/v1/restaurants/{id}", id).contentType(APPLICATION_JSON)
            .content(restaurantJson(address = "")))
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.errors.address").isString)
    }

    @Test
    fun `обновление отсутствующего ресторана возвращает 404`() {
        notFound(mvc.perform(put("/api/v1/restaurants/{id}", 999999)
            .contentType(APPLICATION_JSON).content(restaurantJson())))
    }

    @Test
    fun `удаление возвращает пустое тело и убирает ресторан`() {
        val id = createRestaurant()
        mvc.perform(delete("/api/v1/restaurants/{id}", id))
            .andExpect(status().isNoContent)
            .andExpect(content().string(""))
        notFound(getRestaurant(id))
    }

    @Test
    fun `удаление отсутствующего ресторана возвращает 404`() {
        notFound(mvc.perform(delete("/api/v1/restaurants/{id}", 999999)))
    }

    @Test
    fun `добавленное блюдо появляется в меню своего ресторана`() {
        val restaurantId = createRestaurant()
        mvc.perform(get("/api/v1/restaurants/{id}/dishes", restaurantId))
            .andExpect(status().isOk)
            .andExpect(content().json("[]"))

        addDish(restaurantId, 120)
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.restaurantId").value(restaurantId))
            .andExpect(jsonPath("$.name").value("Морс"))

        entityManager.flush()
        entityManager.clear()
        mvc.perform(get("/api/v1/restaurants/{id}/dishes", restaurantId))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$[0].name").value("Морс"))
            .andExpect(jsonPath("$[0].restaurantId").value(restaurantId))
    }

    @Test
    fun `меню отсутствующего ресторана возвращает 404`() {
        notFound(mvc.perform(get("/api/v1/restaurants/{id}/dishes", 999999)))
    }

    @Test
    fun `добавление блюда с нулевой ценой возвращает ошибку поля`() {
        addDish(createRestaurant(), 0)
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.errors.price").isString)
    }

    @Test
    fun `нельзя добавить блюдо в отсутствующий ресторан`() {
        notFound(addDish(999999, 120))
    }

    private fun createRestaurant(): Int {
        val body = mvc.perform(post("/api/v1/restaurants").contentType(APPLICATION_JSON).content(restaurantJson()))
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.id").isNumber)
            .andExpect(jsonPath("$.name").value("Бегемаг"))
            .andReturn().response.getContentAsString(Charsets.UTF_8)
        return JsonPath.read(body, "$.id")
    }

    private fun restaurantJson(address: String = "ул Красная 3") =
        """{"name":"Бегемаг","address":"$address"}"""

    private fun getRestaurant(id: Int) = mvc.perform(get("/api/v1/restaurants/{id}", id))

    private fun addDish(restaurantId: Int, price: Int) =
        mvc.perform(post("/api/v1/restaurants/{id}/dishes", restaurantId).contentType(APPLICATION_JSON)
            .content("""{"name":"Морс","description":"Клюквенный","price":$price,"isAvailable":true}"""))

    private fun notFound(result: ResultActions) = result.andExpect(status().isNotFound)
        .andExpect(jsonPath("$.status").value(404))
        .andExpect(jsonPath("$.message").isString)
        .andExpect(jsonPath("$.timestamp").isString)
}
