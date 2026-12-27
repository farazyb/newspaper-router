import { defineConfig, devices } from '@playwright/test';
import { mkdtempSync } from 'node:fs';
import os from 'node:os';
import path from 'node:path';

const isCi = Boolean(process.env['CI']);
const baseUrl = 'http://localhost:8100';
const pdokPort = 8101;
process.env['E2E_DATABASE_PATH'] ??= path.join(
  mkdtempSync(path.join(os.tmpdir(), 'newspaper-router-e2e-')),
  'app.db',
);

export default defineConfig({
  testDir: './tests',
  globalSetup: './global-setup.ts',
  forbidOnly: isCi,
  retries: isCi ? 1 : 0,
  workers: isCi ? 1 : undefined,
  globalTimeout: 10 * 60 * 1000,
  reporter: 'html',
  use: {
    baseURL: baseUrl,
    trace: 'on-first-retry',
  },
  projects: [
    {
      name: 'phone',
      use: { ...devices['Pixel 7'] },
      testIgnore: /(admin|join|layout)\.spec\.ts/,
    },
    {
      name: 'laptop',
      use: { ...devices['Desktop Chrome'] },
      testMatch: /(admin|join|layout)\.spec\.ts/,
    },
  ],
  webServer: [
    {
      command: `uv run python backend/tests/fake_pdok.py ${String(pdokPort)}`,
      cwd: path.join(import.meta.dirname, '..'),
      port: pdokPort,
      reuseExistingServer: false,
    },
    {
      command: 'uv run uvicorn backend.main:app --port 8100',
      cwd: path.join(import.meta.dirname, '..'),
      url: `${baseUrl}/api/health`,
      env: {
        DATABASE_PATH: process.env['E2E_DATABASE_PATH'],
        FRONTEND_DIST: path.join(
          import.meta.dirname,
          '../dist/frontend/browser',
        ),
        PDOK_URL: `http://127.0.0.1:${String(pdokPort)}`,
      },
      reuseExistingServer: false,
      timeout: 120 * 1000,
    },
  ],
});
