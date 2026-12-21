import { API_BASE_URL } from "../config";
import type { Role, LoginType, JudgeEntry, Judge, Registration, ResultRow } from "../types";
import { openCheckout } from "./razorpay";
import type { Api } from "./types";

/**
 * Spring Boot implementation. Endpoint paths below are a PROPOSAL -
 * change them here (and only here) to match the real controllers.
 * The JWT/session token is sent as a Bearer header.
 */
async function request<T>(path: string, init: RequestInit = {}): Promise<T> {
  const token = sessionStorage.getItem("plaToken");
  const res = await fetch(`${API_BASE_URL}${path}`, {
    ...init,
    headers: {
      "Content-Type": "application/json",
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...init.headers,
    },
  });
  if (!res.ok) {
    let message = `Request failed (${res.status})`;
    try {
      const body = await res.json();
      message = body.message || body.error || message;
    } catch { /* non-JSON error body */ }
    throw new Error(message);
  }
  return res.status === 204 ? (undefined as T) : ((await res.json()) as T);
}

const post = <T>(path: string, body?: unknown) =>
  request<T>(path, { method: "POST", body: body === undefined ? undefined : JSON.stringify(body) });

/** Category codes like "B/a" are ids in our database. The list is loaded once and kept. */
interface CategoryGroupDto { classCode: string; options: { id: number; code: string }[] }
let categoryIdCache: Promise<Map<string, number>> | null = null;

function loadCategoryIds(): Promise<Map<string, number>> {
  if (!categoryIdCache) {
    categoryIdCache = request<CategoryGroupDto[]>("/categories")
      .then((groups) => {
        const map = new Map<string, number>();
        groups.forEach((g) => g.options.forEach((o) => map.set(`${g.classCode}/${o.code}`, o.id)));
        return map;
      })
      .catch((e) => { categoryIdCache = null; throw e; });
  }
  return categoryIdCache;
}

async function toCategoryIds(codes: string[]): Promise<number[]> {
  const map = await loadCategoryIds();
  return codes.map((code) => {
    const id = map.get(code);
    if (id === undefined) throw new Error(`Unknown competition entry: ${code}`);
    return id;
  });
}

/** After the popup closes, wait for the webhook to confirm the payment and create the token. */
async function waitUntilPaid(orderId: string): Promise<void> {
  for (let i = 0; i < 30; i++) {
    const s = await request<{ status: string; token: string | null }>(`/participant/payments/${orderId}/status`);
    if (s.status === "PAID" && s.token) return;
    await new Promise((r) => setTimeout(r, 2000));
  }
  throw new Error("Payment received. Your token is being prepared, please refresh this page in a minute.");
}

/** A judge as our backend sends it. The screens use "B/a" style codes and string ids. */
interface JudgeDto {
  id: number;
  name: string | null;
  email: string;
  status: string;
  categories: { classCode: string; subCode: string }[];
}

const toJudge = (j: JudgeDto): Judge => ({
  id: String(j.id),
  name: j.name || j.email,
  email: j.email,
  categoryCodes: j.categories.map((c) => `${c.classCode}/${c.subCode}`),
});

/** Removed judges are blocked in our backend, so only approved judges are shown. */
async function listJudges(): Promise<Judge[]> {
  const all = await request<JudgeDto[]>("/admin/judges");
  return all.filter((j) => j.status === "APPROVED").map(toJudge);
}

/** Our backend names for the two login buttons and for the roles. */
const LOGIN_AS: Record<LoginType, "USER" | "JUDGE"> = { Individual: "USER", Judge: "JUDGE" };
const ROLE: Record<string, Role> = { PARTICIPANT: "INDIVIDUAL", JUDGE: "JUDGE", ADMIN: "ADMIN" };

