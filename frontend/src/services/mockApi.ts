import { ALL_ITEMS, ITEM_BY_CODE, classLetterOf, codesOfClasses } from "../data/categories";
import { MAX_MARKS, MOCK_ADMIN_EMAILS, calcFee } from "../config";
import type {
  AuthUser, Judge, JudgeEntry, LoginType, Registration,
  RegistrationInput, ResultRow,
} from "../types";
import type { Api } from "./types";

/* ---------- tiny localStorage "database" ---------- */

const KEY = "pla_mock_db_v4";
interface EntryRec { id: string; registrationId: string; code: string }
interface ScoreRec { entryId: string; judgeId: string; marks: number }
interface Db {
  seq: number; // never reused, so a token number is not handed out twice after a delete
  judges: Judge[];
  registrations: Registration[];
  entries: EntryRec[];
  scores: ScoreRec[];
}

const wait = (ms = 250) => new Promise((r) => setTimeout(r, ms));
const rid = () => Math.random().toString(36).slice(2, 10);
const norm = (s: string) => s.trim().toLowerCase();

function addRegistration(db: Db, input: RegistrationInput): Registration {
  db.seq += 1;
  const num = String(db.seq).padStart(4, "0");
  const reg: Registration = {
    ...input,
    id: `PLA-${num}`,
    tokenNumber: `TKN-${num}`,
    amount: calcFee(input.participantType, input.entryCodes.length),
    createdAt: new Date().toISOString(),
  };
  db.registrations.push(reg);
  input.entryCodes.forEach((code) =>
    db.entries.push({ id: `E-${rid()}`, registrationId: reg.id, code })
  );
  return reg;
}

function seed(): Db {
  const db: Db = {
    seq: 0,
    judges: [
      { id: "J-1", name: "Anita Rao", email: "judge1@plantlovers.org", categoryCodes: codesOfClasses(["B", "C", "D", "E", "F", "G", "H"]) },
      { id: "J-2", name: "Ravi Kumar", email: "judge2@plantlovers.org", categoryCodes: codesOfClasses(["I", "J"]) },
      { id: "J-3", name: "Meena Iyer", email: "judge3@plantlovers.org", categoryCodes: [...codesOfClasses(["L", "M", "N", "O", "P"]), "K/a", "K/b", "K/c"] },
    ],
    registrations: [], entries: [], scores: [],
  };
  const base = { telephone: "", paymentMethod: "NONE" as const, declarationAccepted: true };
  const people: [string, RegistrationInput["participantType"], string, string[]][] = [
    ["Suresh Babu", "INDIVIDUAL", "suresh@example.com", ["B/a", "B/b", "I/a", "J/a"]],
    ["Green Leaf Nursery", "INSTITUTION", "greenleaf@example.com", ["E/a", "E/b", "K/a", "N/a", "N/b"]],
    ["Lakshmi Devi", "INDIVIDUAL", "lakshmi@example.com", ["I/c", "I/g", "O/b"]],
    ["Sunrise Public School", "INSTITUTION", "sunrise@example.com", ["P/-", "N/c", "O/a", "M/a"]],
    ["Mohan Raj", "INDIVIDUAL", "mohan@example.com", ["B/a", "C/-", "D/-", "J/q"]],
    ["Blossom Gardens", "INSTITUTION", "blossom@example.com", ["B/a", "I/a", "K/b"]],
  ];
  people.forEach(([name, participantType, email, entryCodes], i) =>
    addRegistration(db, {
      ...base, participantType, name, email, entryCodes,
      contactPerson: participantType === "INSTITUTION" ? "Manager" : "",
      mobile: `98765432${10 + i}`,
      address: "Bengaluru, Karnataka",
      paymentMethod: participantType === "INSTITUTION" ? "OFFLINE" : "NONE",
    })
  );
  // a few sample marks so Results is not empty
  const marksFor: Record<string, [string, number[]]> = {
    "B/a": ["J-1", [8, 7.5, 9]],
    "I/a": ["J-2", [8.5, 7]],
  };
  Object.entries(marksFor).forEach(([code, [judgeId, list]]) =>
    db.entries.filter((e) => e.code === code).forEach((e, i) => {
      if (list[i] !== undefined) db.scores.push({ entryId: e.id, judgeId, marks: list[i] });
    })
  );
  return db;
}

function load(): Db {
  try {
    const raw = localStorage.getItem(KEY);
    if (raw) return JSON.parse(raw) as Db;
  } catch { /* fall through and reseed */ }
  const db = seed();
  save(db);
  return db;
}
const save = (db: Db) => localStorage.setItem(KEY, JSON.stringify(db));

