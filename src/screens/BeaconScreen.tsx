import React, {useMemo, useState} from 'react';
import {View, Text, Button, StyleSheet} from 'react-native';
import {RNBleNative} from '../native/BleNative';


export default function BeaconScreen() {
  const beaconId = useMemo(() => Math.random().toString(36).slice(2, 10).toUpperCase(), []);
  const [adv, setAdv] = useState(false);
  const [gatt, setGatt] = useState(false);

  return (
    <View style={s.c}>
      <Text style={s.title}>Beacon ID</Text>
      <Text style={s.id}>{beaconId}</Text>

      <Button
        title={adv ? 'Stop Advertising' : 'Start Advertising (1s interval)'}
        onPress={() => {
          // console.log('RNBleNative =', RNBleNative);
          if (adv) { RNBleNative.stopBeacon(); setAdv(false); }
          else { RNBleNative.startBeacon(beaconId); setAdv(true); }
        }}
      />

      <View style={{height: 12}} />

      <Button
        title={gatt ? 'Stop GATT Server (Step 3)' : 'Start GATT Server (Step 3)'}
        onPress={() => {
          if (gatt) { RNBleNative.stopGattServer(); setGatt(false); }
          else { RNBleNative.startGattServer(); setGatt(true); }
        }}
      />
    </View>
  );
}

const s = StyleSheet.create({
  c: {flex: 1, padding: 16, justifyContent: 'center', gap: 10},
  title: {fontSize: 16, fontWeight: '700'},
  id: {fontSize: 28, fontWeight: '900', marginBottom: 16},
});
