package com.rnbletestapp.ble

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.*
import android.content.Context
import android.util.Log
import android.os.Build
import android.Manifest
import android.content.pm.PackageManager


data class ScanHit(
  val beaconId: String,
  val address: String,
  val rssi: Int,
  val ts: Long,
  val isCompatible: Boolean
)

class TestBleScanner(private val ctx: Context) {
  private val tag = "TestBleScanner"
  private var scanner: BluetoothLeScanner? = null
  private var callback: ScanCallback? = null

  private fun adapter(): BluetoothAdapter? {
    val mgr = ctx.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    return mgr.adapter
  }

fun start(onHit: (ScanHit) -> Unit) {
  val ad = adapter() ?: return
  scanner = ad.bluetoothLeScanner

  if (!hasScanPermission()) {
    Log.w(tag, "Missing BLUETOOTH_SCAN permission")
    return
  }

  val settings = ScanSettings.Builder()
    .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
    .build()

  // 🚫 NO FILTERS while debugging
  callback = object : ScanCallback() {

    override fun onScanResult(callbackType: Int, result: ScanResult) {
      val record = result.scanRecord ?: return

      // ✅ MUST MATCH advertiser
      val mfg = record.getManufacturerSpecificData(0x0131) ?: return
      val text = String(mfg, Charsets.UTF_8)

      Log.d(tag, "RAW ADV: $text from ${result.device.address}")

      if (!text.startsWith("RN|")) return

      onHit(
        ScanHit(
          beaconId = text.removePrefix("RN|"),
          address = result.device.address ?: "NA",
          rssi = result.rssi,
          ts = System.currentTimeMillis(),
          isCompatible = true
        )
      )
    }

    override fun onScanFailed(errorCode: Int) {
      Log.e(tag, "Scan failed: $errorCode")
    }
  }

  try {
    scanner?.startScan(null, settings, callback)
  } catch (e: SecurityException) {
    Log.w(tag, "startScan failed due to permission", e)
  }
}


  fun stop() {
    val sc = scanner
    val cb = callback

    callback = null
    scanner = null

    if (sc == null || cb == null) return

    if (!hasScanPermission()) {
      Log.w(tag, "Missing BLUETOOTH_SCAN permission on stop")
      return
    }

    try {
      sc.stopScan(cb)
    } catch (e: SecurityException) {
      Log.w(tag, "stopScan failed due to permission", e)
    }
  }



  private fun hasScanPermission(): Boolean {
    return if (Build.VERSION.SDK_INT >= 31) {
      ctx.checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) ==
              PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }
}
