import { createContext, ReactNode, useCallback, useContext, useEffect, useState } from 'react';
import { AppState, Permission, PermissionsAndroid, Platform } from 'react-native';

import CallBlocker, { BlockedCall } from '../../modules/call-blocker';

const PAGE_SIZE = 1000;

type BlockerState = {
  isDefault: boolean;
  calls: BlockedCall[];
  loading: boolean;
  refresh: () => Promise<void>;
  requestDefault: () => Promise<void>;
  remove: (id: number) => Promise<void>;
  clear: () => Promise<void>;
  call: (number: string) => Promise<void>;
};

const BlockerContext = createContext<BlockerState | null>(null);

async function requestPermissions() {
  if (Platform.OS !== 'android') return;
  const wanted: Permission[] = [
    PermissionsAndroid.PERMISSIONS.CALL_PHONE,
    PermissionsAndroid.PERMISSIONS.READ_CONTACTS,
  ];
  if (typeof Platform.Version === 'number' && Platform.Version >= 33) {
    wanted.push(PermissionsAndroid.PERMISSIONS.POST_NOTIFICATIONS);
  }
  await PermissionsAndroid.requestMultiple(wanted);
}

export function BlockerProvider({ children }: { children: ReactNode }) {
  const [isDefault, setIsDefault] = useState(() => CallBlocker.isDefaultDialer());
  const [calls, setCalls] = useState<BlockedCall[]>([]);
  const [loading, setLoading] = useState(true);

  const refresh = useCallback(async () => {
    setIsDefault(CallBlocker.isDefaultDialer());
    setCalls(await CallBlocker.getBlockedCalls(PAGE_SIZE));
    setLoading(false);
  }, []);

  useEffect(() => {
    CallBlocker.getBlockedCalls(PAGE_SIZE).then((list) => {
      setCalls(list);
      setLoading(false);
    });
    const blocked = CallBlocker.addListener('onCallBlocked', (call) => {
      setCalls((prev) => [call, ...prev.filter((c) => c.id !== call.id)]);
    });
    const role = CallBlocker.addListener('onDefaultDialerChanged', ({ isDefault }) => {
      setIsDefault(isDefault);
      if (isDefault) requestPermissions();
    });
    const appState = AppState.addEventListener('change', (s) => {
      if (s === 'active') refresh();
    });
    return () => {
      blocked.remove();
      role.remove();
      appState.remove();
    };
  }, [refresh]);

  useEffect(() => {
    if (isDefault) requestPermissions();
  }, [isDefault]);

  const requestDefault = useCallback(async () => {
    const already = await CallBlocker.requestDefaultDialer();
    if (already) setIsDefault(true);
  }, []);

  const remove = useCallback(async (id: number) => {
    await CallBlocker.deleteBlockedCall(id);
    setCalls((prev) => prev.filter((c) => c.id !== id));
  }, []);

  const clear = useCallback(async () => {
    await CallBlocker.clearBlockedCalls();
    setCalls([]);
  }, []);

  const call = useCallback(async (number: string) => {
    const granted = await PermissionsAndroid.request(PermissionsAndroid.PERMISSIONS.CALL_PHONE);
    if (granted !== PermissionsAndroid.RESULTS.GRANTED) {
      throw new Error('Sem permissão para fazer ligações.');
    }
    await CallBlocker.placeCall(number);
  }, []);

  return (
    <BlockerContext.Provider
      value={{ isDefault, calls, loading, refresh, requestDefault, remove, clear, call }}>
      {children}
    </BlockerContext.Provider>
  );
}

export function useBlocker() {
  const ctx = useContext(BlockerContext);
  if (!ctx) throw new Error('useBlocker fora do BlockerProvider');
  return ctx;
}
