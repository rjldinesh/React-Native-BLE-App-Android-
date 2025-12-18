package com.rnbletestapp.service

import android.app.*
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.rnbletestapp.MainActivity
import com.rnbletestapp.R

object Notifier {

  private const val CHANNEL_ID = "ble_bg"
  private const val FG_ID = 1001
  private const val HIT_ID = 1002

  fun foregroundNotification(ctx: Context): Notification {
    createChannel(ctx)

    val intent = Intent(ctx, MainActivity::class.java)
    val pi = PendingIntent.getActivity(
      ctx, 0, intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    return NotificationCompat.Builder(ctx, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_ble) 
      .setContentTitle("BLE background scan")
      .setContentText("Looking for registered beacon")
      .setContentIntent(pi)
      .setOngoing(true)
      .build()
  }

  fun beaconInRange(ctx: Context, mac: String) {
    createChannel(ctx)

    val intent = Intent(ctx, MainActivity::class.java)
    val pi = PendingIntent.getActivity(
      ctx, 1, intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val n = NotificationCompat.Builder(ctx, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_ble)
      .setContentTitle("Beacon in range")
      .setContentText(mac)
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setAutoCancel(true)
      .setContentIntent(pi)
      .build()

    val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    nm.notify(HIT_ID, n)
  }

  private fun createChannel(ctx: Context) {
    if (Build.VERSION.SDK_INT < 26) return
    val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val ch = NotificationChannel(
      CHANNEL_ID,
      "BLE Background",
      NotificationManager.IMPORTANCE_DEFAULT
    )
    nm.createNotificationChannel(ch)
  }

  fun beaconOutOfRange(ctx: Context) {
    createChannel(ctx)
  
    val n = NotificationCompat.Builder(ctx, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_ble)
      .setContentTitle("Beacon out of range")
      .setContentText("Registered beacon is no longer nearby")
      .setAutoCancel(true)
      .build()
  
    val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    nm.notify(2003, n)
  }
  
}