export const httpApi: Api = {
  sendOtp: async (email, type) => {
    await post("/auth/request-otp", { email, loginAs: LOGIN_AS[type] });
  },
  verifyOtp: async (email, otp, type) => {
    const r = await post<{ token: string; role: string; email: string }>(
      "/auth/verify-otp", { email, otp, loginAs: LOGIN_AS[type] });
    return { email: r.email, role: ROLE[r.role], token: r.token };
  },

  submitRegistration: async (input) => {
    const categoryIds = await toCategoryIds(input.entryCodes);
    const profile = {
      name: input.name,
      contactPerson: input.contactPerson,
      mobile: input.mobile,
      telephone: input.telephone,
      address: input.address,
      declarationAccepted: input.declarationAccepted,
      categoryIds,
    };

    if (input.participantType === "INDIVIDUAL") {
      await post("/participant/register/individual", profile);
    } else {
      if (input.paymentMethod === "OFFLINE") {
        throw new Error("Offline payment is not available yet. Please choose online payment.");
      }
      const order = await post<{ orderId: string; amountPaise: number; keyId: string }>(
        "/participant/register/organization/order",
        { ...profile, orgEmail: input.email, plantCount: input.entryCodes.length });
      await openCheckout({
        keyId: order.keyId, orderId: order.orderId, amountPaise: order.amountPaise,
        name: input.name, email: input.email,
      });
      await waitUntilPaid(order.orderId);
    }

    const reg = await request<Registration | undefined>("/participant/me");
    if (!reg) throw new Error("Your registration could not be found. Please try again.");
    return reg;
  },
  getMyRegistration: async () => (await request<Registration | undefined>("/participant/me")) ?? null,

  getStats: () => request("/admin/stats"),
  listRegistrations: () => request<Registration[]>("/admin/registrations"),
  updateRegistration: async (id, input) => {
    const categoryIds = await toCategoryIds(input.entryCodes);
    return request<Registration>(`/admin/registrations/${id}`, {
      method: "PUT",
      body: JSON.stringify({
        name: input.name, contactPerson: input.contactPerson, mobile: input.mobile,
        telephone: input.telephone, address: input.address, categoryIds,
      }),
    });
  },
  // the registration id is the token number
  deleteRegistration: (id) => request(`/admin/tokens/${id}`, { method: "DELETE" }),
  listJudges,
  addJudge: async ({ name, email }) => {
    await post("/admin/judges/approve", { email, name });
    const added = (await listJudges()).find((j) => j.email === email.trim().toLowerCase());
    if (!added) throw new Error("Could not add the judge.");
    return added;
  },
  removeJudge: (id) => request(`/admin/judges/${id}`, { method: "DELETE" }),
  assignCategories: async (judgeId, categoryCodes) => {
    const categoryIds = await toCategoryIds(categoryCodes);
    const updated = await request<JudgeDto>(`/admin/judges/${judgeId}/categories`, {
      method: "PUT",
      body: JSON.stringify({ categoryIds }),
    });
    return toJudge(updated);
  },
  getResults: () => request<ResultRow[]>("/admin/results/entries"),

  getJudgeView: async () => {
    const [me, entries] = await Promise.all([
      request<{ name: string; categoryCodes: string[] }>("/judge/me"),
      request<Array<Omit<JudgeEntry, "tokenNumber"> & { token: string }>>("/judge/entries"),
    ]);
    return {
      name: me.name,
      categoryCodes: me.categoryCodes,
      entries: entries.map((e) => ({
        entryId: e.entryId, code: e.code, classLetter: e.classLetter,
        categoryLabel: e.categoryLabel, tokenNumber: e.token, marks: e.marks,
      })),
    };
  },
  // entryId looks like "0004-2" = token "0004" in category id 2
  saveMarks: async (entryId, marks) => {
    const dash = entryId.indexOf("-");
    await post("/judge/reviews", {
      token: entryId.slice(0, dash),
      categoryId: Number(entryId.slice(dash + 1)),
      score: marks,
    });
  },
};
