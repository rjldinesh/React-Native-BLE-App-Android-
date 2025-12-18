import React, {useEffect, useState} from 'react';
import {View, Text, Button, StyleSheet} from 'react-native';
import {useRoute} from '@react-navigation/native';
import {getBleEventEmitter, RNBleNative} from '../native/BleNative';

type RouteParams = {
  address?: string;
};

export default function BackgroundScreen() {
  const route = useRoute();
  const {address: initialAddress} = (route.params as RouteParams) ?? {};

  const [address] = useState(initialAddress ?? '');
  const [running, setRunning] = useState(false);
  const [last, setLast] = useState<string>('—');

  useEffect(() => {
    const emitter = getBleEventEmitter();

    const sub = emitter.addListener('onBackgroundHit', (e: any) => {
      setLast(`${e.address} at ${new Date(e.ts).toLocaleTimeString()}`);
    });

    return () => sub?.remove();
  }, []);

  useEffect(() => {
    if (address) {
      RNBleNative.registerBeaconForBackground(address.toUpperCase());
    }
  }, [address]);

  return (
    <View style={s.c}>
      <Text style={s.h}>Step 4: Background detection</Text>
      <Text style={s.note}>
        Beacon registered for background detection
      </Text>

      <Text style={s.sub}>Beacon MAC</Text>
      <Text style={s.mono}>{address}</Text>

      <View style={{height: 16}} />

      <Button
        title={running ? 'Stop background service' : 'Start background service'}
        onPress={() => {
          if (running) {
            RNBleNative.stopBackgroundService();
            setRunning(false);
          } else {
            RNBleNative.startBackgroundService();
            setRunning(true);
          }
        }}
      />

      <View style={{height: 16}} />

      <Text style={s.sub}>Last detection</Text>
      <Text style={s.mono}>{last}</Text>
    </View>
  );
}

const s = StyleSheet.create({
  c: {flex: 1, padding: 12},
  h: {fontSize: 18, fontWeight: '900', marginBottom: 6},
  note: {opacity: 0.8, marginBottom: 10},
  sub: {fontWeight: '900', marginBottom: 4},
  mono: {fontFamily: 'monospace'},
});
