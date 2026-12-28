import { defineConfig, devices } from '@playwright/test';

process.env.SCHEDULE_OFFLINE_E2E = '1';

export default defineConfig({
  testDir: './e2e',
  testMatch: 'tv4-schedule.spec.ts',
  timeout: 60_000,
  use: { baseURL: 'http://localhost:5174', trace: 'retain-on-failure' },
  projects: [
    { name: 'desktop-1440', use: { ...devices['Desktop Chrome'], viewport: { width: 1440, height: 900 } } },
    {
      name: 'phone-390',
      use: { ...devices['Desktop Chrome'], viewport: { width: 390, height: 844 }, isMobile: true, hasTouch: true },
    },
  ],
  webServer: {
    command: 'pnpm build && pnpm exec vite preview --port 5174 --strictPort',
    url: 'http://localhost:5174',
    reuseExistingServer: false,
    timeout: 120_000,
  },
});
