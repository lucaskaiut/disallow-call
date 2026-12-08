import { useState } from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';

import CallBlocker from '../../modules/call-blocker';
import { useBlocker } from '../lib/blocker';
import { colors } from '../lib/theme';

const STEPS = [
  'Toda ligação recebida é recusada antes de o telefone tocar, inclusive de contatos.',
  'Cada tentativa fica registrada aqui, com número, nome do contato e horário.',
  'Você continua fazendo ligações normalmente pelo teclado do app.',
];

export function SetupScreen() {
  const { requestDefault } = useBlocker();
  const [error, setError] = useState<string | null>(null);

  async function activate() {
    setError(null);
    try {
      await requestDefault();
    } catch (e) {
      setError(e instanceof Error ? e.message : String(e));
    }
  }

  return (
    <SafeAreaView style={styles.root}>
      <View style={styles.body}>
        <View style={styles.badge}>
          <View style={styles.badgeRing} />
          <View style={styles.badgeBar} />
        </View>
        <Text style={styles.title}>Bloquear todas as ligações</Text>
        <Text style={styles.lead}>
          Para recusar qualquer chamada, este app precisa ser o app de telefone padrão.
        </Text>
        {STEPS.map((step, i) => (
          <View key={i} style={styles.step}>
            <Text style={styles.stepIndex}>{i + 1}</Text>
            <Text style={styles.stepText}>{step}</Text>
          </View>
        ))}
      </View>

      <View style={styles.footer}>
        {error && <Text style={styles.error}>{error}</Text>}
        <Pressable style={({ pressed }) => [styles.primary, pressed && styles.pressed]} onPress={activate}>
          <Text style={styles.primaryText}>Definir como app de telefone</Text>
        </Pressable>
        <Pressable onPress={() => CallBlocker.openDefaultAppsSettings()} hitSlop={8}>
          <Text style={styles.secondary}>Abrir configurações de apps padrão</Text>
        </Pressable>
        <Text style={styles.note}>
          Para desativar o bloqueio, volte o app de telefone padrão para o original do aparelho.
        </Text>
      </View>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.bg, paddingHorizontal: 24 },
  body: { flex: 1, justifyContent: 'center' },
  badge: {
    width: 64,
    height: 64,
    marginBottom: 28,
    alignItems: 'center',
    justifyContent: 'center',
  },
  badgeRing: {
    position: 'absolute',
    width: 64,
    height: 64,
    borderRadius: 32,
    borderWidth: 6,
    borderColor: colors.block,
  },
  badgeBar: { width: 52, height: 6, backgroundColor: colors.block, transform: [{ rotate: '-45deg' }] },
  title: { color: colors.text, fontSize: 28, fontWeight: '700', marginBottom: 12 },
  lead: { color: colors.muted, fontSize: 16, lineHeight: 23, marginBottom: 28 },
  step: { flexDirection: 'row', marginBottom: 16, gap: 14 },
  stepIndex: {
    color: colors.block,
    fontSize: 14,
    fontWeight: '700',
    width: 24,
    height: 24,
    borderRadius: 12,
    textAlign: 'center',
    lineHeight: 24,
    backgroundColor: colors.blockSoft,
  },
  stepText: { color: colors.text, fontSize: 15, lineHeight: 22, flex: 1 },
  footer: { paddingBottom: 16, gap: 16 },
  primary: { backgroundColor: colors.block, borderRadius: 14, paddingVertical: 17, alignItems: 'center' },
  pressed: { opacity: 0.8 },
  primaryText: { color: '#fff', fontSize: 16, fontWeight: '700' },
  secondary: { color: colors.accent, fontSize: 15, textAlign: 'center' },
  note: { color: colors.faint, fontSize: 13, textAlign: 'center', lineHeight: 18 },
  error: { color: colors.block, fontSize: 14, textAlign: 'center' },
});
