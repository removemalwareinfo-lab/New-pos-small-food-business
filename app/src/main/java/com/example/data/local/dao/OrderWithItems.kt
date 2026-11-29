package com.example.data.local.dao

import androidx.room.Embedded
import androidx.room.Relation
import com.example.data.local.entity.OrderEntity
import com.example.data.local.entity.OrderItemEntity

data class OrderWithItems(
    @Embedded val order: OrderEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "orderId"
    )
    val items: List<OrderItemEntity>
)