export function resetMockData() {
  localStorage.removeItem(KEY);
}

const currentEmail = (): string => {
  try {
    return norm(JSON.parse(sessionStorage.getItem("plaAuthUser") || "{}").email || "");
  } catch { return ""; }
};

function resolveUser(email: string, type: LoginType, db: Db): AuthUser {
  const e = norm(email);
  if (MOCK_ADMIN_EMAILS.map(norm).includes(e)) {
    return { email: e, role: "ADMIN", name: "Admin" }; // admin wins regardless of selected type
  }
  if (type === "Judge") {
    const judge = db.judges.find((j) => norm(j.email) === e);
    if (!judge) throw new Error("This email is not registered as a judge. Please contact the admin.");
    return { email: e, role: "JUDGE", name: judge.name };
  }
  return { email: e, role: "INDIVIDUAL" };
}

/* ---------- the mock API ---------- */

export const mockApi: Api = {
  async sendOtp() { await wait(); },

  async verifyOtp(email, otp, type) {
    await wait();
    if (otp !== "123456") throw new Error("Invalid OTP. (Mock OTP is 123456)");
    return resolveUser(email, type, load());
  },

  async submitRegistration(input) {
    await wait(400);
    const db = load();
    const reg = addRegistration(db, input);
    save(db);
    return reg;
  },

  async getMyRegistration() {
    await wait(150);
    const email = currentEmail();
    const mine = load().registrations.filter((r) => norm(r.email) === email);
    return mine.length ? mine[mine.length - 1] : null;
  },

  async listRegistrations() {
    await wait(150);
    return [...load().registrations];
  },

  async updateRegistration(id, input) {
    await wait(300);
    const db = load();
    const reg = db.registrations.find((r) => r.id === id);
    if (!reg) throw new Error("Registration not found.");
    if (!input.name.trim()) throw new Error("Name is required.");
    if (!/^\d{10}$/.test(input.mobile)) throw new Error("Mobile number must be 10 digits.");
    if (!input.address.trim()) throw new Error("Postal address is required.");
    const wanted = new Set(input.entryCodes);
    if (wanted.size === 0) throw new Error("Select at least one competition entry.");
    if ([...wanted].some((c) => !ITEM_BY_CODE.has(c))) throw new Error("Unknown competition entry.");

    // entries kept keep their marks; removed entries lose their marks; new entries start unscored
    const removed = db.entries.filter((e) => e.registrationId === id && !wanted.has(e.code)).map((e) => e.id);
    db.entries = db.entries.filter((e) => !removed.includes(e.id));
    db.scores = db.scores.filter((s) => !removed.includes(s.entryId));
    const have = new Set(db.entries.filter((e) => e.registrationId === id).map((e) => e.code));
    wanted.forEach((code) => { if (!have.has(code)) db.entries.push({ id: `E-${rid()}`, registrationId: id, code }); });

    const entryCodes = ALL_ITEMS.filter((i) => wanted.has(i.code)).map((i) => i.code);
    const amount = calcFee(input.participantType, entryCodes.length);
    Object.assign(reg, {
      participantType: input.participantType,
      name: input.name.trim(),
      contactPerson: input.contactPerson,
      mobile: input.mobile,
      telephone: input.telephone,
      address: input.address,
      entryCodes,
      amount,
      paymentMethod: amount === 0 ? "NONE" : input.paymentMethod === "NONE" ? "OFFLINE" : input.paymentMethod,
    });
    save(db);
    return reg;
  },

  async deleteRegistration(id) {
    await wait(250);
    const db = load();
    const entryIds = db.entries.filter((e) => e.registrationId === id).map((e) => e.id);
    db.registrations = db.registrations.filter((r) => r.id !== id);
    db.entries = db.entries.filter((e) => e.registrationId !== id);
    db.scores = db.scores.filter((s) => !entryIds.includes(s.entryId));
    save(db);
  },

  async getStats() {
    await wait(150);
    const db = load();
    return {
      registrations: db.registrations.length,
      entries: db.entries.length,
      judges: db.judges.length,
      scoredEntries: new Set(db.scores.map((s) => s.entryId)).size,
    };
  },

  async listJudges() {
    await wait(150);
    return load().judges;
  },

  async addJudge({ name, email }) {
    await wait();
    const db = load();
    if (db.judges.some((j) => norm(j.email) === norm(email)))
      throw new Error("A judge with this email already exists.");
    const judge: Judge = { id: `J-${rid()}`, name: name.trim(), email: norm(email), categoryCodes: [] };
    db.judges.push(judge);
    save(db);
    return judge;
  },

  async removeJudge(id) {
    await wait();
    const db = load();
    db.judges = db.judges.filter((j) => j.id !== id);
    db.scores = db.scores.filter((s) => s.judgeId !== id);
    save(db);
  },

  async assignCategories(judgeId, categoryCodes) {
    await wait();
    const db = load();
    const judge = db.judges.find((j) => j.id === judgeId);
    if (!judge) throw new Error("Judge not found.");
    const order = new Map(ALL_ITEMS.map((i, idx) => [i.code, idx]));
    judge.categoryCodes = [...new Set(categoryCodes)].filter((c) => order.has(c)).sort((a, b) => order.get(a)! - order.get(b)!);
    save(db);
    return judge;
  },

  async getResults() {
    await wait(200);
    const db = load();
    const rows: ResultRow[] = db.entries.map((e) => {
      const reg = db.registrations.find((r) => r.id === e.registrationId)!;
      const item = ITEM_BY_CODE.get(e.code);
      const scores = db.scores
        .filter((s) => s.entryId === e.id)
        .map((s) => ({
          judgeName: db.judges.find((j) => j.id === s.judgeId)?.name ?? "Judge",
          marks: s.marks,
        }));
      const average = scores.length
        ? Math.round((scores.reduce((a, s) => a + s.marks, 0) / scores.length) * 100) / 100
        : null;
      return {
        entryId: e.id, code: e.code, classLetter: classLetterOf(e.code),
        categoryLabel: item?.label ?? e.code, tokenNumber: reg.tokenNumber, contestantName: reg.name,
        participantType: reg.participantType, scores, average, rank: null,
        judgesAssigned: db.judges.filter((j) => j.categoryCodes.includes(e.code)).length,
      };
    });
    // competition ranking within each category item
    rows.forEach((r) => {
      if (r.average === null) return;
      r.rank = 1 + rows.filter((o) => o.code === r.code && o.average !== null && o.average > r.average!).length;
    });
    const order = new Map(ALL_ITEMS.map((i, idx) => [i.code, idx]));
    return rows.sort(
      (a, b) =>
        (order.get(a.code) ?? 0) - (order.get(b.code) ?? 0) ||
        (a.rank ?? 999) - (b.rank ?? 999) ||
        a.contestantName.localeCompare(b.contestantName)
    );
  },

  async getJudgeView() {
    await wait(200);
    const db = load();
    const email = currentEmail();
    const judge = db.judges.find((j) => norm(j.email) === email);
    if (!judge) throw new Error("Judge profile not found.");
    const order = new Map(ALL_ITEMS.map((i, idx) => [i.code, idx]));
    const entries: JudgeEntry[] = db.entries
      .filter((e) => judge.categoryCodes.includes(e.code))
      .map((e) => {
        const reg = db.registrations.find((r) => r.id === e.registrationId)!;
        const score = db.scores.find((s) => s.entryId === e.id && s.judgeId === judge.id);
        return {
          entryId: e.id, code: e.code, classLetter: classLetterOf(e.code),
          categoryLabel: ITEM_BY_CODE.get(e.code)?.label ?? e.code,
          tokenNumber: reg.tokenNumber, marks: score ? score.marks : null,
        };
      })
      .sort((a, b) => (order.get(a.code) ?? 0) - (order.get(b.code) ?? 0) || a.tokenNumber.localeCompare(b.tokenNumber));
    return { name: judge.name, categoryCodes: judge.categoryCodes, entries };
  },

  async saveMarks(entryId, marks) {
    await wait(200);
    if (!(marks >= 0 && marks <= MAX_MARKS)) throw new Error(`Marks must be between 0 and ${MAX_MARKS}.`);
    const db = load();
    const judge = db.judges.find((j) => norm(j.email) === currentEmail());
    if (!judge) throw new Error("Judge profile not found.");
    const entry = db.entries.find((e) => e.id === entryId);
    if (!entry || !judge.categoryCodes.includes(entry.code))
      throw new Error("This entry is not assigned to you.");
    const existing = db.scores.find((s) => s.entryId === entryId && s.judgeId === judge.id);
    if (existing) existing.marks = marks;
    else db.scores.push({ entryId, judgeId: judge.id, marks });
    save(db);
  },
};
