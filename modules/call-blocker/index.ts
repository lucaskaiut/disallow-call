// Re-export the native module. On web, it will be resolved to CallBlockerModule.web.ts
// and on native platforms to CallBlockerModule.ts
export { default } from './src/CallBlockerModule';
export * from './src/CallBlocker.types';
