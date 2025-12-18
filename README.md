# RNBleTestApp

> **React Native + Native Android BLE Test Application (Android only)**

**Author:** Dinesh R

---

## 📌 Overview

`RNBleTestApp` is a **developer-focused test project** that demonstrates how to implement **Bluetooth Low Energy (BLE)** functionality in a **React Native** application by delegating all BLE-critical logic to **native Android (Kotlin)**.

The project is designed to work around **Android BLE background limitations** by handling scanning, advertising, GATT server/client, and long-running operations entirely on the native side, while keeping the React Native layer thin and reliable.

This repository is intended for **learning, experimentation, and architectural reference**, not as a production-ready BLE SDK.

---

## 🎯 Goals

* Demonstrate **React Native ↔ Android Native BLE integration**
* Keep all BLE logic out of JavaScript
* Support background BLE scanning and advertising
* Provide a clean and understandable BLE architecture
* Serve as a reference for developers building BLE-heavy apps

---

## 🧱 Architecture

```
React Native (UI Layer)
   |
   | NativeModules + EventEmitter
   v
Native Android (Kotlin)
   |
   ├── BLE Scanning
   ├── BLE Advertising
   ├── GATT Server / Client
   ├── Foreground & Background Services
   └── Shared Preferences
```

### Key Design Principles

* ❌ No BLE logic in JavaScript
* ✅ All BLE operations handled in Kotlin
* ✅ JS only triggers actions and listens to events
* ✅ Designed to minimize Android background restrictions

---

## 📁 Project Structure

```
android/app/src/main/java/com/rnbletestapp
├── ble
│   ├── TestAdvertiseBle.kt      # BLE advertising logic
│   ├── TestBleScanner.kt        # BLE scanning logic
│   ├── TestGattClient.kt        # GATT client implementation
│   ├── TestGattServer.kt        # GATT server implementation
│   └── TestUuids.kt             # BLE UUID constants
│
├── pref
│   └── Preferences.kt           # SharedPreferences helper
│
├── service
│   ├── LocatorScanService.kt    # Foreground/background scan service
│   └── Notifier.kt              # Notification helper
│
├── RNBleNativeModule.kt         # React Native native module
├── RNBleNativePackage.kt        # Module registration
├── MainActivity.kt
└── MainApplication.kt
```

---

## 🔗 React Native Bridge

The native BLE layer is exposed to React Native using a custom native module:

```ts
NativeModules.RNBleNative
```

### High-Level Capabilities

* Start / stop BLE advertising
* Start / stop BLE scanning
* Start / stop GATT server
* Connect to BLE device and send messages
* Bluetooth adapter state checks
* Android SDK version access
* Emit native events to JavaScript

The JavaScript layer intentionally remains minimal to avoid BLE instability.

---

## 📡 Native → JS Events

Native Android emits events using `NativeEventEmitter`.

Typical events include:

* Scan results
* Device connection updates
* Message delivery status
* Error or compatibility states

---

## 🛠️ Development Setup

### Prerequisites

* Node.js >= 18
* React Native CLI
* Android Studio
* Physical Android device with BLE support

> ⚠️ BLE scanning and advertising are unreliable on emulators. A real device is required.

---

### Install Dependencies

```bash
npm install
# or
yarn install
```

---

### Run the App (Android)

```bash
npx react-native run-android
```

---

## 🔐 Android Permissions

This project supports modern Android BLE permission requirements:

* `BLUETOOTH_SCAN`
* `BLUETOOTH_ADVERTISE`
* `BLUETOOTH_CONNECT`
* `ACCESS_FINE_LOCATION`
* Foreground service permissions (for background scanning)

Android 12+ permission handling is fully considered.

---

## ⚠️ Important Notes

* This is a **test / reference project**
* Not optimized for battery usage
* Not hardened for production security
* BLE behavior varies by device manufacturer
* Background BLE reliability depends on OEM restrictions

---

## 🧪 Intended Use Cases

* BLE proof-of-concepts
* Learning React Native native modules
* Testing Android BLE background behavior
* Reference architecture for BLE-based apps

---

## 📄 License

This project is provided for **educational and development purposes**.

You are free to use, modify, and adapt it at your own risk.

---

## 👤 Author

**Dinesh R**
Android & React Native Developer

---

> If you plan to publish this repository publicly, consider sanitizing UUIDs, device identifiers, and any environment-specific values.
