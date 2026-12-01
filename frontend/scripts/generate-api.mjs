// Regenerates the typed API client from the OpenAPI contracts.
//   node scripts/generate-api.mjs           -> from the committed snapshots in openapi/
//   node scripts/generate-api.mjs --live    -> from a running gateway (API_GATEWAY_URL)
//   node scripts/generate-api.mjs --check   -> fails if the committed client is out of date
import { execFileSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';
import { dirname, join } from 'node:path';

const root = join(dirname(fileURLToPath(import.meta.url)), '..');
const services = ['auth', 'mail'];
const live = process.argv.includes('--live');
const check = process.argv.includes('--check');
const gateway = (process.env.API_GATEWAY_URL ?? 'http://localhost:8080').replace(/\/$/, '');
const generator = join(root, 'node_modules', '.bin', 'ng-openapi-gen');

for (const service of services) {
  const args = ['--config', `openapi/ng-openapi-gen.${service}.json`];
  if (live) {
    args.push('--input', `${gateway}/v3/api-docs/${service}`);
  }
  execFileSync(generator, args, { cwd: root, stdio: 'inherit' });
  console.log(`Generated the ${service} client${live ? ` from ${gateway}` : ''}`);
}

if (check) {
  const status = execFileSync('git', ['status', '--porcelain', '--', 'src/app/core/api'], {
    cwd: root,
    encoding: 'utf8',
  });
  if (status.trim()) {
    console.error('The generated API client is out of date. Run "npm run api:generate" and commit:');
    console.error(status);
    process.exit(1);
  }
  console.log('The generated API client matches the OpenAPI snapshots.');
}
