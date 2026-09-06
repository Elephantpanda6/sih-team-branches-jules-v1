package com.example.sihscrap.ble

import android.annotation.SuppressLint
import android.bluetooth.*
import android.content.Context
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID

@SuppressLint("MissingPermission")
class BleScaleManager(private val context: Context, private val onWeightReceived: (Float) -> Unit) {

    private var bluetoothGatt: BluetoothGatt? = null
    private val scaleServiceUuid = UUID.fromString("0000181d-0000-1000-8000-00805f9b34fb")
    private val weightMeasurementCharUuid = UUID.fromString("00002a98-0000-1000-8000-00805f9b34fb")
    private val clientCharacteristicConfigUuid = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                bluetoothGatt = gatt
                gatt.discoverServices()
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                val service = gatt.getService(scaleServiceUuid)
                val characteristic = service?.getCharacteristic(weightMeasurementCharUuid)
                if (characteristic != null) {
                    gatt.setCharacteristicNotification(characteristic, true)
                    val descriptor = characteristic.getDescriptor(clientCharacteristicConfigUuid)
                    if (descriptor != null) {
                        descriptor.value = BluetoothGattDescriptor.ENABLE_INDICATION_VALUE
                        gatt.writeDescriptor(descriptor)
                    }
                }
            }
        }

        override fun onCharacteristicChanged(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
            if (characteristic.uuid == weightMeasurementCharUuid) {
                val data = characteristic.value
                if (data != null && data.size >= 2) {
                    val buffer = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN)
                    val weightShort = buffer.short
                    
                    val mantissa = weightShort.toInt() and 0x0FFF
                    var exponent = weightShort.toInt() shr 12
                    
                    if (exponent >= 8) {
                        exponent = -((0x000F + 1) - exponent)
                    }
                    
                    val sign = if ((mantissa and 0x0800) != 0) -1 else 1
                    var unsignedMantissa = mantissa
                    if (sign == -1) {
                         unsignedMantissa = ((mantissa xor 0x0FFF) + 1) and 0x0FFF
                    }
                    
                    val weight = sign * unsignedMantissa * Math.pow(10.0, exponent.toDouble()).toFloat()

                    onWeightReceived(weight)
                }
            }
        }
    }

    fun connect(device: BluetoothDevice) {
        device.connectGatt(context, false, gattCallback)
    }

    fun disconnect() {
        bluetoothGatt?.disconnect()
        bluetoothGatt?.close()
        bluetoothGatt = null
    }
}
