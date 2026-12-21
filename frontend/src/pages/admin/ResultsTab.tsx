import { useEffect, useMemo, useState } from "react";
import { Download, Trophy } from "lucide-react";
import { api } from "../../services";
import { CATEGORY_CLASSES, classByLetter } from "../../data/categories";
import type { ResultRow } from "../../types";

interface Group {
  code: string;
  label: string;
  classLetter: string;
  rows: ResultRow[]; // already ranked
  scored: number;
}

const names = (rows: ResultRow[]) => rows.map((r) => `${r.tokenNumber} · ${r.contestantName} (${r.average})`).join(", ");
const place = (g: Group, rank: number) => g.rows.filter((r) => r.rank === rank);

export default function ResultsTab() {
  const [rows, setRows] = useState<ResultRow[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [view, setView] = useState<"winners" | "detail">("winners");
  const [classFilter, setClassFilter] = useState("ALL");
  const [search, setSearch] = useState("");

  useEffect(() => {
    api.getResults().then(setRows).catch((e) => setError(e instanceof Error ? e.message : "Could not load results.")).finally(() => setLoading(false));
  }, []);

  // one group per sub-class; winners are decided inside each group
  const groups = useMemo<Group[]>(() => {
    const q = search.trim().toLowerCase();
    const map = new Map<string, Group>();
    rows
      .filter((r) => classFilter === "ALL" || r.classLetter === classFilter)
      .filter((r) => !q || r.contestantName.toLowerCase().includes(q) || r.tokenNumber.toLowerCase().includes(q) || r.categoryLabel.toLowerCase().includes(q) || r.code.toLowerCase().includes(q))
      .forEach((r) => {
        const g = map.get(r.code) ?? { code: r.code, label: r.categoryLabel, classLetter: r.classLetter, rows: [], scored: 0 };
        g.rows.push(r);
        if (r.average !== null) g.scored += 1;
        map.set(r.code, g);
      });
    return [...map.values()]; // rows arrive ordered by sub-class then rank
  }, [rows, classFilter, search]);

  const statusOf = (g: Group) =>
    g.scored === 0 ? { text: "Not judged", cls: "" }
    : g.scored < g.rows.length ? { text: `In progress · ${g.scored}/${g.rows.length} scored`, cls: "warn" }
    : { text: "Complete", cls: "ok" };

  const exportCsv = () => {
    const esc = (v: string | number | null) => `"${String(v ?? "").replace(/"/g, '""')}"`;
    const lines = [
      ["Class", "Sub-class", "Category", "Token no.", "Contestant", "Type", "Judge marks", "Average", "Rank in sub-class"].map(esc).join(","),
      ...groups.flatMap((g) =>
        g.rows.map((r) =>
          [r.classLetter, r.code, r.categoryLabel, r.tokenNumber, r.contestantName, r.participantType, r.scores.map((s) => `${s.judgeName}: ${s.marks}`).join("; "), r.average, r.rank].map(esc).join(",")
        )
      ),
    ];
    const url = URL.createObjectURL(new Blob([lines.join("\n")], { type: "text/csv;charset=utf-8" }));
    const a = document.createElement("a");
    a.href = url;
    a.download = "flower-show-results.csv";
    a.click();
    URL.revokeObjectURL(url);
  };

  return (
    <div>
      <div className="pl-toolbar">
        <div className="pl-seg" role="tablist" aria-label="Results view">
          <button role="tab" aria-selected={view === "winners"} className={view === "winners" ? "active" : ""} onClick={() => setView("winners")}>Winners</button>
          <button role="tab" aria-selected={view === "detail"} className={view === "detail" ? "active" : ""} onClick={() => setView("detail")}>Detailed ranking</button>
        </div>
        <input className="grow" placeholder="Search token, contestant or category" value={search} onChange={(e) => setSearch(e.target.value)} />
        <select value={classFilter} onChange={(e) => setClassFilter(e.target.value)} aria-label="Filter by class">
          <option value="ALL">All classes</option>
          {CATEGORY_CLASSES.map((c) => <option key={c.letter} value={c.letter}>Class {c.letter} · {c.title}</option>)}
        </select>
        <button className="pl-btn ghost" onClick={exportCsv} disabled={groups.length === 0}><Download size={15} /> Export CSV</button>
      </div>
      <p className="pl-muted">Winners are decided separately for every sub-class. Ties share a rank (joint winners). A sub-class is marked in progress until every entry in it has been scored.</p>

      {error && <p className="pl-error pl-banner">{error}</p>}
      {loading ? <p className="pl-muted">Loading results…</p> : groups.length === 0 ? (
        <p className="pl-empty">No results to show.</p>
      ) : view === "winners" ? (
        <div className="pl-table-wrap">
          <table className="pl-table">
            <thead><tr><th>Sub-class</th><th>Winner</th><th>2nd</th><th>3rd</th><th>Status</th></tr></thead>
            <tbody>
              {groups.map((g) => {
                const st = statusOf(g);
                const w = place(g, 1);
                return (
                  <tr key={g.code}>
                    <td data-label="Sub-class">
                      <span className="code">{g.code.replace("/", " / ")}</span> <b>{g.label}</b>
                      <small className="pl-sub">Class {g.classLetter} · {classByLetter(g.classLetter)?.title}</small>
                    </td>
                    <td data-label="Winner">{w.length ? <span className="pl-winner"><Trophy size={14} />{w.length > 1 ? "Joint: " : ""}{names(w)}</span> : <span className="pl-muted">–</span>}</td>
                    <td data-label="2nd">{place(g, 2).length ? names(place(g, 2)) : "–"}</td>
                    <td data-label="3rd">{place(g, 3).length ? names(place(g, 3)) : "–"}</td>
                    <td data-label="Status"><span className={`pl-chip ${st.cls}`}>{st.text}</span></td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      ) : (
        <div className="pl-groups">
          {groups.map((g) => {
            const st = statusOf(g);
            const w = place(g, 1);
            return (
              <section className="pl-group" key={g.code}>
                <header>
                  <div>
                    <h3><span className="code">{g.code.replace("/", " / ")}</span> {g.label}</h3>
                    <small>Class {g.classLetter} · {classByLetter(g.classLetter)?.title} · {g.rows.length} {g.rows.length === 1 ? "entry" : "entries"}</small>
                  </div>
                  <span className={`pl-chip ${st.cls}`}>{st.text}</span>
                </header>
                {w.length > 0 && (
                  <p className="pl-winner-banner"><Trophy size={16} /> {w.length > 1 ? "Joint winners" : "Winner"}: <b>{w.map((r) => `${r.tokenNumber} · ${r.contestantName}`).join(", ")}</b> · {w[0].average}</p>
                )}
                <div className="pl-table-wrap">
                  <table className="pl-table">
                    <thead><tr><th>Rank</th><th>Token no.</th><th>Contestant</th><th>Judge marks</th><th>Average</th></tr></thead>
                    <tbody>
                      {g.rows.map((r) => (
                        <tr key={r.entryId} className={r.rank === 1 ? "winner" : ""}>
                          <td data-label="Rank">{r.rank ? <span className={`pl-rank r${Math.min(r.rank, 4)}`}>{r.rank}</span> : "–"}</td>
                          <td data-label="Token no."><span className="pl-token small">{r.tokenNumber}</span></td>
                          <td data-label="Contestant">{r.contestantName}<small className="pl-sub">{r.participantType === "INSTITUTION" ? "Institution / Nursery" : "Individual"}</small></td>
                          <td data-label="Judge marks">
                            {r.scores.length ? r.scores.map((s) => <div key={s.judgeName}>{s.judgeName}: <b>{s.marks}</b></div>) : <span className="pl-muted">Not judged</span>}
                            {r.scores.length > 0 && r.scores.length < r.judgesAssigned && <small className="pl-sub">{r.scores.length} of {r.judgesAssigned} judges</small>}
                          </td>
                          <td data-label="Average">{r.average ?? "–"}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </section>
            );
          })}
        </div>
      )}
    </div>
  );
}
