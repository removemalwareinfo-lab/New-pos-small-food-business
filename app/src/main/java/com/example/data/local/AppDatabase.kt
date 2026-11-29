package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.PosDao
import com.example.data.local.entity.OrderEntity
import com.example.data.local.entity.OrderItemEntity
import com.example.data.local.entity.ProductEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(entities = [ProductEntity::class, OrderEntity::class, OrderItemEntity::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun posDao(): PosDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = nil()

        private fun nil(): AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "bitepos_database"
                )
                    .fallbackToDestructiveMigration()
                    .addCallback(DatabaseCallback())
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private class DatabaseCallback : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    CoroutineScope(Dispatchers.IO).launch {
                        populateDefaultMenu(database.posDao())
                    }
                }
            }
        }

        suspend fun populateDefaultMenu(dao: PosDao) {
            val initialProducts = listOf(
                ProductEntity(name = "Classic Cheeseburger", category = "Burgers", price = 249.00, description = "Juicy beef patty, cheddar, lettuce, tomato, special sauce", stockQuantity = 50, imageUrl = "", isAvailable = true),
                ProductEntity(name = "Double Bacon Burger", category = "Burgers", price = 329.00, description = "Double beef, crispy bacon, smoked gouda, BBQ sauce", stockQuantity = 40, imageUrl = "", isAvailable = true),
                ProductEntity(name = "Crispy Chicken Burger", category = "Burgers", price = 279.00, description = "Fried chicken breast, spicy slaw, pickles, brioche bun", stockQuantity = 45, imageUrl = "", isAvailable = true),
                ProductEntity(name = "Mushroom Swiss Burger", category = "Burgers", price = 299.00, description = "Beef patty, sautéed mushrooms, Swiss cheese, garlic aioli", stockQuantity = 35, imageUrl = "", isAvailable = true),
                
                ProductEntity(name = "French Fries (Reg)", category = "Sides", price = 99.00, description = "Golden crispy shoestring fries with sea salt", stockQuantity = 100, imageUrl = "", isAvailable = true),
                ProductEntity(name = "Loaded Cheese Fries", category = "Sides", price = 169.00, description = "Fries topped with melted cheddar, bacon bits, and scallions", stockQuantity = 80, imageUrl = "", isAvailable = true),
                ProductEntity(name = "Onion Rings", category = "Sides", price = 129.00, description = "Beer-battered thick-cut onion rings with ranch dip", stockQuantity = 60, imageUrl = "", isAvailable = true),
                ProductEntity(name = "Chicken Nuggets (6pc)", category = "Sides", price = 149.00, description = "Crispy all-white meat nuggets with honey mustard", stockQuantity = 75, imageUrl = "", isAvailable = true),

                ProductEntity(name = "Coca-Cola (Med)", category = "Drinks", price = 69.00, description = "Refreshing chilled soda", stockQuantity = 120, imageUrl = "", isAvailable = true),
                ProductEntity(name = "Sprite (Med)", category = "Drinks", price = 69.00, description = "Lemon-lime sparkling soda", stockQuantity = 120, imageUrl = "", isAvailable = true),
                ProductEntity(name = "Iced Lemon Tea", category = "Drinks", price = 79.00, description = "Freshly brewed black tea with real lemon juice", stockQuantity = 90, imageUrl = "", isAvailable = true),
                ProductEntity(name = "Strawberry Milkshake", category = "Drinks", price = 139.00, description = "Hand-spun thick shake with real strawberries and whipped cream", stockQuantity = 50, imageUrl = "", isAvailable = true),

                ProductEntity(name = "Chocolate Lava Cake", category = "Desserts", price = 159.00, description = "Warm chocolate cake with a molten fudge center", stockQuantity = 40, imageUrl = "", isAvailable = true),
                ProductEntity(name = "Vanilla Soft Serve", category = "Desserts", price = 89.00, description = "Creamy vanilla ice cream in a waffle cone", stockQuantity = 60, imageUrl = "", isAvailable = true),
                ProductEntity(name = "Apple Pie Turnover", category = "Desserts", price = 109.00, description = "Flaky crust filled with spiced apples and cinnamon glaze", stockQuantity = 45, imageUrl = "", isAvailable = true)
            )
            initialProducts.forEach { dao.insertProduct(it) }
        }
    }
}
