/**
 * Runs the Android Gradle wrapper in `android/` with the given arguments, on Windows and Linux.
 * Usage: `node android/gradlew.mjs <task...>`.
 */
import { spawnSync } from 'node:child_process';
import { join } from 'node:path';

const androidDir = import.meta.dirname;
const wrapper = join(
  androidDir,
  process.platform === 'win32' ? 'gradlew.bat' : 'gradlew',
);
const { status } = spawnSync(
  `"${wrapper}" ${process.argv.slice(2).join(' ')}`,
  { cwd: androidDir, stdio: 'inherit', shell: true },
);
process.exit(status ?? 1);
