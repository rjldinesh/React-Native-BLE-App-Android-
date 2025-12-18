package com.rnbletestapp.ble

import android.bluetooth.*
import android.bluetooth.le.*
import android.content.Context
import android.os.*
import android.util.Log

private const val MANUFACTURER_ID = 0x0131

class TestAdvertiseBle(private val ctx: Context) {

  private val tag = "AdvertiseBle"

  private var advertiser: BluetoothLeAdvertiser? = null
  private var advertiseCallback: AdvertiseCallback? = null
  private var running = false
  private var beaconId: String = ""

  private fun adapter(): BluetoothAdapter? {
    val mgr = ctx.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    return mgr.adapter
  }

  fun start(id: String) {
    if (running) return

    val ad = adapter() ?: return
    if (!ad.isEnabled || !ad.isMultipleAdvertisementSupported) {
      Log.e(tag, "BLE advertising not supported")
      return
    }

    advertiser = ad.bluetoothLeAdvertiser ?: return
    beaconId = id

    advertiseCallback = object : AdvertiseCallback() {
      override fun onStartSuccess(settingsInEffect: AdvertiseSettings) {
        Log.d(tag, "Advertising started successfully")
      }

      override fun onStartFailure(errorCode: Int) {
        Log.e(tag, "Advertising failed: $errorCode")
      }
    }

    val payload = "RN|${beaconId.take(6)}".toByteArray(Charsets.UTF_8)

    val settings = AdvertiseSettings.Builder()
      .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
      .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_HIGH)
      .setConnectable(true)
      .build()

    val data = AdvertiseData.Builder()
      .addManufacturerData(MANUFACTURER_ID, payload)
      .build()

    try {
      advertiser?.startAdvertising(settings, data, advertiseCallback)
      running = true
    } catch (e: SecurityException) {
      Log.e(tag, "Missing BLUETOOTH_ADVERTISE permission", e)
    }
  }

  fun stop() {
    if (!running) return

    try {
      advertiser?.stopAdvertising(advertiseCallback)
      Log.d(tag, "Advertising stopped")
    } catch (e: Exception) {
      Log.w(tag, "stopAdvertising error", e)
    } finally {
      advertiseCallback = null
      advertiser = null
      running = false
    }
  }
}
