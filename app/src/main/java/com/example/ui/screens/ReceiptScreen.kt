package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.dao.OrderWithItems
import com.example.ui.PosViewModel
import com.example.ui.Screen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptScreen(viewModel: PosViewModel) {
    BackHandler {
        viewModel.navigateTo(Screen.Menu)
    }

    val context = LocalContext.current
    val lastOrder by viewModel.lastCompletedOrder.collectAsState()
    val isPrinterConnected by viewModel.isPrinterConnected.collectAsState()
    val printerStatus by viewModel.printerStatusMessage.collectAsState()
    val pairedPrinters by viewModel.pairedPrinters.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Order Receipt") },
                actions = {
                    IconButton(onClick = { viewModel.navigateTo(Screen.Printers) }, modifier = Modifier.testTag("receipt_printer_settings")) {
                        Icon(Icons.Default.Print, contentDescription = "Printer Settings")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            )
        },
        bottomBar = {
            Surface(tonalElevation = 8.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            lastOrder?.let { order ->
                                val success = viewModel.printOrderReceipt(order)
                                if (success) {
                                    Toast.makeText(context, "Receipt Printed Successfully!", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "Print failed. Check Bluetooth connection.", Toast.LENGTH_LONG).show()
                                }
                            } ?: Toast.makeText(context, "No receipt to print", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f).height(50.dp).testTag("print_receipt_button")
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Print Receipt")
                    }

                    Button(
                        onClick = { viewModel.navigateTo(Screen.Menu) },
                        modifier = Modifier.weight(1f).height(50.dp).testTag("new_order_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("New Order")
                    }
                }
            }
        }
    ) { paddingVals ->
        Column(
            modifier = Modifier.fillMaxSize().padding(paddingVals).padding(16.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Printer status banner
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (isPrinterConnected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Row(
                    modifier = Modifier.padding(12.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (isPrinterConnected) Icons.Default.BluetoothConnected else Icons.Default.BluetoothDisabled,
                            contentDescription = null,
                            tint = if (isPrinterConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(printerStatus, style = MaterialTheme.typography.bodyMedium)
                    }
                    TextButton(onClick = { viewModel.navigateTo(Screen.Printers) }) {
                        Text("Configure")
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Thermal Paper Receipt Preview Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("BITE-POS FOOD STORE", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("123 Culinary St, Foodville", style = MaterialTheme.typography.bodySmall)
                    Text("Tel: (02) 8123-4567", style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("------------------------------------", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                    Spacer(modifier = Modifier.height(8.dp))

                    lastOrder?.let { orderWithItems ->
                        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                        val dateStr = dateFormat.format(Date(orderWithItems.order.timestamp))

                        ReceiptRow("Order #:", orderWithItems.order.orderNumber)
                        ReceiptRow("Date:", dateStr)
                        ReceiptRow("Payment:", orderWithItems.order.paymentMethod)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("------------------------------------", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                        Spacer(modifier = Modifier.height(8.dp))

                        for (item in orderWithItems.items) {
                            ReceiptItemRow(name = item.productName, qty = item.quantity, price = item.price * item.quantity)
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text("------------------------------------", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                        Spacer(modifier = Modifier.height(8.dp))

                        ReceiptRow("Subtotal:", "₱${String.format("%.2f", orderWithItems.order.subtotal)}")
                        if (orderWithItems.order.discount > 0.0) {
                            ReceiptRow("Discount:", "-₱${String.format("%.2f", orderWithItems.order.discount)}")
                        }
                        ReceiptRow("Tax (8%):", "₱${String.format("%.2f", orderWithItems.order.tax)}")
                        ReceiptRow("TOTAL:", "₱${String.format("%.2f", orderWithItems.order.total)}", isBold = true)

                        if (orderWithItems.order.paymentMethod == "CASH") {
                            ReceiptRow("Cash Tendered:", "₱${String.format("%.2f", orderWithItems.order.cashTendered)}")
                            ReceiptRow("Change Due:", "₱${String.format("%.2f", orderWithItems.order.changeDue)}")
                        }
                    } ?: Text("No order details available")

                    Spacer(modifier = Modifier.height(16.dp))
                    Text("------------------------------------", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("THANK YOU FOR YOUR ORDER!", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    Text("PLEASE COME AGAIN SOON", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun ReceiptRow(label: String, value: String, isBold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal)
        Text(text = value, style = MaterialTheme.typography.bodyMedium, fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal)
    }
}

@Composable
fun ReceiptItemRow(name: String, qty: Int, price: Double) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = "$name x$qty", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Text(text = "₱${String.format("%.2f", price)}", style = MaterialTheme.typography.bodySmall)
    }
}
