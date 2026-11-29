package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val category: String,
    val price: Double,
    val description: String = "",
    val stockQuantity: Int = 50,
    val imageUrl: String = "",
    val isAvailable: Boolean = true
)
