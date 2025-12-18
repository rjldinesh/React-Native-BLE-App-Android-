package com.rnbletestapp.ble

import android.Manifest
import android.bluetooth.*
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log

class TestGattClient(private val ctx: Context) {

  private val tag = "TestGattClient"

  private var pendingMinRssi = -100
  private var pendingRead = false
  private var connecting = false

  private val mainHandler = Handler(Looper.getMainLooper())

  // =========================================================
  // PUBLIC API
  // =========================================================

  fun sendMessage(
    address: String,
    message: String,
    minRssi: Int,
    onDone: (Boolean, String) -> Unit
  ) {
    connect(address, onDone) { gatt ->

      val service = gatt.getService(TestBleUuids.SERVICE)
      val ch = service?.getCharacteristic(TestBleUuids.CHAR_IN)

      if (ch == null) {
        Log.w(tag, "CHAR_IN not found")
        finish(gatt, onDone, false, "Service/CHAR_IN not found")
        return@connect
      }

      val payload = "$minRssi|$message"
      val bytes = payload.toByteArray(Charsets.UTF_8)
      ch.writeType = BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE


      val started = if (Build.VERSION.SDK_INT >= 33) {
        gatt.writeCharacteristic(
          ch,
          bytes,
          BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
        ) == BluetoothStatusCodes.SUCCESS
      } else {
        ch.value = bytes
        gatt.writeCharacteristic(ch)
      }
      Log.d(tag, "writeCharacteristic started=$started")

      if (!started) {
        finish(gatt, onDone, false, "writeCharacteristic failed to start")
        return@connect
      }

      // IMPORTANT: with NO_RESPONSE, onCharacteristicWrite may NOT fire.
      // So finish manually after a short delay.
      mainHandler.postDelayed({
        finish(gatt, onDone, true, "write sent (no response)")
      }, 350)
          }
  }

  fun readMessageIfAllowed(
    address: String,
    minRssi: Int,
    onDone: (Boolean, String) -> Unit
  ) {
    pendingMinRssi = minRssi

    connect(address, onDone) { gatt ->
      pendingRead = true

      try {
        Log.d(tag, "readRemoteRssi()")
        gatt.readRemoteRssi()
      } catch (e: SecurityException) {
        Log.w(tag, "readRemoteRssi blocked", e)
        pendingRead = false
        finish(gatt, onDone, false, "SecurityException during RSSI read")
      }
    }
  }

  // =========================================================
  // CONNECTION CORE
  // =========================================================

  private fun connect(
    address: String,
    onDone: (Boolean, String) -> Unit,
    onReady: (BluetoothGatt) -> Unit
  ) {
    if (connecting) {
      onDone(false, "Connection already in progress")
      return
    }

    val device = try {
      BluetoothAdapter.getDefaultAdapter().getRemoteDevice(address)
    } catch (_: IllegalArgumentException) {
      null
    }

    if (device == null) {
      onDone(false, "Invalid address")
      return
    }

    if (!hasConnectPermission()) {
      onDone(false, "Missing BLUETOOTH_CONNECT permission")
      return
    }

    connecting = true
    Log.d(tag, "Connecting to $address")

    val cb = object : BluetoothGattCallback() {

      override fun onConnectionStateChange(
        gatt: BluetoothGatt,
        status: Int,
        newState: Int
      ) {
        Log.d(tag, "onConnectionStateChange status=$status state=$newState")

          if (status == 133) {
          Log.w(tag, "GATT 133 - retry after 1200ms")
          safeClose(gatt)

          mainHandler.postDelayed({
            connecting = false
            onDone(false, "connect failed status=133 (retry)")
          }, 1200)

          return
        }

        if (status != BluetoothGatt.GATT_SUCCESS) {
          finish(gatt, onDone, false, "connect failed status=$status")
          return
        }

        if (newState == BluetoothProfile.STATE_CONNECTED) {
          try {
            Log.d(tag, "discoverServices()")
            gatt.discoverServices()
          } catch (e: SecurityException) {
            finish(gatt, onDone, false, "SecurityException during discoverServices")
          }
        } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
          finish(gatt, onDone, false, "Disconnected")
        }
      }

      override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
        Log.d(tag, "onServicesDiscovered status=$status")

        if (status != BluetoothGatt.GATT_SUCCESS) {
          finish(gatt, onDone, false, "discoverServices failed status=$status")
          return
        }

        onReady(gatt)
      }

      override fun onCharacteristicWrite(
        gatt: BluetoothGatt,
        characteristic: BluetoothGattCharacteristic,
        status: Int
      ) {
        Log.d(tag, "onCharacteristicWrite status=$status")
          Log.d(tag, "onCharacteristicWrite status=$status (ignored)")
      }

      override fun onReadRemoteRssi(
        gatt: BluetoothGatt,
        rssi: Int,
        status: Int
      ) {
        if (!pendingRead) return
        pendingRead = false

        Log.d(tag, "RSSI=$rssi status=$status")

        if (status != BluetoothGatt.GATT_SUCCESS) {
          finish(gatt, onDone, false, "readRemoteRssi failed status=$status")
          return
        }

        if (rssi < pendingMinRssi) {
          finish(gatt, onDone, false, "RSSI $rssi < min $pendingMinRssi")
          return
        }

        val ch =
          gatt.getService(TestBleUuids.SERVICE)
            ?.getCharacteristic(TestBleUuids.CHAR_OUT)

        if (ch == null) {
          finish(gatt, onDone, false, "Service/CHAR_OUT not found")
          return
        }

        try {
          gatt.readCharacteristic(ch)
        } catch (e: SecurityException) {
          finish(gatt, onDone, false, "SecurityException during read")
        }
      }

      override fun onCharacteristicRead(
        gatt: BluetoothGatt,
        characteristic: BluetoothGattCharacteristic,
        status: Int
      ) {
        val msg =
          if (status == BluetoothGatt.GATT_SUCCESS)
            String(characteristic.value ?: ByteArray(0), Charsets.UTF_8)
          else ""

        Log.d(tag, "onCharacteristicRead status=$status msg=$msg")
        finish(gatt, onDone, status == BluetoothGatt.GATT_SUCCESS, "read: \"$msg\"")
      }
    }

    // Delay avoids GATT 133
    mainHandler.postDelayed({
      try {
        device.connectGatt(ctx, false, cb)
      } catch (e: SecurityException) {
        connecting = false
        onDone(false, "SecurityException during connectGatt")
      }
    }, 300)
  }

  // =========================================================
  // HELPERS
  // =========================================================

  private fun finish(
    gatt: BluetoothGatt?,
    onDone: (Boolean, String) -> Unit,
    ok: Boolean,
    msg: String
  ) {
    connecting = false
    pendingRead = false
    onDone(ok, msg)
    safeClose(gatt)
  }

  private fun safeClose(gatt: BluetoothGatt?) {
    try {
      gatt?.close()
    } catch (t: Throwable) {
      Log.w(tag, "safeClose failed", t)
    }
  }

  private fun hasConnectPermission(): Boolean {
    return if (Build.VERSION.SDK_INT >= 31) {
      ctx.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) ==
        PackageManager.PERMISSION_GRANTED
    } else true
  }
}
