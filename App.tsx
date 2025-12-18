/**
 * Sample React Native App
 * https://github.com/facebook/react-native
 *
 * @format
 */

import React, {useEffect} from 'react';
import { Alert, Platform } from 'react-native';
import {NavigationContainer} from '@react-navigation/native';
import {createNativeStackNavigator} from '@react-navigation/native-stack';
import {initDb} from './src/db';
import {requestBlePermissions} from './src/permissions';

import HomeScreen from './src/screens/HomeScreen';
import BeaconScreen from './src/screens/BeaconScreen';
import LocatorScreen from './src/screens/LocatorScreen';
import BeaconDetailScreen from './src/screens/BeaconDetailScreen';
import BackgroundScreen from './src/screens/BackgroundScreen';
import RNBleNative from './src/native/BleNative';


export type RootStackParamList = {
  Home: undefined;
  Beacon: undefined;
  Locator: undefined;
  BeaconDetail: {
    beaconId: string;
    address: string;
  };
  Background: undefined;
};

const Stack = createNativeStackNavigator<RootStackParamList>();

export default function App() {
  useEffect(() => {
    let cancelled = false;

    (async () => {
      initDb();

      console.log(RNBleNative);

      const ok = await requestBlePermissions();
      if (!ok) {
  Alert.alert('Permission required', 'Bluetooth permission denied');
  return;
}

      // Delay BLE native access slightly
      if (Platform.OS === 'android') {
        setTimeout(async () => {
          if (cancelled) return;

          try {
            const isOn = await RNBleNative.isBluetoothEnabled();
            if (!isOn) {
              Alert.alert(
                'Bluetooth Off',
                'Please enable Bluetooth to use this app.'
              );
              return;
            }

            console.log('Permissions granted & Bluetooth ON');

          } catch (e) {
            console.log('BLE native not ready yet, skipping check');
          }
        }, 300);
      } else {
        console.log('Permissions granted (non-Android)');
      }
    })();

    return () => {
      cancelled = true;
    };
  }, []);

  return (
    <NavigationContainer>
      <Stack.Navigator>
        <Stack.Screen name="Home" component={HomeScreen} options={{title: 'BLE Home Test'}} />
        <Stack.Screen name="Beacon" component={BeaconScreen} options={{title: 'Beacon Mode'}} />
        <Stack.Screen name="Locator" component={LocatorScreen} options={{title: 'Locator Mode'}} />
        <Stack.Screen name="BeaconDetail" component={BeaconDetailScreen} options={{title: 'Single Beacon'}} />
        {/* <Stack.Screen name="Step3" component={Step3Screen} options={{title: 'Data Exchange'}} /> */}
        <Stack.Screen name="Background" component={BackgroundScreen} options={{title: 'Background Detection'}} />
      </Stack.Navigator>
    </NavigationContainer>
  );
}