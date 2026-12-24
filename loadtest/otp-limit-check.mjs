// OTP rate limit check. It uses loginAs JUDGE with fake emails: every request is answered
// 403 (not a judge) and NO email is sent, but each one still counts toward the limits.
// Run (CMD):  node otp-limit-check.mjs      Optional: BASE_URL, TOTAL_LIMIT (3000, must match the server setting)
// It takes about 10 to 30 seconds. Afterwards restart the backend, because this uses up
// the whole site's OTP requests for the hour.
const BASE = process.env.BASE_URL || 'http://localhost:8081';
const TOTAL = Number(process.env.TOTAL_LIMIT || 3000);
const stamp = Date.now();
const fake = (n) => `ratelimit-${stamp}-${n}@example.com`;

async function requestOtp(email) {
  const res = await fetch(BASE + '/api/auth/request-otp', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email, loginAs: 'JUDGE' }),
  });
  let message = '';
  try { message = (await res.json()).message; } catch {}
  return { status: res.status, message };
}

let failed = 0;
function expect(name, got, wantStatus, wantText) {
  const ok = got.status === wantStatus && (!wantText || (got.message || '').includes(wantText));
  if (!ok) failed++;
  console.log(`${ok ? 'PASS' : 'FAIL'}  ${name}: ${got.status} ${got.message}`);
}

// 1. first request for a fake email: allowed (403 = "not a judge", no email sent)
expect('1. first request', await requestOtp(fake(1)), 403);
// 2. same email again straight away: must wait 60 seconds
expect('2. same email again', await requestOtp(fake(1)), 429, 'wait');
// 3. many different emails from this PC: all allowed (no limit per IP), up to the whole-site cap
let allowed = 0;
for (let start = 2; start <= TOTAL; start += 50) {
  const batch = [];
  for (let n = start; n < start + 50 && n <= TOTAL; n++) batch.push(requestOtp(fake(n)));
  for (const r of await Promise.all(batch)) if (r.status === 403) allowed++;
}
const wanted = TOTAL - 1;
console.log(`${allowed === wanted ? 'PASS' : 'FAIL'}  3. ${wanted} different emails allowed: ${allowed} of ${wanted}`);
if (allowed !== wanted) failed++;
// 4. one more request for the whole site: blocked
expect(`4. request number ${TOTAL + 1} for the whole site`, await requestOtp(fake(TOTAL + 1)), 429, 'Too many');

console.log(failed === 0 ? '\nALL PASSED. Restart the backend to reset the counts.' : `\n${failed} FAILED`);
process.exit(failed ? 1 : 0);
