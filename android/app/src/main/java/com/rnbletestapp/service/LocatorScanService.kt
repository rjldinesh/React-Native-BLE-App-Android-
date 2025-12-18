package com.rnbletestapp.service

import android.app.Service
import android.content.Intent
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import com.rnbletestapp.ble.TestBleScanner
import com.rnbletestapp.service.Notifier
import com.rnbletestapp.pref.Preferences

class LocatorScanService : Service() {

  private val handler = Handler(Looper.getMainLooper())
  private val prefs by lazy { Preferences(this) }
  private val scanner by lazy { TestBleScanner(this) }

  // Battery-friendly duty cycle
  private val scanMs = 5_000L
  private val sleepMs = 55_000L

  // Prevent repeated notifications
  private var inRange = false

  override fun onCreate() {
    super.onCreate()
    startForeground(
      NOTIF_FG_ID,
      Notifier.foregroundNotification(this)
    )
    cycle()
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    return START_STICKY
  }

  private fun cycle() {
    val target = prefs.getRegisteredAddress()?.uppercase()

    if (target == null) {
      handler.postDelayed({ cycle() }, sleepMs)
      return
    }

    scanner.start { hit ->
      val addr = hit.address.uppercase()
      if (!inRange && addr == target) {
        inRange = true

        // 1️⃣ Show notification
        Notifier.beaconInRange(this, addr)

        // 2️⃣ Broadcast to RN (best-effort)
        val i = Intent(ACTION_BG_HIT).apply {
          putExtra("address", addr)
          putExtra("ts", hit.ts)
        }
        sendBroadcast(i)
      }
    }

    // Stop scan after scan window
    handler.postDelayed({
      scanner.stop()
      inRange = false
      handler.postDelayed({ cycle() }, sleepMs)
    }, scanMs)
  }

  override fun onDestroy() {
    scanner.stop()
    handler.removeCallbacksAndMessages(null)
    super.onDestroy()
  }

  override fun onBind(intent: Intent?): IBinder? = null

  companion object {
    const val ACTION_BG_HIT = "BLE_BG_HIT"
    private const val NOTIF_FG_ID = 1001
  }
}
