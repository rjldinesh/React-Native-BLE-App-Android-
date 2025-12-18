import React from 'react';
import {View, Button, StyleSheet, Text} from 'react-native';
import type {NativeStackScreenProps} from '@react-navigation/native-stack';
import type {RootStackParamList} from '../../App';

type Props = NativeStackScreenProps<RootStackParamList, 'Home'>;

export default function HomeScreen({navigation}: Props) {
  return (
    <View style={s.c}>
      <Text style={s.h}>Two phones, one APK</Text>
      <Button title="Beacon Mode (Phone A)" onPress={() => navigation.navigate('Beacon')} />
      <View style={s.sp} />
      <Button title="Locator Mode (Phone B)" onPress={() => navigation.navigate('Locator')} />
      <View style={s.sp} />
  
    </View>
  );
}

const s = StyleSheet.create({
  c: {flex: 1, padding: 16, justifyContent: 'center', gap: 10},
  sp: {height: 8},
  h: {fontSize: 18, fontWeight: '700', marginBottom: 12},
});
