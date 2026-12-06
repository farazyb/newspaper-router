import { defineConfig, devices } from '@playwright/test';
import path from 'node:path';

const isCi = Boolean(process.env['CI']);

export default defineConfig({
  testDir: './tests',
  forbidOnly: isCi,
  retries: isCi ? 1 : 0,
  workers: isCi ? 1 : undefined,
  globalTimeout: 10 * 60 * 1000,
  reporter: 'html',
  use: {
    baseURL: 'http://localhost:8000',
    trace: 'on-first-retry',
  },
  projects: [{ name: 'android', use: { ...devices['Pixel 7'] } }],
  webServer: {
    command: 'uv run uvicorn backend.main:app --port 8000',
    cwd: path.join(import.meta.dirname, '..'),
    url: 'http://localhost:8000/api/health',
    env: {
      FRONTEND_DIST: path.join(import.meta.dirname, '../dist/frontend/browser'),
    },
    reuseExistingServer: !isCi,
    timeout: 120 * 1000,
  },
});
