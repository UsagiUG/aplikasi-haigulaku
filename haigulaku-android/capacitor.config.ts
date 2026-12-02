import type { CapacitorConfig } from '@capacitor/cli';

const config: CapacitorConfig = {
  appId: 'com.haigulaku.app',
  appName: 'HaiGulaku',
  webDir: 'dist',
  server: { androidScheme: 'https' }, // https lokal: WebCrypto (enkripsi PIN) dan kamera butuh secure context
  android: { allowMixedContent: false, adjustMarginsForEdgeToEdge: 'auto' },
};
export default config;
