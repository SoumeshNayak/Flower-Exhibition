import { useCallback, useEffect, useState } from "react";
import { Users, ListChecks, Trophy, ClipboardList } from "lucide-react";
import { api, resetMockData } from "../../services";
import { USE_MOCK_API } from "../../config";
import type { AdminStats, Judge } from "../../types";
import JudgesTab from "./JudgesTab";
import RegistrationsTab from "./RegistrationsTab";
import AssignTab from "./AssignTab";
import ResultsTab from "./ResultsTab";

type Tab = "registrations" | "judges" | "assign" | "results";

export default function AdminDashboard() {
  const [tab, setTab] = useState<Tab>("registrations");
  const [judges, setJudges] = useState<Judge[]>([]);
  const [stats, setStats] = useState<AdminStats | null>(null);

  const refresh = useCallback(async () => {
    const [j, s] = await Promise.all([api.listJudges(), api.getStats()]);
    setJudges(j);
    setStats(s);
  }, []);
  useEffect(() => { refresh().catch(() => undefined); }, [refresh]);

  const tabs: { id: Tab; label: string; icon: JSX.Element }[] = [
    { id: "registrations", label: "Registrations", icon: <ClipboardList size={16} /> },
    { id: "judges", label: "Judges", icon: <Users size={16} /> },
    { id: "assign", label: "Assign categories", icon: <ListChecks size={16} /> },
    { id: "results", label: "Results", icon: <Trophy size={16} /> },
  ];

  return (
    <div className="pl-page">
      <div className="pl-container">
        <div className="pl-card">
          <div className="pl-row-between">
            <div>
              <h1 className="pl-title">Admin dashboard</h1>
              <p className="pl-muted">View registrations and tokens, manage judges, assign categories and review results.</p>
            </div>
            {USE_MOCK_API && (
              <button className="link-button" onClick={() => { resetMockData(); refresh(); setTab("registrations"); }}>
                Reset demo data
              </button>
            )}
          </div>

          <div className="pl-stats">
            <Stat label="Registrations" value={stats?.registrations} />
            <Stat label="Total entries" value={stats?.entries} />
            <Stat label="Judges" value={stats?.judges} />
            <Stat label="Entries scored" value={stats ? `${stats.scoredEntries}/${stats.entries}` : undefined} />
          </div>

          <div className="pl-tabs" role="tablist">
            {tabs.map((t) => (
              <button key={t.id} role="tab" aria-selected={tab === t.id} className={tab === t.id ? "active" : ""} onClick={() => setTab(t.id)}>
                {t.icon} {t.label}
              </button>
            ))}
          </div>

          {tab === "registrations" && <RegistrationsTab onChanged={refresh} />}
          {tab === "judges" && <JudgesTab judges={judges} onChanged={refresh} />}
          {tab === "assign" && <AssignTab judges={judges} onChanged={refresh} />}
          {tab === "results" && <ResultsTab />}
        </div>
      </div>
    </div>
  );
}

function Stat({ label, value }: { label: string; value?: number | string }) {
  return (
    <div className="pl-stat">
      <strong>{value ?? "–"}</strong>
      <span>{label}</span>
    </div>
  );
}
