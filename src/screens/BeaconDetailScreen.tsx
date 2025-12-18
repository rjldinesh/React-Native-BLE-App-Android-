import React, { useEffect, useState } from 'react';
import {
  View,
  Text,
  Button,
  FlatList,
  StyleSheet,
  TextInput,
  ScrollView
} from 'react-native';
import type { NativeStackScreenProps } from '@react-navigation/native-stack';
import type { RootStackParamList } from '../../App';
import {useNavigation} from '@react-navigation/native';
import { getRecentSamples, Sample, clearDb } from '../db';
import { estimateLocation } from '../estimate';
import { RNBleNative, getBleEventEmitter } from '../native/BleNative';



type BeaconDetailsProps = {
  route: {
    params: {
      beaconId: string;
      address: string;
    };
  };
};

type Props = NativeStackScreenProps<
  RootStackParamList,
  'BeaconDetail'
>;

export default function BeaconDetailScreen({ route }: Props) {
  const { beaconId, address } = route.params;

  const [samples, setSamples] = useState<Sample[]>([]);


  async function refresh() {
    setSamples(await getRecentSamples(beaconId, 60));
  }
  const navigation = useNavigation<any>();

  useEffect(() => {
    refresh();
    const t = setInterval(refresh, 1500);
    return () => clearInterval(t);
  }, [beaconId]);

  const est = estimateLocation(samples);
  const latest = samples[0];

  const [msg, setMsg] = useState('hello from locator');
  const [minRssi, setMinRssi] = useState('-70');

  type Status = 'idle' | 'sending' | 'reading';

  const [status, setStatus] = useState<Status>('idle');
  const [statusText, setStatusText] = useState('—');

  useEffect(() => {
    const sub = getBleEventEmitter().addListener(
      'onMessageStatus',
      e => {
        setStatus('idle');

        if (e.ok) {
          setStatusText(`✅ ${e.info}`);
        } else {
          setStatusText(`❌ ${e.info}`);
        }
      },
    );

    return () => sub.remove();
  }, []);

  return (
    <ScrollView
      style={s.c}
      contentContainerStyle={{ paddingBottom: 32 }}
      keyboardShouldPersistTaps="handled"
    >

      <View style={s.headerRow}>
        <Text style={s.h}>{beaconId}</Text>

        <Button
          title="Background Mode"
          onPress={() =>
            navigation.navigate('Background', {
              address: address, // or beacon.address
            })
          }
        />
      </View>
      <Text style={{ opacity: 0.7 }}>MAC: {address}</Text>

      <View style={{ height: 6 }} />
      <Text>Latest RSSI: {latest?.rssi ?? '—'}</Text>

      <View style={{ height: 10 }} />

      <Text style={s.sub}>Estimated location (weighted average)</Text>
      <Text>
        {est
          ? `lat ${est.lat.toFixed(6)}, lng ${est.lng.toFixed(
            6,
          )} (n=${est.n})`
          : 'No GPS samples yet.'}
      </Text>

      <Text style={s.sub}>GATT data exchange</Text>

      <TextInput
        style={s.in}
        value={msg}
        onChangeText={setMsg}
        placeholder="message"
      />

      <TextInput
        style={s.in}
        value={minRssi}
        onChangeText={setMinRssi}
        keyboardType="numeric"
        placeholder="-70"
      />



      <Button
        title="Send message to beacon"
        disabled={status !== 'idle'}
        onPress={() => {
          setStatus('sending');
          setStatusText('Sending...');
          RNBleNative.connectAndSendMessage(
            address.trim(),
            msg,
            Number(minRssi),
          );
        }}
      />



      <View style={{ height: 8 }} />

      <Button
        title="Read message back"
        disabled={status !== 'idle'}
        onPress={() => {
          setStatus('reading');
          setStatusText('Reading...');
          RNBleNative.connectAndReadMessageIfAllowed(
            address.trim(),
            Number(minRssi),
          );
        }}
      />

      <View style={{ height: 8 }} />
      <Text style={s.mono}>State: {status}</Text>
      <Text style={s.mono}>Result: {statusText}</Text>

      <View style={{ height: 12 }} />
      <View style={s.rowButtons}>
        <View style={s.btn}>
          <Button title="Refresh" onPress={refresh} />
        </View>

        <View style={s.btn}>
          <Button
            title="Clear Data"
            color="#d9534f"
            onPress={async () => {
              await clearDb();
              setSamples([]);
            }}
          />
        </View>
      </View>

      <View style={{ height: 16 }} />
      <Text style={s.sub}>Recent samples</Text>

      <View style={{ height: 24 }} />
      <FlatList
        data={samples}
        scrollEnabled={false}
        keyExtractor={it => String(it.id)}
        renderItem={({ item }) => (
          <View style={s.row}>
            <Text style={{ fontWeight: '700' }}>{item.rssi}</Text>
            <Text style={s.mono}>
              {item.lat?.toFixed(5) ?? '—'},
              {item.lng?.toFixed(5) ?? '—'}
            </Text>
            <Text style={s.mono}>
              {new Date(item.ts).toLocaleTimeString()}
            </Text>
          </View>
        )}
      />

      {/* ===================== STEP 3 ===================== */}

    </ScrollView>
  );
}

const s = StyleSheet.create({
  c: { flex: 1, padding: 12 },
  h: { fontSize: 22, fontWeight: '900', marginBottom: 6 },
  sub: {
    fontSize: 14,
    fontWeight: '800',
    marginBottom: 6,
    marginTop: 6,
  },
  row: {
    paddingVertical: 8,
    borderBottomWidth: 1,
    borderBottomColor: '#eee',
    flexDirection: 'row',
    justifyContent: 'space-between',
  },
  mono: { fontFamily: 'monospace', opacity: 0.85 },
  in: {
    borderWidth: 1,
    borderColor: '#ddd',
    padding: 10,
    borderRadius: 8,
    marginBottom: 8,
  },
  rowButtons: {
    flexDirection: 'row',
    justifyContent: 'space-between',
  },

  btn: {
    flex: 1,
    marginHorizontal: 4,
  },
  headerRow: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
  },
});
