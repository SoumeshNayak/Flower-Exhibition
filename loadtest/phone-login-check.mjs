// Phone login refusal checks. Sends no OTP and no WhatsApp message.
// Run (CMD):  node phone-login-check.mjs      Optional: BASE_URL
const BASE = process.env.BASE_URL || 'http://localhost:8081';
const stamp = Date.now();

async function post(path, body) {
  const res = await fetch(BASE + '/api/auth/' + path, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  });
  let message = '';
  try { message = (await res.json()).message; } catch {}
  return { status: res.status, message: message || '' };
}

let failed = 0;
function expect(name, got, wantStatus, wantText) {
  const ok = got.status === wantStatus && (!wantText || got.message.includes(wantText));
  if (!ok) failed++;
  console.log(`${ok ? 'PASS' : 'FAIL'}  ${name}: ${got.status} ${got.message}`);
}

expect('1. phone with JUDGE login', await post('request-otp', { phone: '9000000001', loginAs: 'JUDGE' }), 400, 'Judge login needs an email');
expect('2. fake @phone.local email', await post('request-otp', { email: '9000000002@phone.local', loginAs: 'USER' }), 400, 'valid email');
expect('3. both email and phone', await post('request-otp', { email: `both-${stamp}@example.com`, phone: '9000000003', loginAs: 'USER' }), 400, 'either an email or a phone');
expect('4. neither email nor phone', await post('request-otp', { loginAs: 'USER' }), 400);
expect('5. phone too short', await post('request-otp', { phone: '12345', loginAs: 'USER' }), 400, '10 digits');
expect('6. phone with letters', await post('request-otp', { phone: '98765abcde', loginAs: 'USER' }), 400, '10 digits');
expect('7. verify a phone that never asked for an OTP', await post('verify-otp', { phone: '9000000007', otp: '123456', loginAs: 'USER' }), 401, 'Invalid or expired OTP');
expect('8. verify phone with JUDGE login', await post('verify-otp', { phone: '9000000008', otp: '123456', loginAs: 'JUDGE' }), 400, 'Judge login needs an email');
expect('9. email login for a non-judge (old flow)', await post('request-otp', { email: `phonecheck-${stamp}@example.com`, loginAs: 'JUDGE' }), 403, 'Not authorised as judge');

console.log(failed === 0 ? '\nALL PASSED' : `\n${failed} FAILED`);
process.exit(failed ? 1 : 0);
