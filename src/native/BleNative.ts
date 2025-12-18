import { NativeModules, NativeEventEmitter, Platform } from 'react-native';

const MODULE = NativeModules.RNBleNative;

/**
 * DEV warning (safe)
 */
if (__DEV__ && Platform.OS === 'android' && !MODULE) {
  console.warn(
    'RNBleNative native module is not linked. ' +
    'Did you rebuild the app after adding the native module?'
  );
}

/**
 * Types
 */

export type ScanEvent = {
  beaconId: string;
  address: string;
  rssi: number;
  ts: number;
  isCompatible: boolean;
};

export type MessageStatusEvent = {
  address: string;
  ok: boolean;
  info: string;
};

/**
 * Internal guard
 */
function getNative() {
  if (!MODULE) {
    throw new Error(
      'RNBleNative is not available. ' +
      'Did you rebuild the app and are you running on Android?'
    );
  }
  return MODULE;
}

/**
 * JS API
 */
export const RNBleNative = {
  startBeacon: (beaconId: string) =>
    getNative().startBeacon(beaconId),

  stopBeacon: () =>
    getNative().stopBeacon(),

  startGattServer: () =>
    getNative().startGattServer(),

  stopGattServer: () =>
    getNative().stopGattServer(),

  startScan: () =>
    getNative().startScan(),

  stopScan: () =>
    getNative().stopScan(),

  connectAndSendMessage: (
    address: string,
    message: string,
    minRssi: number = -100
  ) =>
    getNative().connectAndSendMessage(address, message, minRssi),

  connectAndReadMessageIfAllowed: (
    address: string,
    minRssi: number = -100
  ) =>
    getNative().connectAndReadMessageIfAllowed(address, minRssi),

  registerBeaconForBackground: (address: string) =>
    getNative().registerBeaconForBackground(address),

  startBackgroundService: () =>
    getNative().startBackgroundService(),

  stopBackgroundService: () =>
    getNative().stopBackgroundService(),

  isBluetoothEnabled: async (): Promise<boolean> =>
    getNative().isBluetoothEnabled(),
};

/**
 * ✅ Lazy Event Emitter (IMPORTANT)
 * - Prevents RN warnings
 * - Safe with fast refresh
 * - Safe when module is temporarily unavailable
 */

let _bleEmitter: NativeEventEmitter | null = null;

export function getBleEventEmitter(): NativeEventEmitter {
  if (!_bleEmitter) {
    if (!MODULE || Platform.OS !== 'android') {
      throw new Error('BleEventEmitter is only available on Android');
    }
    _bleEmitter = new NativeEventEmitter(MODULE);
  }
  return _bleEmitter;
}

export default RNBleNative;
