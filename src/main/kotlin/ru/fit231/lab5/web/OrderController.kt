package ru.fit231.lab5.web

import jakarta.validation.Valid
import jakarta.validation.constraints.NotEmpty
import jakarta.validation.constraints.NotNull
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*
import org.springframework.validation.annotation.Validated
import jakarta.validation.constraints.Positive
import ru.fit231.lab5.application.OrderService
import ru.fit231.lab5.domain.Order
import ru.fit231.lab5.domain.OrderStatus
import java.time.OffsetDateTime
import java.time.ZoneOffset

data class OrderCreateRequest(
    @field:NotNull @field:Positive val userId: Long?,
    @field:NotEmpty val dishIds: Set<Long?>?
)

data class OrderStatusRequest(@field:NotNull val status: OrderStatus?)

data class OrderResponse(
    val id: Long,
    val userId: Long,
    val status: OrderStatus,
    val createdAt: OffsetDateTime,
    val dishes: List<DishResponse>
)

private fun Order.toResponse() =
    OrderResponse(id, user.id, status, createdAt.atOffset(ZoneOffset.UTC), dishes.map { it.toResponse() })

@RestController
@Validated
@RequestMapping("/api/v1/orders")
class OrderController(private val orders: OrderService) {
    @GetMapping
    fun list(@RequestParam(required = false) @Positive userId: Long?, @RequestParam(required = false) status: OrderStatus?) =
        orders.list(userId, status).map { it.toResponse() }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(@Valid @RequestBody request: OrderCreateRequest) =
        orders.create(requireNotNull(request.userId), requireNotNull(request.dishIds)).toResponse()

    @GetMapping("/{id}")
    fun find(@PathVariable @Positive id: Long) = orders.find(id).toResponse()

    @PatchMapping("/{id}/status")
    fun updateStatus(@PathVariable @Positive id: Long, @Valid @RequestBody request: OrderStatusRequest) =
        orders.updateStatus(id, requireNotNull(request.status)).toResponse()

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun delete(@PathVariable @Positive id: Long) = orders.delete(id)

}
