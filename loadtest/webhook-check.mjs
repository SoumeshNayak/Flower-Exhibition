// Webhook check: sends the same signed "payment.captured" message many times at once
// for ONE unpaid test order. Expected: the order becomes PAID once, ONE participant,
// ONE entry/token, ONE email. All the other copies are logged as "Duplicate webhook".
//
// Setup (CMD), never paste the secret in chat:
//   set WEBHOOK_SECRET=<same value as RAZORPAY_WEBHOOK_SECRET used by the backend>
//   set ORDER_ID=order_xxxxxxxxxxxxxx      (a CREATED order of a TEST organization)
// Run:
//   node webhook-check.mjs
// Optional: BASE_URL (http://localhost:8081), COPIES (20)
//
// WARNING: this really marks that order PAID in your database and sends one token email.
import crypto from 'node:crypto';

const BASE = process.env.BASE_URL || 'http://localhost:8081';
const SECRET = process.env.WEBHOOK_SECRET;
const ORDER_ID = process.env.ORDER_ID;
const COPIES = Number(process.env.COPIES || 20);
const PAYMENT_ID = 'pay_loadtest' + Date.now();

if (!SECRET || !ORDER_ID || !/^order_\w+$/.test(ORDER_ID)) {
  console.error('Set WEBHOOK_SECRET and ORDER_ID (starts with order_) first. See the top of this file.');
  process.exit(1);
}

const payload = JSON.stringify({
  event: 'payment.captured',
  payload: { payment: { entity: { id: PAYMENT_ID, order_id: ORDER_ID } } },
});
const sign = (body) => crypto.createHmac('sha256', SECRET).update(body).digest('hex');

async function send(body, signature) {
  const headers = { 'Content-Type': 'application/json' };
  if (signature) headers['X-Razorpay-Signature'] = signature;
  const res = await fetch(BASE + '/api/payments/webhook', { method: 'POST', headers, body });
  return `${res.status} ${await res.text()}`;
}
const count = (list) => list.reduce((m, r) => ((m[r] = (m[r] || 0) + 1), m), {});

console.log('1. Wrong signature (expect 400):      ', await send(payload, 'deadbeef'));
console.log('2. Missing signature (expect 400):    ', await send(payload, null));

console.log(`3. ${COPIES} valid copies at the same time (expect all "200 ok"):`);
const results = await Promise.all(Array.from({ length: COPIES }, () => send(payload, sign(payload))));
console.log('  ', count(results));

await new Promise((r) => setTimeout(r, 2000));
console.log('4. One more valid copy later (expect 200 ok):', await send(payload, sign(payload)));

console.log('\nNow check the database, the log and your inbox (see the steps in chat).');
