import { NativeModule, requireNativeModule } from 'expo';

import { BlockedCall, CallBlockerModuleEvents } from './CallBlocker.types';

declare class CallBlockerModule extends NativeModule<CallBlockerModuleEvents> {
  isDefaultDialer(): boolean;
  /** Abre o diálogo do sistema; resolve true se o app já era o padrão. */
  requestDefaultDialer(): Promise<boolean>;
  openDefaultAppsSettings(): void;
  getBlockedCalls(limit: number): Promise<BlockedCall[]>;
  deleteBlockedCall(id: number): Promise<void>;
  clearBlockedCalls(): Promise<void>;
  placeCall(number: string): Promise<void>;
}

export default requireNativeModule<CallBlockerModule>('CallBlocker');
