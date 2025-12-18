package com.rnbletestapp.ble

import android.Manifest
import android.bluetooth.*
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import com.rnbletestapp.pref.Preferences

class TestGattServer(private val ctx: Context) {

  private val tag = "TestGattServer"

  private val prefs = Preferences(ctx)
  private var server: BluetoothGattServer? = null
  private var mgr: BluetoothManager? = null

  fun start() {
    if (server != null) {
    Log.d(tag, "GATT server already running")
    return
  }
    Log.d(tag, "GATT server starting")

    if (!hasConnectPermission()) {
      Log.w(tag, "Missing BLUETOOTH_CONNECT permission")
      return
    }

    mgr = ctx.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager

    try {
      server = mgr?.openGattServer(ctx, cb)
    } catch (e: SecurityException) {
      Log.w(tag, "openGattServer blocked by permission", e)
      return
    }

    val service = BluetoothGattService(
      TestBleUuids.SERVICE,
      BluetoothGattService.SERVICE_TYPE_PRIMARY
    )

      val inChar = BluetoothGattCharacteristic(
    TestBleUuids.CHAR_IN,
    BluetoothGattCharacteristic.PROPERTY_WRITE or
      BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE,
    BluetoothGattCharacteristic.PERMISSION_WRITE
  ).apply {
    writeType = BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
  }
    val outChar = BluetoothGattCharacteristic(
      TestBleUuids.CHAR_OUT,
      BluetoothGattCharacteristic.PROPERTY_READ,
      BluetoothGattCharacteristic.PERMISSION_READ
    )

    service.addCharacteristic(inChar)
    service.addCharacteristic(outChar)

    try {
      Log.d(tag, "addService() called")
      server?.addService(service)
      // NOTE: actual result arrives in onServiceAdded()
    } catch (e: SecurityException) {
      Log.w(tag, "addService blocked by permission", e)
      //  DO NOT stop() here automatically
    }
  }

    fun stop() {
      Log.d(tag, "GATT server stopped")
      try { server?.close() } catch (_: Throwable) {}
      server = null
    }

  private val cb = object : BluetoothGattServerCallback() {

    override fun onServiceAdded(status: Int, service: BluetoothGattService) {
      Log.d(tag, "onServiceAdded status=$status uuid=${service.uuid}")
    }

    override fun onConnectionStateChange(device: BluetoothDevice, status: Int, newState: Int) {
      Log.d(tag, "onConnectionStateChange dev=${device.address} status=$status newState=$newState")
    }

      override fun onCharacteristicWriteRequest(
        device: BluetoothDevice,
        requestId: Int,
        characteristic: BluetoothGattCharacteristic,
        preparedWrite: Boolean,
        responseNeeded: Boolean,
        offset: Int,
        value: ByteArray
      ) {
        Log.d(tag, "onWrite dev=${device.address} uuid=${characteristic.uuid} len=${value.size}")

        if (characteristic.uuid == TestBleUuids.CHAR_IN) {
          val text = String(value, Charsets.UTF_8)
          val parts = text.split("|", limit = 2)

          val min = parts.getOrNull(0)?.toIntOrNull() ?: -100
          val msg = parts.getOrNull(1) ?: ""

          prefs.setMinRssi(min)
          prefs.setLatestMessage(msg)

          Log.d(tag, "Stored message minRssi=$min msg=\"$msg\"")
        }

        if (responseNeeded) {
          server?.sendResponse(
            device,
            requestId,
            BluetoothGatt.GATT_SUCCESS,
            0,
            null
          )
        }
      }

    override fun onCharacteristicReadRequest(
      device: BluetoothDevice,
      requestId: Int,
      offset: Int,
      characteristic: BluetoothGattCharacteristic
    ) {
      Log.d(tag, "onRead dev=${device.address} uuid=${characteristic.uuid}")

      if (!hasConnectPermission()) {
        safeRespond(device, requestId, BluetoothGatt.GATT_FAILURE, true)
        return
      }

      if (characteristic.uuid == TestBleUuids.CHAR_OUT) {
        val msg = prefs.getLatestMessage()
        Log.d(tag, "Returning message \"$msg\"")

        try {
          server?.sendResponse(
            device,
            requestId,
            BluetoothGatt.GATT_SUCCESS,
            0,
            msg.toByteArray(Charsets.UTF_8)
          )
        } catch (e: SecurityException) {
          Log.w(tag, "sendResponse blocked by permission", e)
        }
      } else {
        safeRespond(device, requestId, BluetoothGatt.GATT_FAILURE, true)
      }
    }
  }

  private fun hasConnectPermission(): Boolean {
    return if (Build.VERSION.SDK_INT >= 31) {
      ctx.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) ==
        PackageManager.PERMISSION_GRANTED
    } else true
  }

  private fun safeRespond(
    device: BluetoothDevice,
    requestId: Int,
    status: Int,
    responseNeeded: Boolean
  ) {
    if (!responseNeeded) return
    if (!hasConnectPermission()) return

    try {
      server?.sendResponse(device, requestId, status, 0, null)
    } catch (e: SecurityException) {
      Log.w(tag, "sendResponse blocked by permission", e)
    }
  }
}
