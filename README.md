# Disallow Call

App Android (Expo) que **recusa todas as ligações recebidas**, inclusive de contatos, antes de o telefone tocar, e registra cada tentativa (número, nome do contato e horário).

## Como funciona

Para barrar chamadas de contatos, o Android exige que o app seja o **app de telefone padrão** (`ROLE_DIALER`). Por isso o app também tem:

- **Teclado** para fazer ligações e **tela de chamada** nativa (mudo, viva-voz, teclado DTMF, escolha de chip, encerrar).
- Tratamento de `ACTION_DIAL`/`tel:` vindos de outros apps (abre o teclado via `disallowcall://discar?numero=...`).

Fluxo de uma ligação recebida:

1. `BlockerScreeningService` (`CallScreeningService`) recebe a chamada antes de tocar, recusa (`setDisallowCall` + `setRejectCall`) e grava no SQLite local.
2. Se alguma chamada passar mesmo assim (ex.: o filtro estourar o tempo), o `BlockerInCallService` a recusa e registra.
3. Se o app estiver aberto, o evento `onCallBlocked` atualiza a lista na hora.

A chamada continua aparecendo no histórico do sistema como recusada.

Para **desativar** o bloqueio, volte o app de telefone padrão para o original (Configurações > Apps padrão > Telefone).

## Estrutura

```
src/app/                    rotas (Expo Router)
  (tabs)/index.tsx          chamadas bloqueadas
  (tabs)/discar.tsx         teclado
src/components/SetupScreen  pedido para virar app de telefone padrão
src/lib/blocker.tsx         estado + ponte com o módulo nativo
modules/call-blocker/       módulo Expo local (Kotlin)
  BlockerScreeningService   recusa as chamadas recebidas
  BlockerInCallService      serviço de chamada do discador padrão
  InCallActivity            tela das ligações feitas
  DialActivity              recebe ACTION_DIAL / tel:
  BlockedCallStore          registro em SQLite
```

## Desenvolvimento

Só Android (mínimo Android 10 / API 29). Não funciona no Expo Go: precisa de development build.

```bash
npm install
npx expo run:android          # build local (precisa do Android SDK)
# ou
eas build -p android --profile development
npm start
```

Checagens: `npm run typecheck` e `npm run lint`.

## Limitações

- iOS não permite esse tipo de app (o CallKit só bloqueia listas fixas de números e não informa chamadas recebidas).
- Ligações de emergência feitas pelo aparelho continuam funcionando normalmente.
- A notificação de ligação em curso precisa da permissão de notificações (Android 13+).
