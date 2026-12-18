import { defineConfig } from '@playwright/test';

// End-to-end tests run against the dev server (npm run dev). Browsers: npx playwright install
export default defineConfig({
  testDir: './tests/e2e',
  use: { baseURL: 'http://localhost:5173' },
  webServer: { command: 'npm run dev', url: 'http://localhost:5173', reuseExistingServer: true },
});
