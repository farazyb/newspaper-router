/**
 * Runs the Android Gradle wrapper in `android/` with the given arguments, on Windows and Linux.
 * Usage: `node tools/gradlew.mjs <task...>`.
 */
import { spawnSync } from 'node:child_process';
import { join } from 'node:path';

const androidDir = join(import.meta.dirname, '..', 'android');
const isWindows = process.platform === 'win32';
const { status } = spawnSync(
  join(androidDir, isWindows ? 'gradlew.bat' : 'gradlew'),
  process.argv.slice(2),
  { cwd: androidDir, stdio: 'inherit', shell: isWindows },
);
process.exit(status ?? 1);
