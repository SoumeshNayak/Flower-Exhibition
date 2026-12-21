import { Fragment, useEffect, useMemo, useState } from "react";
import { ChevronDown, ChevronRight, Download, Pencil, Trash2 } from "lucide-react";
import { api } from "../../services";
import { ITEM_BY_CODE } from "../../data/categories";
import EditRegistrationModal from "./EditRegistrationModal";
import type { ParticipantType, Registration } from "../../types";

const payText = (r: Registration) =>
  r.amount === 0 ? "Free" : `₹${r.amount} · ${r.paymentMethod === "ONLINE" ? "Online (paid)" : "Offline"}`;

export default function RegistrationsTab({ onChanged }: { onChanged: () => Promise<void> }) {
  const [rows, setRows] = useState<Registration[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [search, setSearch] = useState("");
  const [type, setType] = useState<"ALL" | ParticipantType>("ALL");
  const [open, setOpen] = useState<Set<string>>(new Set());
  const [editing, setEditing] = useState<Registration | null>(null);
  const [notice, setNotice] = useState("");

  useEffect(() => {
    api.listRegistrations().then(setRows).catch((e) => setError(e instanceof Error ? e.message : "Could not load registrations.")).finally(() => setLoading(false));
  }, []);

  const shown = useMemo(() => {
    const q = search.trim().toLowerCase();
    return rows.filter(
      (r) =>
        (type === "ALL" || r.participantType === type) &&
        (!q || [r.tokenNumber, r.email, r.name, r.mobile].some((v) => v.toLowerCase().includes(q)))
    );
  }, [rows, search, type]);

  const toggle = (id: string) =>
    setOpen((o) => {
      const n = new Set(o);
      if (n.has(id)) n.delete(id);
      else n.add(id);
      return n;
    });

  const remove = async (r: Registration) => {
    const ok = window.confirm(
      `Delete the registration of ${r.name} (${r.tokenNumber}, ${r.email})?\n\nThis also deletes its ${r.entryCodes.length} entries and any marks given. It cannot be undone.`
    );
    if (!ok) return;
    setError("");
    try {
      await api.deleteRegistration(r.id);
      setRows((rs) => rs.filter((x) => x.id !== r.id));
      setNotice(`Deleted ${r.tokenNumber}.`);
      await onChanged();
    } catch (e) {
      setError(e instanceof Error ? e.message : "Could not delete the registration.");
    }
  };

  const saved = async (updated: Registration) => {
    setRows((rs) => rs.map((x) => (x.id === updated.id ? updated : x)));
    setEditing(null);
    setNotice(`Saved changes to ${updated.tokenNumber}.`);
    await onChanged();
  };

  const exportCsv = () => {
    const esc = (v: string | number) => `"${String(v).replace(/"/g, '""')}"`;
    const lines = [
      ["Token no.", "Email", "Name", "Type", "Contact person", "Mobile", "Entries", "Entry codes", "Amount", "Payment", "Registered on"].map(esc).join(","),
      ...shown.map((r) =>
        [r.tokenNumber, r.email, r.name, r.participantType, r.contactPerson, r.mobile, r.entryCodes.length, r.entryCodes.join(" "), r.amount, r.paymentMethod, r.createdAt.slice(0, 10)].map(esc).join(",")
      ),
    ];
    const url = URL.createObjectURL(new Blob([lines.join("\n")], { type: "text/csv;charset=utf-8" }));
    const a = document.createElement("a");
    a.href = url;
    a.download = "registrations.csv";
    a.click();
    URL.revokeObjectURL(url);
  };

  return (
    <div>
      <div className="pl-toolbar">
        <input className="grow" placeholder="Search token, email, name or mobile" value={search} onChange={(e) => setSearch(e.target.value)} />
        <select value={type} onChange={(e) => setType(e.target.value as "ALL" | ParticipantType)} aria-label="Filter by participant type">
          <option value="ALL">All participants</option>
          <option value="INDIVIDUAL">Individuals</option>
          <option value="INSTITUTION">Institutions &amp; Nurseries</option>
        </select>
        <button className="pl-btn ghost" onClick={exportCsv} disabled={shown.length === 0}><Download size={15} /> Export CSV</button>
      </div>
      <p className="pl-muted">Each registration email is mapped to the token number generated for it. Judges see only the token.</p>

      {error && <p className="pl-error pl-banner">{error}</p>}
      {notice && <p className="pl-banner ok">{notice}</p>}
      {loading ? <p className="pl-muted">Loading registrations…</p> : (
        <div className="pl-table-wrap">
          <table className="pl-table">
            <thead>
              <tr><th /><th>Token no.</th><th>Email</th><th>Name</th><th>Type</th><th>Mobile</th><th>Entries</th><th>Payment</th><th>Registered</th><th /></tr>
            </thead>
            <tbody>
              {shown.map((r) => {
                const isOpen = open.has(r.id);
                return (
                  <Fragment key={r.id}>
                    <tr>
                      <td data-label="Entry list">
                        <button className="pl-icon-btn neutral" aria-label={isOpen ? "Hide entries" : "Show entries"} aria-expanded={isOpen} onClick={() => toggle(r.id)}>
                          {isOpen ? <ChevronDown size={17} /> : <ChevronRight size={17} />}
                        </button>
                      </td>
                      <td data-label="Token no."><span className="pl-token small">{r.tokenNumber}</span></td>
                      <td data-label="Email">{r.email}</td>
                      <td data-label="Name">{r.name}{r.contactPerson && <small className="pl-sub">{r.contactPerson}</small>}</td>
                      <td data-label="Type">{r.participantType === "INSTITUTION" ? "Institution / Nursery" : "Individual"}</td>
                      <td data-label="Mobile">{r.mobile}</td>
                      <td data-label="Entries">{r.entryCodes.length}</td>
                      <td data-label="Payment">{payText(r)}</td>
                      <td data-label="Registered">{r.createdAt.slice(0, 10)}</td>
                      <td className="pl-right pl-nowrap" data-label="Actions">
                        <button className="pl-icon-btn neutral" aria-label={`Edit ${r.tokenNumber}`} title="Edit" onClick={() => { setNotice(""); setEditing(r); }}><Pencil size={17} /></button>
                        <button className="pl-icon-btn" aria-label={`Delete ${r.tokenNumber}`} title="Delete" onClick={() => remove(r)}><Trash2 size={17} /></button>
                      </td>
                    </tr>
                    {isOpen && (
                      <tr className="pl-expand">
                        <td />
                        <td colSpan={9}>
                          <ul className="pl-entry-list">
                            {r.entryCodes.map((code) => (
                              <li key={code}><span className="code">{code.replace("/", " / ")}</span>{ITEM_BY_CODE.get(code)?.label ?? code}</li>
                            ))}
                          </ul>
                        </td>
                      </tr>
                    )}
                  </Fragment>
                );
              })}
              {shown.length === 0 && <tr><td colSpan={10} className="pl-empty">No registrations found.</td></tr>}
            </tbody>
          </table>
        </div>
      )}
      {editing && <EditRegistrationModal registration={editing} onClose={() => setEditing(null)} onSaved={saved} />}
    </div>
  );
}
