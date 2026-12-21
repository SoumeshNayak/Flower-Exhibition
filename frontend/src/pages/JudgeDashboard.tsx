import { useCallback, useEffect, useMemo, useState } from "react";
import { api } from "../services";
import { useAuth } from "../auth/AuthContext";
import { MAX_MARKS } from "../config";
import { classByLetter, classLettersOf, summarizeAssignment } from "../data/categories";
import type { JudgeView } from "../types";

const parse = (v: string) => (v.trim() === "" ? NaN : Number(v));
const valid = (n: number) => !Number.isNaN(n) && n >= 0 && n <= MAX_MARKS;

function JudgeDashboard() {
  const { user } = useAuth();
  const [view, setView] = useState<JudgeView | null>(null);
  const [draft, setDraft] = useState<Record<string, string>>({});
  const [classFilter, setClassFilter] = useState("ALL");
  const [pendingOnly, setPendingOnly] = useState(false);
  const [search, setSearch] = useState("");
  const [savingId, setSavingId] = useState<string | null>(null);
  const [message, setMessage] = useState<{ type: "ok" | "err"; text: string } | null>(null);
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    try {
      setView(await api.getJudgeView());
    } catch (e) {
      setMessage({ type: "err", text: e instanceof Error ? e.message : "Could not load entries." });
    } finally {
      setLoading(false);
    }
  }, []);
  useEffect(() => { load(); }, [load]);

  const entries = view?.entries ?? [];
  const classLetters = useMemo(() => classLettersOf(view?.categoryCodes ?? []), [view]);
  const scored = entries.filter((e) => e.marks !== null).length;

  const rows = useMemo(() => {
    // "5", "0005" and "TKN-0005" all find token 0005
    const q = search.trim().toLowerCase().replace(/^tkn-?/, "");
    return entries.filter(
      (e) =>
        (classFilter === "ALL" || e.classLetter === classFilter) &&
        (!pendingOnly || e.marks === null) &&
        (!q || e.tokenNumber.toLowerCase().replace(/^tkn-/, "").includes(q))
    );
  }, [entries, classFilter, pendingOnly, search]);

  const current = (id: string, marks: number | null) => draft[id] ?? (marks === null ? "" : String(marks));
  const isDirty = (id: string, marks: number | null) => draft[id] !== undefined && draft[id] !== (marks === null ? "" : String(marks));

  const saveOne = async (entryId: string) => {
    const value = parse(draft[entryId] ?? "");
    if (!valid(value)) return setMessage({ type: "err", text: `Marks must be a number from 0 to ${MAX_MARKS}.` });
    setSavingId(entryId);
    try {
      await api.saveMarks(entryId, value);
      setView((v) => v && { ...v, entries: v.entries.map((e) => (e.entryId === entryId ? { ...e, marks: value } : e)) });
      setDraft((d) => { const { [entryId]: _removed, ...rest } = d; return rest; });
      setMessage({ type: "ok", text: "Marks saved." });
    } catch (e) {
      setMessage({ type: "err", text: e instanceof Error ? e.message : "Could not save marks." });
    } finally {
      setSavingId(null);
    }
  };

  const dirtyIds = entries.filter((e) => isDirty(e.entryId, e.marks)).map((e) => e.entryId);
  const saveAll = async () => {
    const bad = dirtyIds.find((id) => !valid(parse(draft[id])));
    if (bad) return setMessage({ type: "err", text: `Every changed mark must be a number from 0 to ${MAX_MARKS}.` });
    setSavingId("ALL");
    try {
      for (const id of dirtyIds) await api.saveMarks(id, parse(draft[id]));
      await load();
      setDraft({});
      setMessage({ type: "ok", text: `${dirtyIds.length} mark(s) saved.` });
    } catch (e) {
      setMessage({ type: "err", text: e instanceof Error ? e.message : "Could not save marks." });
    } finally {
      setSavingId(null);
    }
  };

  return (
    <div className="pl-page">
      <div className="pl-container">
        <div className="pl-card">
          <h1 className="pl-title">Judge dashboard</h1>
          <p className="pl-muted">Welcome, <b>{view?.name ?? user?.name ?? "Judge"}</b></p>

          {view && (
            <div className="pl-chips">
              <span className="pl-muted">Assigned categories:</span>
              {view.categoryCodes.length === 0 && <span className="pl-chip warn">None yet – ask the admin</span>}
              {summarizeAssignment(view.categoryCodes).map((c) => <span className="pl-chip" key={c.key} title={classByLetter(c.key)?.title}>{c.label}</span>)}
            </div>
          )}

          {loading ? <p className="pl-muted">Loading entries…</p> : (
            <>
              <div className="pl-toolbar">
                <div className="pl-progress">
                  <b>{scored}</b> of <b>{entries.length}</b> scored
                  <div className="bar"><div style={{ width: entries.length ? `${(scored / entries.length) * 100}%` : 0 }} /></div>
                </div>
                <select value={classFilter} onChange={(e) => setClassFilter(e.target.value)} aria-label="Filter by class">
                  <option value="ALL">All my categories</option>
                  {classLetters.map((l) => <option key={l} value={l}>Class {l} · {classByLetter(l)?.title}</option>)}
                </select>
                <input className="grow" placeholder="Search token no." value={search}
                  onChange={(ev) => setSearch(ev.target.value)} aria-label="Search token number" />
                <label className="pl-check">
                  <input type="checkbox" checked={pendingOnly} onChange={(e) => setPendingOnly(e.target.checked)} />
                  <span>Pending only</span>
                </label>
                <button className="pl-btn primary" onClick={saveAll} disabled={dirtyIds.length === 0 || savingId !== null}>
                  Save all changes{dirtyIds.length ? ` (${dirtyIds.length})` : ""}
                </button>
              </div>

              {message && <p className={`pl-banner ${message.type === "ok" ? "ok" : "pl-error"}`}>{message.text}</p>}

              <div className="pl-table-wrap">
                <table className="pl-table">
                  <thead>
                    <tr><th>Entry</th><th>Category</th><th>Token no.</th><th>Marks (out of {MAX_MARKS})</th><th /></tr>
                  </thead>
                  <tbody>
                    {rows.map((e) => {
                      const dirty = isDirty(e.entryId, e.marks);
                      const bad = draft[e.entryId] !== undefined && !valid(parse(draft[e.entryId]));
                      return (
                        <tr key={e.entryId}>
                          <td data-label="Entry"><span className="code">{e.code.replace("/", " / ")}</span></td>
                          <td data-label="Category">{e.categoryLabel}<small className="pl-sub">Class {e.classLetter}</small></td>
                          <td data-label="Token no."><span className="pl-token small">{e.tokenNumber}</span></td>
                          <td data-label="Marks">
                            <input
                              className={`pl-marks ${bad ? "bad" : ""}`}
                              type="number" min={0} max={MAX_MARKS} step={0.5} inputMode="decimal" placeholder="–"
                              value={current(e.entryId, e.marks)}
                              onChange={(ev) => setDraft((d) => ({ ...d, [e.entryId]: ev.target.value }))}
                              aria-label={`Marks for token ${e.tokenNumber}, ${e.code}`}
                            />
                          </td>
                          <td className="pl-right" data-label="Status">
                            {dirty ? (
                              <button className="pl-btn small primary" disabled={savingId !== null || bad} onClick={() => saveOne(e.entryId)}>
                                {savingId === e.entryId ? "Saving…" : "Save"}
                              </button>
                            ) : e.marks !== null ? <span className="pl-chip ok">Scored</span> : <span className="pl-chip">Pending</span>}
                          </td>
                        </tr>
                      );
                    })}
                    {rows.length === 0 && (
                      <tr><td colSpan={5} className="pl-empty">
                        {entries.length === 0 ? "No entries in your assigned categories yet." : "No entries match the current filter."}
                      </td></tr>
                    )}
                  </tbody>
                </table>
              </div>
            </>
          )}
        </div>
      </div>
    </div>
  );
}

export default JudgeDashboard;
