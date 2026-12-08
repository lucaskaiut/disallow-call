export type BlockedCall = {
  id: number;
  /** null quando o número veio oculto/privado. */
  number: string | null;
  /** Nome do contato (se o app tiver permissão de contatos). */
  name: string | null;
  /** Epoch em milissegundos. */
  timestamp: number;
  /** "screening" (barrada antes de tocar) ou "incall" (barrada pelo serviço de chamada). */
  source: 'screening' | 'incall';
};

export type CallBlockerModuleEvents = {
  onCallBlocked: (call: BlockedCall) => void;
  onDefaultDialerChanged: (payload: { isDefault: boolean }) => void;
};
