// Security and error-handling checks: one request per check, compared with the expected status.
//
// Setup (CMD), once per window:
//   cd C:\flower-exhibition\exhibition\loadtest
//   set JUDGE_TOKEN=<judge jwt>
//   set ADMIN_TOKEN=<admin jwt>
//   set PARTICIPANT_TOKEN=<participant jwt>     (optional, adds a few checks)
// Run:
//   node security-checks.mjs
//
// All checks use ids that do not exist, so nothing in your data is changed.
// Any 5xx answer is a bug (the server should answer 4xx for bad input).
// Not covered: OTP flooding (it would send emails), payments, and judge access to
// an entry in another category (needs matching test data).
import { createHmac } from 'node:crypto';

const BASE = process.env.BASE_URL || 'http://localhost:8081';
const JUDGE = process.env.JUDGE_TOKEN;
const ADMIN = process.env.ADMIN_TOKEN;
const PARTICIPANT = process.env.PARTICIPANT_TOKEN;
if (!JUDGE || !ADMIN) {
  console.error('Set JUDGE_TOKEN and ADMIN_TOKEN first (see the comments at the top of this file).');
  process.exit(1);
}

const b64 = (o) => Buffer.from(typeof o === 'string' ? o : JSON.stringify(o)).toString('base64url');
const now = Math.floor(Date.now() / 1000);
const payload = { sub: 'attacker@example.com', role: 'ADMIN', iat: now, exp: now + 3600 };
const algNone = `${b64({ alg: 'none', typ: 'JWT' })}.${b64(payload)}.`;
const head = b64({ alg: 'HS256', typ: 'JWT' });
const wrongSecret = `${head}.${b64(payload)}.${createHmac('sha256', 'not-the-real-secret').update(`${head}.${b64(payload)}`).digest('base64url')}`;
const tampered = JUDGE.slice(0, -3) + (JUDGE.endsWith('AAA') ? 'BBB' : 'AAA');

const checks = [];
const add = (name, method, path, token, expect, extra = {}) =>
  checks.push({ name, method, path, token, expect, ...extra });

// 1. no token on protected endpoints
for (const p of ['/api/categories', '/api/judge/me', '/api/judge/entries', '/api/judge/reviews',
  '/api/admin/stats', '/api/admin/judges', '/api/admin/registrations', '/api/admin/results',
  '/api/admin/results/entries', '/api/participant/me', '/api/participant/org-fee']) {
  add('no token', 'GET', p, null, [401]);
}
add('no token, scoring', 'POST', '/api/judge/reviews', null, [401], { body: { token: 'I0004', categoryId: 2, score: 5 } });

// 2. bad tokens
add('garbage token', 'GET', '/api/judge/me', 'abc', [401]);
add('empty bearer', 'GET', '/api/judge/me', '', [401]);
add('tampered signature', 'GET', '/api/judge/me', tampered, [401]);
add('alg none token claiming ADMIN', 'GET', '/api/admin/stats', algNone, [401]);
add('token signed with a wrong secret claiming ADMIN', 'GET', '/api/admin/stats', wrongSecret, [401]);
add('wrong scheme (Token xyz)', 'GET', '/api/judge/me', null, [401], { rawAuth: 'Token ' + JUDGE });

// 3. wrong role
add('judge on admin stats', 'GET', '/api/admin/stats', JUDGE, [403]);
add('judge on admin results', 'GET', '/api/admin/results/entries', JUDGE, [403]);
add('judge on participant me', 'GET', '/api/participant/me', JUDGE, [403]);
add('admin on judge me', 'GET', '/api/judge/me', ADMIN, [403]);
add('admin scoring as judge', 'POST', '/api/judge/reviews', ADMIN, [403], { body: { token: 'I0004', categoryId: 2, score: 5 } });
add('admin on participant me', 'GET', '/api/participant/me', ADMIN, [403]);
if (PARTICIPANT) {
  add('participant on judge me', 'GET', '/api/judge/me', PARTICIPANT, [403]);
  add('participant on admin stats', 'GET', '/api/admin/stats', PARTICIPANT, [403]);
  add('participant on admin delete', 'DELETE', '/api/admin/tokens/NOPE', PARTICIPANT, [403]);
}

