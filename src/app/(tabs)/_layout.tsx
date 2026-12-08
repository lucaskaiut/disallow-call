import { Tabs } from 'expo-router/tabs';

import { SetupScreen } from '../../components/SetupScreen';
import { useBlocker } from '../../lib/blocker';
import { colors } from '../../lib/theme';

export default function TabsLayout() {
  const { isDefault } = useBlocker();

  if (!isDefault) return <SetupScreen />;

  return (
    <Tabs
      screenOptions={{
        headerShown: false,
        tabBarStyle: { backgroundColor: colors.bg, borderTopColor: colors.border, height: 64 },
        tabBarActiveTintColor: colors.text,
        tabBarInactiveTintColor: colors.faint,
        tabBarIconStyle: { display: 'none' },
        tabBarLabelStyle: { fontSize: 15, fontWeight: '600' },
        tabBarItemStyle: { justifyContent: 'center' },
      }}>
      <Tabs.Screen name="index" options={{ title: 'Bloqueadas' }} />
      <Tabs.Screen name="discar" options={{ title: 'Discar' }} />
    </Tabs>
  );
}
