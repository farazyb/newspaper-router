import { execFileSync } from 'node:child_process';
import path from 'node:path';
import { ADMIN_PASSWORD } from './fixtures/admin';

export default function setAdminPassword(): void {
  execFileSync('uv', ['run', 'admin-password'], {
    cwd: path.join(import.meta.dirname, '..'),
    env: { ...process.env, DATABASE_PATH: process.env['E2E_DATABASE_PATH'] },
    input: `${ADMIN_PASSWORD}\n${ADMIN_PASSWORD}\n`,
    stdio: ['pipe', 'inherit', 'inherit'],
  });
}
