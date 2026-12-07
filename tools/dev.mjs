/**
 * Starts or stops the backend and frontend dev servers.
 * Usage: `node tools/dev.mjs start` or `node tools/dev.mjs stop`.
 * The pid file is the single record of the running servers.
 */
import { spawn, spawnSync } from 'node:child_process';
import {
  existsSync,
  mkdirSync,
  readFileSync,
  rmSync,
  writeFileSync,
} from 'node:fs';
import { connect } from 'node:net';
import { dirname, join } from 'node:path';

const root = join(import.meta.dirname, '..');
const nxBin = join(root, 'node_modules/nx/dist/bin/nx.js');
const pidFile = join(root, 'tmp/dev-servers.pid');
const appUrl = 'http://localhost:4200';
const ports = [4200, 8000];
const startTimeoutMs = 120_000;

/** Returns the pid of the running servers, or undefined. Clears a stale pid file. */
function runningPid() {
  if (!existsSync(pidFile)) return undefined;
  const pid = Number(readFileSync(pidFile, 'utf8'));
  try {
    process.kill(pid, 0);
    return pid;
  } catch (error) {
    if (error.code === 'EPERM') return pid;
    rmSync(pidFile, { force: true });
    return undefined;
  }
}

/** Kills a process and all of its children. */
function killTree(pid) {
  if (process.platform === 'win32') {
    spawnSync('taskkill', ['/T', '/F', '/PID', String(pid)], {
      stdio: 'ignore',
    });
    return;
  }
  try {
    process.kill(-pid, 'SIGTERM');
  } catch (error) {
    if (error.code !== 'ESRCH') throw error;
  }
}

/** True when something already listens on the port. */
function isPortBusy(port) {
  return new Promise((resolve) => {
    const socket = connect(port, 'localhost');
    socket.once('connect', () => {
      socket.destroy();
      resolve(true);
    });
    socket.once('error', () => {
      resolve(false);
    });
  });
}

/** True when the page and its API both answer through the dev server. */
async function isUp() {
  try {
    const res = await fetch(`${appUrl}/api/health`, {
      signal: AbortSignal.timeout(1000),
    });
    return res.ok;
  } catch {
    return false;
  }
}

/** Refuses to start when already running or a port is taken. */
async function checkCanStart() {
  const pid = runningPid();
  if (pid !== undefined) {
    console.error(`Already running (pid ${pid}): ${appUrl}`);
    console.error('Run npm stop first.');
    process.exit(1);
  }
  for (const port of ports) {
    if (await isPortBusy(port)) {
      console.error(`Port ${port} is used by another process. Stop it first.`);
      process.exit(1);
    }
  }
}

/** Starts both servers, records their pid and prints the URL once the app answers. */
async function start() {
  await checkCanStart();

  const servers = spawn(
    process.execPath,
    [nxBin, 'run-many', '-t', 'serve', '--outputStyle=stream'],
    {
      cwd: root,
      stdio: ['ignore', 'pipe', 'pipe'],
      detached: process.platform !== 'win32',
    },
  );
  mkdirSync(dirname(pidFile), { recursive: true });
  writeFileSync(pidFile, String(servers.pid));

  let ready = false;
  let startupLog = '';
  const relay = (chunk, out) => {
    if (ready) out.write(chunk);
    else startupLog += chunk;
  };
  servers.stdout.on('data', (chunk) => relay(chunk, process.stdout));
  servers.stderr.on('data', (chunk) => relay(chunk, process.stderr));

  const stopServers = () => killTree(servers.pid);
  process.on('SIGINT', stopServers);
  process.on('SIGTERM', stopServers);
  process.on('SIGHUP', stopServers);

  servers.on('exit', () => {
    rmSync(pidFile, { force: true });
    if (!ready) {
      process.stderr.write(startupLog);
      console.error('\nApp did not start. Logs above.');
      process.exit(1);
    }
    console.log('\nServers stopped.');
    process.exit(0);
  });

  const startedAt = Date.now();
  while (!ready) {
    if (await isUp()) {
      ready = true;
      console.log(`\n  App is running: ${appUrl}`);
      console.log('  Stop with Ctrl+C or npm stop.\n');
    } else if (Date.now() - startedAt > startTimeoutMs) {
      ready = true;
      process.stderr.write(startupLog);
      console.error(
        `\nApp not up after ${startTimeoutMs / 1000} s. Logs above.`,
      );
    } else {
      await new Promise((resolve) => setTimeout(resolve, 1000));
    }
  }
}

/** Stops the servers recorded in the pid file. */
function stop() {
  const pid = runningPid();
  if (pid === undefined) {
    console.log('Not running.');
    return;
  }
  killTree(pid);
  rmSync(pidFile, { force: true });
  console.log('Stopped.');
}

const command = process.argv[2];
if (command === 'start') {
  await start();
} else if (command === 'stop') {
  stop();
} else {
  console.error('Usage: node tools/dev.mjs start|stop');
  process.exit(1);
}
