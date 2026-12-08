import { useLocalSearchParams } from 'expo-router';
import { useState } from 'react';
import { Alert, Pressable, StyleSheet, Text, View } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';

import { useBlocker } from '../../lib/blocker';
import { colors, font } from '../../lib/theme';

const KEYS: [string, string][] = [
  ['1', ''], ['2', 'ABC'], ['3', 'DEF'],
  ['4', 'GHI'], ['5', 'JKL'], ['6', 'MNO'],
  ['7', 'PQRS'], ['8', 'TUV'], ['9', 'WXYZ'],
  ['*', ''], ['0', '+'], ['#', ''],
];

function sanitize(raw?: string) {
  return (raw ?? '').replace(/[^\d+*#]/g, '');
}

export default function DialScreen() {
  const { numero } = useLocalSearchParams<{ numero?: string }>();
  const { call } = useBlocker();
  const [number, setNumber] = useState(() => sanitize(numero));
  const [lastParam, setLastParam] = useState(numero);

  // Número vindo de deep link (outro app pediu para discar) ou de "Ligar de volta".
  if (numero !== lastParam) {
    setLastParam(numero);
    if (numero) setNumber(sanitize(numero));
  }

  async function dial() {
    if (!number) return;
    try {
      await call(number);
    } catch (e) {
      Alert.alert('Não foi possível ligar', e instanceof Error ? e.message : String(e));
    }
  }

  return (
    <SafeAreaView style={styles.root} edges={['top']}>
      <View style={styles.display}>
        <Text style={styles.number} numberOfLines={1} adjustsFontSizeToFit>
          {number || ' '}
        </Text>
      </View>

      <View style={styles.pad}>
        {KEYS.map(([digit, letters]) => (
          <Pressable
            key={digit}
            style={({ pressed }) => [styles.key, pressed && styles.keyPressed]}
            onPress={() => setNumber((n) => n + digit)}
            onLongPress={digit === '0' ? () => setNumber((n) => n + '+') : undefined}>
            <Text style={styles.keyDigit}>{digit}</Text>
            <Text style={styles.keyLetters}>{letters}</Text>
          </Pressable>
        ))}
      </View>

      <View style={styles.actions}>
        <View style={styles.side} />
        <Pressable
          style={({ pressed }) => [styles.callButton, !number && styles.disabled, pressed && styles.keyPressed]}
          onPress={dial}
          disabled={!number}>
          <Text style={styles.callText}>Ligar</Text>
        </Pressable>
        <Pressable
          style={styles.side}
          onPress={() => setNumber((n) => n.slice(0, -1))}
          onLongPress={() => setNumber('')}
          disabled={!number}
          hitSlop={12}>
          <Text style={[styles.backspace, !number && styles.hidden]}>Apagar</Text>
        </Pressable>
      </View>
    </SafeAreaView>
  );
}

const KEY = 76;

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.bg, justifyContent: 'flex-end', paddingBottom: 24 },
  display: { flex: 1, justifyContent: 'center', paddingHorizontal: 28 },
  number: { color: colors.text, fontSize: 38, textAlign: 'center', fontFamily: font.mono, letterSpacing: 1 },
  pad: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    justifyContent: 'center',
    alignSelf: 'center',
    width: KEY * 3 + 28 * 3,
    rowGap: 14,
    columnGap: 28,
  },
  key: {
    width: KEY,
    height: KEY,
    borderRadius: KEY / 2,
    backgroundColor: colors.surfaceRaised,
    alignItems: 'center',
    justifyContent: 'center',
  },
  keyPressed: { opacity: 0.6 },
  keyDigit: { color: colors.text, fontSize: 30, fontWeight: '400' },
  keyLetters: { color: colors.faint, fontSize: 10, letterSpacing: 1.5, height: 13 },
  actions: { flexDirection: 'row', alignItems: 'center', justifyContent: 'center', marginTop: 22 },
  side: { width: 96, alignItems: 'center' },
  callButton: {
    width: 150,
    height: 64,
    borderRadius: 32,
    backgroundColor: colors.call,
    alignItems: 'center',
    justifyContent: 'center',
  },
  disabled: { opacity: 0.4 },
  callText: { color: '#fff', fontSize: 18, fontWeight: '700' },
  backspace: { color: colors.muted, fontSize: 15 },
  hidden: { opacity: 0 },
});
