package com.rnbletestapp.ble

import java.util.UUID

object TestBleUuids {
    val SERVICE = UUID.fromString("0000feed-0000-1000-8000-00805f9b34fb")
    val CHAR_IN = UUID.fromString("0000feed-0001-1000-8000-00805f9b34fb")   // write
    val CHAR_OUT = UUID.fromString("0000feed-0002-1000-8000-00805f9b34fb")  // read
}