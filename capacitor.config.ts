import type { CapacitorConfig } from '@capacitor/cli';

const config: CapacitorConfig = {
  appId: 'com.instagrambot.multibot',
  appName: 'Instagram AI MultiBot',
  webDir: 'www',
  server: {
    url: 'https://glauber.floot.app',
    cleartext: false
  },
  plugins: {}
};

export default config;
