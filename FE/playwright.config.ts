import { defineConfig, devices } from '@playwright/test';

/**
 * Playwright config for the deck-builder E2E (#73).
 *
 * `globalSetup` brings up the backend stack (Postgres + API + xy1 catalog) and
 * `webServer` boots the Angular dev server, so `npm run e2e` is self-contained:
 * it exercises the real system end to end, as the issue's DoD requires.
 *
 * Serial, single worker: the specs share one backend/database, so determinism
 * matters more than parallelism for two flows.
 */
const FE_PORT = 4200;
const BASE_URL = `http://localhost:${FE_PORT}`;

export default defineConfig({
  testDir: './e2e',
  outputDir: './e2e/.artifacts',
  fullyParallel: false,
  workers: 1,
  forbidOnly: !!process.env.CI,
  retries: process.env.CI ? 1 : 0,
  timeout: 90_000,
  expect: { timeout: 15_000 },
  reporter: [['list'], ['html', { outputFolder: 'e2e/.report', open: 'never' }]],
  globalSetup: './e2e/global-setup.ts',
  globalTeardown: './e2e/global-teardown.ts',
  use: {
    baseURL: BASE_URL,
    trace: 'on-first-retry',
    screenshot: 'only-on-failure',
    video: 'retain-on-failure',
  },
  projects: [{ name: 'chromium', use: { ...devices['Desktop Chrome'] } }],
  webServer: {
    command: `npm start -- --port ${FE_PORT}`,
    url: BASE_URL,
    timeout: 180_000,
    reuseExistingServer: !process.env.CI,
  },
});
