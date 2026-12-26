// Double-click check: sends the same "create organization order" request several times at once
// for ONE fresh test participant. Expected: every copy returns the SAME orderId.
//
// Setup (CMD): log in as a NEW organization participant who has not registered yet, then
//   set PARTICIPANT_TOKEN=<plaToken of that participant>
//   set ORG_EMAIL=<an email not registered before, e.g. soumeshnayak2210+org2@gmail.com>
//     (optional: leave it unset to test a phone-login organization without an email)
// Run: node order-double-click.mjs     Optional: BASE_URL, COPIES (5), CATEGORY_ID (2)
//
// WARNING: this creates real orders in Razorpay (use TEST keys only).
const BASE = process.env.BASE_URL || 'http://localhost:8081';
const TOKEN = process.env.PARTICIPANT_TOKEN;
const ORG_EMAIL = process.env.ORG_EMAIL;
const COPIES = Number(process.env.COPIES || 5);
const CATEGORY_ID = Number(process.env.CATEGORY_ID || 2);
if (!TOKEN) { console.error('Set PARTICIPANT_TOKEN first.'); process.exit(1); }

const body = JSON.stringify({
  name: 'Load Test Org', ...(ORG_EMAIL ? { orgEmail: ORG_EMAIL } : {}), contactPerson: 'Test', mobile: '9999999999',
  telephone: '', address: 'Test address', declarationAccepted: true,
  plantCount: 1, categoryIds: [CATEGORY_ID],
});
const send = async () => {
  const res = await fetch(BASE + '/api/participant/register/organization/order', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', Authorization: 'Bearer ' + TOKEN },
    body,
  });
  const text = await res.text();
  let orderId = null;
  try { orderId = JSON.parse(text).orderId; } catch {}
  return { status: res.status, orderId, text };
};

const results = await Promise.all(Array.from({ length: COPIES }, send));
console.log('Statuses:', results.map((r) => r.status).join(' '));
const ids = [...new Set(results.map((r) => r.orderId).filter(Boolean))];
console.log('Different order ids:', ids.length, ids);
const bad = results.find((r) => r.status >= 400);
if (bad) console.log('First error:', bad.text);
console.log(ids.length === 1 ? 'PASS: all copies share one order.' : 'FAIL: ' + ids.length + ' orders were created.');
