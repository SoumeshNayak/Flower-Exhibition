// Double-click check for individual registration: sends the same registration request
// several times at once for ONE fresh individual participant.
// Expected: every copy returns 200 and the SAME token, exactly ONE copy says
// alreadyRegistered=false (that one sent the email), and the user gets ONE email.
//
// Setup (CMD): log in as a NEW individual participant (do not register), then
//   set PARTICIPANT_TOKEN=<plaToken of that participant>
// Run: node register-double-click.mjs     Optional: BASE_URL, COPIES (5), CATEGORY_ID (2)
//
// WARNING: this really registers that participant (one entry, one email).
const BASE = process.env.BASE_URL || 'http://localhost:8081';
const TOKEN = process.env.PARTICIPANT_TOKEN;
const COPIES = Number(process.env.COPIES || 5);
const CATEGORY_ID = Number(process.env.CATEGORY_ID || 2);
if (!TOKEN) { console.error('Set PARTICIPANT_TOKEN first.'); process.exit(1); }

const body = JSON.stringify({
  name: 'Load Test Individual', contactPerson: 'Test', mobile: '9999999999',
  telephone: '', address: 'Test address', declarationAccepted: true,
  categoryIds: [CATEGORY_ID],
});
const send = async () => {
  const res = await fetch(BASE + '/api/participant/register/individual', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', Authorization: 'Bearer ' + TOKEN },
    body,
  });
  const text = await res.text();
  let json = {};
  try { json = JSON.parse(text); } catch {}
  return { status: res.status, token: json.token, already: json.alreadyRegistered, emailSent: json.emailSent, text };
};

const results = await Promise.all(Array.from({ length: COPIES }, send));
console.log('Statuses:', results.map((r) => r.status).join(' '));
const tokens = [...new Set(results.map((r) => r.token).filter(Boolean))];
console.log('Different tokens:', tokens.length, tokens);
const firsts = results.filter((r) => r.already === false);
console.log('Copies that created the registration (alreadyRegistered=false):', firsts.length);
console.log('Copies that sent the email (emailSent=true):', results.filter((r) => r.emailSent === true).length);
const bad = results.find((r) => r.status >= 400);
if (bad) console.log('First error:', bad.text);
const ok = results.every((r) => r.status === 200) && tokens.length === 1 && firsts.length === 1;
console.log(ok ? 'PASS' : 'FAIL: check the lines above');
