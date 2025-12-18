package com.rnbletestapp.pref

import android.content.Context

class Preferences(ctx: Context) {
  private val sp = ctx.getSharedPreferences("ble_native_prefs", Context.MODE_PRIVATE)

  fun setRegisteredAddress(addr: String) = sp.edit().putString("registered_addr", addr).commit()
  fun getRegisteredAddress(): String? = sp.getString("registered_addr", null)

  fun setLatestMessage(msg: String) = sp.edit().putString("latest_msg", msg).commit()
  fun getLatestMessage(): String = sp.getString("latest_msg", "") ?: ""

  fun setMinRssi(minRssi: Int) = sp.edit().putInt("min_rssi", minRssi).commit()
  fun getMinRssi(): Int = sp.getInt("min_rssi", -100)
}
