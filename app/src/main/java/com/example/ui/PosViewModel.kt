package com.example.ui

import android.app.Application
import android.bluetooth.BluetoothDevice
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.dao.OrderWithItems
import com.example.data.local.entity.OrderEntity
import com.example.data.local.entity.OrderItemEntity
import com.example.data.local.entity.ProductEntity
import com.example.data.repository.PosRepository
import com.example.util.BluetoothPrinterManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CartItem(
    val product: ProductEntity,
    val quantity: Int = 1,
    val note: String = ""
)

enum class UserRole {
    ADMIN, CASHIER
}

sealed class Screen {
    object Login : Screen()
    object Menu : Screen()
    object Cart : Screen()
    object Checkout : Screen()
    object Receipt : Screen()
    object Reports : Screen()
    object Inventory : Screen()
    object Printers : Screen()
}

class PosViewModel(application: Application) : AndroidViewModel(application) {
    private val database = AppDatabase.getDatabase(application)
    private val repository = PosRepository(database.posDao())
    private val printerManager = BluetoothPrinterManager()

    val products: StateFlow<List<ProductEntity>> = repository.allProducts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val orders: StateFlow<List<OrderWithItems>> = repository.allOrders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalRevenue: StateFlow<Double?> = repository.totalRevenue
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val totalOrderCount: StateFlow<Int?> = repository.totalOrderCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Authentication State
    private val _currentUserRole = MutableStateFlow<UserRole?>(null)
    val currentUserRole: StateFlow<UserRole?> = _currentUserRole.asStateFlow()

    private val _currentScreen = MutableStateFlow<Screen>(Screen.Login)
    val currentScreen: StateFlow<Screen> = _currentScreen.asStateFlow()

    private val _cartItems = MutableStateFlow<List<CartItem>>(emptyList())
    val cartItems: StateFlow<List<CartItem>> = _cartItems.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // Checkout State
    private val _discountAmount = MutableStateFlow(0.0)
    val discountAmount: StateFlow<Double> = _discountAmount.asStateFlow()

    private val _taxRate = MutableStateFlow(0.08) // 8% default
    val taxRate: StateFlow<Double> = _taxRate.asStateFlow()

    private val _cashTendered = MutableStateFlow("")
    val cashTendered: StateFlow<String> = _cashTendered.asStateFlow()

    private val _paymentMethod = MutableStateFlow("CASH")
    val paymentMethod: StateFlow<String> = _paymentMethod.asStateFlow()

    // Last completed order for receipt printing
    private val _lastCompletedOrder = MutableStateFlow<OrderWithItems?>(null)
    val lastCompletedOrder: StateFlow<OrderWithItems?> = _lastCompletedOrder.asStateFlow()

    // Printer state
    private val _pairedPrinters = MutableStateFlow<List<BluetoothDevice>>(emptyList())
    val pairedPrinters: StateFlow<List<BluetoothDevice>> = _pairedPrinters.asStateFlow()

    private val _isPrinterConnected = MutableStateFlow(false)
    val isPrinterConnected: StateFlow<Boolean> = _isPrinterConnected.asStateFlow()

    private val _printerStatusMessage = MutableStateFlow("Not Connected")
    val printerStatusMessage: StateFlow<String> = _printerStatusMessage.asStateFlow()

    init {
        refreshPrinters()
    }

    fun login(role: UserRole, pin: String): Boolean {
        // Simple secure pin check: Admin = 1234, Cashier = 0000
        val validPin = when (role) {
            UserRole.ADMIN -> pin == "1234"
            UserRole.CASHIER -> pin == "0000"
        }
        if (validPin) {
            _currentUserRole.value = role
            _currentScreen.value = Screen.Menu
            return true
        }
        return false
    }

    fun logout() {
        _currentUserRole.value = null
        _currentScreen.value = Screen.Login
        clearCart()
    }

    fun navigateTo(screen: Screen) {
        _currentScreen.value = screen
    }

