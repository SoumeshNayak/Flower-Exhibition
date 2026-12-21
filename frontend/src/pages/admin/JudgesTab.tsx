import { useState } from "react";
import type { FormEvent } from "react";
import { Trash2 } from "lucide-react";
import { api } from "../../services";
import { summarizeAssignment } from "../../data/categories";
import type { Judge } from "../../types";

export default function JudgesTab({ judges, onChanged }: { judges: Judge[]; onChanged: () => Promise<void> }) {
  const [name, setName] = useState("");
  const [email, setEmail] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  const add = async (e: FormEvent) => {
    e.preventDefault();
    if (!name.trim()) return setError("Enter the judge's name.");
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim())) return setError("Enter a valid email address.");
    setError("");
    setBusy(true);
    try {
      await api.addJudge({ name, email });
      setName(""); setEmail("");
      await onChanged();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Could not add the judge.");
    } finally {
      setBusy(false);
    }
  };

  const remove = async (j: Judge) => {
    if (!window.confirm(`Remove ${j.name}? Their marks will also be removed.`)) return;
    try {
      await api.removeJudge(j.id);
      await onChanged();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Could not remove the judge.");
    }
  };

  return (
    <div>
      <form className="pl-inline-form" onSubmit={add} noValidate>
        <input placeholder="Judge name" value={name} onChange={(e) => setName(e.target.value)} />
        <input type="email" placeholder="Judge email" value={email} onChange={(e) => setEmail(e.target.value)} />
        <button className="pl-btn primary" disabled={busy}>{busy ? "Adding…" : "Add judge"}</button>
      </form>
      {error && <p className="pl-error pl-banner">{error}</p>}

      <div className="pl-table-wrap">
        <table className="pl-table">
          <thead><tr><th>Name</th><th>Email</th><th>Assigned categories</th><th /></tr></thead>
          <tbody>
            {judges.map((j) => (
              <tr key={j.id}>
                <td data-label="Name">{j.name}</td>
                <td data-label="Email">{j.email}</td>
                <td data-label="Categories">
                  {j.categoryCodes.length
                    ? summarizeAssignment(j.categoryCodes).map((c) => <span className="pl-chip" key={c.key}>{c.label}</span>)
                    : <span className="pl-muted">Not assigned</span>}
                </td>
                <td className="pl-right" data-label="Remove">
                  <button className="pl-icon-btn" aria-label={`Remove ${j.name}`} onClick={() => remove(j)}><Trash2 size={17} /></button>
                </td>
              </tr>
            ))}
            {judges.length === 0 && <tr><td colSpan={4} className="pl-empty">No judges yet. Add the first one above.</td></tr>}
          </tbody>
        </table>
      </div>
    </div>
  );
}
