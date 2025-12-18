package com.rnbletestapp

import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.util.Log
import com.facebook.react.bridge.*
import com.facebook.react.modules.core.DeviceEventManagerModule
import com.rnbletestapp.ble.*
import com.rnbletestapp.pref.Preferences
import com.rnbletestapp.service.*

class RNBleNativeModule(private val reactCtx: ReactApplicationContext) :
        ReactContextBaseJavaModule(reactCtx) {

    private val advertiser = TestAdvertiseBle(reactCtx)
    private val scanner = TestBleScanner(reactCtx)

    private var gattServer: TestGattServer? = null
    private val gattClient: TestGattClient = TestGattClient(reactCtx)
    // private val gattServer = TestGattServer(reactCtx)
    // private val gattClient = TestGattClient(reactCtx)

    private val prefs = Preferences(reactCtx)

    private var scanning = false
    private var bgReceiver: BroadcastReceiver? = null

    private val tag = "RNBleNativeModule"

    override fun getName(): String = "RNBleNative"

    @ReactMethod
    fun getAndroidSdkInt(promise: Promise) {
        promise.resolve(Build.VERSION.SDK_INT)
    }

    // Step 1 - Beacon
    @ReactMethod fun startBeacon(beaconId: String) = advertiser.start(beaconId)

    @ReactMethod fun stopBeacon() = advertiser.stop()

    // Step 3 - Beacon GATT server
    @ReactMethod
    fun startGattServer() {
        if (gattServer != null) {
            Log.d(tag, "startGattServer(): already running")
            return
        }
        Log.d(tag, "startGattServer(): creating server")
        gattServer = TestGattServer(reactCtx)
        gattServer?.start()
    }

    @ReactMethod
    fun stopGattServer() {
        Log.d(tag, "stopGattServer(): stopping")
        gattServer?.stop()
        gattServer = null
    }

    // Step 1 - Locator scan
    @ReactMethod
    fun startScan() {
        if (scanning) return
        scanning = true
        scanner.start { hit ->
            val map = Arguments.createMap()
            map.putString("beaconId", hit.beaconId)
            map.putString("address", hit.address)
            map.putInt("rssi", hit.rssi)
            map.putDouble("ts", hit.ts.toDouble())
            map.putBoolean("isCompatible", hit.isCompatible)
            sendEvent("onScan", map)
        }
    }

    @ReactMethod
    fun stopScan() {
        scanning = false
        scanner.stop()
    }

    // Step 3 - Locator client
    @ReactMethod
    fun connectAndSendMessage(address: String, message: String, minRssi: Int) {
        // gattClient.sendMessage(address, message, minRssi) { ok, info ->
        //     val map = Arguments.createMap()
        //     map.putString("address", address)
        //     map.putBoolean("ok", ok)
        //     map.putString("info", info)
        //     sendEvent("onMessageStatus", map)
        // }

        Log.d(tag, "connectAndSendMessage(): $address min=$minRssi msg=$message")

        gattClient.sendMessage(address, message, minRssi) { ok, info ->
            emitMessageStatus(address, ok, info)
        }
    }

    @ReactMethod
    fun connectAndReadMessageIfAllowed(address: String, minRssi: Int) {
        Log.d(tag, "connectAndReadMessageIfAllowed(): $address min=$minRssi")

        gattClient.readMessageIfAllowed(address, minRssi) { ok, info ->
            emitMessageStatus(address, ok, info)
        }
    }

    // Step 4 - Background
    @ReactMethod
    fun registerBeaconForBackground(address: String) = prefs.setRegisteredAddress(address)

    @ReactMethod
    fun startBackgroundService() {
        val i = Intent(reactCtx, LocatorScanService::class.java)
        if (Build.VERSION.SDK_INT >= 26) reactCtx.startForegroundService(i)
        else reactCtx.startService(i)
        registerBgReceiver()
    }

    @ReactMethod
    fun stopBackgroundService() {
        reactCtx.stopService(Intent(reactCtx, LocatorScanService::class.java))
    }

    @ReactMethod
    fun isBluetoothEnabled(promise: Promise) {
        try {
            val pm = reactCtx.packageManager

            // Android 12+
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val hasConnect =
                        reactCtx.checkSelfPermission(
                                android.Manifest.permission.BLUETOOTH_CONNECT
                        ) == android.content.pm.PackageManager.PERMISSION_GRANTED

                if (!hasConnect) {
                    promise.reject("NO_PERMISSION", "BLUETOOTH_CONNECT not granted")
                    return
                }
            } else {
                // Android <= 11 (LEGACY)
                val hasBluetooth =
                        reactCtx.checkSelfPermission(android.Manifest.permission.BLUETOOTH) ==
                                android.content.pm.PackageManager.PERMISSION_GRANTED

                if (!hasBluetooth) {
                    promise.reject("NO_PERMISSION", "BLUETOOTH not granted")
                    return
                }
            }

            val manager = reactCtx.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
            val adapter = manager.adapter

            promise.resolve(adapter?.isEnabled == true)
        } catch (e: Throwable) {
            promise.reject("BT_ERROR", e.message, e)
        }
    }

    private fun registerBgReceiver() {
        if (bgReceiver != null) return
        bgReceiver =
                object : BroadcastReceiver() {
                    override fun onReceive(context: Context, intent: Intent) {
                        if (intent.action == "BLE_BG_HIT") {
                            val map = Arguments.createMap()
                            map.putString("address", intent.getStringExtra("address"))
                            map.putDouble("ts", intent.getLongExtra("ts", 0L).toDouble())
                            sendEvent("onBackgroundHit", map)
                        }
                    }
                }
        reactCtx.registerReceiver(bgReceiver, IntentFilter("BLE_BG_HIT"))
    }

    private fun sendEvent(name: String, params: WritableMap) {
        reactCtx.getJSModule(DeviceEventManagerModule.RCTDeviceEventEmitter::class.java)
                .emit(name, params)
    }

    @ReactMethod
    fun addListener(eventName: String) {
        // Required for NativeEventEmitter (no-op)
    }

    @ReactMethod
    fun removeListeners(count: Int) {
        // Required for NativeEventEmitter (no-op)
    }

    override fun initialize() {
        super.initialize()
        reactCtx.registerReceiver(receiver, IntentFilter(LocatorScanService.ACTION_BG_HIT))
    }

    override fun invalidate() {
        reactCtx.unregisterReceiver(receiver)
    }
    private val receiver =
            object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) {
                    if (intent.action == LocatorScanService.ACTION_BG_HIT) {
                        val mac = intent.getStringExtra("address") ?: return
                        val ts = intent.getLongExtra("ts", 0)

                        val map =
                                Arguments.createMap().apply {
                                    putString("address", mac)
                                    putDouble("ts", ts.toDouble())
                                }

                        reactCtx.getJSModule(
                                        DeviceEventManagerModule.RCTDeviceEventEmitter::class.java
                                )
                                .emit("onBackgroundHit", map)
                    }
                }
            }

    private fun emitMessageStatus(address: String, ok: Boolean, info: String) {
        val params =
                Arguments.createMap().apply {
                    putString("address", address)
                    putBoolean("ok", ok)
                    putString("info", info)
                }

        reactCtx.getJSModule(DeviceEventManagerModule.RCTDeviceEventEmitter::class.java)
                .emit("onMessageStatus", params)
    }
}
