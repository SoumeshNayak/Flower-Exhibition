// OTP rate limit check. It uses loginAs JUDGE with fake emails: every request is answered
// 403 (not a judge) and NO email is sent, but each one still counts toward the limits.
// Run (CMD):  node otp-limit-check.mjs      Optional: BASE_URL
// Afterwards restart the backend, because this uses up this PC's 20 requests for the hour.
const BASE = process.env.BASE_URL || 'http://localhost:8081';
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
// 3. 19 more different emails from this PC: all allowed, that makes 20 for this IP
let allowed = 0;
for (let n = 2; n <= 20; n++) if ((await requestOtp(fake(n))).status === 403) allowed++;
console.log(`${allowed === 19 ? 'PASS' : 'FAIL'}  3. 19 different emails allowed: ${allowed} of 19`);
if (allowed !== 19) failed++;
// 4. the 21st request from this IP: blocked
expect('4. 21st request from this IP', await requestOtp(fake(21)), 429, 'Too many');

console.log(failed === 0 ? '\nALL PASSED. Restart the backend to reset the counts.' : `\n${failed} FAILED`);
process.exit(failed ? 1 : 0);