    fun setSelectedCategory(category: String) {
        _selectedCategory.value = category
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun addToCart(product: ProductEntity) {
        val currentList = _cartItems.value.toMutableList()
        val existingIndex = currentList.indexOfFirst { it.product.id == product.id }
        if (existingIndex >= 0) {
            val item = currentList[existingIndex]
            if (item.quantity < product.stockQuantity) {
                currentList[existingIndex] = item.copy(quantity = item.quantity + 1)
            }
        } else {
            if (product.stockQuantity > 0) {
                currentList.add(CartItem(product = product, quantity = 1))
            }
        }
        _cartItems.value = currentList
    }

    fun updateCartItemQuantity(productId: Int, delta: Int) {
        val currentList = _cartItems.value.toMutableList()
        val index = currentList.indexOfFirst { it.product.id == productId }
        if (index >= 0) {
            val item = currentList[index]
            val newQty = item.quantity + delta
            if (newQty > 0 && newQty <= item.product.stockQuantity) {
                currentList[index] = item.copy(quantity = newQty)
            } else if (newQty <= 0) {
                currentList.removeAt(index)
            }
            _cartItems.value = currentList
        }
    }

    fun removeFromCart(productId: Int) {
        _cartItems.value = _cartItems.value.filter { it.product.id != productId }
    }

    fun clearCart() {
        _cartItems.value = emptyList()
        _cashTendered.value = ""
        _discountAmount.value = 0.0
    }

    val cartSubtotal: Double
        get() = _cartItems.value.sumOf { it.product.price * it.quantity }

    val cartTax: Double
        get() = (cartSubtotal - _discountAmount.value).coerceAtLeast(0.0) * _taxRate.value

    val cartTotal: Double
        get() = ((cartSubtotal - _discountAmount.value).coerceAtLeast(0.0) + cartTax).coerceAtLeast(0.0)

    fun setCashTendered(amount: String) {
        _cashTendered.value = amount
    }

    fun setPaymentMethod(method: String) {
        _paymentMethod.value = method
    }

    fun setDiscount(discount: Double) {
        _discountAmount.value = discount.coerceAtLeast(0.0)
    }

    val cashTenderedDouble: Double
        get() = _cashTendered.value.toDoubleOrNull() ?: 0.0

    val changeDue: Double
        get() = (cashTenderedDouble - cartTotal).coerceAtLeast(0.0)

    fun completeOrder(onSuccess: (Long) -> Unit) {
        if (_cartItems.value.isEmpty()) return
        viewModelScope.launch {
            val orderNum = "ORD-${SimpleDateFormat("yyyyMMdd-HHmmss", Locale.getDefault()).format(Date())}"
            val sub = cartSubtotal
            val tax = cartTax
            val disc = _discountAmount.value
            val tot = cartTotal
            val method = _paymentMethod.value
            val tendered = if (method == "CASH") cashTenderedDouble else tot
            val change = if (method == "CASH") changeDue else 0.0

            val orderEntity = OrderEntity(
                orderNumber = orderNum,
                timestamp = System.currentTimeMillis(),
                subtotal = sub,
                tax = tax,
                discount = disc,
                total = tot,
                paymentMethod = method,
                cashTendered = tendered,
                changeDue = change,
                status = "COMPLETED"
            )

            val orderItems = _cartItems.value.map { cartItem ->
                // Deduct stock in DB
                val product = cartItem.product
                val newStock = (product.stockQuantity - cartItem.quantity).coerceAtLeast(0)
                repository.updateProduct(product.copy(stockQuantity = newStock))

                OrderItemEntity(
                    orderId = 0L,
                    productId = product.id,
                    productName = product.name,
                    price = product.price,
                    quantity = cartItem.quantity
                )
            }

            val newOrderId = repository.createOrder(orderEntity, orderItems)
            
            val createdOrder = OrderWithItems(
                order = orderEntity.copy(id = newOrderId),
                items = orderItems.map { it.copy(orderId = newOrderId) }
            )
            _lastCompletedOrder.value = createdOrder

            clearCart()
            onSuccess(newOrderId)
        }
    }

    fun refreshPrinters() {
        try {
            _pairedPrinters.value = printerManager.getPairedDevices()
        } catch (e: Exception) {
            _pairedPrinters.value = emptyList()
        }
    }

    fun connectPrinter(device: BluetoothDevice) {
        viewModelScope.launch {
            _printerStatusMessage.value = "Connecting to ${device.name}..."
            val success = printerManager.connectToDevice(device)
            _isPrinterConnected.value = success
            _printerStatusMessage.value = if (success) "Connected to ${device.name}" else "Connection Failed"
        }
    }

    fun disconnectPrinter() {
        printerManager.disconnect()
        _isPrinterConnected.value = false
        _printerStatusMessage.value = "Disconnected"
    }

    fun printOrderReceipt(orderWithItems: OrderWithItems): Boolean {
        val receiptText = buildReceiptString(orderWithItems)
        return printerManager.printReceiptText(receiptText)
    }

    private fun buildReceiptString(orderWithItems: OrderWithItems): String {
        val sb = StringBuilder()
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        val dateStr = dateFormat.format(Date(orderWithItems.order.timestamp))

        sb.append("      BITE-POS FOOD STORE      \n")
        sb.append("   123 Culinary St, Foodville  \n")
        sb.append("   Tel: (02) 8123-4567         \n")
        sb.append("--------------------------------\n")
        sb.append("Order #: ${orderWithItems.order.orderNumber}\n")
        sb.append("Date:   $dateStr\n")
        sb.append("Payment: ${orderWithItems.order.paymentMethod}\n")
        sb.append("--------------------------------\n")
        sb.append(String.format("%-18s %3s %8s\n", "Item", "Qty", "Price"))
        sb.append("--------------------------------\n")
        for (item in orderWithItems.items) {
            val name = if (item.productName.length > 18) item.productName.substring(0, 18) else item.productName
            val lineTotal = item.price * item.quantity
            sb.append(String.format("%-18s %3d P%7.2f\n", name, item.quantity, lineTotal))
        }
        sb.append("--------------------------------\n")
        sb.append(String.format("Subtotal:          P%8.2f\n", orderWithItems.order.subtotal))
        if (orderWithItems.order.discount > 0.0) {
            sb.append(String.format("Discount:         -P%8.2f\n", orderWithItems.order.discount))
        }
        sb.append(String.format("Tax (8%):          P%8.2f\n", orderWithItems.order.tax))
        sb.append(String.format("TOTAL:             P%8.2f\n", orderWithItems.order.total))
        if (orderWithItems.order.paymentMethod == "CASH") {
            sb.append(String.format("Cash Tendered:     P%8.2f\n", orderWithItems.order.cashTendered))
            sb.append(String.format("Change Due:        P%8.2f\n", orderWithItems.order.changeDue))
        }
        sb.append("--------------------------------\n")
        sb.append("     THANK YOU FOR YOUR ORDER!  \n")
        sb.append("     PLEASE COME AGAIN SOON     \n\n\n")
        return sb.toString()
    }

    // Inventory & Item Management (Admin Only)
    fun addProduct(name: String, category: String, price: Double, description: String, stockQuantity: Int, imageUrl: String) {
        if (_currentUserRole.value != UserRole.ADMIN) return
        viewModelScope.launch {
            repository.insertProduct(ProductEntity(name = name, category = category, price = price, description = description, stockQuantity = stockQuantity, imageUrl = imageUrl))
        }
    }

    fun updateProduct(product: ProductEntity) {
        if (_currentUserRole.value != UserRole.ADMIN) return
        viewModelScope.launch {
            repository.updateProduct(product)
        }
    }

    fun deleteProduct(product: ProductEntity) {
        if (_currentUserRole.value != UserRole.ADMIN) return
        viewModelScope.launch {
            repository.deleteProduct(product)
        }
    }
}
