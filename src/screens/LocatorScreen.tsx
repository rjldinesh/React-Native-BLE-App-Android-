import React, {useEffect, useRef, useState} from 'react';
import {View, Text, Button, FlatList, TouchableOpacity, StyleSheet} from 'react-native';
import type {NativeStackScreenProps} from '@react-navigation/native-stack';
import type {RootStackParamList} from '../../App';
import {getBleEventEmitter, RNBleNative, ScanEvent} from '../native/BleNative';
import {getOneFix} from '../gps';
import {insertSample, clearDb} from '../db';
import {SAMPLE_THROTTLE_MS} from '../constants';

type Props = NativeStackScreenProps<RootStackParamList, 'Locator'>;

export default function LocatorScreen({navigation}: Props) {
  const [scanning, setScanning] = useState(false);
  const [devices, setDevices] = useState<Record<string, ScanEvent>>({});
  const lastWriteRef = useRef<Record<string, number>>({});

  useEffect(() => {
    const emitter = getBleEventEmitter();

    const sub = emitter.addListener('onScan', async (e: ScanEvent) => {
      setDevices(prev => ({...prev, [e.address]: e}));

      const k = e.beaconId;
      const last = lastWriteRef.current[k] ?? 0;
      if (Date.now() - last < SAMPLE_THROTTLE_MS) return;
      lastWriteRef.current[k] = Date.now();

      const fix = await getOneFix();
      await insertSample({
        beaconId: e.beaconId,
        address: e.address,
        rssi: e.rssi,
        lat: fix?.lat ?? null,
        lng: fix?.lng ?? null,
        ts: e.ts,
      });
    });

    return () => sub?.remove();
  }, []);

  const rows = Object.values(devices).sort((a, b) => b.ts - a.ts);

  return (
    <View style={s.c}>
      <View style={s.row}>
        <Button
          title={scanning ? 'Stop Scan' : 'Start Scan'}
          onPress={() => {
            if (scanning) { RNBleNative.stopScan(); setScanning(false); }
            else { RNBleNative.startScan(); setScanning(true); }
          }}
        />
        <Button title="Clear Data" onPress={() => clearDb()} />
      </View>

      <Text style={s.note}>Tap a beacon to enter Single Beacon Mode (Step 2).</Text>

      <FlatList
        data={rows}
        keyExtractor={it => it.address}
        renderItem={({item}) => (
          <TouchableOpacity
            style={[s.card, item.isCompatible ? s.good : s.bad]}
            onPress={() =>
              navigation.navigate('BeaconDetail', {
                beaconId: item.beaconId,
                address: item.address, // ← MAC ADDRESS
              })             
             }>
            <Text style={s.cardTitle}>{item.beaconId}</Text>
            <Text>Address: {item.address}</Text>
            <Text>RSSI: {item.rssi}</Text>
          </TouchableOpacity>
        )}
      />
    </View>
  );
}

const s = StyleSheet.create({
  c: {flex: 1, padding: 12},
  row: {flexDirection: 'row', justifyContent: 'space-between', gap: 12, marginBottom: 12},
  note: {marginBottom: 10, opacity: 0.8},
  card: {padding: 12, borderRadius: 12, marginBottom: 10},
  cardTitle: {fontSize: 16, fontWeight: '800', marginBottom: 6},
  good: {backgroundColor: '#e9f7ef'},
  bad: {backgroundColor: '#fdecea'},
});
