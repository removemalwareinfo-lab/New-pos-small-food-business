package com.example.util

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.util.Log
import java.io.IOException
import java.io.OutputStream
import java.util.UUID

class BluetoothPrinterManager {
    private val bluetoothAdapter: BluetoothAdapter? = BluetoothAdapter.getDefaultAdapter()
    private var bluetoothSocket: BluetoothSocket? = null
    private var outputStream: OutputStream? = null

    // Standard SPP UUID for thermal printers
    private val printerUuid: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    @SuppressLint("MissingPermission")
    fun getPairedDevices(): List<BluetoothDevice> {
        return try {
            bluetoothAdapter?.bondedDevices?.toList() ?: emptyList()
        } catch (e: Exception) {
            Log.e("PrinterManager", "Error getting bonded devices", e)
            emptyList()
        }
    }

    @SuppressLint("MissingPermission")
    fun connectToDevice(device: BluetoothDevice): Boolean {
        try {
            disconnect()
            bluetoothSocket = device.createRfcommSocketToServiceRecord(printerUuid)
            bluetoothAdapter?.cancelDiscovery()
            bluetoothSocket?.connect()
            outputStream = bluetoothSocket?.outputStream
            return true
        } catch (e: IOException) {
            Log.e("PrinterManager", "Connection failed", e)
            try {
                bluetoothSocket?.close()
            } catch (_: Exception) {}
            bluetoothSocket = null
            outputStream = null
            return false
        }
    }

    fun disconnect() {
        try {
            outputStream?.close()
            bluetoothSocket?.close()
        } catch (_: Exception) {}
        outputStream = null
        bluetoothSocket = null
    }

    fun isConnected(): Boolean {
        return bluetoothSocket?.isConnected == true && outputStream != null
    }

    fun printReceiptText(receiptContent: String): Boolean {
        if (!isConnected()) {
            return false
        }
        try {
            val out = outputStream ?: return false
            // ESC/POS Initialization
            out.write(byteArrayOf(0x1B, 0x40))
            // Print text bytes (UTF-8 or CP437/ASCII)
            out.write(receiptContent.toByteArray(Charsets.UTF_8))
            // Feed & cut
            out.write(byteArrayOf(0x1B, 0x64, 0x04)) // feed 4 lines
            out.flush()
            return true
        } catch (e: IOException) {
            Log.e("PrinterManager", "Print failed", e)
            return false
        }
    }
}
