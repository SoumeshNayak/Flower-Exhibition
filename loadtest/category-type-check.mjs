// Category type checks: a category that does not apply to a participant's type must be refused.
// Setup (CMD):  set ADMIN_TOKEN=<admin jwt>      Optional: BASE_URL
// Run:          node category-type-check.mjs
// Nothing is changed when the server works: both wrong-type requests are refused with 400.
// If a request is wrongly accepted (200), the script puts the token's old categories back and reports FAIL.
const BASE = process.env.BASE_URL || 'http://localhost:8081';
const ADMIN = process.env.ADMIN_TOKEN;
if (!ADMIN) {
  console.error('Set ADMIN_TOKEN first.');
  process.exit(1);
}

async function call(method, path, body) {
  const res = await fetch(BASE + path, {
    method,
    headers: { Authorization: 'Bearer ' + ADMIN, 'Content-Type': 'application/json' },
    body: body ? JSON.stringify(body) : undefined,
  });
  let data = null;
  try { data = await res.json(); } catch {}
  return { status: res.status, data };
}

let failed = 0;
function check(name, ok, detail = '') {
  if (!ok) failed++;
  console.log(`${ok ? 'PASS' : 'FAIL'}  ${name}${detail ? ': ' + detail : ''}`);
}

const cats = (await call('GET', '/api/categories')).data
  .flatMap((g) => g.options.map((o) => ({ ...o, classCode: g.classCode })));
const count = (t) => cats.filter((c) => c.appliesTo === t).length;
check('69 categories in total', cats.length === 69, `got ${cats.length}`);
check('63 BOTH, 3 INDIVIDUAL, 3 ORGANIZATION', count('BOTH') === 63 && count('INDIVIDUAL') === 3 && count('ORGANIZATION') === 3,
  `BOTH ${count('BOTH')}, INDIVIDUAL ${count('INDIVIDUAL')}, ORGANIZATION ${count('ORGANIZATION')}`);

const king = cats.find((c) => c.classCode === 'A' && c.code === '-' && c.appliesTo === 'ORGANIZATION');
const queen = cats.find((c) => c.classCode === 'A' && c.code === '-' && c.appliesTo === 'INDIVIDUAL');
check('A / - exists twice (Queen for individuals, King for organizations)', !!king && !!queen);

const regs = (await call('GET', '/api/admin/registrations')).data || [];
const individual = regs.find((r) => r.participantType === 'INDIVIDUAL');
const organization = regs.find((r) => r.participantType === 'INSTITUTION');

async function wrongType(label, reg, type, wrong) {
  if (!reg || !wrong) return check(label, false, 'no such registration or category to test with');
  const old = cats
    .filter((c) => reg.entryCodes.includes(`${c.classCode}/${c.code}`) && (c.appliesTo === 'BOTH' || c.appliesTo === type))
    .map((c) => c.id);
  const res = await call('PUT', `/api/admin/tokens/${reg.id}/categories`, { categoryIds: [wrong.id] });
  if (res.status === 200) {
    await call('PUT', `/api/admin/tokens/${reg.id}/categories`, { categoryIds: old });
    return check(label, false, 'accepted (200); the old categories were put back');
  }
  check(label, res.status === 400, `${res.status} ${res.data?.message ?? ''}`);
}

await wrongType('individual token + King of the Show is refused', individual, 'INDIVIDUAL', king);
await wrongType('organization token + Queen of the Show is refused', organization, 'ORGANIZATION', queen);

console.log(`\n${failed === 0 ? 'All checks passed.' : failed + ' check(s) failed.'}`);
