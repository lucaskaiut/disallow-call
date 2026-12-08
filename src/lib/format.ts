const time = new Intl.DateTimeFormat('pt-BR', { hour: '2-digit', minute: '2-digit' });
const day = new Intl.DateTimeFormat('pt-BR', { weekday: 'long', day: '2-digit', month: 'long' });

export function formatTime(ts: number) {
  return time.format(ts);
}

export function dayKey(ts: number) {
  const d = new Date(ts);
  return `${d.getFullYear()}-${d.getMonth()}-${d.getDate()}`;
}

export function formatDay(ts: number) {
  const today = new Date();
  const yesterday = new Date(today);
  yesterday.setDate(today.getDate() - 1);
  if (dayKey(ts) === dayKey(today.getTime())) return 'Hoje';
  if (dayKey(ts) === dayKey(yesterday.getTime())) return 'Ontem';
  const label = day.format(ts);
  return label.charAt(0).toUpperCase() + label.slice(1);
}

/** Formata números brasileiros; outros formatos passam como vieram. */
export function formatPhone(raw: string | null) {
  if (!raw) return 'Número privado';
  let d = raw.replace(/\D/g, '');
  if (d.startsWith('55') && d.length >= 12) d = d.slice(2);
  if (d.startsWith('0') && d.length >= 11) d = d.slice(1);
  if (d.length === 11) return `(${d.slice(0, 2)}) ${d.slice(2, 7)}-${d.slice(7)}`;
  if (d.length === 10) return `(${d.slice(0, 2)}) ${d.slice(2, 6)}-${d.slice(6)}`;
  if (d.length === 9) return `${d.slice(0, 5)}-${d.slice(5)}`;
  if (d.length === 8) return `${d.slice(0, 4)}-${d.slice(4)}`;
  return raw;
}

/** Chave para agrupar o mesmo número escrito de formas diferentes. */
export function numberKey(raw: string | null) {
  if (!raw) return 'private';
  const d = raw.replace(/\D/g, '');
  return d.slice(-10) || raw;
}
