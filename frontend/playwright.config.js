import { defineConfig } from '@playwright/test';
import { env } from 'node:process';

const baseURL = 'http://127.0.0.1:5192';

export default defineConfig({
  testDir: './e2e',
  testMatch: env.VEX_API_PROXY ? 'integracao-api.spec.js' : 'fluxos.spec.js',
  workers: 2,
  use: {
    baseURL,
    channel: env.VEX_CHROME_CHANNEL,
    screenshot: 'only-on-failure',
    trace: 'retain-on-failure',
  },
  webServer: {
    command: 'npm run dev -- --host 127.0.0.1 --port 5192 --strictPort',
    url: baseURL,
    reuseExistingServer: false,
    env: { VITE_VEX_MODO: env.VEX_API_PROXY ? 'real' : 'simulado' },
  },
});
