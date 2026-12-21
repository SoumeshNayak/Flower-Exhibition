import { useEffect, useMemo, useRef, useState } from "react";
import { api } from "../../services";
import { ALL_ITEMS, CATEGORY_CLASSES } from "../../data/categories";
import type { CategoryClass } from "../../data/categories";
import type { Judge } from "../../types";

/** A class checkbox that shows a "dash" when only some of its items are ticked. */
function ClassCheck({ checked, partial, onChange }: { checked: boolean; partial: boolean; onChange: () => void }) {
  const ref = useRef<HTMLInputElement>(null);
  useEffect(() => { if (ref.current) ref.current.indeterminate = partial; }, [partial]);
  return <input ref={ref} type="checkbox" checked={checked} onChange={onChange} />;
}

export default function AssignTab({ judges, onChanged }: { judges: Judge[]; onChanged: () => Promise<void> }) {
  const [judgeId, setJudgeId] = useState("");
  const [picked, setPicked] = useState<Set<string>>(new Set());
  const [open, setOpen] = useState<Set<string>>(new Set());
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState<{ ok: boolean; text: string } | null>(null);

  useEffect(() => {
    if (!judgeId && judges.length) setJudgeId(judges[0].id);
  }, [judges, judgeId]);

  const judge = judges.find((j) => j.id === judgeId);
  useEffect(() => {
    setPicked(new Set(judge?.categoryCodes ?? []));
    setMessage(null);
  }, [judge?.id]); // eslint-disable-line react-hooks/exhaustive-deps

  // who else covers each item (for the "also:" hint and the uncovered warning)
  const judgesByCode = useMemo(() => {
    const map = new Map<string, string[]>();
    judges.forEach((j) => j.categoryCodes.forEach((c) => map.set(c, [...(map.get(c) ?? []), j.name])));
    return map;
  }, [judges]);

  const uncoveredClasses = CATEGORY_CLASSES.filter((c) => c.items.some((i) => !judgesByCode.has(i.code)));

  const toggleItem = (code: string) =>
    setPicked((p) => {
      const n = new Set(p);
      if (n.has(code)) n.delete(code);
      else n.add(code);
      return n;
    });

  const toggleClass = (c: CategoryClass) =>
    setPicked((p) => {
      const n = new Set(p);
      const allOn = c.items.every((i) => n.has(i.code));
      c.items.forEach((i) => (allOn ? n.delete(i.code) : n.add(i.code)));
      return n;
    });

  const toggleOpen = (letter: string) =>
    setOpen((o) => {
      const n = new Set(o);
      if (n.has(letter)) n.delete(letter);
      else n.add(letter);
      return n;
    });

  const save = async () => {
    if (!judge) return;
    setBusy(true);
    try {
      await api.assignCategories(judge.id, ALL_ITEMS.filter((i) => picked.has(i.code)).map((i) => i.code));
      await onChanged();
      setMessage({ ok: true, text: `Saved ${picked.size} categor${picked.size === 1 ? "y" : "ies"} for ${judge.name}.` });
    } catch (e) {
      setMessage({ ok: false, text: e instanceof Error ? e.message : "Could not save." });
    } finally {
      setBusy(false);
    }
  };

  if (judges.length === 0) return <p className="pl-empty">Add a judge first (Judges tab), then assign categories here.</p>;

  return (
    <div>
      <div className="pl-toolbar">
        <div className="pl-field grow">
          <label htmlFor="judge">Judge</label>
          <select id="judge" value={judgeId} onChange={(e) => setJudgeId(e.target.value)}>
            {judges.map((j) => <option key={j.id} value={j.id}>{j.name} ({j.email})</option>)}
          </select>
        </div>
        <button className="pl-btn ghost" onClick={() => setPicked(new Set(ALL_ITEMS.map((i) => i.code)))}>Select all</button>
        <button className="pl-btn ghost" onClick={() => setPicked(new Set())}>Clear</button>
      </div>
      <p className="pl-muted">Tick a whole class, or expand it to pick only some of its sub-classes.</p>

      <div className="pl-assign-list">
        {CATEGORY_CLASSES.map((c) => {
          const ticked = c.items.filter((i) => picked.has(i.code)).length;
          const allOn = ticked === c.items.length;
          const multi = c.items.length > 1;
          const expanded = open.has(c.letter);
          return (
            <div key={c.letter} className={`pl-assign-class ${ticked ? "on" : ""}`}>
              <div className="head">
                <label>
                  <ClassCheck checked={allOn} partial={ticked > 0 && !allOn} onChange={() => toggleClass(c)} />
                  <span>
                    <b>Class {c.letter} · {c.title}</b>
                    <small>{ticked} of {c.items.length} {c.items.length === 1 ? "item" : "items"} assigned</small>
                  </span>
                </label>
                {multi && (
                  <button type="button" className="link-button" onClick={() => toggleOpen(c.letter)}>
                    {expanded ? "Hide sub-classes" : "Sub-classes"}
                  </button>
                )}
              </div>

              {multi && expanded && (
                <div className="subs">
                  {c.items.map((i) => {
                    const others = (judgesByCode.get(i.code) ?? []).filter((n) => n !== judge?.name);
                    return (
                      <label key={i.code} className={picked.has(i.code) ? "on" : ""}>
                        <input type="checkbox" checked={picked.has(i.code)} onChange={() => toggleItem(i.code)} />
                        <span className="code">{i.code.replace("/", " / ")}</span>
                        <span>{i.label}{others.length > 0 && <small> · also: {others.join(", ")}</small>}</span>
                      </label>
                    );
                  })}
                </div>
              )}
            </div>
          );
        })}
      </div>

      {uncoveredClasses.length > 0 && (
        <p className="pl-note">Not fully covered by any judge yet: {uncoveredClasses.map((c) => c.letter).join(", ")}</p>
      )}
      {message && <p className={`pl-banner ${message.ok ? "ok" : "pl-error"}`}>{message.text}</p>}

      <div className="pl-actions">
        <button className="pl-btn primary" onClick={save} disabled={busy}>{busy ? "Saving…" : "Save assignment"}</button>
      </div>
    </div>
  );
}