// 4. bad input on scoring (valid judge token)
const review = (name, body, expect, extra = {}) => add(name, 'POST', '/api/judge/reviews', JUDGE, expect, { body, ...extra });
review('token without letter', { token: '0004', categoryId: 2, score: 5 }, [400]);
review('token with wrong letter', { token: 'X0004', categoryId: 2, score: 5 }, [400]);
review('remark longer than 60 characters', { token: 'I0004', categoryId: 2, score: 5, remark: 'x'.repeat(61) }, [400]);
review('score 7.3 (not a 0.5 step)', { token: 'I0004', categoryId: 2, score: 7.3 }, [400]);
review('score 11', { token: 'I0004', categoryId: 2, score: 11 }, [400]);
review('score -1', { token: 'I0004', categoryId: 2, score: -1 }, [400]);
review('score as text', { token: 'I0004', categoryId: 2, score: 'abc' }, [400]);
review('score missing', { token: 'I0004', categoryId: 2 }, [400]);
review('token missing', { categoryId: 2, score: 5 }, [400]);
review('categoryId missing', { token: 'I0004', score: 5 }, [400]);
review('categoryId as text', { token: 'I0004', categoryId: 'x', score: 5 }, [400]);
review('empty object', {}, [400]);
review('invalid JSON', null, [400], { rawBody: '{ not json' });
review('wrong content type', null, [400, 415], { rawBody: 'token=I0004', contentType: 'text/plain' });
review('huge token string (200 KB)', { token: 'A'.repeat(200000), categoryId: 2, score: 5 }, [400, 403, 404, 413]);
review('token that does not exist', { token: 'I9999', categoryId: 2, score: 5 }, [403, 404]);
review('category that does not exist', { token: 'I0004', categoryId: 999999, score: 5 }, [400, 403, 404]);

// 5. odd paths and methods
add('SQL-style text in token path', 'GET', "/api/judge/tokens/I0004'%20OR%20'1'='1", JUDGE, [400, 403, 404]);
add('path traversal text', 'GET', '/api/judge/tokens/..%2f..%2fetc%2fpasswd', JUDGE, [400, 403, 404]);
add('very long token path (5000 chars)', 'GET', '/api/judge/tokens/' + 'A'.repeat(5000), JUDGE, [400, 403, 404, 414]);
add('unknown path', 'GET', '/api/does-not-exist', JUDGE, [404]);
add('wrong method (DELETE judge me)', 'DELETE', '/api/judge/me', JUDGE, [405, 404]);
add('actuator or h2 style paths closed', 'GET', '/actuator/env', null, [401, 403, 404]);

// 6. admin input checks (ids that do not exist)
add('approve judge with bad email', 'POST', '/api/admin/judges/approve', ADMIN, [400], { body: { email: 'not-an-email', name: 'x' } });
add('update registration that does not exist', 'PUT', '/api/admin/registrations/NOPE', ADMIN, [404],
  { body: { name: 'x', mobile: '9876543210', address: 'x', categoryIds: [1] } });
add('update registration with bad mobile', 'PUT', '/api/admin/registrations/NOPE', ADMIN, [400],
  { body: { name: 'x', mobile: '123', address: 'x', categoryIds: [1] } });
