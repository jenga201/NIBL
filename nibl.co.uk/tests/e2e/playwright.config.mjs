import { defineConfig } from '@playwright/test';

export default defineConfig({
  testDir: '.',
  testMatch: '*.spec.mjs',
  timeout: 120_000,
  retries: 0,
  reporter: [['list']],
  use: {
    baseURL: 'https://nibl.local.koaen.com',
    // Nginx Proxy Manager serves a valid certificate for the dev address, so
    // certificate errors are real failures.
    ignoreHTTPSErrors: false,
    headless: true,
    viewport: { width: 1280, height: 900 },
  },
  projects: [{ name: 'chromium', use: { browserName: 'chromium' } }],
});