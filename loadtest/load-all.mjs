// Load test for every safe endpoint, one after another.
//
// Setup (CMD), once per window:
//   cd C:\flower-exhibition\exhibition\loadtest
//   npm install
//   set JUDGE_TOKEN=<judge jwt>
//   set ADMIN_TOKEN=<admin jwt>
// Run:
//   node load-all.mjs
//
// Optional settings (all have defaults):
//   BASE_URL=http://localhost:8081   CONNECTIONS=20   DURATION=15 (seconds)
//   REVIEW_TOKEN=I0004   REVIEW_CATEGORY_ID=2   (entry used by the token lookup and the write test)
//   PARTICIPANT_TOKEN=<participant jwt>        (adds two participant endpoints)
//   WRITE=1   also tests POST /api/judge/reviews. It overwrites this judge's mark on that entry with 7.5.
//
// Never tested here: OTP, Razorpay, the webhook, and anything that registers or deletes.
import autocannon from 'autocannon';

const BASE = process.env.BASE_URL || 'http://localhost:8081';
const JUDGE = process.env.JUDGE_TOKEN;
const ADMIN = process.env.ADMIN_TOKEN;
const PARTICIPANT = process.env.PARTICIPANT_TOKEN;
const CONNECTIONS = Number(process.env.CONNECTIONS || 20);
const DURATION = Number(process.env.DURATION || 15);
const REVIEW_TOKEN = process.env.REVIEW_TOKEN || 'I0004';
const REVIEW_CATEGORY_ID = Number(process.env.REVIEW_CATEGORY_ID || 2);
const WRITE = process.env.WRITE === '1';

if (!JUDGE || !ADMIN) {
  console.error('Set JUDGE_TOKEN and ADMIN_TOKEN first (see the comments at the top of this file).');
  process.exit(1);
}

const targets = [
  { name: 'categories', path: '/api/categories', token: JUDGE },
  { name: 'judge me', path: '/api/judge/me', token: JUDGE },
  { name: 'judge entries', path: '/api/judge/entries', token: JUDGE },
  { name: 'judge reviews', path: '/api/judge/reviews', token: JUDGE },
  { name: 'judge token lookup', path: `/api/judge/tokens/${REVIEW_TOKEN}`, token: JUDGE },
  { name: 'admin stats', path: '/api/admin/stats', token: ADMIN },
  { name: 'admin judges', path: '/api/admin/judges', token: ADMIN },
  { name: 'admin registrations', path: '/api/admin/registrations', token: ADMIN },
  { name: 'admin results', path: '/api/admin/results', token: ADMIN },
  { name: 'admin results by category', path: '/api/admin/results/by-category', token: ADMIN },
  { name: 'admin results per entry', path: '/api/admin/results/entries', token: ADMIN },
];
if (PARTICIPANT) {
  targets.push({ name: 'participant org fee', path: '/api/participant/org-fee', token: PARTICIPANT });
  targets.push({ name: 'participant me', path: '/api/participant/me', token: PARTICIPANT });
}
if (WRITE) {
  targets.push({
    name: 'WRITE judge review',
    path: '/api/judge/reviews',
    token: JUDGE,
    method: 'POST',
    body: JSON.stringify({ token: REVIEW_TOKEN, categoryId: REVIEW_CATEGORY_ID, score: 7.5 }),
  });
}

function run(t) {
  return new Promise((resolve, reject) => {
    const errorMessages = {};
    const note = (e) => {
      const key = (e && (e.code || e.message)) || String(e);
      errorMessages[key] = (errorMessages[key] || 0) + 1;
    };
    const instance = autocannon(
      {
        url: BASE + t.path,
        method: t.method || 'GET',
        connections: CONNECTIONS,
        duration: DURATION,
        headers: { Authorization: 'Bearer ' + t.token, 'Content-Type': 'application/json' },
        body: t.body,
      },
      (err, result) => (err ? reject(err) : resolve({ result, errorMessages }))
    );
    instance.on('reqError', note);
    instance.on('error', note);
  });
}

const pause = (ms) => new Promise((r) => setTimeout(r, ms));

console.log(`Load test on ${BASE}: ${CONNECTIONS} connections, ${DURATION} s per endpoint\n`);
const rows = [];
const errorReport = [];
for (const t of targets) {
  process.stdout.write(`Running ${t.name} ... `);
  const { result: r, errorMessages } = await run(t);
  console.log('done');
  rows.push({
    endpoint: t.name,
    'req/s': Math.round(r.requests.average),
    'avg ms': r.latency.average,
    'p97.5 ms': r.latency.p97_5,
    'p99 ms': r.latency.p99,
    'max ms': r.latency.max,
    total: r.requests.total,
    non2xx: r.non2xx,
    errors: r.errors,
    timeouts: r.timeouts,
  });
  if (r.errors > 0 || r.non2xx > 0) {
    errorReport.push({ endpoint: t.name, errors: r.errors, non2xx: r.non2xx, resets: r.resets, messages: errorMessages });
  }
  await pause(2000);
}

console.log('\nResults');
console.table(rows);

if (errorReport.length === 0) {
  console.log('No errors and no non-2xx responses.');
} else {
  console.log('Errors found:');
  for (const e of errorReport) {
    console.log(`- ${e.endpoint}: ${e.errors} errors, ${e.non2xx} non-2xx, ${e.resets ?? 0} resets`);
    const msgs = Object.entries(e.messages);
    if (msgs.length === 0) {
      console.log('    (the tool gave no message: check logs/app.log for the same time)');
    }
    for (const [m, n] of msgs) console.log(`    ${n} x ${m}`);
  }
}

const slow = rows.filter((r) => r['p99 ms'] > 500 || r['avg ms'] > 300);
if (slow.length) console.log('\nSlow endpoints (avg over 300 ms or p99 over 500 ms): ' + slow.map((r) => r.endpoint).join(', '));
