package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.entity.ProductEntity
import com.example.ui.PosViewModel
import com.example.ui.Screen
import com.example.ui.UserRole

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryScreen(viewModel: PosViewModel) {
    BackHandler {
        viewModel.navigateTo(Screen.Menu)
    }

    val products by viewModel.products.collectAsState()
    val userRole by viewModel.currentUserRole.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }

    var nameInput by remember { mutableStateOf("") }
    var categoryInput by remember { mutableStateOf("Burgers") }
    var priceInput by remember { mutableStateOf("") }
    var stockInput by remember { mutableStateOf("") }
    var descInput by remember { mutableStateOf("") }
    var imageUrlInput by remember { mutableStateOf("") }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        uri?.let {
            imageUrlInput = it.toString()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Inventory & Stock Management") },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(Screen.Menu) }, modifier = Modifier.testTag("back_to_menu_inventory")) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back to Menu")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            )
        },
        floatingActionButton = {
            if (userRole == UserRole.ADMIN) {
                FloatingActionButton(
                    onClick = {
                        nameInput = ""
                        categoryInput = "Burgers"
                        priceInput = ""
                        stockInput = "50"
                        descInput = ""
                        imageUrlInput = ""
                        editingProduct = null
                        showAddDialog = true
                    },
                    modifier = Modifier.testTag("add_product_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Product")
                }
            }
        }
    ) { paddingVals ->
        if (userRole != UserRole.ADMIN) {
            Box(modifier = Modifier.fillMaxSize().padding(paddingVals), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.error)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Admin Access Required", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Only Admin can edit stock, prices, and add products.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.outline)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(paddingVals).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(products) { product ->
                    InventoryItemRow(
                        product = product,
                        onEdit = {
                            editingProduct = product
                            nameInput = product.name
                            categoryInput = product.category
                            priceInput = product.price.toString()
                            stockInput = product.stockQuantity.toString()
                            descInput = product.description
                            imageUrlInput = product.imageUrl
                            showAddDialog = true
                        },
                        onDelete = { viewModel.deleteProduct(product) }
                    )
                }
            }
        }
    }

    if (showAddDialog && userRole == UserRole.ADMIN) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(if (editingProduct == null) "Add New Food Item" else "Edit Item & Stock") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Image Picker Button
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Image, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (imageUrlInput.isBlank()) "Select Item Photo" else "Change Photo")
                    }

                    if (imageUrlInput.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            AsyncImage(
                                model = imageUrlInput,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Item Name") },
                        singleLine = true,
                        modifier = Modifier.testTag("new_item_name")
                    )
                    OutlinedTextField(
                        value = categoryInput,
                        onValueChange = { categoryInput = it },
                        label = { Text("Category (Burgers, Sides, Drinks, Desserts)") },
                        singleLine = true,
                        modifier = Modifier.testTag("new_item_category")
                    )
                    OutlinedTextField(
                        value = priceInput,
                        onValueChange = { priceInput = it },
                        label = { Text("Price (₱)") },
                        singleLine = true,
                        modifier = Modifier.testTag("new_item_price")
                    )
                    OutlinedTextField(
                        value = stockInput,
                        onValueChange = { stockInput = it },
                        label = { Text("Stock Quantity") },
                        singleLine = true,
                        modifier = Modifier.testTag("new_item_stock")
                    )
                    OutlinedTextField(
                        value = descInput,
                        onValueChange = { descInput = it },
                        label = { Text("Description") },
                        modifier = Modifier.testTag("new_item_desc")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val price = priceInput.toDoubleOrNull() ?: 0.0
                        val stock = stockInput.toIntOrNull() ?: 0
                        if (nameInput.isNotBlank() && price > 0.0) {
                            if (editingProduct == null) {
                                viewModel.addProduct(nameInput, categoryInput, price, descInput, stock, imageUrlInput)
                            } else {
                                viewModel.updateProduct(
                                    editingProduct!!.copy(
                                        name = nameInput,
                                        category = categoryInput,
                                        price = price,
                                        stockQuantity = stock,
                                        description = descInput,
                                        imageUrl = imageUrlInput
                                    )
                                )
                            }
                            showAddDialog = false
                        }
                    },
                    modifier = Modifier.testTag("save_new_item")
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun InventoryItemRow(product: ProductEntity, onEdit: () -> Unit, onDelete: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onEdit() },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                // Item thumbnail
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    if (product.imageUrl.isNotBlank()) {
                        AsyncImage(
                            model = product.imageUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(Icons.Default.Fastfood, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(text = product.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(text = "${product.category} • ₱${String.format("%.2f", product.price)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(text = "Stock: ${product.stockQuantity} units", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = if (product.stockQuantity > 10) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error)
                }
            }
            Row {
                IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_product_${product.id}")) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_product_${product.id}")) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}
