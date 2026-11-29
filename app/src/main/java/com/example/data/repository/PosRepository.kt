package com.example.data.repository

import com.example.data.local.dao.PosDao
import com.example.data.local.dao.OrderWithItems
import com.example.data.local.entity.OrderEntity
import com.example.data.local.entity.OrderItemEntity
import com.example.data.local.entity.ProductEntity
import kotlinx.coroutines.flow.Flow

class PosRepository(private val posDao: PosDao) {
    val allProducts: Flow<List<ProductEntity>> = posDao.getAllProducts()
    val allOrders: Flow<List<OrderWithItems>> = posDao.getAllOrdersWithItems()
    val totalRevenue: Flow<Double?> = posDao.getTotalRevenue()
    val totalOrderCount: Flow<Int?> = posDao.getTotalOrderCount()

    suspend fun insertProduct(product: ProductEntity) = posDao.insertProduct(product)
    suspend fun updateProduct(product: ProductEntity) = posDao.updateProduct(product)
    suspend fun deleteProduct(product: ProductEntity) = posDao.deleteProduct(product)
    suspend fun getProductById(id: Int) = posDao.getProductById(id)

    suspend fun createOrder(order: OrderEntity, items: List<OrderItemEntity>): Long {
        return posDao.createOrderWithItems(order, items)
    }

    fun getOrdersByDateRange(startTime: Long, endTime: Long): Flow<List<OrderWithItems>> {
        return posDao.getOrdersByDateRange(startTime, endTime)
    }
}
