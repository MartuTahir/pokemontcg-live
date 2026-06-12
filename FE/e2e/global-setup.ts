import { execFileSync } from 'node:child_process';
import { join } from 'node:path';

/**
 * Brings up the backend stack (Postgres + API + xy1 catalog) before the suite.
 * Delegates to a bash script so the same orchestration is runnable by hand
 * (`npm run e2e:stack:up`). Idempotent: reuses anything already running.
 */
export default async function globalSetup(): Promise<void> {
  const script = join(process.cwd(), 'e2e', 'scripts', 'stack-up.sh');
  execFileSync('bash', [script], { stdio: 'inherit' });
}
