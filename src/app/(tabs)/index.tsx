import { router } from 'expo-router';
import { useMemo, useState } from 'react';
import { Alert, Pressable, RefreshControl, SectionList, StyleSheet, Text, View } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';

import type { BlockedCall } from '../../../modules/call-blocker';
import { useBlocker } from '../../lib/blocker';
import { dayKey, formatDay, formatPhone, formatTime, numberKey } from '../../lib/format';
import { colors, font } from '../../lib/theme';

type Section = { key: string; title: string; data: BlockedCall[] };

function groupCalls(calls: BlockedCall[]) {
  const countByNumber = new Map<string, number>();
  const byDay = new Map<string, Section>();
  const todayKey = dayKey(Date.now());
  let today = 0;
  for (const c of calls) {
    const nk = numberKey(c.number);
    countByNumber.set(nk, (countByNumber.get(nk) ?? 0) + 1);
    const dk = dayKey(c.timestamp);
    if (dk === todayKey) today++;
    if (!byDay.has(dk)) byDay.set(dk, { key: dk, title: formatDay(c.timestamp), data: [] });
    byDay.get(dk)!.data.push(c);
  }
  return { sections: [...byDay.values()], countByNumber, today };
}

export default function BlockedScreen() {
  const { calls, loading, refresh, remove, clear } = useBlocker();
  const [refreshing, setRefreshing] = useState(false);

  const { sections, countByNumber, today } = useMemo(() => groupCalls(calls), [calls]);

  async function onRefresh() {
    setRefreshing(true);
    await refresh();
    setRefreshing(false);
  }

  function openActions(call: BlockedCall) {
    const label = call.name ?? formatPhone(call.number);
    const buttons = [
      ...(call.number
        ? [{ text: 'Ligar de volta', onPress: () => router.navigate({ pathname: '/discar', params: { numero: call.number! } }) }]
        : []),
      { text: 'Apagar registro', style: 'destructive' as const, onPress: () => remove(call.id) },
      { text: 'Cancelar', style: 'cancel' as const },
    ];
    Alert.alert(label, `Bloqueada às ${formatTime(call.timestamp)}`, buttons);
  }

  function confirmClear() {
    Alert.alert('Apagar histórico', 'Todos os registros de chamadas bloqueadas serão apagados.', [
      { text: 'Cancelar', style: 'cancel' },
      { text: 'Apagar', style: 'destructive', onPress: clear },
    ]);
  }

  return (
    <SafeAreaView style={styles.root} edges={['top']}>
      <View style={styles.header}>
        <View style={styles.statusRow}>
          <View style={styles.dot} />
          <Text style={styles.status}>Bloqueio ativo · todas as chamadas</Text>
        </View>
        <View style={styles.stats}>
          <Stat value={today} label="hoje" />
          <Stat value={calls.length} label="no total" />
          <Stat value={countByNumber.size} label="números" />
        </View>
      </View>

      <SectionList
        sections={sections}
        keyExtractor={(item) => String(item.id)}
        stickySectionHeadersEnabled={false}
        refreshControl={<RefreshControl refreshing={refreshing} onRefresh={onRefresh} tintColor={colors.muted} />}
        contentContainerStyle={sections.length === 0 ? styles.emptyContainer : styles.listContent}
        renderSectionHeader={({ section }) => <Text style={styles.sectionTitle}>{section.title}</Text>}
        renderItem={({ item }) => (
          <Row call={item} repeats={countByNumber.get(numberKey(item.number)) ?? 1} onPress={() => openActions(item)} />
        )}
        ListEmptyComponent={
          loading ? undefined : (
            <View style={styles.empty}>
              <Text style={styles.emptyTitle}>Nenhuma chamada bloqueada</Text>
              <Text style={styles.emptyText}>Quando alguém ligar, o número aparece aqui.</Text>
            </View>
          )
        }
        ListFooterComponent={
          calls.length > 0 ? (
            <Pressable onPress={confirmClear} style={styles.clear} hitSlop={8}>
              <Text style={styles.clearText}>Apagar histórico</Text>
            </Pressable>
          ) : undefined
        }
      />
    </SafeAreaView>
  );
}

function Stat({ value, label }: { value: number; label: string }) {
  return (
    <View style={styles.stat}>
      <Text style={styles.statValue}>{value}</Text>
      <Text style={styles.statLabel}>{label}</Text>
    </View>
  );
}

function Row({ call, repeats, onPress }: { call: BlockedCall; repeats: number; onPress: () => void }) {
  const phone = formatPhone(call.number);
  return (
    <Pressable style={({ pressed }) => [styles.row, pressed && styles.rowPressed]} onPress={onPress}>
      <View style={styles.rowMain}>
        <Text style={styles.rowTitle} numberOfLines={1}>
          {call.name ?? phone}
        </Text>
        <Text style={styles.rowSub} numberOfLines={1}>
          {call.name ? phone : call.number ? 'Desconhecido' : 'Identificação oculta'}
          {repeats > 1 ? `  ·  ${repeats} tentativas` : ''}
        </Text>
      </View>
      <Text style={styles.rowTime}>{formatTime(call.timestamp)}</Text>
    </Pressable>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.bg },
  header: { paddingHorizontal: 20, paddingTop: 16, paddingBottom: 8 },
  statusRow: { flexDirection: 'row', alignItems: 'center', gap: 8, marginBottom: 18 },
  dot: { width: 8, height: 8, borderRadius: 4, backgroundColor: colors.block },
  status: { color: colors.muted, fontSize: 14 },
  stats: {
    flexDirection: 'row',
    backgroundColor: colors.surface,
    borderRadius: 16,
    borderWidth: StyleSheet.hairlineWidth,
    borderColor: colors.border,
    paddingVertical: 16,
  },
  stat: { flex: 1, alignItems: 'center' },
  statValue: { color: colors.text, fontSize: 26, fontWeight: '700', fontFamily: font.mono },
  statLabel: { color: colors.muted, fontSize: 13, marginTop: 2 },
  listContent: { paddingBottom: 24 },
  sectionTitle: {
    color: colors.faint,
    fontSize: 13,
    fontWeight: '600',
    textTransform: 'uppercase',
    letterSpacing: 0.6,
    paddingHorizontal: 20,
    paddingTop: 20,
    paddingBottom: 6,
  },
  row: { flexDirection: 'row', alignItems: 'center', paddingHorizontal: 20, paddingVertical: 12 },
  rowPressed: { backgroundColor: colors.surface },
  rowMain: { flex: 1, marginRight: 12 },
  rowTitle: { color: colors.text, fontSize: 16, fontWeight: '600' },
  rowSub: { color: colors.muted, fontSize: 13, marginTop: 3 },
  rowTime: { color: colors.muted, fontSize: 14, fontFamily: font.mono },
  emptyContainer: { flexGrow: 1, justifyContent: 'center' },
  empty: { alignItems: 'center', paddingHorizontal: 32 },
  emptyTitle: { color: colors.text, fontSize: 17, fontWeight: '600', marginBottom: 6 },
  emptyText: { color: colors.muted, fontSize: 14, textAlign: 'center' },
  clear: { alignSelf: 'center', marginTop: 24, padding: 8 },
  clearText: { color: colors.block, fontSize: 14 },
});
