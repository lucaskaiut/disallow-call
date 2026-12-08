import { registerWebModule, NativeModule } from 'expo';

import { BlockedCall, CallBlockerModuleEvents } from './CallBlocker.types';

// Bloqueio de chamadas só existe no Android.
class CallBlockerModule extends NativeModule<CallBlockerModuleEvents> {
  isDefaultDialer() {
    return false;
  }
  async requestDefaultDialer() {
    return false;
  }
  openDefaultAppsSettings() {}
  async getBlockedCalls(_limit: number): Promise<BlockedCall[]> {
    return [];
  }
  async deleteBlockedCall(_id: number) {}
  async clearBlockedCalls() {}
  async placeCall(_number: string) {}
}

export default registerWebModule(CallBlockerModule, 'CallBlockerModule');
