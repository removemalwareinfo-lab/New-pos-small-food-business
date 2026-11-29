package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ui.PosViewModel
import com.example.ui.Screen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutScreen(viewModel: PosViewModel) {
    BackHandler {
        viewModel.navigateTo(Screen.Cart)
    }

    val total = viewModel.cartTotal
    val cashTendered = viewModel.cashTendered.collectAsState().value
    val paymentMethod = viewModel.paymentMethod.collectAsState().value
    val changeDue = viewModel.changeDue

    val presetCash = listOf(50.0, 100.0, 200.0, 500.0, 1000.0, total)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Checkout & Cash Payment") },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(Screen.Cart) }, modifier = Modifier.testTag("back_to_cart")) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back to Cart")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            )
        }
    ) { paddingVals ->
        Column(
            modifier = Modifier.fillMaxSize().padding(paddingVals).padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                // Payment Method Selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("CASH", "CARD", "QR").forEach { method ->
                        FilterChip(
                            selected = paymentMethod == method,
                            onClick = { viewModel.setPaymentMethod(method) },
                            label = { Text(method) },
                            modifier = Modifier.weight(1f).testTag("payment_method_$method")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Total Due Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Total Amount Due", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "₱${String.format("%.2f", total)}",
                            style = MaterialTheme.typography.displayMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (paymentMethod == "CASH") {
                    Spacer(modifier = Modifier.height(20.dp))

                    OutlinedTextField(
                        value = cashTendered,
                        onValueChange = { viewModel.setCashTendered(it) },
                        label = { Text("Cash Tendered (₱)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("cash_tendered_input"),
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        textStyle = MaterialTheme.typography.titleLarge
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text("Quick Cash Presets", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.height(110.dp)
                    ) {
                        items(presetCash) { amount ->
                            val label = if (amount == total) "Exact (₱${String.format("%.2f", total)})" else "₱${amount.toInt()}"
                            OutlinedButton(
                                onClick = { viewModel.setCashTendered(amount.toString()) },
                                modifier = Modifier.fillMaxWidth().testTag("preset_$amount")
                            ) {
                                Text(label, maxLines = 1)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Change Due Display Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Change Due", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text(
                                text = "₱${String.format("%.2f", changeDue)}",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (viewModel.cashTenderedDouble >= total) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            // Complete Sale Button
            Button(
                onClick = {
                    viewModel.completeOrder {
                        viewModel.navigateTo(Screen.Receipt)
                    }
                },
                enabled = paymentMethod != "CASH" || viewModel.cashTenderedDouble >= total,
                modifier = Modifier.fillMaxWidth().height(56.dp).testTag("complete_sale_button"),
                shape = MaterialTheme.shapes.medium
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Complete Sale & Print Receipt", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