add('delete token that does not exist', 'DELETE', '/api/admin/tokens/NOPE', ADMIN, [404]);
add('set categories of token that does not exist', 'PUT', '/api/admin/tokens/NOPE/categories', ADMIN, [404], { body: { categoryIds: [1] } });
add('remove judge that does not exist', 'DELETE', '/api/admin/judges/999999999', ADMIN, [404]);
add('remove judge with text as id', 'DELETE', '/api/admin/judges/abc', ADMIN, [400]);
add('assign categories with text as judge id', 'PUT', '/api/admin/judges/abc/categories', ADMIN, [400], { body: { categoryIds: [1] } });
add('assign categories to judge that does not exist', 'PUT', '/api/admin/judges/999999999/categories', ADMIN, [404], { body: { categoryIds: [1] } });

// 7. request-otp input (rejected before any email is sent)
add('request-otp with bad email', 'POST', '/api/auth/request-otp', null, [400], { body: { email: 'bad', loginAs: 'USER' } });
add('request-otp with unknown loginAs', 'POST', '/api/auth/request-otp', null, [400], { body: { email: 'a@b.com', loginAs: 'ROOT' } });
add('verify-otp with 5-digit otp', 'POST', '/api/auth/verify-otp', null, [400], { body: { email: 'a@b.com', otp: '12345', loginAs: 'USER' } });
add('verify-otp with wrong otp', 'POST', '/api/auth/verify-otp', null, [401], { body: { email: 'nobody-' + now + '@example.com', otp: '000000', loginAs: 'USER' } });

async function call(c) {
  const headers = {};
  if (c.rawAuth) headers.Authorization = c.rawAuth;
  else if (c.token !== null && c.token !== undefined) headers.Authorization = 'Bearer ' + c.token;
  let body;
  if (c.rawBody !== undefined) {
    body = c.rawBody;
    headers['Content-Type'] = c.contentType || 'application/json';
  } else if (c.body !== undefined) {
    body = JSON.stringify(c.body);
    headers['Content-Type'] = 'application/json';
  }
  const res = await fetch(BASE + c.path, { method: c.method, headers, body });
  const text = await res.text().catch(() => '');
  return { status: res.status, text };
}

let failed = 0;
let serverErrors = 0;
console.log(`Security checks on ${BASE}: ${checks.length} checks\n`);
for (const c of checks) {
  let line;
  try {
    const { status, text } = await call(c);
    const ok = c.expect.includes(status);
    const is5xx = status >= 500;
    if (!ok) failed++;
    if (is5xx) serverErrors++;
    const mark = ok ? 'PASS' : is5xx ? 'FAIL (SERVER ERROR)' : 'FAIL';
    line = `${mark.padEnd(20)} ${c.method.padEnd(6)} ${c.path.length > 60 ? c.path.slice(0, 57) + '...' : c.path.padEnd(60)} ${c.name} -> ${status} (expected ${c.expect.join(' or ')})`;
    if (!ok) line += `\n                      body: ${text.slice(0, 150).replace(/\s+/g, ' ')}`;
  } catch (e) {
    failed++;
    line = `FAIL (NO ANSWER)     ${c.method.padEnd(6)} ${c.path.slice(0, 60)} ${c.name} -> ${e.cause?.code || e.message}`;
  }
  console.log(line);
}

// CORS: a foreign website must not be allowed to read the API from a browser
try {
  const res = await fetch(BASE + '/api/categories', {
    headers: { Authorization: 'Bearer ' + JUDGE, Origin: 'https://evil.example' },
  });
  const allowed = res.headers.get('access-control-allow-origin');
  const ok = !allowed || (allowed !== '*' && allowed !== 'https://evil.example');
  if (!ok) failed++;
  console.log(`${ok ? 'PASS' : 'FAIL'.padEnd(20)} CORS: origin https://evil.example -> allow-origin header: ${allowed || 'none'}`);
} catch (e) {
  console.log('CORS check could not run: ' + e.message);
}

console.log(`\n${checks.length + 1 - failed} passed, ${failed} failed, ${serverErrors} server errors (5xx).`);
console.log(failed === 0 ? 'No problems found in these checks.' : 'Send me the FAIL lines above.');
process.exit(failed === 0 ? 0 : 1);
